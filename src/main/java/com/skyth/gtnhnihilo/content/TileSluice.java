package com.skyth.gtnhnihilo.content;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.skyth.gtnhnihilo.recipe.DropTable;
import com.skyth.gtnhnihilo.recipe.SieveRegistry;

/**
 * Sluice (FTB Sluice backport, gregified), every tier of {@link SluiceTier}.
 * <ul>
 * <li>Fit a mesh by right-clicking with it (swaps the old one out); sneak + empty hand takes it out. No mesh, no work;
 * a mesh above the sluice's tier doesn't fit.</li>
 * <li>Fill with water (or lava from Bronze up: wood burns) by bucket, cell or pipe, or set it beside a Barrel or
 * Crucible: it draws from them; from Steel up from any tank. Each block washed uses
 * {@value SieveRegistry#FLUID_PER_BLOCK} L.</li>
 * <li>Right-click with gravel, sand, Dust, dirt or a crushed block to load it. From Bronze up hoppers and pipes insert;
 * from Steel up it pulls blocks out of inventories beside or above it.</li>
 * <li>Works by itself while it has fluid, a batch of the tier's parallel blocks per the tier's ticks. Below Aluminium
 * results drop off the end of the chute (a hopper under the end catches them); from Aluminium up they go straight into
 * an inventory at the end of the chute (or under it), the sluice keeps what doesn't fit in its buffer (pipes can pull
 * it), and once the buffer is full the rest drop off the end of the chute; it never stops for a full buffer.</li>
 * <li>Batch times are for a String Mesh; each mesh tier above it washes 25% faster ({@link ItemMesh#ticks}).</li>
 * </ul>
 * Server cost per tick: a counter and a float add; neighbour pulls and buffer flushes once a second, spread by
 * position.
 */
public class TileSluice extends TileSynced implements ISidedInventory, IFluidHandler, BlockShaped.IActivatable {

    public static final int WOOD_TICKS = SluiceTier.get(SluiceTier.WOOD).ticks,
        BRONZE_TICKS = SluiceTier.get(SluiceTier.BRONZE).ticks;
    public static final int WOOD_TANK = 4000, BRONZE_TANK = 16000;
    /** Inventory: input slots first, then the output buffer (fixed size, so breaking the block drops everything). */
    public static final int SIZE = SluiceTier.MAX_SLOTS + SluiceTier.BUFFER_SLOTS;
    private static final int[] NONE = {};
    private static final int[][] ACCESS = new int[SluiceTier.COUNT][];

    static {
        for (int t = 0; t < SluiceTier.COUNT; t++) {
            SluiceTier st = SluiceTier.get(t);
            if (!st.automated) {
                ACCESS[t] = NONE;
                continue;
            }
            int n = st.slots + (st.buffer ? SluiceTier.BUFFER_SLOTS : 0);
            ACCESS[t] = new int[n];
            for (int i = 0; i < n; i++) ACCESS[t][i] = i < st.slots ? i : SluiceTier.MAX_SLOTS + (i - st.slots);
        }
    }

    public final FluidTank tank = new FluidTank(SluiceTier.MAX_TANK);
    /** First input slot (the only one up to Bronze). */
    public ItemStack input;
    /** Input slots 1.. (Steel and up). */
    private final ItemStack[] extra = new ItemStack[SluiceTier.MAX_SLOTS - 1];
    /** Results that found no inventory (Aluminium and up). */
    private final ItemStack[] held = new ItemStack[SluiceTier.BUFFER_SLOTS];
    /** The block(s) being washed right now (rendered); stack size = blocks in this batch. */
    public ItemStack contents;
    public ItemStack mesh;
    /** Tungstensteel: results matching it go down the chute, the rest under the box. Ghost item, never used up. */
    public ItemStack filter;
    public float progress;
    /** Mesh tier the current batch started with. */
    private int batchMesh = ItemMesh.MAX_TIER;
    private int pullTimer = -1;
    private int tierCache = -1;

    // ---- tier ----

    public int tier() {
        if (tierCache < 0 && worldObj != null) {
            if (getBlockType() instanceof BlockSluice b) tierCache = b.tierOf(getBlockMetadata());
            else return 0;
        }
        return Math.max(0, tierCache);
    }

