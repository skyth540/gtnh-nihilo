package com.skyth.gtnhnihilo.content;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.skyth.gtnhnihilo.recipe.Stacks;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.recipe.RecipeMaps;

/**
 * Tiny piles of the planets' stone dusts, which GTNH only has whole. The Atmospheric Processing Plant picks them up
 * where no air holds the dust down. Nine make a dust, by hand or in the Packager, like any tiny pile of GT's.
 */
public class ItemTinyDust extends Item {

    // spotless:off
    /** Air ({@link DimensionAirs.Air#key}), its stone's dust, colour. The damage value is the row: only add at the end. */
    private static final Object[][] DUSTS = {
        { "moon", "dreamcraft:MoonStoneDust", 0x8E8E89 },
        { "phobos", "dreamcraft:PhobosStoneDust", 0x4F3C38 },
        { "deimos", "dreamcraft:DeimosStoneDust", 0xAB9374 },
        { "asteroids", "dreamcraft:AsteroidsStoneDust", 0x2E2824 },
        { "ceres", "dreamcraft:CeresStoneDust", 0x71807C },
        { "europa", "dreamcraft:EuropaStoneDust", 0xB29F82 },
        { "ganymede", "dreamcraft:GanymedeStoneDust", 0x71695D },
        { "callisto", "dreamcraft:CallistoStoneDust", 0x757C7D },
        { "mercury", "dreamcraft:MercuryStoneDust", 0xAE9C83 },
        { "io", "dreamcraft:IoStoneDust", 0x94926F },
        { "enceladus", "dreamcraft:EnceladusStoneDust", 0x735139 },
        { "miranda", "dreamcraft:MirandaStoneDust", 0x4C3026 },
        { "oberon", "dreamcraft:OberonStoneDust", 0x784E3B },
        { "proteus", "dreamcraft:ProteusStoneDust", 0x383632 },
        { "triton", "dreamcraft:TritonStoneDust", 0x827C78 },
        { "pluto", "dreamcraft:PlutoStoneDust", 0x715641 },
        { "haumea", "dreamcraft:HaumeaStoneDust", 0x40302E },
        { "makemake", "dreamcraft:MakeMakeStoneDust", 0x361A13 },
        { "centauri", "dreamcraft:CentauriAStoneDust", 0x331D1D },
        { "vegab", "dreamcraft:VegaBStoneDust", 0x5C7891 },
        { "barnardaf", "dreamcraft:BarnardaFStoneDust", 0x80562F },
    };
    // spotless:on

    static ItemTinyDust item;

    private ItemTinyDust() {
        setUnlocalizedName("gtnhnihilo.tiny_dust");
        setTextureName("gregtech:materialicons/ROUGH/dustTiny");
        setHasSubtypes(true);
        setMaxDamage(0);
        setCreativeTab(SkyContent.TAB);
    }

    static void register() {
        item = new ItemTinyDust();
        GameRegistry.registerItem(item, "tiny_dust");
    }

    /**
     * What the dust of a place comes in as, or null if it has none. Anubis is covered in Amun-Ra's own Dust, a quarter
     * of a block, and Horus in obsidian sand.
     */
    static ItemStack of(String air) {
        if (air.equals("anubis")) return Stacks.first("GalacticraftAmunRa:item.baseItem@2");
        if (air.equals("horus")) return Stacks.first("ore:dustTinyObsidian");
        for (int i = 0; i < DUSTS.length; i++)
            if (DUSTS[i][0].equals(air)) return dust(i) == null ? null : new ItemStack(item, 1, i);
        return null;
    }

    /** The whole dust nine of these make, or null. */
    static ItemStack dust(int damage) {
        return damage < 0 || damage >= DUSTS.length ? null : Stacks.first((String) DUSTS[damage][1]);
    }

    /** postInit. */
    static void recipes() {
        for (int i = 0; i < DUSTS.length; i++) {
            ItemStack dust = dust(i);
            if (dust == null) continue;
            GameRegistry.addRecipe(new ShapedOreRecipe(dust, "TTT", "TTT", "TTT", 'T', new ItemStack(item, 1, i)));
            GTValues.RA.stdBuilder()
                .itemInputs(new ItemStack(item, 9, i), ItemList.Schematic_Dust.get(0))
                .itemOutputs(dust.copy())
                .duration(20)
                .eut(4)
                .addTo(RecipeMaps.packagerRecipes);
        }
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        ItemStack dust = dust(s.getItemDamage());
        return dust == null ? super.getItemStackDisplayName(s)
            : StatCollector.translateToLocalFormatted("gtnhnihilo.tiny_dust.of", dust.getDisplayName());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        itemIcon = reg.registerIcon(getIconString());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        int d = s.getItemDamage();
        return d < 0 || d >= DUSTS.length ? 0xFFFFFF : (Integer) DUSTS[d][2];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item i, CreativeTabs tab, List<ItemStack> list) {
        for (int d = 0; d < DUSTS.length; d++) if (dust(d) != null) list.add(new ItemStack(i, 1, d));
    }
}
