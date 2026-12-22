package com.skyth.gtnhnihilo.living;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.biome.BiomeGenBase;

import com.skyth.gtnhnihilo.content.SkyContent;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Biome catalysts for the Biome Shrine, one per Overworld biome family the void plains world is missing. Mixed in an MV
 * Mixer from that biome's own materials plus Reclamation Bone Meal.
 */
public class ItemBiomeCatalyst extends Item {

    /** By metadata; null is an unused one. */
    public static final String[] NAMES = { "plains", "forest", "cold_taiga", "ice_plains", "jungle", "swamp", "desert",
        null, "ocean", "birch_forest", "roofed_forest", "taiga", "mega_taiga", "extreme_hills", "savanna", "mesa",
        "beach", "river" };
    public static final int PLAINS = 0, FOREST = 1, COLD_TAIGA = 2, ICE_PLAINS = 3, JUNGLE = 4, SWAMP = 5, DESERT = 6,
        OCEAN = 8, BIRCH_FOREST = 9, ROOFED_FOREST = 10, TAIGA = 11, MEGA_TAIGA = 12, EXTREME_HILLS = 13, SAVANNA = 14,
        MESA = 15, BEACH = 16, RIVER = 17;

    /** Whether a catalyst has this metadata. */
    public static boolean exists(int type) {
        return type >= 0 && type < NAMES.length && NAMES[type] != null;
    }

    private static final int[] COLORS = { 0x91bd59, 0x4f9a2a, 0x60a17b, 0xe0f0ff, 0x30bb0b, 0x6a7039, 0xe3d9a5, 0,
        0x3f76e4, 0x88bb67, 0x507a32, 0x596651, 0x6b5a3a, 0x8a8a8a, 0xbfb755, 0xd94515, 0xfade55, 0x5b9ad8 };

    /** The biome's colour, 0xRRGGBB. */
    public static int color(int type) {
        return COLORS[type];
    }

    public ItemBiomeCatalyst() {
        setUnlocalizedName("gtnhnihilo.biome_catalyst");
        setHasSubtypes(true);
        setMaxDamage(0);
        setCreativeTab(SkyContent.TAB);
    }

    /** The biome a catalyst stands for, or null if the stack is no catalyst. */
    public static BiomeGenBase biome(ItemStack s) {
        if (s == null || !(s.getItem() instanceof ItemBiomeCatalyst)) return null;
        return switch (s.getItemDamage()) {
            case PLAINS -> BiomeGenBase.plains;
            case FOREST -> BiomeGenBase.forest;
            case COLD_TAIGA -> BiomeGenBase.coldTaiga;
            case ICE_PLAINS -> BiomeGenBase.icePlains;
            case JUNGLE -> BiomeGenBase.jungle;
            case SWAMP -> BiomeGenBase.swampland;
            case DESERT -> BiomeGenBase.desert;
            case OCEAN -> BiomeGenBase.ocean;
            case BIRCH_FOREST -> BiomeGenBase.birchForest;
            case ROOFED_FOREST -> BiomeGenBase.roofedForest;
            case TAIGA -> BiomeGenBase.taiga;
            case MEGA_TAIGA -> BiomeGenBase.megaTaiga;
            case EXTREME_HILLS -> BiomeGenBase.extremeHills;
            case SAVANNA -> BiomeGenBase.savanna;
            case MESA -> BiomeGenBase.mesa;
            case BEACH -> BiomeGenBase.beach;
            case RIVER -> BiomeGenBase.river;
            default -> null;
        };
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        int type = s.getItemDamage();
        return exists(type) ? "item.gtnhnihilo.biome_catalyst." + NAMES[type] : getUnlocalizedName();
    }

    /** One icon per biome (tools/art/biome_catalyst.py): nuggets in the colours of what went into it. */
    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        icons = new IIcon[NAMES.length];
        for (int i = 0; i < NAMES.length; i++)
            if (exists(i)) icons[i] = reg.registerIcon("gtnhnihilo:biome_catalyst_" + NAMES[i]);
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return exists(damage) ? icons[damage] : itemIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tab, List<ItemStack> list) {
        for (int i = 0; i < NAMES.length; i++) if (exists(i)) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer player, List list, boolean adv) {
        BiomeGenBase b = biome(s);
        if (b == null) return;
        list.add(
            EnumChatFormatting.GRAY
                + StatCollector.translateToLocalFormatted("gtnhnihilo.tooltip.biome_catalyst", b.biomeName));
        list.add(EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocal("gtnhnihilo.tooltip.biome_catalyst2"));
    }
}
