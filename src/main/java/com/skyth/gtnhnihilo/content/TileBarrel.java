package com.skyth.gtnhnihilo.content;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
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

import com.skyth.gtnhnihilo.recipe.BarrelRegistry;
import com.skyth.gtnhnihilo.recipe.StoneGenTable;

/**
 * Wooden Barrel (meta 0) / Stone Barrel (meta 1). Holds 1000 L of one fluid, or compost, or one result.
 * <ul>
 * <li>Compost (wooden only, empty barrel): drop in leaves, saplings, seeds, food; full barrel turns to dirt.</li>
 * <li>Rain fills an open wooden barrel (1 L per tick).</li>
 * <li>Mixes: fluid + one item, e.g. 250 L water + Dust = clay; Stone Barrel lava + glowstone = netherrack.</li>
 * <li>Stone generation: a Stone Barrel holding lava (or a body's molten metal) takes the place's signature fluid poured
 * on top into a second tank and turns each portion into one block of the local stone ({@link StoneGenTable}).</li>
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
            && tank.fill(new FluidStack(FluidRegistry.WATER, 20), true) > 0) sync();
        if (compost >= 1f && pending == null) {
            pending = new ItemStack(Blocks.dirt);
            pendingTicks = BarrelRegistry.COMPOST_TICKS * (slowCompost ? 2 : 1);
            timer = 0;
            sync();
        }
        if (mix.getFluidAmount() > 0 && !busy() && ++stoneCheck >= 10) {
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
        if (tank.getFluidAmount() < StoneGenTable.HOT_PER_BLOCK) return;
        StoneGenTable.Row r = stoneRow();
        if (r == null || mix.getFluidAmount() < r.barrelCatalyst()) return;
        ItemStack out = r.output();
        if (out == null) return;
        mix.drain(r.barrelCatalyst(), true);
        tank.drain(StoneGenTable.HOT_PER_BLOCK, true);
        pending = out;
        pendingTicks = r.barrelTicks();
        timer = 0;
        sync();
    }

    /** Takes one of the stack (which isn't changed) to mix or compost. Returns true if it was taken. */
    public boolean insert(ItemStack stack, boolean simulate) {
        if (stack == null || output != null || pending != null) return false;
        FluidStack fluid = tank.getFluid();
        if (fluid != null) {
            BarrelRegistry.Mix recipe = BarrelRegistry.findMix(isStone(), fluid.getFluid(), fluid.amount, stack);
            if (recipe == null) return false;
            if (!simulate) {
                tank.drain(recipe.amount, true);
                pending = recipe.output.copy();
                pendingTicks = recipe.ticks;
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
        FluidStack contained = InvUtil.containedFluid(held);
        if (contained != null && !busy() && fill(ForgeDirection.UNKNOWN, contained, false) == contained.amount) {
            fill(ForgeDirection.UNKNOWN, contained, true);
            InvUtil.emptyHeld(player);
            return true;
        }
        // 2) mix / compost
        if (insert(held, false)) {
            InvUtil.consumeHeld(player);
            return true;
        }
        // 3) fill an empty container from the barrel
        if (!busy() && InvUtil.fillHeld(player, drainable())) sync();
        return true;
    }

    // ---- fluids ----

    /** The tank that empties: once the main fluid is gone, what is left of the mixing fluid, so it can't get stuck. */
    private FluidTank drainable() {
        return tank.getFluidAmount() > 0 ? tank : mix;
    }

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
        return resource != null && resource.isFluidEqual(drainable().getFluid()) ? drain(from, resource.amount, doDrain)
            : null;
    }

    @Override
    public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
        if (pending != null) return null;
        FluidStack r = drainable().drain(max, doDrain);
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
        mix.readFromNBT(tag.getCompoundTag("mix"));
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
            if (s != null) insert(s, false); // one item: the stack limit is 1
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