    public SluiceTier info() {
        return SluiceTier.get(tier());
    }

    /** Ticks a batch takes on this sluice with its mesh: finer meshes wash faster. */
    public int ticksPerBatch() {
        return ItemMesh.ticks(info().ticks, mesh == null ? 0 : ItemMesh.tier(mesh));
    }

    public int capacity() {
        return info().tank;
    }

    public boolean meshFits(ItemStack m) {
        return m == null || ItemMesh.tier(m) <= info().maxMesh;
    }

    private boolean accepts(Fluid f) {
        return f == FluidRegistry.WATER || (f == FluidRegistry.LAVA && info().lava);
    }

    // ---- slots ----

    private ItemStack slot(int i) {
        return i == 0 ? input : extra[i - 1];
    }

    private void setSlot(int i, ItemStack s) {
        if (s != null && s.stackSize <= 0) s = null;
        if (i == 0) input = s;
        else extra[i - 1] = s;
    }

    /** Blocks waiting in the input slots. */
    public int queued() {
        int n = 0;
        for (int i = 0; i < SluiceTier.MAX_SLOTS; i++) if (slot(i) != null) n += slot(i).stackSize;
        return n;
    }

    /** Results kept in the output buffer. */
    public int buffered() {
        int n = 0;
        for (ItemStack s : held) if (s != null) n += s.stackSize;
        return n;
    }

    /**
     * True if this sluice can wash the stack: with the fluid in its tank, or with an empty tank any fluid it takes, so
     * nothing it can never wash gets stuck in its input slots.
     */
    public boolean washable(ItemStack stack) {
        if (stack == null || SieveRegistry.find(stack) == null) return false;
        if (worldObj == null) return true;
        FluidStack f = tank.getFluid();
        if (f != null) return SieveRegistry.find(stack, f.getFluid(), worldObj) != null;
        return SieveRegistry.find(stack, FluidRegistry.WATER, worldObj) != null
            || info().lava && SieveRegistry.find(stack, FluidRegistry.LAVA, worldObj) != null;
    }

    /** Puts up to {@code stack.stackSize} into the input slots; returns how many went in. */
    public int load(ItemStack stack, boolean doIt) {
        if (!washable(stack)) return 0;
        int want = stack.stackSize, moved = 0, slots = info().slots;
        for (int pass = 0; pass < 2 && moved < want; pass++) for (int i = 0; i < slots && moved < want; i++) {
            ItemStack in = slot(i);
            if (pass == 0 && in != null && in.isItemEqual(stack) && ItemStack.areItemStackTagsEqual(in, stack)) {
                int n = Math.min(in.getMaxStackSize() - in.stackSize, want - moved);
                if (n > 0 && doIt) in.stackSize += n;
                moved += Math.max(0, n);
            } else if (pass == 1 && in == null) {
                int n = Math.min(stack.getMaxStackSize(), want - moved);
                if (doIt) {
                    ItemStack put = stack.copy();
                    put.stackSize = n;
                    setSlot(i, put);
                }
                moved += n;
            }
        }
        if (doIt && moved > 0) sync();
        return moved;
    }

    // ---- work ----

    @Override
    public void updateEntity() {
        SluiceTier t = info();
        if (worldObj.isRemote) {
            // the client runs the progress itself; the server only syncs when a batch starts and when it is done
            FluidStack cf = tank.getFluid();
            if (working()) {
                progress = Math.min(1f, progress + 1f / ticksPerBatch());
                washParticles();
            }
            return;
        }
        if (pullTimer < 0) pullTimer = Math.floorMod(xCoord * 31 + zCoord * 17 + yCoord, 20); // spread the pulls out
        if (++pullTimer >= 20) {
            pullTimer = 0;
            fitChute();
            pullFromNeighbours(t);
            if (t.buffer) flushBuffer();
            sweepHopperBowl();
        }
        FluidStack f = tank.getFluid();
        if (contents == null && f != null && mesh != null && meshFits(mesh) && roomForBatch(t)) startBatch(t, f);
        if (contents != null) {
            if (f == null || f.amount < SieveRegistry.FLUID_PER_BLOCK * contents.stackSize
                || mesh == null
                || !meshFits(mesh)) {
                flushSync();
                return; // waits for fluid / a mesh that fits
            }
            progress += 1f / ticksPerBatch();
            if (progress >= 1f) finish(t);
        }
        flushSync();
    }

