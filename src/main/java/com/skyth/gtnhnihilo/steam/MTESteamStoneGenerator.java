package com.skyth.gtnhnihilo.steam;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.annotation.Nonnull;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableList;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.base.MTESteamMultiBlockBase;

/**
 * Steam Stone Generator: the Stone Barrel scaled up, a steam-age stand-in for GT's Rock Breaker. Water and
 * lava in input hatches, a programmed circuit in the steam input bus picks cobblestone (1) or netherrack (3,
 * with glowstone dust, which uses lava up; 4, blood and lava in the Nether). Cobble and blood netherrack keep
 * their fluids: they only have to be there, and steam pays for the block.
 * <p>
 * A tall barrel, 5 across (corners cut) and 7 high, standing on a 3x3 firebox floor that keeps the lava molten: two
 * hoops of pipe casing carry the water and lava round it, a lid of gear boxes drives the hammers that break the stone
 * loose, and the 3x3x5 inside stays open for the quench. Bronze (low pressure) or steel throughout (high
 * pressure: twice as fast, twice the steam per block); 8 parallel either way; casings, fireboxes, pipes and gear boxes
 * must match.
 */
public class MTESteamStoneGenerator extends MTESteamMultiBlockBase<MTESteamStoneGenerator>
    implements ISurvivalConstructable {

    public static final int MIN_CASINGS = 45;
    /** The shape's 59 casing spots less the four hatches it needs (steam hatch, input bus, output bus, input hatch). */
    public static final int MAX_CASINGS = 55;
    /** Like GT's steam multis: 8 parallel at either pressure, high pressure twice as fast. */
    public static final int PARALLEL_LP = 8, PARALLEL_HP = 8;
    public static final double SPEED_HP = 0.5;

    private static final String MAIN = "main";
    private static final int H_OFF = 2, V_OFF = 3, D_OFF = 0;

    private int casings;
    private int tierCasing = -1;
    private int tierFirebox = -1;
    private int tierPipe = -1;
    private int tierGear = -1;
    /** 1 = low pressure (bronze), 2 = high pressure (steel), 0 = not formed. */
    private int tier;

    public MTESteamStoneGenerator(int id, String name, String nameRegional) {
        super(id, name, nameRegional);
    }

    public MTESteamStoneGenerator(String name) {
        super(name);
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
            .addElement(
                'A',
                ofChain(
                    buildSteamInput(MTESteamStoneGenerator.class).casingIndex(Casings.BronzePlatedBricks.textureId)
                        .hint(1)
                        .build(),
                    buildHatchAdder(MTESteamStoneGenerator.class)
                        .atLeast(SteamHatchElement.InputBus_Steam, SteamHatchElement.OutputBus_Steam, InputHatch)
                        .casingIndex(Casings.BronzePlatedBricks.textureId)
                        .hint(1)
                        .build(),
                    onElementPass(
                        t -> t.casings++,
                        ofBlocksTiered(
                            SkySteam::casingTier,
                            ImmutableList.of(
                                Pair.of(
                                    Casings.BronzePlatedBricks.getBlock(),
                                    Casings.BronzePlatedBricks.getBlockMeta()),
                                Pair.of(
                                    Casings.SolidSteelMachineCasing.getBlock(),
                                    Casings.SolidSteelMachineCasing.getBlockMeta())),
                            -1,
                            (t, m) -> t.tierCasing = m,
                            t -> t.tierCasing))))
            .addElement(
                'F',
                ofBlocksTiered(
                    (b, m) -> SkySteam.tierOf(b, m, Casings.BronzeFireboxCasing, Casings.SteelFireboxCasing),
                    ImmutableList.of(
                        Pair.of(Casings.BronzeFireboxCasing.getBlock(), Casings.BronzeFireboxCasing.getBlockMeta()),
                        Pair.of(Casings.SteelFireboxCasing.getBlock(), Casings.SteelFireboxCasing.getBlockMeta())),
                    -1,
                    (t, m) -> t.tierFirebox = m,
                    t -> t.tierFirebox))
            .addElement(
                'P',
                ofBlocksTiered(
                    (b, m) -> SkySteam.tierOf(b, m, Casings.BronzePipeCasing, Casings.SteelPipeCasing),
                    ImmutableList.of(
                        Pair.of(Casings.BronzePipeCasing.getBlock(), Casings.BronzePipeCasing.getBlockMeta()),
                        Pair.of(Casings.SteelPipeCasing.getBlock(), Casings.SteelPipeCasing.getBlockMeta())),
                    -1,
                    (t, m) -> t.tierPipe = m,
                    t -> t.tierPipe))
            .addElement(
                'G',
                ofBlocksTiered(
                    (b, m) -> SkySteam.tierOf(b, m, Casings.BronzeGearBoxCasing, Casings.SteelGearBoxCasing),
                    ImmutableList.of(
                        Pair.of(Casings.BronzeGearBoxCasing.getBlock(), Casings.BronzeGearBoxCasing.getBlockMeta()),
                        Pair.of(Casings.SteelGearBoxCasing.getBlock(), Casings.SteelGearBoxCasing.getBlockMeta())),
                    -1,
                    (t, m) -> t.tierGear = m,
                    t -> t.tierGear))
            .build();
        return definition;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(MAIN, stackSize, hintsOnly, H_OFF, V_OFF, D_OFF);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(MAIN, stackSize, H_OFF, V_OFF, D_OFF, elementBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity base, ItemStack stack, List<StructureError> errors) {
        casings = 0;
        tierCasing = tierFirebox = tierPipe = tierGear = -1;
        tier = 0;
        if (!checkPiece(MAIN, H_OFF, V_OFF, D_OFF, errors)) return;
        checkCasingMin(errors, casings, MIN_CASINGS);
        if (tierCasing < 1 || tierCasing != tierFirebox || tierCasing != tierPipe || tierCasing != tierGear) {
            errors.add(StructureErrorRegistry.UNKNOWN_TIER);
            return;
        }
        tier = tierCasing;
        updateHatchTexture();
        checkHasSteamInput(errors);
        checkHasSteamInputBus(errors);
        checkHasSteamOutputBus(errors);
        checkHasInputHatch(errors);
    }

    @Override
    protected boolean isHighPressure() {
        return tierCasing == 2;
    }

    @Override
    public void onValueUpdate(byte value) {
        tierCasing = value;
    }

    @Override
    public byte getUpdateData() {
        return (byte) tierCasing;
    }

    // ---- work ----

    @Override
    public RecipeMap<?> getRecipeMap() {
        return SkySteam.STONE;
    }

    @Override
    public int getTierRecipes() {
        return 1;
    }

    @Override
    public int getMaxParallelRecipes() {
        return tier >= 2 ? PARALLEL_HP : PARALLEL_LP;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @Nonnull
            @Override
            protected OverclockCalculator createOverclockCalculator(@NotNull GTRecipe recipe) {
                return OverclockCalculator.ofNoOverclock(recipe)
                    .setEUtDiscount(SkySteam.steamFactor(tier))
                    .setDurationModifier(tier >= 2 ? SPEED_HP : 1.0);
            }

            /** Netherrack from blood only in the Nether. */
            @Nonnull
            @Override
            protected gregtech.api.recipe.check.CheckRecipeResult validateRecipe(@Nonnull GTRecipe recipe) {
                IGregTechTileEntity base = getBaseMetaTileEntity();
                if (base != null && !SkySteam.worksIn(recipe, base.getWorld()))
                    return gregtech.api.recipe.check.SimpleCheckRecipeResult.ofFailure("gtnhnihilo.stone_wrong_place");
                // fluids that aren't used up still have to fill the hatches
                if (recipe.mFluidInputs != null) for (net.minecraftforge.fluids.FluidStack need : recipe.mFluidInputs)
                    if (need != null && need.amount == 0 && !has(need))
                        return gregtech.api.recipe.check.CheckRecipeResultRegistry.NO_RECIPE;
                return super.validateRecipe(recipe);
            }
        }.noRecipeCaching()
            .setMaxParallelSupplier(this::getTrueParallel);
    }

    /** Whether the input hatches hold at least {@link SkySteam#KEPT_FLUID} L of this fluid between them. */
    private boolean has(net.minecraftforge.fluids.FluidStack need) {
        long n = 0;
        for (net.minecraftforge.fluids.FluidStack f : getStoredFluids())
            if (f != null && f.getFluid() == need.getFluid()) n += f.amount;
        return n >= SkySteam.KEPT_FLUID;
    }

    public int getTier() {
        return tier;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        String any = StatCollector.translateToLocal("gtnhnihilo.mbtt.any_casing");
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        String g = EnumChatFormatting.GRAY.toString();
        tt.addMachineType(getMachineType())
            .addSteamBulkMachineInfo(PARALLEL_LP, 1.0f, (float) SkySteam.steamFactor(1))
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
        if (com.skyth.gtnhnihilo.Config.stoneGeneration) tt.addInfo(
            StatCollector.translateToLocalFormatted(
                "gtnhnihilo.mbtt.steam_stone.c4",
                EnumChatFormatting.GREEN + seconds(SkySteam.GEN_TICKS) + g));
        tt.addInfo(
            StatCollector.translateToLocalFormatted(
                com.skyth.gtnhnihilo.Config.stoneGeneration ? "gtnhnihilo.mbtt.steam_stone.kept"
                    : "gtnhnihilo.mbtt.steam_stone.kept1",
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
        return java.math.BigDecimal.valueOf(ticks)
            .divide(java.math.BigDecimal.valueOf(20))
            .stripTrailingZeros()
            .toPlainString() + " s";
    }

    @Override
    public String[] getInfoData() {
        ArrayList<String> info = new ArrayList<>(Arrays.asList(super.getInfoData()));
        info.add(StatCollector.translateToLocalFormatted("gtpp.infodata.multi.steam.tier", tier));
        info.add(
            StatCollector.translateToLocalFormatted("gtpp.infodata.multi.steam.parallel", getMaxParallelRecipes()));
        return info.toArray(new String[0]);
    }

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        super.saveNBTData(nbt);
        nbt.setInteger("tierMachine", tier);
        nbt.setInteger("tierCasing", tierCasing);
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        super.loadNBTData(nbt);
        tier = nbt.getInteger("tierMachine");
        tierCasing = nbt.getInteger("tierCasing");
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
