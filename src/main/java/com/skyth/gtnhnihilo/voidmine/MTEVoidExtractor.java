package com.skyth.gtnhnihilo.voidmine;

import static gregtech.api.objects.XSTR.XSTR_INSTANCE;

import java.util.Collection;
import java.util.Collections;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Mods;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.render.TextureFactory;

/**
 * Void Extractor (LV-EV): the void world's stand-in for GT's single-block Miner (LV-HV). No pipes, no ore below: it
 * pulls one Raw Ore at a time out of the void, drawn from GT's own Void Miner table for the dimension it stands in.
 * <p>
 * Tier rule: a dimension of rocket tier T needs a machine of at least {@link VoidTables#arrivalVoltage}
 * (Overworld/Nether/End/Twilight LV, Moon HV, Mars EV). Rocket tiers 3 and 4 are the Void Excavator's (IV), 5 and up
 * GTNH's Void Miners' (LuV+). Speed: 1 ore per 10 s at LV, GT's normal overclock above that (4x EU, 2x speed).
 */
public class MTEVoidExtractor extends MTEBasicMachine {

    public static final int BASE_EUT = 16;
    public static final int BASE_TICKS = 200;
    /** {@link #checkRecipe} result when this dimension is out of the machine's reach (self-test). */
    static final int OUT_OF_REACH = DID_NOT_FIND_RECIPE;

    public MTEVoidExtractor(int id, String name, String nameRegional, int tier) {
        super(id, name, nameRegional, tier, 1, description(tier), 1, 4, overlays());
    }

    public MTEVoidExtractor(String name, int tier, String[] description, ITexture[][][] textures) {
        super(name, tier, 1, description, textures, 1, 4);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tileEntity) {
        return new MTEVoidExtractor(mName, mTier, mDescriptionArray, mTextures);
    }

    /** Built when the tooltip is shown, so the lang file is loaded. */
    @Override
    public String[] getDescription() {
        return description(mTier);
    }

    /**
     * Speed and EU/t as GT's overclock gives them ({@link #calculateOverclockedNess}: 4x EU, half the time, while 4x
     * the EU/t still fits the voltage), and the farthest rocket tier this voltage reaches.
     */
    private static String[] description(int tier) {
        long eut = BASE_EUT;
        int ticks = BASE_TICKS;
        while (eut * 4 <= GTValues.V[tier]) {
            eut *= 4;
            ticks /= 2;
        }
        int reach = 0;
        while (reach < VoidTables.MAX_ORE_ROCKET_TIER && VoidTables.arrivalVoltage(reach + 1) <= tier) reach++;
        String g = EnumChatFormatting.GRAY.toString();
        String seconds = java.math.BigDecimal.valueOf(ticks)
            .divide(java.math.BigDecimal.valueOf(20))
            .stripTrailingZeros()
            .toPlainString();
        return new String[] { StatCollector.translateToLocal("gtnhnihilo.void_extractor.desc"),
            StatCollector.translateToLocalFormatted(
                "gtnhnihilo.void_extractor.rate",
                EnumChatFormatting.GREEN + seconds + " s" + g,
                EnumChatFormatting.YELLOW + String.format("%,d", eut) + g),
            StatCollector.translateToLocal("gtnhnihilo.void_extractor.reach." + Math.min(reach, 2)),
            StatCollector.translateToLocalFormatted(
                "gtnhnihilo.void_extractor.farther",
                GTValues.TIER_COLORS[MTEVoidExcavator.MIN_VOLTAGE] + GTValues.VN[MTEVoidExcavator.MIN_VOLTAGE] + g) };
    }

    /** GT's Miner overlays: same machine family, same look. */
    private static ITexture[] overlays() {
        String[] names = { "OVERLAY_SIDE_ACTIVE", "OVERLAY_SIDE", "OVERLAY_FRONT_ACTIVE", "OVERLAY_FRONT",
            "OVERLAY_TOP_ACTIVE", "OVERLAY_TOP", "OVERLAY_BOTTOM_ACTIVE", "OVERLAY_BOTTOM" };
        ITexture[] t = new ITexture[names.length];
        for (int i = 0; i < names.length; i++) {
            t[i] = TextureFactory.of(
                TextureFactory.of(
                    Textures.BlockIcons
                        .customOptional(Mods.GregTech.resourceDomain, "basicmachines/miner/" + names[i])),
                TextureFactory.builder()
                    .addIcon(
                        Textures.BlockIcons
                            .customOptional(Mods.GregTech.resourceDomain, "basicmachines/miner/" + names[i] + "_GLOW"))
                    .glow()
                    .build());
        }
        return t;
    }

    /** No recipe-map GUI (no inputs to show); the map is only the NEI page this machine is a catalyst of. */
    @Override
    public RecipeMap<?> getRecipeMap() {
        return null;
    }

    @Override
    public Collection<RecipeMap<?>> getAvailableRecipeMaps() {
        return Collections.singletonList(SkyVoid.VOID_ORES);
    }

    @Override
    public boolean allowSelectCircuit() {
        return false;
    }

    @Override
    public int checkRecipe(boolean skipOC) {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        VoidTables.OreTable t = VoidTables.oreTable(base.getWorld());
        if (t == null || t.isEmpty() || !VoidTables.ours(t)) return DID_NOT_FIND_RECIPE;
        if (VoidTables.arrivalVoltage(t.rocketTier) > mTier) return DID_NOT_FIND_RECIPE;
        ItemStack out = t.roll(XSTR_INSTANCE);
        if (!canOutput(out)) {
            mOutputBlocked++;
            return FOUND_RECIPE_BUT_DID_NOT_MEET_REQUIREMENTS;
        }
        mOutputItems[0] = out;
        calculateOverclockedNess(BASE_EUT, BASE_TICKS);
        return FOUND_AND_SUCCESSFULLY_USED_RECIPE;
    }

    @Override
    public String[] getInfoData() {
        IGregTechTileEntity base = getBaseMetaTileEntity();
        VoidTables.OreTable t = VoidTables.oreTable(base.getWorld());
        String dim = VoidTables.dimName(base.getWorld());
        String state;
        if (t == null || t.isEmpty()) state = StatCollector.translateToLocal("gtnhnihilo.void.no_ores");
        else if (!VoidTables.ours(t)) state = StatCollector.translateToLocal("gtnhnihilo.void.too_far");
        else if (VoidTables.arrivalVoltage(t.rocketTier) > mTier) state = StatCollector.translateToLocalFormatted(
            "gtnhnihilo.void.needs_tier",
            GTValues.VN[VoidTables.arrivalVoltage(t.rocketTier)]);
        else state = StatCollector.translateToLocalFormatted("gtnhnihilo.void.ore_count", t.stacks.size());
        return new String[] { StatCollector.translateToLocal("gtnhnihilo.void.extractor"),
            StatCollector.translateToLocalFormatted("gtnhnihilo.void.dimension", dim == null ? "?" : dim), state };
    }
}