    /**
     * A box set down without its chute (by a command, a structure tool or a schematic) puts the chute in front of it
     * when that space is free, so it never sits there half built.
     */
    private void fitChute() {
        int meta = getBlockMetadata();
        if (BlockSluice.isFoot(meta)) return;
        int[] d = BlockSluice.dir(meta);
        int fx = xCoord + d[0], fz = zCoord + d[1];
        net.minecraft.block.Block here = getBlockType(), there = worldObj.getBlock(fx, yCoord, fz);
        if (there == here && worldObj.getBlockMetadata(fx, yCoord, fz) == (meta | BlockSluice.FOOT)) return;
        if (!there.isReplaceable(worldObj, fx, yCoord, fz)) return;
        worldObj.setBlock(fx, yCoord, fz, here, meta | BlockSluice.FOOT, 3);
    }

    /** Client: a block is on the mesh with enough fluid and a mesh, so it is being washed. */
    public boolean working() {
        FluidStack cf = tank.getFluid();
        return contents != null && mesh != null && cf != null && cf.amount >= SieveRegistry.FLUID_PER_BLOCK;
    }

    /** Client: bits of the block crumbling through the mesh, and the odd splash. */
    private void washParticles() {
        net.minecraft.block.Block b = net.minecraft.block.Block.getBlockFromItem(contents.getItem());
        if (b == null || b == net.minecraft.init.Blocks.air) return;
        java.util.Random r = worldObj.rand;
        if (r.nextInt(3) == 0) {
            String name = "blockcrack_" + net.minecraft.block.Block.getIdFromBlock(b) + "_" + contents.getItemDamage();
            double h = 10.1 / 16 + 5.5 / 16 * (1 - progress);
            worldObj.spawnParticle(
                name,
                xCoord + 0.3 + r.nextDouble() * 0.4,
                yCoord + h,
                zCoord + 0.3 + r.nextDouble() * 0.4,
                (r.nextDouble() - 0.5) * 0.05,
                0.05,
                (r.nextDouble() - 0.5) * 0.05);
            worldObj.spawnParticle(
                name,
                xCoord + 0.3 + r.nextDouble() * 0.4,
                yCoord + 0.6,
                zCoord + 0.3 + r.nextDouble() * 0.4,
                0,
                -0.1,
                0);
        }
        if (r.nextInt(12) == 0) worldObj.spawnParticle(
            tank.getFluid()
                .getFluid() == net.minecraftforge.fluids.FluidRegistry.LAVA ? "lava" : "splash",
            xCoord + 0.3 + r.nextDouble() * 0.4,
            yCoord + 0.7,
            zCoord + 0.3 + r.nextDouble() * 0.4,
            0,
            0,
            0);
    }

    /** Takes up to the tier's parallel blocks of one kind out of the input slots. */
    private void startBatch(SluiceTier t, FluidStack f) {
        int max = Math.min(t.parallel, f.amount / SieveRegistry.FLUID_PER_BLOCK);
        if (max <= 0) return;
        ItemStack batch = null;
        for (int i = 0; i < t.slots && (batch == null || batch.stackSize < max); i++) {
            ItemStack in = slot(i);
            if (in == null) continue;
            if (batch == null) {
                if (SieveRegistry.find(in, f.getFluid(), worldObj) == null) continue;
                batch = in.splitStack(Math.min(max, in.stackSize));
            } else if (in.isItemEqual(batch) && ItemStack.areItemStackTagsEqual(in, batch)) {
                int n = Math.min(max - batch.stackSize, in.stackSize);
                in.stackSize -= n;
                batch.stackSize += n;
            }
            if (in.stackSize <= 0) setSlot(i, null);
        }
        if (batch == null) return;
        contents = batch;
        progress = 0;
        batchMesh = ItemMesh.tier(mesh);
        sync();
    }

    /** Never waits: once the buffer is full, results pop off the end of the chute like a lower tier's. */
    private boolean roomForBatch(SluiceTier t) {
        return true;
    }

