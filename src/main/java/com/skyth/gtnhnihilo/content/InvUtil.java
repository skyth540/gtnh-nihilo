package com.skyth.gtnhnihilo.content;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** Small inventory helpers shared by the Stone Age blocks. */
public final class InvUtil {

    private InvUtil() {}

    /** Tries to put {@code stack} into the inventory at x,y,z from {@code side}; returns what didn't fit (or null). */
    public static ItemStack insert(World world, int x, int y, int z, int side, ItemStack stack) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof IInventory inv) || stack == null) return stack;
        stack = stack.copy();
        int[] slots;
        if (inv instanceof ISidedInventory sided) slots = sided.getAccessibleSlotsFromSide(side);
        else {
            slots = new int[inv.getSizeInventory()];
            for (int i = 0; i < slots.length; i++) slots[i] = i;
        }
        // merge into matching stacks first, then empty slots
        for (int pass = 0; pass < 2 && stack.stackSize > 0; pass++) {
            for (int slot : slots) {
                if (!inv.isItemValidForSlot(slot, stack)) continue;
                if (inv instanceof ISidedInventory sided && !sided.canInsertItem(slot, stack, side)) continue;
                ItemStack in = inv.getStackInSlot(slot);
                int max = Math.min(inv.getInventoryStackLimit(), stack.getMaxStackSize());
                if (pass == 0 && in != null && in.isItemEqual(stack) && ItemStack.areItemStackTagsEqual(in, stack)) {
                    int move = Math.min(max - in.stackSize, stack.stackSize);
                    if (move > 0) {
                        in.stackSize += move;
                        stack.stackSize -= move;
                        inv.setInventorySlotContents(slot, in);
                    }
                } else if (pass == 1 && in == null) {
                    ItemStack put = stack.splitStack(Math.min(max, stack.stackSize));
                    inv.setInventorySlotContents(slot, put);
                }
                if (stack.stackSize <= 0) break;
            }
        }
        inv.markDirty();
        return stack.stackSize > 0 ? stack : null;
    }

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

    /** Uses one of the held item (not in creative), giving back its container (bucket etc.). */
    public static void consumeHeld(EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held == null || player.capabilities.isCreativeMode) return;
        ItemStack container = held.getItem()
            .hasContainerItem(held)
                ? held.getItem()
                    .getContainerItem(held)
                : null;
        held.stackSize--;
        if (held.stackSize <= 0) player.inventory.setInventorySlotContents(player.inventory.currentItem, null);
        if (container != null) give(player, container);
    }

    /**
     * The translation key of the block a tile entity sits in (its item's name, so each tier and variant reads right),
     * for {@code getInventoryName}: GUIs that show a neighbour's inventory translate it.
     */
    public static String nameKey(net.minecraft.tileentity.TileEntity te, String fallback) {
        net.minecraft.block.Block b = te.getWorldObj() == null ? null : te.getBlockType();
        if (b == null || net.minecraft.item.Item.getItemFromBlock(b) == null) return fallback;
        return new ItemStack(b, 1, te.getBlockMetadata()).getUnlocalizedName() + ".name";
    }
}
