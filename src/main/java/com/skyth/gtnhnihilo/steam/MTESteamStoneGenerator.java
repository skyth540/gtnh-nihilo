package com.skyth.gtnhnihilo.steam;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;

import java.math.BigDecimal;

import javax.annotation.Nonnull;

import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.skyth.gtnhnihilo.Config;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;

/**
 * Steam Stone Generator: the Stone Barrel scaled up, a steam-age stand-in for GT's Rock Breaker. Water and
 * lava in input hatches, a programmed circuit in the steam input bus picks cobblestone (1) or netherrack (3,
 * with glowstone dust, which uses lava up; 4, blood and lava in the Nether). Cobble and blood netherrack keep
 * their fluids: they only have to be there, and steam pays for the block.
 * <p>
 * A tall barrel, 5 across (corners cut) and 7 high, standing on a 3x3 firebox floor that keeps the lava molten: two
 * hoops of pipe casing carry the water and lava round it, a lid of gear boxes drives the hammers that break the stone
 * loose, and the 3x3x5 inside stays open for the quench. Casings, fireboxes, pipes and gear boxes must all be bronze or
 * all steel.
 */
public class MTESteamStoneGenerator extends MTESteamSkyMulti<MTESteamStoneGenerator> {

    /** The shape's 59 casing spots less the four hatches it needs (steam hatch, input bus, output bus, input hatch). */
    private static final int MAX_CASINGS = 55;

    private int tierFirebox, tierPipe, tierGear;

    public MTESteamStoneGenerator(int id, String name, String nameRegional) {
        super(id, name, nameRegional, 2, 3);
    }

    public MTESteamStoneGenerator(String name) {
        super(name, 2, 3);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tileEntity) {
        return new MTESteamStoneGenerator(mName);
    }

    @Override
    public String getMachineType() {
        return StatCollector.translateToLocal("gtnhnihilo.mbtt.steam_stone.type");
    }

    // ---- structure ----

    private static IStructureDefinition<MTESteamStoneGenerator> definition;

    @Override
    public IStructureDefinition<MTESteamStoneGenerator> getStructureDefinition() {
        if (definition == null) definition = StructureDefinition.<MTESteamStoneGenerator>builder()
            // spotless:off
            .addShape(MAIN, transpose(new String[][] {
                { " AAA ", "AGGGA", "AGGGA", "AGGGA", " AAA " },
                { " PPP ", "P---P", "P---P", "P---P", " PPP " },
                { " AAA ", "A---A", "A---A", "A---A", " AAA " },
                { " A~A ", "A---A", "A---A", "A---A", " AAA " },
                { " AAA ", "A---A", "A---A", "A---A", " AAA " },
                { " PPP ", "P---P", "P---P", "P---P", " PPP " },
                { " AAA ", "AFFFA", "AFFFA", "AFFFA", " AAA " } }))
            // spotless:on
            .addElement('A', casing(MTESteamStoneGenerator.class))
            .addElement(
                'F',
                tiered(
                    Casings.BronzeFireboxCasing,
                    Casings.SteelFireboxCasing,
                    (t, m) -> t.tierFirebox = m,
                    t -> t.tierFirebox))
            .addElement(
                'P',
                tiered(Casings.BronzePipeCasing, Casings.SteelPipeCasing, (t, m) -> t.tierPipe = m, t -> t.tierPipe))
            .addElement(
                'G',
                tiered(
                    Casings.BronzeGearBoxCasing,
                    Casings.SteelGearBoxCasing,
                    (t, m) -> t.tierGear = m,
                    t -> t.tierGear))
            .build();
        return definition;
    }

    @Override
    void resetParts() {
        super.resetParts();
        tierFirebox = tierPipe = tierGear = -1;
    }

    @Override
    boolean partsMatch() {
        return tierFirebox == tierCasing && tierPipe == tierCasing && tierGear == tierCasing;
    }

    // ---- work ----

