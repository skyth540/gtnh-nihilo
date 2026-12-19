package com.skyth.gtnhnihilo.magic;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.skyth.gtnhnihilo.content.BlockShaped;
import com.skyth.gtnhnihilo.living.TileBiomeShrine;

import cpw.mods.fml.common.registry.GameRegistry;
import thaumcraft.api.wands.IWandable;

/**
 * Biome Shrine (infused from an Arcane Pedestal): right-click Biome Catalysts onto it, build the biome's ring around
 * it, then use a wand on it. Empty hand takes the catalysts back.
 */
public class BlockBiomeShrine extends BlockShaped implements IWandable {

    /**
     * A small table: foot, column, top, and an arm rising from each corner of the top, bent in to hold the catalysts.
     * Icon 0 arcane stone, 1 the top of Thaumcraft's pedestal.
     */
    private static final int[][] BOXES = { { 3, 0, 3, 13, 2, 13 }, { 6, 2, 6, 10, 9, 10 }, { 2, 9, 2, 14, 11, 14, 1 },
        { 2, 11, 2, 4, 16, 4 }, { 12, 11, 2, 14, 16, 4 }, { 2, 11, 12, 4, 16, 14 }, { 12, 11, 12, 14, 16, 14 },
        { 4, 14, 4, 6, 16, 6 }, { 10, 14, 4, 12, 16, 6 }, { 4, 14, 10, 6, 16, 12 }, { 10, 14, 10, 12, 16, 12 } };

    public BlockBiomeShrine() {
        super(
            Material.rock,
            new String[] { "biome_shrine" },
            new String[] { "thaumcraft:arcane_stone", "thaumcraft:pedestal_top" });
        setBlockName("gtnhnihilo.biome_shrine");
        setHardness(2.0F);
        setResistance(10.0F);
    }

    @Override
    public int[][] boxes(int meta) {
        return BOXES;
    }

    /** preInit, only with Thaumcraft loaded. */
    public static Block create() {
        Block b = new BlockBiomeShrine();
        GameRegistry.registerBlock(b, "biome_shrine");
        GameRegistry.registerTileEntity(TileBiomeShrine.class, "gtnhnihilo:biome_shrine");
        return b;
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return new TileBiomeShrine();
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        if (!(w.getTileEntity(x, y, z) instanceof TileBiomeShrine t)) return false;
        if (w.isRemote) return true;
        ItemStack held = p.getHeldItem();
        if (held != null) {
            // the whole stack in hand, as many as fit
            if (t.insert(held) > 0) {
                if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
                sync(p);
            }
            return true;
        }
        for (ItemStack back : t.takeAll()) if (!p.inventory.addItemStackToInventory(back))
            w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 1, z + 0.5, back));
        sync(p);
        return true;
    }

    /** Tell the player's client the new stack size right away (it kept showing the old count). */
    private static void sync(EntityPlayer p) {
        p.inventory.markDirty();
        p.inventoryContainer.detectAndSendChanges();
        if (p instanceof net.minecraft.entity.player.EntityPlayerMP mp && mp.playerNetServerHandler != null) {
            int slot = p.inventory.currentItem;
            mp.playerNetServerHandler.sendPacket(
                new net.minecraft.network.play.server.S2FPacketSetSlot(0, 36 + slot, p.inventory.getStackInSlot(slot)));
        }
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        if (w.getTileEntity(x, y, z) instanceof TileBiomeShrine t) {
            t.refundSpent(); // broken mid-ritual: what it had spent drops too, as when the ring is broken
            for (ItemStack s : TileBiomeShrine.stacks(t.catalysts))
                w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, s));
            if (t.token != null) w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, t.token));
        }
        super.breakBlock(w, x, y, z, b, meta);
    }

    // ---- wand ----

    @Override
    public int onWandRightClick(World w, ItemStack wand, EntityPlayer p, int x, int y, int z, int side, int md) {
        if (!w.isRemote && w.getTileEntity(x, y, z) instanceof TileBiomeShrine t) t.start(p);
        return 0;
    }

    @Override
    public ItemStack onWandRightClick(World w, ItemStack wand, EntityPlayer p) {
        return wand;
    }

    @Override
    public void onUsingWandTick(ItemStack wand, EntityPlayer p, int count) {}

    @Override
    public void onWandStoppedUsing(ItemStack wand, World w, EntityPlayer p, int count) {}
}
