package com.skyth.gtnhnihilo.content;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidContainerItem;
import net.minecraftforge.fluids.IFluidHandler;

import com.skyth.gtnhnihilo.recipe.BarrelRegistry;
import com.skyth.gtnhnihilo.recipe.StoneGenTable;

/**
 * Wooden Barrel (meta 0) / Stone Barrel (meta 1). Holds 1000 L of one fluid, or compost, or one result.
 * <ul>
 * <li>Compost (wooden only, empty barrel): drop in leaves, saplings, seeds, food; full barrel turns to dirt.</li>
 * <li>Rain fills an open wooden barrel (1 L per tick while it rains on it).</li>
 * <li>Mixes: fluid + one item, e.g. 250 L water + Dust = clay; Stone Barrel lava + glowstone = netherrack.</li>
 * <li>Stone generation: a Stone Barrel holding lava (or a body's molten metal) takes the place's
 * signature fluid poured on top into a second buffer and turns each portion into one block of the local stone
 * ({@link StoneGenTable}): blood in the Nether, chorus juice in the End, the body's Void Pump fluid on a planet.</li>
 * <li>Buckets/cells and any IFluidContainerItem fill and empty it; pipes connect on every side.</li>
 * <li>Hoppers put items in from the top/sides and take results out of the bottom.</li>
 * </ul>
 */
public class TileBarrel extends TileSynced implements ISidedInventory, IFluidHandler, BlockShaped.IActivatable {

    public static final int CAPACITY = 1000;
    private static final int[] IN = { 0 }, OUT = { 1 };

    public final FluidTank tank = new FluidTank(CAPACITY);
    /** 0..1 */
    public float compost;
    /** Raw Human Meat went in: this barrel of compost takes twice as long. */
    public boolean slowCompost;
    public int timer;
    /** Result being made (mix output or dirt), not yet done. */
    public ItemStack pending;
    public int pendingTicks;
    /** Finished result waiting to be taken. */
    public ItemStack output;
    /** Stone Barrel: the signature fluid poured onto the hot fluid, waiting to set into stone. */
    public final FluidTank mix = new FluidTank(CAPACITY);
    private int stoneCheck;

    public boolean isStone() {
        return getBlockMetadata() == 1;
    }