    @Override
    public RecipeMap<?> getRecipeMap() {
        return SkySteam.STONE;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @Nonnull
            @Override
            protected OverclockCalculator createOverclockCalculator(@NotNull GTRecipe recipe) {
                return OverclockCalculator.ofNoOverclock(recipe)
                    .setEUtDiscount(steamFactor(getTier()))
                    .setDurationModifier(getTier() >= 2 ? 0.5 : 1.0);
            }

            /** Netherrack from blood only in the Nether. */
            @Nonnull
            @Override
            protected CheckRecipeResult validateRecipe(@Nonnull GTRecipe recipe) {
                IGregTechTileEntity base = getBaseMetaTileEntity();
                if (base != null && !SkySteam.worksIn(recipe, base.getWorld()))
                    return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.stone_wrong_place");
                // fluids that aren't used up still have to fill the hatches
                if (recipe.mFluidInputs != null) for (FluidStack need : recipe.mFluidInputs)
                    if (need != null && need.amount == 0 && !has(need)) return CheckRecipeResultRegistry.NO_RECIPE;
                return super.validateRecipe(recipe);
            }
        }.noRecipeCaching()
            .setMaxParallelSupplier(this::getTrueParallel);
    }

    /** Whether the input hatches hold at least {@link SkySteam#KEPT_FLUID} L of this fluid between them. */
    private boolean has(FluidStack need) {
        long n = 0;
        for (FluidStack f : getStoredFluids()) if (f != null && f.getFluid() == need.getFluid()) n += f.amount;
        return n >= SkySteam.KEPT_FLUID;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        String any = StatCollector.translateToLocal("gtnhnihilo.mbtt.any_casing");
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        String g = EnumChatFormatting.GRAY.toString();
        tt.addMachineType(getMachineType())
            .addSteamBulkMachineInfo(PARALLEL, 1.0f, (float) steamFactor(1))
            .addInfo(StatCollector.translateToLocal("GT5U.MBTT.Steam.HighPressure"))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.steam_stone.c1",
                    EnumChatFormatting.GREEN + seconds(SkySteam.GEN_TICKS) + g))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.steam_stone.c3",
                    EnumChatFormatting.GOLD + String.valueOf(SkySteam.NETHERRACK_PER_DUST) + g,
                    EnumChatFormatting.GOLD + String.format("%,d", SkySteam.NETHERRACK_LAVA) + g,
                    EnumChatFormatting.GREEN + seconds(SkySteam.NETHERRACK_TICKS) + g));
        if (Config.stoneGeneration) tt.addInfo(
            StatCollector.translateToLocalFormatted(
                "gtnhnihilo.mbtt.steam_stone.c4",
                EnumChatFormatting.GREEN + seconds(SkySteam.GEN_TICKS) + g));
        tt.addInfo(
            StatCollector.translateToLocalFormatted(
                Config.stoneGeneration ? "gtnhnihilo.mbtt.steam_stone.kept" : "gtnhnihilo.mbtt.steam_stone.kept1",
                EnumChatFormatting.GOLD + String.format("%,d", SkySteam.KEPT_FLUID) + g))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.steam_stone.circuit"))
            .beginStructureBlock(5, 7, 5, true)
            .addController(StatCollector.translateToLocal("gt.mbtt.structure.front_center_4th_layer"))
            .addSteamHatch("1", any, 1)
            .addSteamInputBus("1+", any, 1)
            .addSteamOutputBus("1+", any, 1)
            .addInputHatch("1+ (water, lava)", any, 1)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.Basic"))
            .addCasing(MIN_CASINGS + "-" + MAX_CASINGS, Casings.BronzePlatedBricks.getLocalizedName(), false)
            .addCasing("9", Casings.BronzeFireboxCasing.getLocalizedName(), false)
            .addCasing("24", Casings.BronzePipeCasing.getLocalizedName(), false)
            .addCasing("9", Casings.BronzeGearBoxCasing.getLocalizedName(), false)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.HighPressure"))
            .addCasing(MIN_CASINGS + "-" + MAX_CASINGS, Casings.SolidSteelMachineCasing.getLocalizedName(), false)
            .addCasing("9", Casings.SteelFireboxCasing.getLocalizedName(), false)
            .addCasing("24", Casings.SteelPipeCasing.getLocalizedName(), false)
            .addCasing("9", Casings.SteelGearBoxCasing.getLocalizedName(), false)
            .toolTipFinisher();
        return tt;
    }

    /** Ticks as seconds for a tooltip: "0.8 s", "5 s". */
    private static String seconds(int ticks) {
        return BigDecimal.valueOf(ticks)
            .divide(BigDecimal.valueOf(20))
            .stripTrailingZeros()
            .toPlainString() + " s";
    }

    // ---- looks: GT's casings and Rock Breaker front ----

    @Override
    protected IIconContainer getActiveOverlay() {
        return Textures.BlockIcons.OVERLAY_FRONT_ROCK_BREAKER_ACTIVE;
    }

    @Override
    protected IIconContainer getInactiveOverlay() {
        return Textures.BlockIcons.OVERLAY_FRONT_ROCK_BREAKER;
    }

    @Override
    protected IIconContainer getActiveGlowOverlay() {
        return Textures.BlockIcons.OVERLAY_FRONT_ROCK_BREAKER_ACTIVE_GLOW;
    }

    @Override
    protected IIconContainer getInactiveGlowOverlay() {
        return Textures.BlockIcons.OVERLAY_FRONT_ROCK_BREAKER_GLOW;
    }
}