    private void finish(SluiceTier t) {
        FluidStack f = tank.getFluid();
        DropTable table = f == null ? null : SieveRegistry.find(contents, f.getFluid(), worldObj);
        int n = contents.stackSize;
        contents = null;
        progress = 0;
        if (table != null) {
            tank.drain(SieveRegistry.FLUID_PER_BLOCK * n, true);
            // the mesh the batch started with: one swapped in near the end doesn't count
            int meshTier = Math.min(ItemMesh.tier(mesh), batchMesh);
            for (int k = 0; k < n; k++) {
                roll(table, meshTier);
                if (t.bonus > 0 && worldObj.rand.nextFloat() < t.bonus) roll(table, meshTier);
            }
        }
        sync();
    }

    private void roll(DropTable table, int meshTier) {
        List<ItemStack> drops = table.roll(worldObj.rand, 1f, meshTier);
        for (ItemStack d : drops) output(d);
    }

    /**
     * Puts a result away. From Aluminium up: into an inventory at the end of the chute or under it (with a
     * Tungstensteel
     * filter, results that don't match go into the inventory under the box first), then the buffer. Below Aluminium,
     * or what is left: drops it off the end, where a hopper can catch it. Public: the Ritual of the Sifting Tide puts
     * its bonus rolls here too.
     */
    public void output(ItemStack stack) {
        if (stack == null) return;
        if (filter != null && info().filter && !(filter.isItemEqual(stack)))
            stack = InvUtil.insert(worldObj, xCoord, yCoord - 1, zCoord, 1, stack);
        if (stack != null && info().buffer) stack = toTargets(stack);
        if (stack != null && info().buffer) stack = toBuffer(stack);
        if (stack != null) {
            int[] d = BlockSluice.dir(getBlockMetadata());
            int ex = xCoord + 2 * d[0], ez = zCoord + 2 * d[1];
            spit(ex, ez, d, stack);
        }
    }

    /**
     * Throws a result up off the end of the chute, into the back of the block past it. The little sideways push only
     * goes forward (away from the chute), so it always comes down on top of a hopper under the end: the hopper catches
     * it from the air, and when the hopper backs up the results pile on its top and merge into stacks it takes in one
     * go.
     */
    private void spit(int ex, int ez, int[] d, ItemStack stack) {
        if (worldObj.isRemote) return;
        net.minecraft.entity.item.EntityItem e = new net.minecraft.entity.item.EntityItem(
            worldObj,
            ex + 0.5 - d[0] * 0.3,
            yCoord + 0.3,
            ez + 0.5 - d[1] * 0.3,
            stack);
        java.util.Random r = worldObj.rand;
        double fwd = r.nextDouble() * 0.025, side = (r.nextDouble() - 0.5) * 0.025;
        e.motionX = d[0] * fwd + d[1] * side;
        e.motionY = 0.15;
        e.motionZ = d[1] * fwd + d[0] * side;
        worldObj.spawnEntityInWorld(e);
    }

    /**
     * A 1.7.10 hopper only takes items from the space above it, so a result that comes down while the hopper is
     * cooling down or full settles in its bowl and stays there. This puts what lies in the bowl of the hopper under the
     * end of the chute into it.
     */
    private void sweepHopperBowl() {
        int[] d = BlockSluice.dir(getBlockMetadata());
        int ex = xCoord + 2 * d[0], ez = zCoord + 2 * d[1], hy = yCoord - 1;
        if (!(worldObj.getTileEntity(ex, hy, ez) instanceof net.minecraft.tileentity.TileEntityHopper)) return;
        List<?> items = worldObj.getEntitiesWithinAABB(
            net.minecraft.entity.item.EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(ex, hy + 0.5, ez, ex + 1, hy + 1, ez + 1));
        for (Object o : items) {
            net.minecraft.entity.item.EntityItem e = (net.minecraft.entity.item.EntityItem) o;
            if (e.isDead || e.getEntityItem() == null) continue;
            ItemStack left = InvUtil.insert(
                worldObj,
                ex,
                hy,
                ez,
                1,
                e.getEntityItem()
                    .copy());
            if (left == null) e.setDead();
            else e.setEntityItemStack(left);
        }
    }

