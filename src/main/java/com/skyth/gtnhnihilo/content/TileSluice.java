package com.skyth.gtnhnihilo.content;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.util.AxisAlignedBB;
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
 * Wooden or Bronze Sluice ({@link SluiceTier}).
 * <ul>
 * <li>Fit a mesh by right-clicking with it (swaps the old one out); sneak + empty hand takes it out. No mesh, no work;
 * a mesh above the sluice's tier doesn't fit.</li>
 * <li>Fill with water (or lava in the Bronze one) by bucket, cell or pipe, or set it beside or under a Barrel or
 * Crucible: it draws from them. Each block washed uses {@value SieveRegistry#FLUID_PER_BLOCK} L.</li>
 * <li>Right-click with a washable block to load it; hoppers and pipes can load the Bronze one.</li>
 * <li>Works by itself, a block at a time. Results drop off the end of the chute, where a hopper catches them.</li>
 * </ul>
 */
public class TileSluice extends TileSynced implements ISidedInventory, IFluidHandler, BlockShaped.IActivatable {

    public static final int WOOD_TICKS = SluiceTier.get(SluiceTier.WOOD).ticks,
        BRONZE_TICKS = SluiceTier.get(SluiceTier.BRONZE).ticks;
    public static final int WOOD_TANK = SluiceTier.get(SluiceTier.WOOD).tank;
    private static final int[] NO_SLOTS = {}, INPUT = { 0 };

    /** Sized by {@link #fill}: each tier stops at its own {@link #capacity}. */
    public final FluidTank tank = new FluidTank(SluiceTier.get(SluiceTier.MAX).tank);
    /** Blocks waiting to be washed. */
    public ItemStack input;
    /** The block being washed. */
    public ItemStack contents;
    public ItemStack mesh;
    /** 0..1 */
    public float progress;
    /** Mesh tier the block being washed started with. */
    private int startMesh;
    private int slowTimer = -1;

    public SluiceTier info() {
        return SluiceTier.get(worldObj == null ? SluiceTier.WOOD : BlockSluice.tierOf(getBlockMetadata()));
    }

    /** Ticks a block takes with the fitted mesh. */
    public int ticksPerBatch() {
        return ItemMesh.ticks(info().ticks, ItemMesh.tier(mesh));
    }

    public int capacity() {
        return info().tank;
    }

    private boolean meshFits(ItemStack m) {
        return ItemMesh.tier(m) <= info().maxMesh;
    }

    private boolean accepts(Fluid f) {
        return f == FluidRegistry.WATER || f == FluidRegistry.LAVA && info().lava;
    }

    /**
     * True if this sluice can wash the stack: with the fluid in its tank, or with an empty tank any fluid it takes, so
     * nothing it can never wash gets stuck in its input slot.
     */
    private boolean washable(ItemStack stack) {
        FluidStack f = tank.getFluid();
        if (f != null) return SieveRegistry.find(stack, f.getFluid()) != null;
        return SieveRegistry.find(stack, FluidRegistry.WATER) != null
            || info().lava && SieveRegistry.find(stack, FluidRegistry.LAVA) != null;
    }

    /** Puts as much of the stack as fits into the input slot and returns how much went in; the stack isn't changed. */
    public int load(ItemStack stack) {
        if (!isItemValidForSlot(0, stack)) return 0;
        int there = input == null ? 0 : input.stackSize;
        int n = Math.min(stack.stackSize, stack.getMaxStackSize() - there);
        if (n <= 0) return 0;
        input = stack.copy();
        input.stackSize = there + n;
        sync();
        return n;
    }

    // ---- work ----

    /** A block is on the mesh, with what it takes to wash it. */
    public boolean working() {
        return contents != null && ready();
    }

    private boolean ready() {
        return mesh != null && tank.getFluidAmount() >= SieveRegistry.FLUID_PER_BLOCK && meshFits(mesh);
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote) {
            // the client runs the progress itself; the server only syncs when a block goes on the mesh or is done
            if (working()) {
                progress = Math.min(1f, progress + 1f / ticksPerBatch());
                washParticles();
            }
            return;
        }
        if (slowTimer < 0) slowTimer = Math.floorMod(xCoord * 31 + zCoord * 17 + yCoord, 20); // spread the load
        if (++slowTimer >= 20) {
            slowTimer = 0;
            fitChute();
            drawFluid();
            sweepHopperBowl();
            // progress alone doesn't sync, but it has to be saved: a block takes minutes
            if (contents != null) worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
        }
        if (ready()) {
            if (contents == null) startBlock();
            if (contents != null) {
                progress += 1f / ticksPerBatch();
                if (progress >= 1f && outletLoaded()) finish();
            }
        }
        flushSync();
    }

    /** Results thrown into a chunk that isn't loaded would be lost: a finished block waits until it is. */
    private boolean outletLoaded() {
        int[] d = BlockSluice.dir(getBlockMetadata());
        return worldObj.blockExists(xCoord + 2 * d[0], yCoord, zCoord + 2 * d[1])
            && worldObj.blockExists(xCoord + d[0], yCoord, zCoord + d[1]);
    }

    private DropTable table(ItemStack stack) {
        return SieveRegistry.find(
            stack,
            tank.getFluid()
                .getFluid());
    }

    private void startBlock() {
        if (input == null || table(input) == null) return;
        contents = input.splitStack(1);
        if (input.stackSize <= 0) input = null;
        progress = 0;
        startMesh = ItemMesh.tier(mesh);
        sync();
    }

    private void finish() {
        ItemStack washed = contents;
        DropTable table = table(washed);
        contents = null;
        progress = 0;
        if (table == null) output(washed); // its pool is gone (config or mod change)
        else {
            tank.drain(SieveRegistry.FLUID_PER_BLOCK, true);
            // a finer mesh swapped in near the end doesn't count
            int tier = Math.min(ItemMesh.tier(mesh), startMesh);
            for (ItemStack drop : table.roll(worldObj.rand, 1f, tier)) output(drop);
        }
        sync();
    }

    /**
     * Throws a result up off the end of the chute, into the back of the block past it. The little sideways push only
     * goes forward (away from the chute), so it always comes down on top of a hopper under the end: the hopper catches
     * it from the air, and when the hopper backs up the results pile on its top and merge into stacks it takes in one
     * go. Public: the Ritual of the Sifting Tide puts its bonus rolls here too.
     */
    public void output(ItemStack stack) {
        int[] d = BlockSluice.dir(getBlockMetadata());
        EntityItem e = new EntityItem(
            worldObj,
            xCoord + 0.5 + d[0] * 1.7,
            yCoord + 0.3,
            zCoord + 0.5 + d[1] * 1.7,
            stack);
        Random r = worldObj.rand;
        double fwd = r.nextDouble() * 0.025, side = (r.nextDouble() - 0.5) * 0.025;
        e.motionX = d[0] * fwd + d[1] * side;
        e.motionY = 0.15;
        e.motionZ = d[1] * fwd + d[0] * side;
        worldObj.spawnEntityInWorld(e);
    }

    /**
     * A box set down without its chute (by a command, a structure tool or a schematic) puts the chute in front of it
     * when that space is free, so it never sits there half built.
     */
    private void fitChute() {
        int meta = getBlockMetadata();
        int[] d = BlockSluice.dir(meta);
        int fx = xCoord + d[0], fz = zCoord + d[1];
        if (!worldObj.blockExists(fx, yCoord, fz)) return;
        Block here = getBlockType(), there = worldObj.getBlock(fx, yCoord, fz);
        if (there != here && there.isReplaceable(worldObj, fx, yCoord, fz))
            worldObj.setBlock(fx, yCoord, fz, here, meta | BlockSluice.FOOT, 3);
    }

    /** Draws fluid from a Barrel or Crucible beside or above it. */
    private void drawFluid() {
        int room = capacity() - tank.getFluidAmount();
        if (room <= 0) return;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            if (d == ForgeDirection.DOWN) continue;
            int x = xCoord + d.offsetX, y = yCoord + d.offsetY, z = zCoord + d.offsetZ;
            if (!worldObj.blockExists(x, y, z)) continue;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (!(te instanceof TileBarrel || te instanceof TileCrucible)) continue;
            IFluidHandler from = (IFluidHandler) te;
            int n = fill(d, from.drain(d.getOpposite(), room, false), true);
            if (n <= 0) continue;
            from.drain(d.getOpposite(), n, true);
            return;
        }
    }

    /**
     * A 1.7.10 hopper only takes items from the space above it, so a result that comes down while the hopper is
     * cooling down or full settles in its bowl and stays there. This puts what lies in the bowl of the hopper under the
     * end of the chute into it.
     */
    private void sweepHopperBowl() {
        int[] d = BlockSluice.dir(getBlockMetadata());
        int ex = xCoord + 2 * d[0], ez = zCoord + 2 * d[1], hy = yCoord - 1;
        if (!worldObj.blockExists(ex, hy, ez) || !(worldObj.getTileEntity(ex, hy, ez) instanceof TileEntityHopper))
            return;
        List<EntityItem> items = worldObj.getEntitiesWithinAABB(
            EntityItem.class,
            AxisAlignedBB.getBoundingBox(ex, hy + 0.5, ez, ex + 1, hy + 1, ez + 1));
        for (EntityItem e : items) {
            ItemStack lying = e.getEntityItem();
            if (e.isDead || lying == null) continue;
            ItemStack left = InvUtil.insert(worldObj, ex, hy, ez, 1, lying);
            if (left == null) e.setDead();
            else if (left.stackSize != lying.stackSize) e.setEntityItemStack(left);
        }
    }

    /** Client: bits of the block crumbling through the mesh, and the odd splash. */
    private void washParticles() {
        Block b = Block.getBlockFromItem(contents.getItem());
        if (b == null || b == Blocks.air) return;
        Random r = worldObj.rand;
        if (r.nextInt(3) == 0) {
            String crack = "blockcrack_" + Block.getIdFromBlock(b) + "_" + contents.getItemDamage();
            particle(
                crack,
                (10.1 + 5.5 * (1 - progress)) / 16,
                (r.nextDouble() - 0.5) * 0.05,
                0.05,
                (r.nextDouble() - 0.5) * 0.05);
            particle(crack, 0.6, 0, -0.1, 0);
        }
        if (r.nextInt(12) == 0) particle(
            tank.getFluid()
                .getFluid() == FluidRegistry.LAVA ? "lava" : "splash",
            0.7,
            0,
            0,
            0);
    }

    private void particle(String name, double height, double mx, double my, double mz) {
        Random r = worldObj.rand;
        worldObj.spawnParticle(
            name,
            xCoord + 0.3 + r.nextDouble() * 0.4,
            yCoord + height,
            zCoord + 0.3 + r.nextDouble() * 0.4,
            mx,
            my,
            mz);
    }

    // ---- player ----

    @Override
    public boolean onActivated(EntityPlayer player, int side) {
        if (worldObj.isRemote) return true;
        ItemStack held = player.getHeldItem();
        if (held == null) {
            if (!player.isSneaking() || mesh == null && input == null) tell(player);
            else {
                if (mesh != null) {
                    InvUtil.give(player, mesh);
                    mesh = null;
                } else {
                    InvUtil.give(player, input);
                    input = null;
                }
                sync();
            }
            return true;
        }
        if (held.getItem() instanceof ItemMesh) {
            if (!meshFits(held)) {
                player.addChatComponentMessage(meshTooHigh());
                return true;
            }
            ItemStack old = mesh;
            mesh = held.splitStack(1);
            InvUtil.clearHeldIfEmpty(player);
            InvUtil.give(player, old);
            sync();
            return true;
        }
        FluidStack contained = InvUtil.containedFluid(held);
        if (contained != null) {
            if (fill(ForgeDirection.UNKNOWN, contained, false) == contained.amount) {
                fill(ForgeDirection.UNKNOWN, contained, true);
                InvUtil.emptyHeld(player);
            } else tell(player);
            return true;
        }
        if (SieveRegistry.find(held) != null) {
            int n = load(held);
            if (!player.capabilities.isCreativeMode) {
                held.stackSize -= n;
                InvUtil.clearHeldIfEmpty(player);
            }
            if (!ready()) tell(player);
            return true;
        }
        if (!InvUtil.fillHeld(player, tank)) return false;
        sync();
        return true;
    }

    private ChatComponentTranslation meshTooHigh() {
        return new ChatComponentTranslation(
            "gtnhnihilo.sluice.meshtoohigh",
            new ItemStack(SkyContent.mesh, 1, info().maxMesh).getDisplayName());
    }

    /** Says what the sluice is missing, if anything. */
    private void tell(EntityPlayer player) {
        if (mesh == null) player.addChatComponentMessage(new ChatComponentTranslation("gtnhnihilo.sluice.nomesh"));
        else if (!meshFits(mesh)) player.addChatComponentMessage(meshTooHigh());
        else if (tank.getFluidAmount() < SieveRegistry.FLUID_PER_BLOCK) player.addChatComponentMessage(
            new ChatComponentTranslation(
                info().lava ? "gtnhnihilo.sluice.nofluid_bronze" : "gtnhnihilo.sluice.nofluid"));
        else if (input == null && contents == null)
            player.addChatComponentMessage(new ChatComponentTranslation("gtnhnihilo.sluice.empty"));
    }

    /** The mesh and the block on it aren't in a slot: the block drops them when it is broken. */
    void dropMeshAndContents() {
        InvUtil.spawn(worldObj, xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, contents);
        InvUtil.spawn(worldObj, xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, mesh);
        contents = mesh = null;
    }

    /** The chute is drawn in the next block too. */
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord - 1, yCoord, zCoord - 1, xCoord + 2, yCoord + 1, zCoord + 2);
    }

    // ---- fluids: washing fluid goes down the chute, so nothing can be pumped back out ----

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        if (resource == null || !accepts(resource.getFluid())) return 0;
        int n = Math.min(resource.amount, capacity() - tank.getFluidAmount());
        if (n <= 0) return 0;
        n = tank.fill(new FluidStack(resource, n), doFill);
        if (doFill && n > 0) sync();
        return n;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        return null;
    }

    @Override
    public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
        return null;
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
        writeStack(tag, "contents", contents);
        writeStack(tag, "mesh", mesh);
        tag.setFloat("progress", progress);
        tag.setInteger("startMesh", startMesh);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        tank.setFluid(null);
        tank.readFromNBT(tag);
        input = readStack(tag, "input");
        contents = readStack(tag, "contents");
        ItemStack oldMesh = mesh;
        mesh = readStack(tag, "mesh");
        progress = tag.getFloat("progress");
        startMesh = tag.hasKey("startMesh") ? tag.getInteger("startMesh") : ItemMesh.tier(mesh);
        // the mesh is part of the chunk mesh, the rest is drawn by a renderer
        if (worldObj != null && worldObj.isRemote && !ItemStack.areItemStacksEqual(oldMesh, mesh))
            worldObj.markBlockRangeForRenderUpdate(xCoord, yCoord, zCoord, xCoord, yCoord, zCoord);
    }

    // ---- inventory: the input slot ----

    @Override
    public int getSizeInventory() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return input;
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        if (input == null) return null;
        ItemStack r = input.splitStack(Math.min(n, input.stackSize));
        if (input.stackSize <= 0) input = null;
        sync();
        return r;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        ItemStack r = input;
        input = null;
        return r;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        input = s;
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
        return (input == null || InvUtil.stacks(input, s)) && washable(s);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return info().automated ? INPUT : NO_SLOTS;
    }

    @Override
    public boolean canInsertItem(int i, ItemStack s, int side) {
        return info().automated && isItemValidForSlot(i, s);
    }

    @Override
    public boolean canExtractItem(int i, ItemStack s, int side) {
        return false;
    }
}
