package com.skyth.gtnhnihilo.content;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.IFluidContainerItem;

/** Inventory and fluid container helpers shared by the Stone Age blocks. */
public final class InvUtil {

    private InvUtil() {}

    /** Whether two stacks merge. */
    static boolean stacks(ItemStack a, ItemStack b) {
        return a.isItemEqual(b) && ItemStack.areItemStackTagsEqual(a, b);
    }

    /** Tries to put {@code stack} into the inventory at x,y,z from {@code side}; returns what didn't fit (or null). */
    public static ItemStack insert(World world, int x, int y, int z, int side, ItemStack stack) {
        if (stack == null || !(world.getTileEntity(x, y, z) instanceof IInventory inv)) return stack;
        stack = stack.copy();
        int before = stack.stackSize;
        ISidedInventory sided = inv instanceof ISidedInventory s ? s : null;
        int[] slots = sided != null ? sided.getAccessibleSlotsFromSide(side) : null;
        int count = slots != null ? slots.length : inv.getSizeInventory();
        int max = Math.min(inv.getInventoryStackLimit(), stack.getMaxStackSize());
        // merge into matching stacks first, then empty slots
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < count && stack.stackSize > 0; i++) {
            int slot = slots != null ? slots[i] : i;
            ItemStack in = inv.getStackInSlot(slot);
            if (pass == 0 ? in == null || in.stackSize >= max || !stacks(in, stack) : in != null) continue;
            if (!inv.isItemValidForSlot(slot, stack)) continue;
            if (sided != null && !sided.canInsertItem(slot, stack, side)) continue;
            if (in == null) in = stack.splitStack(Math.min(max, stack.stackSize));
            else {
                int move = Math.min(max - in.stackSize, stack.stackSize);
                in.stackSize += move;
                stack.stackSize -= move;
            }
            inv.setInventorySlotContents(slot, in);
        }
        if (stack.stackSize != before) inv.markDirty();
        return stack.stackSize > 0 ? stack : null;
    }

    /** Server: drops a stack with a small hop. */
    public static void spawn(World world, double x, double y, double z, ItemStack stack) {
        if (stack == null || world.isRemote) return;
        EntityItem e = new EntityItem(world, x, y, z, stack);
        e.motionX = (world.rand.nextDouble() - 0.5) * 0.05;
        e.motionY = 0.15;
        e.motionZ = (world.rand.nextDouble() - 0.5) * 0.05;
        world.spawnEntityInWorld(e);
    }

    /** Gives a stack to the player, dropping what doesn't fit at their feet. */
    public static void give(EntityPlayer player, ItemStack stack) {
        if (stack == null) return;
        if (!player.inventory.addItemStackToInventory(stack)) player.dropPlayerItemWithRandomChoice(stack, false);
        player.inventoryContainer.detectAndSendChanges();
    }

    /** Clears the hand once its stack is used up. */
    static void clearHeldIfEmpty(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held != null && held.stackSize <= 0)
            player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
    }

    /** Swaps one of the held item for what is left of it (null: nothing); creative players keep theirs. */
    private static void replaceOneHeld(EntityPlayer player, ItemStack rest) {
        if (player.capabilities.isCreativeMode) return;
        player.getHeldItem().stackSize--;
        clearHeldIfEmpty(player);
        give(player, rest);
    }

    /** Uses one of the held item, giving back its container (bucket etc.). */
    static void consumeHeld(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        Item item = held.getItem();
        replaceOneHeld(player, item.hasContainerItem(held) ? item.getContainerItem(held) : null);
    }

    // ---- buckets, cells and IFluidContainerItem in the hand ----

    private static ItemStack one(ItemStack s) {
        ItemStack one = s.copy();
        one.stackSize = 1;
        return one;
    }

    /** The fluid that {@link #emptyHeld} would take out of one of these, or null. */
    static FluidStack containedFluid(ItemStack s) {
        FluidStack f = FluidContainerRegistry.getFluidForFilledItem(s);
        return f == null && s.getItem() instanceof IFluidContainerItem c ? c.drain(one(s), Integer.MAX_VALUE, false)
            : f;
    }

    /** Empties one of the held containers. */
    static void emptyHeld(EntityPlayer player) {
        ItemStack held = player.getHeldItem(), empty;
        if (FluidContainerRegistry.isFilledContainer(held)) empty = FluidContainerRegistry.drainFluidContainer(held);
        else {
            empty = one(held);
            ((IFluidContainerItem) empty.getItem()).drain(empty, Integer.MAX_VALUE, true);
        }
        replaceOneHeld(player, empty);
    }

    /** Fills one of the held containers from the tank; false if it can't be filled with what is there. */
    static boolean fillHeld(EntityPlayer player, FluidTank tank) {
        FluidStack f = tank.getFluid();
        if (f == null) return false;
        ItemStack held = player.getHeldItem();
        ItemStack filled = FluidContainerRegistry.fillFluidContainer(f, held);
        int amount;
        if (filled != null) amount = FluidContainerRegistry.getFluidForFilledItem(filled).amount;
        else if (held.getItem() instanceof IFluidContainerItem c) {
            filled = one(held);
            amount = c.fill(filled, f, true);
        } else return false;
        if (amount <= 0 || amount > f.amount) return false;
        tank.drain(amount, true);
        replaceOneHeld(player, filled);
        return true;
    }

    /**
     * The translation key of the block a tile entity sits in (its item's name, so each variant reads right), for
     * {@code getInventoryName}: GUIs that show a neighbour's inventory translate it.
     */
    static String nameKey(TileEntity te, String fallback) {
        Block b = te.getWorldObj() == null ? null : te.getBlockType();
        if (b == null || Item.getItemFromBlock(b) == null) return fallback;
        return new ItemStack(b, 1, te.getBlockMetadata()).getUnlocalizedName() + ".name";
    }
}
