package com.skyth.gtnhnihilo.content;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.skyth.gtnhnihilo.recipe.CrucibleRegistry;

/**
 * Wooden Crucible (meta 0): leaves, saplings, cactus, snow, ice turn into water by themselves. Fired Crucible (meta
 * 1): cobble, stone, gravel, netherrack, obsidian melt into lava over a torch or fire, each of which lasts for so much
 * lava ({@link CrucibleRegistry}). Holds {@value #CAPACITY} L, and up to the same amount still to melt. Right-click or
 * hopper to add, bucket/cell or pipe (any side) to take.
 */
public class TileCrucible extends TileSynced implements ISidedInventory, IFluidHandler, BlockShaped.IActivatable {

    public static final int CAPACITY = 4000;
    private static final int[] SLOTS = { 0 };

    public final FluidTank tank = new FluidTank(CAPACITY);
    /** Fluid still to come out of what's inside. */
    public int solid;
    public Fluid solidFluid;
    /** What was put in last (rendered). */
    public ItemStack shown;
    /**
     * Lava melted on the current heat source (it burns out at its budget), and the part of a mB carried over. Kept
     * while the source is missing, so breaking and replacing a torch doesn't restart its budget.
     */
    private int heatUsed, carry;
    /** Ticks per bucket of the heat source heatUsed counts for (0: none yet). */
    private int heatKind;
    /** The other kind of heat's place in its budget, so switching torch -> fire -> torch starts nothing fresh. */
    private int otherKind, otherUsed;
    /** The level changed since the last sync. */
    private boolean levelChanged;

    public boolean isFired() {
        return getBlockMetadata() == 1;
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote) return;
        if (solid > 0 && solidFluid != null && tank.getFluidAmount() < CAPACITY) melt(isFired() ? heatRate() : 2);
        if (levelChanged && slowTick(40)) sync();
        flushSync();
    }

    @Override
    protected void sync() {
        super.sync();
        levelChanged = false;
    }

    /** L of lava the heat below melts this tick. */
    private int heatRate() {
        int ticksPerBucket = CrucibleRegistry.heat(worldObj, xCoord, yCoord - 1, zCoord);
        if (ticksPerBucket == 0) return 0;
        if (heatKind != ticksPerBucket) {
            int back = otherKind == ticksPerBucket ? otherUsed : 0;
            if (heatKind != 0) {
                otherKind = heatKind;
                otherUsed = heatUsed;
            }
            heatKind = ticksPerBucket;
            heatUsed = back;
            carry = 0;
        }
        carry += 1000;
        int rate = carry / ticksPerBucket;
        carry %= ticksPerBucket;
        return rate;
    }

    private void melt(int rate) {
        int n = Math.min(rate, solid);
        if (n <= 0) return;
        int filled = tank.fill(new FluidStack(solidFluid, n), true);
        if (filled <= 0) return;
        solid -= filled;
        levelChanged = true;
        if (isFired()) {
            heatUsed += filled;
            if (heatUsed >= CrucibleRegistry.budget(worldObj, xCoord, yCoord - 1, zCoord)) {
                CrucibleRegistry.burnOut(worldObj, xCoord, yCoord - 1, zCoord);
                heatUsed = carry = 0;
            }
        }
        if (solid == 0) {
            shown = null;
            sync();
        }
    }

    public boolean insert(ItemStack stack, boolean simulate) {
        CrucibleRegistry.Melt m = CrucibleRegistry.find(isFired(), stack);
        if (m == null) return false;
        if (solidFluid != null && solid > 0 && solidFluid != m.fluid) return false;
        if (tank.getFluid() != null && tank.getFluid()
            .getFluid() != m.fluid) return false;
        if (solid + m.amount > CAPACITY) return false;
        if (!simulate) {
            solid += m.amount;
            solidFluid = m.fluid;
            shown = stack.copy();
            shown.stackSize = 1;
            sync();
        }
        return true;
    }

    @Override
    public boolean onActivated(EntityPlayer player, int side) {
        if (worldObj.isRemote) return true;
        ItemStack held = player.getHeldItem();
        if (held == null) return false;
        if (insert(held, false)) {
            InvUtil.consumeHeld(player);
            return true;
        }
        if (InvUtil.fillHeld(player, tank)) sync();
        return true;
    }

    // ---- fluids: drain only ----

    @Override
    public int fill(ForgeDirection from, FluidStack resource, boolean doFill) {
        return 0;
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain) {
        if (resource == null || !resource.isFluidEqual(tank.getFluid())) return null;
        return drain(from, resource.amount, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
        FluidStack r = tank.drain(max, doDrain);
        if (doDrain && r != null) sync();
        return r;
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        return false;
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        return true;
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        return new FluidTankInfo[] { tank.getInfo() };
    }

    // ---- NBT ----

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tank.writeToNBT(tag);
        tag.setInteger("solid", solid);
        tag.setInteger("heatUsed", heatUsed);
        tag.setInteger("heatKind", heatKind);
        tag.setInteger("otherKind", otherKind);
        tag.setInteger("otherUsed", otherUsed);
        if (solidFluid != null) tag.setString("solidFluid", solidFluid.getName());
        writeStack(tag, "shown", shown);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        tank.setFluid(null);
        tank.readFromNBT(tag);
        solid = tag.getInteger("solid");
        heatUsed = tag.getInteger("heatUsed");
        heatKind = tag.getInteger("heatKind");
        otherKind = tag.getInteger("otherKind");
        otherUsed = tag.getInteger("otherUsed");
        solidFluid = tag.hasKey("solidFluid") ? FluidRegistry.getFluid(tag.getString("solidFluid")) : null;
        shown = readStack(tag, "shown");
    }

    // ---- inventory: hopper input only ----

    @Override
    public int getSizeInventory() {
        return 1;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return null;
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        return null;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        if (s != null) insert(s, false);
    }

    @Override
    public String getInventoryName() {
        return InvUtil.nameKey(this, "tile.gtnhnihilo.crucible.wood.name");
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
        return insert(s, true);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return SLOTS;
    }

    @Override
    public boolean canInsertItem(int i, ItemStack s, int side) {
        return insert(s, true);
    }

    @Override
    public boolean canExtractItem(int i, ItemStack s, int side) {
        return false;
    }
}