    private ItemStack toTargets(ItemStack stack) {
        int[] d = BlockSluice.dir(getBlockMetadata());
        int ex = xCoord + 2 * d[0], ez = zCoord + 2 * d[1]; // just past the chute
        int cx = xCoord + d[0], cz = zCoord + d[1]; // the chute block
        stack = InvUtil.insert(worldObj, ex, yCoord, ez, 1, stack);
        if (stack != null) stack = InvUtil.insert(worldObj, ex, yCoord - 1, ez, 1, stack);
        if (stack != null) stack = InvUtil.insert(worldObj, cx, yCoord - 1, cz, 1, stack);
        return stack;
    }

    private ItemStack toBuffer(ItemStack stack) {
        for (int pass = 0; pass < 2 && stack != null; pass++) for (int i = 0; i < held.length && stack != null; i++) {
            ItemStack h = held[i];
            if (pass == 0 && h != null && h.isItemEqual(stack) && ItemStack.areItemStackTagsEqual(h, stack)) {
                int n = Math.min(h.getMaxStackSize() - h.stackSize, stack.stackSize);
                h.stackSize += n;
                stack.stackSize -= n;
            } else if (pass == 1 && h == null) {
                held[i] = stack;
                stack = null;
            }
            if (stack != null && stack.stackSize <= 0) stack = null;
        }
        sync();
        return stack;
    }

    /** Retries the buffer into the inventories once a second. */
    private void flushBuffer() {
        boolean changed = false;
        for (int i = 0; i < held.length; i++) {
            if (held[i] == null) continue;
            ItemStack rest = held[i];
            if (filter != null && !filter.isItemEqual(rest))
                rest = InvUtil.insert(worldObj, xCoord, yCoord - 1, zCoord, 1, rest);
            if (rest != null) rest = toTargets(rest);
            if (rest == null || rest.stackSize != held[i].stackSize) changed = true;
            held[i] = rest;
        }
        if (changed) sync();
    }

