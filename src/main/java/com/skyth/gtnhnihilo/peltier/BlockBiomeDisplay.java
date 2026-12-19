package com.skyth.gtnhnihilo.peltier;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.item.ItemBlockWithMetadata;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.biome.BiomeGenBase;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Icons only, never placed: a small map cube for each Overworld biome, drawn like GT's NEI world icons, for the Peltier
 * calculator in NEI. Hidden from NEI and the creative tabs.
 */
public class BlockBiomeDisplay extends Block {

    /** Texture names, by metadata. */
    public static final String[] NAMES = { "desert", "mesa", "savanna", "jungle", "plains", "forest", "taiga",
        "extreme_hills", "ice_plains", "cold_taiga" };

    @SideOnly(Side.CLIENT)
    private IIcon[][] icons;

    public BlockBiomeDisplay() {
        super(Material.rock);
        setBlockName("gtnhnihilo.biome_display");
    }

    /** The biome each metadata stands for. */
    public static BiomeGenBase biome(int meta) {
        return switch (meta) {
            case 0 -> BiomeGenBase.desert;
            case 1 -> BiomeGenBase.mesa;
            case 2 -> BiomeGenBase.savanna;
            case 3 -> BiomeGenBase.jungle;
            case 4 -> BiomeGenBase.plains;
            case 5 -> BiomeGenBase.forest;
            case 6 -> BiomeGenBase.taiga;
            case 7 -> BiomeGenBase.extremeHills;
            case 8 -> BiomeGenBase.icePlains;
            default -> BiomeGenBase.coldTaiga;
        };
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        icons = new IIcon[NAMES.length][3];
        for (int m = 0; m < NAMES.length; m++)
            for (int f = 0; f < 3; f++) icons[m][f] = r.registerIcon("gtnhnihilo:biome_display/" + NAMES[m] + "_" + f);
        blockIcon = icons[0][0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        IIcon[] m = icons[Math.floorMod(meta, NAMES.length)];
        return side == 1 ? m[0] : m[1 + (side & 1)];
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    /** Item form: the biome's name. */
    public static class Item extends ItemBlockWithMetadata {

        public Item(Block b) {
            super(b, b);
        }

        @Override
        public String getItemStackDisplayName(ItemStack s) {
            return biome(s.getItemDamage()).biomeName;
        }
    }
}