    private boolean busy() {
        return output != null || pending != null || compost > 0;
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote) return;
        // rain: checked once a second (spread by position), 20 L at a time
        if (!isStone() && !busy()
            && slowTick(20)
            && worldObj.isRaining()
            && worldObj.canLightningStrikeAt(xCoord, yCoord + 1, zCoord)
            && (tank.getFluid() == null || tank.getFluid()
                .getFluid() == net.minecraftforge.fluids.FluidRegistry.WATER)
            && tank.getFluidAmount() < CAPACITY) {
            tank.fill(new FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, 20), true);
            sync();
        }
        if (compost >= 1f && pending == null) {
            pending = new ItemStack(Blocks.dirt);
            pendingTicks = BarrelRegistry.COMPOST_TICKS * (slowCompost ? 2 : 1);
            timer = 0;
            sync();
        }
        if (pending == null && output == null && isStone() && mix.getFluidAmount() > 0 && ++stoneCheck >= 10) {
            stoneCheck = 0;
            startStone();
        }
        if (pending != null) {
            timer++;
            if (timer >= pendingTicks) {
                output = pending;
                pending = null;
                compost = 0;
                slowCompost = false;
                timer = 0;
                sync();
            } else if (timer % 40 == 0) sync();
        }
        flushSync();
    }

    /** The stone row the barrel's two fluids make here, or null. */
    public StoneGenTable.Row stoneRow() {
        FluidStack hot = tank.getFluid(), cat = mix.getFluid();
        return hot == null || cat == null ? null : StoneGenTable.barrelRow(worldObj, hot.getFluid(), cat.getFluid());
    }

    private void startStone() {
        StoneGenTable.Row r = stoneRow();
        if (r == null || mix.getFluidAmount() < r.barrelCatalyst()
            || tank.getFluidAmount() < StoneGenTable.HOT_PER_BLOCK) return;
        ItemStack out = r.output();
        if (out == null) return;
        mix.drain(r.barrelCatalyst(), true);
        tank.drain(StoneGenTable.HOT_PER_BLOCK, true);
        pending = out;
        pendingTicks = r.barrelTicks();
        timer = 0;
        sync();
    }

    /** Tries to use one item from a hopper or a player. Returns true if it was taken. */
    public boolean insert(ItemStack stack, boolean simulate) {
        if (stack == null || output != null || pending != null) return false;
        FluidStack fluid = tank.getFluid();
        if (fluid != null) {
            BarrelRegistry.Mix mix = BarrelRegistry.findMix(isStone(), fluid.getFluid(), fluid.amount, stack);
            if (mix == null) return false;
            if (!simulate) {
                tank.drain(mix.amount, true);
                pending = mix.output.copy();
                pendingTicks = mix.ticks;
                timer = 0;
                sync();
            }
            return true;
        }
        if (isStone() || compost >= 1f) return false;
        float v = BarrelRegistry.compostValue(stack);
        if (v <= 0) return false;
        if (!simulate) {
            compost = Math.min(1f, compost + v);
            if (BarrelRegistry.compostSlow(stack)) slowCompost = true;
            sync();
        }
        return true;
    }

    @Override
    public boolean onActivated(EntityPlayer player, int side) {
        if (worldObj.isRemote) return true;
        if (output != null) {
            InvUtil.give(player, output);
            output = null;
            sync();
            return true;
        }
        ItemStack held = player.getHeldItem();
        if (held == null) return false;
        // 1) pour a filled container in
        FluidStack contained = containedFluid(held);
        if (contained != null && !busy() && fill(ForgeDirection.UNKNOWN, contained, false) == contained.amount) {
            fill(ForgeDirection.UNKNOWN, contained, true);
            emptyHeld(player, held);
            return true;
        }
        // 2) mix / compost
        if (insert(held, false)) {
            InvUtil.consumeHeld(player);
            return true;
        }
        // 3) fill an empty container from the barrel
        if (tank.getFluid() != null && !busy()) return fillHeld(player, held);
        return true;
    }

    // ---- container helpers (buckets, cells, IFluidContainerItem) ----

    static FluidStack containedFluid(ItemStack s) {
        FluidStack f = FluidContainerRegistry.getFluidForFilledItem(s);
        if (f == null && s.getItem() instanceof IFluidContainerItem c) f = c.getFluid(s);
        return f;
    }

    static void emptyHeld(EntityPlayer player, ItemStack held) {
        if (player.capabilities.isCreativeMode) return;
        if (FluidContainerRegistry.isFilledContainer(held)) {
            ItemStack empty = FluidContainerRegistry.drainFluidContainer(held);
            held.stackSize--;
            if (held.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            InvUtil.give(player, empty);
        } else if (held.getItem() instanceof IFluidContainerItem c) {
            ItemStack one = held.splitStack(1);
            c.drain(one, Integer.MAX_VALUE, true);
            if (held.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            InvUtil.give(player, one);
        }
    }

    static boolean fillHeld(EntityPlayer player, ItemStack held, FluidTank tank, TileSynced owner) {
        FluidStack f = tank.getFluid();
        if (f == null) return false;
        ItemStack filled = FluidContainerRegistry.fillFluidContainer(f, held);
        if (filled != null) {
            int amount = FluidContainerRegistry.getFluidForFilledItem(filled).amount;
            if (amount > f.amount) return false;
            tank.drain(amount, true);
        } else if (held.getItem() instanceof IFluidContainerItem c) {
            ItemStack one = held.copy();
            one.stackSize = 1;
            int amount = c.fill(one, f, true);
            if (amount <= 0) return false;
            tank.drain(amount, true);
            filled = one;
        } else return false;
        if (!player.capabilities.isCreativeMode) {
            held.stackSize--;
            if (held.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
            InvUtil.give(player, filled);
        }
        owner.sync();
        return true;
    }

    private boolean fillHeld(EntityPlayer player, ItemStack held) {
        fillHeld(player, held, tank, this);
        return true;
    }

    // ---- fluids ----

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        if (resource == null || busy()) return 0;
        Fluid f = resource.getFluid();
        FluidStack hot = tank.getFluid();
        // stone generation: the place's signature fluid poured onto the hot fluid goes into the mixing buffer
        if (isStone() && hot != null
            && hot.getFluid() != f
            && StoneGenTable.isBarrelCatalyst(f)
            && StoneGenTable.barrelRow(worldObj, hot.getFluid(), f) != null) {
            int n = mix.fill(resource, doFill);
            if (doFill && n > 0) sync();
            return n;
        }
        if (!isStone() && f.getTemperature(resource) > 450) return 0; // hot fluids burn wood
        int n = tank.fill(resource, doFill);
        if (doFill && n > 0) sync();
        return n;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        if (resource == null) return null;
        if (resource.isFluidEqual(tank.getFluid())) return drain(from, resource.amount, doDrain);
        // the catalyst poured in for a mix comes back out once the main fluid is gone
        if (tank.getFluidAmount() <= 0 && resource.isFluidEqual(mix.getFluid()))
            return drain(from, resource.amount, doDrain);
        return null;
    }

    @Override
    public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
        if (pending != null) return null;
        // once the main fluid is gone, a leftover catalyst drains instead, so it can't get stuck
        FluidStack r = tank.getFluidAmount() > 0 ? tank.drain(max, doDrain) : mix.drain(max, doDrain);
        if (doDrain && r != null) sync();
        return r;
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return !busy();
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return pending == null;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        // the mixing buffer only matters while stone generation is pouring into it: don't list an empty second tank
        if (mix.getFluidAmount() <= 0) return new FluidTankInfo[] { tank.getInfo() };
        return new FluidTankInfo[] { tank.getInfo(), mix.getInfo() };
    }

    // ---- NBT ----

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tank.writeToNBT(tag);
        tag.setFloat("compost", compost);
        tag.setBoolean("slowCompost", slowCompost);
        tag.setInteger("timer", timer);
        tag.setInteger("pendingTicks", pendingTicks);
        tag.setTag("mix", mix.writeToNBT(new NBTTagCompound()));
        writeStack(tag, "pending", pending);
        writeStack(tag, "output", output);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        tank.setFluid(null);
        tank.readFromNBT(tag);
        compost = tag.getFloat("compost");
        slowCompost = tag.getBoolean("slowCompost");
        timer = tag.getInteger("timer");
        pendingTicks = tag.getInteger("pendingTicks");
        mix.setFluid(null);
        mix.readFromNBT(tag.getCompoundTag("mix")); // (old "mixWater", planet water poured so far, is dropped)
        pending = readStack(tag, "pending");
        output = readStack(tag, "output");
    }

    // ---- inventory: slot 0 = insert (always reads empty), slot 1 = result ----

    @Override
    public int getSizeInventory() {
        return 2;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return i == 1 ? output : null;
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        if (i != 1 || output == null) return null;
        ItemStack r = output.splitStack(Math.min(n, output.stackSize));
        if (output.stackSize <= 0) output = null;
        sync();
        return r;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        if (i != 1) return null;
        ItemStack r = output;
        output = null;
        return r;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        if (i == 0) {
            if (s != null) insert(s, false); // hoppers move one item at a time
        } else {
            output = s;
            sync();
        }
    }

    @Override
    public String getInventoryName() {
        return InvUtil.nameKey(this, "tile.gtnhnihilo.barrel.wood.name");
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public int getInventoryStackLimit() {
        return 1;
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
        return i == 0 && insert(s, true);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return side == 0 ? OUT : IN;
    }

    @Override
    public boolean canInsertItem(int i, ItemStack s, int side) {
        return i == 0 && side != 0 && insert(s, true);
    }

    @Override
    public boolean canExtractItem(int i, ItemStack s, int side) {
        return i == 1 && side == 0;
    }
}