    /**
     * Draws fluid from a Barrel or Crucible beside or above it, so the Stone Age needs no bucket (from Steel up: from
     * any tank); from Steel up also pulls washable blocks out of an inventory beside or above it.
     */
    private void pullFromNeighbours(SluiceTier t) {
        int room = capacity() - tank.getFluidAmount();
        if (room > 0) for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            if (d == ForgeDirection.DOWN) continue;
            TileEntity te = worldObj.getTileEntity(xCoord + d.offsetX, yCoord + d.offsetY, zCoord + d.offsetZ);
            boolean ok = te instanceof TileBarrel || te instanceof TileCrucible
                || (t.pulls && te instanceof IFluidHandler && !(te instanceof TileSluice));
            if (!ok) continue;
            IFluidHandler h = (IFluidHandler) te;
            FluidStack got = h.drain(d.getOpposite(), room, false);
            if (got == null || got.amount <= 0) continue;
            int n = fill(ForgeDirection.UNKNOWN, got, false);
            if (n <= 0) continue;
            FluidStack moved = h.drain(d.getOpposite(), n, true);
            if (moved != null) fill(ForgeDirection.UNKNOWN, moved, true);
            break;
        }
        if (t.pulls) pullItems(t);
    }

    private void pullItems(SluiceTier t) {
        int[] chute = BlockSluice.dir(getBlockMetadata());
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            if (d == ForgeDirection.DOWN || (d.offsetX == chute[0] && d.offsetZ == chute[1] && d.offsetY == 0))
                continue;
            TileEntity te = worldObj.getTileEntity(xCoord + d.offsetX, yCoord + d.offsetY, zCoord + d.offsetZ);
            if (!(te instanceof IInventory inv) || te instanceof TileSluice) continue;
            int side = d.getOpposite()
                .ordinal();
            int[] slots;
            if (inv instanceof ISidedInventory sided) slots = sided.getAccessibleSlotsFromSide(side);
            else {
                slots = new int[inv.getSizeInventory()];
                for (int i = 0; i < slots.length; i++) slots[i] = i;
            }
            for (int s : slots) {
                ItemStack st = inv.getStackInSlot(s);
                if (st == null || st.stackSize <= 0 || !washable(st)) continue;
                if (inv instanceof ISidedInventory sided && !sided.canExtractItem(s, st, side)) continue;
                int n = load(st, false);
                if (n <= 0) continue;
                ItemStack took = inv.decrStackSize(s, n);
                if (took != null) load(took, true);
                inv.markDirty();
                return; // one stack a second is plenty (the top sluice washes 3 blocks a second)
            }
        }
    }

    // ---- player ----

    @Override
    public boolean onActivated(EntityPlayer player, int side) {
        ItemStack heldItem = player.getHeldItem();
        if (worldObj.isRemote) return true;
        SluiceTier t = info();
        if (heldItem == null) {
            if (player.isSneaking() && mesh != null) {
                InvUtil.give(player, mesh);
                mesh = null;
                sync();
            } else if (player.isSneaking() && filter != null) {
                filter = null;
                player.addChatComponentMessage(new ChatComponentTranslation("gtnhnihilo.sluice.filter_cleared"));
                sync();
            } else if (player.isSneaking() && queued() > 0) {
                // the blocks waiting in the input slots come back out
                for (int i = 0; i < info().slots; i++) if (slot(i) != null) {
                    InvUtil.give(player, slot(i));
                    setSlot(i, null);
                }
                sync();
            } else tell(player);
            return true;
        }
        if (heldItem.getItem() instanceof ItemMesh) {
            if (!meshFits(heldItem)) {
                player.addChatComponentMessage(
                    new ChatComponentTranslation(
                        "gtnhnihilo.sluice.meshtoohigh",
                        new ItemStack(SkyContent.mesh, 1, t.bestMesh()).getDisplayName()));
                return true;
            }
            ItemStack old = mesh;
            mesh = heldItem.splitStack(1);
            if (heldItem.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            if (old != null) InvUtil.give(player, old);
            sync();
            return true;
        }
        if (t.filter && player.isSneaking()) {
            setFilter(player, heldItem);
            return true;
        }
        FluidStack contained = TileBarrel.containedFluid(heldItem);
        if (contained != null) {
            if (fill(ForgeDirection.UNKNOWN, contained, false) == contained.amount) {
                fill(ForgeDirection.UNKNOWN, contained, true);
                TileBarrel.emptyHeld(player, heldItem);
            } else tell(player);
            return true;
        }
        if (SieveRegistry.find(heldItem) != null) {
            int n = load(heldItem, true);
            if (n > 0 && !player.capabilities.isCreativeMode) {
                heldItem.stackSize -= n;
                if (heldItem.stackSize <= 0)
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            }
            if (mesh == null || tank.getFluidAmount() < SieveRegistry.FLUID_PER_BLOCK) tell(player);
            return true;
        }
        if (tank.getFluid() != null) return TileBarrel.fillHeld(player, heldItem, tank, this);
        return false;
    }

    /** Sets the Tungstensteel sluice's filter to the held item (see {@link BlockSluice.SneakUse}). */
    public void setFilter(EntityPlayer player, ItemStack held) {
        filter = held.copy();
        filter.stackSize = 1;
        player.addChatComponentMessage(
            new ChatComponentTranslation("gtnhnihilo.sluice.filter_set", filter.getDisplayName()));
        sync();
    }

    /** Says what the sluice is missing. */
    private void tell(EntityPlayer player) {
        String key;
        Object[] args = {};
        if (mesh == null) key = "gtnhnihilo.sluice.nomesh";
        else if (!meshFits(mesh)) {
            key = "gtnhnihilo.sluice.meshtoohigh";
            args = new Object[] { new ItemStack(SkyContent.mesh, 1, info().bestMesh()).getDisplayName() };
        } else if (tank.getFluidAmount() < SieveRegistry.FLUID_PER_BLOCK)
            key = info().lava ? "gtnhnihilo.sluice.nofluid_bronze" : "gtnhnihilo.sluice.nofluid";
        else if (queued() == 0 && contents == null) key = "gtnhnihilo.sluice.empty";
        else return;
        player.addChatComponentMessage(new ChatComponentTranslation(key, args));
    }

    /** The chute is drawn in the next block too. */
    @Override
    public net.minecraft.util.AxisAlignedBB getRenderBoundingBox() {
        return net.minecraft.util.AxisAlignedBB
            .getBoundingBox(xCoord - 1, yCoord, zCoord - 1, xCoord + 2, yCoord + 1, zCoord + 2);
    }

    // ---- fluids ----

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        if (resource == null || !accepts(resource.getFluid())) return 0;
        FluidStack cur = tank.getFluid();
        if (cur != null && !cur.isFluidEqual(resource)) return 0;
        int n = Math.min(resource.amount, capacity() - tank.getFluidAmount());
        if (n <= 0) return 0;
        if (doFill) {
            tank.fill(new FluidStack(resource, n), true);
            sync();
        }
        return n;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        return null;
    }

    @Override
    public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
        return null; // washing fluid goes down the chute; nothing to pump back out
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return accepts(fluid);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return false;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[] { new FluidTankInfo(tank.getFluid(), capacity()) };
    }

    // ---- NBT ----

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tank.writeToNBT(tag);
        writeStack(tag, "input", input);
        for (int i = 0; i < extra.length; i++) writeStack(tag, "in" + (i + 1), extra[i]);
        for (int i = 0; i < held.length; i++) writeStack(tag, "out" + i, held[i]);
        writeStack(tag, "contents", contents);
        writeStack(tag, "mesh", mesh);
        writeStack(tag, "filter", filter);
        tag.setFloat("progress", progress);
        tag.setInteger("batchMesh", batchMesh);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        tank.setFluid(null);
        tank.readFromNBT(tag);
        input = readStack(tag, "input");
        for (int i = 0; i < extra.length; i++) extra[i] = readStack(tag, "in" + (i + 1));
        for (int i = 0; i < held.length; i++) held[i] = readStack(tag, "out" + i);
        contents = readStack(tag, "contents");
        ItemStack oldMesh = mesh;
        mesh = readStack(tag, "mesh");
        filter = readStack(tag, "filter");
        progress = tag.getFloat("progress");
        batchMesh = tag.hasKey("batchMesh") ? tag.getInteger("batchMesh") : ItemMesh.MAX_TIER;
        if (worldObj != null && worldObj.isRemote && !ItemStack.areItemStacksEqual(oldMesh, mesh))
            worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
    }

    // ---- inventory: input slots 0..7 (as many as the tier has), output buffer 8..16 ----

    private static boolean isBuffer(int i) {
        return i >= SluiceTier.MAX_SLOTS;
    }

    @Override
    public int getSizeInventory() {
        return SIZE;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return isBuffer(i) ? held[i - SluiceTier.MAX_SLOTS] : slot(i);
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        ItemStack s = getStackInSlot(i);
        if (s == null) return null;
        ItemStack r = s.splitStack(Math.min(n, s.stackSize));
        if (s.stackSize <= 0) setInventorySlotContents(i, null);
        sync();
        return r;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        ItemStack r = getStackInSlot(i);
        setInventorySlotContents(i, null);
        if (i == 0) {
            // the blocks on the mesh, the mesh itself drop too when broken
            if (contents != null) InvUtil.spawn(worldObj, xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, contents);
            if (mesh != null) InvUtil.spawn(worldObj, xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, mesh);
            contents = null;
            mesh = null;
        }
        return r;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        if (isBuffer(i)) held[i - SluiceTier.MAX_SLOTS] = s;
        else setSlot(i, s);
        sync();
    }

    @Override
    public String getInventoryName() {
        return InvUtil.nameKey(this, "tile.gtnhnihilo.sluice.wood.name");
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer p) {
        return false;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int i, ItemStack s) {
        if (isBuffer(i) || i >= info().slots || !washable(s)) return false;
        ItemStack in = slot(i);
        return in == null || in.isItemEqual(s) && ItemStack.areItemStackTagsEqual(in, s);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return ACCESS[tier()];
    }

    @Override
    public boolean canInsertItem(int i, ItemStack s, int side) {
        return info().automated && isItemValidForSlot(i, s);
    }

    @Override
    public boolean canExtractItem(int i, ItemStack s, int side) {
        return isBuffer(i) && info().buffer;
    }
}
