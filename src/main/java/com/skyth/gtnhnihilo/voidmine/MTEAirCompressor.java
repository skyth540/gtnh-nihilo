package com.skyth.gtnhnihilo.voidmine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofSolenoidCoil;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.skyth.gtnhnihilo.content.DimensionAirs;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.misc.GTStructureChannels;
import gtPlusPlus.core.block.ModBlocks;

/**
 * Large Air Compressor: takes in the air of the dimension it stands in ({@link DimensionAirs}). It fills the gap
 * between GT's ZPM and UHV Air Intake Hatches. A motor (solenoid windings between MagTech plates) turns a shaft with a
 * flywheel of osmiridium, the heaviest casing metal. The crankcase is Tension Resistant: two pistons pull at it. They
 * draw air through the intakes on their heads. Squeezed air gets hot: Volcanus cylinders vent the heat, with a
 * cryogenic
 * cooler between them. A compression pipe leads down into an iridium tank, which no planet's air corrodes.
 * <p>
 * The solenoids' tier sets the speed: {@link #LITRES} a second at ZPM, 4x per tier above, for one amp of that tier.
 */
public class MTEAirCompressor extends MTEEnhancedMultiBlockBase<MTEAirCompressor>
    implements ISurvivalConstructable, ICasingTextureProvider {

    public static final int MIN_TIER = 7; // ZPM
    public static final int MIN_CASINGS = 117;
    public static final int LITRES = 4_000_000;
    /** How much slower a trace of gas comes in. */
    public static final int THIN = 100;
    private static final int X = 5, Y = 8, Z = 1;

    private static final String MAIN = "main";
    // spotless:off
    /** From the top down. */
    private static final String[][] SHAPE = {
        { "      ---   ", "      ---   ", "            ", "            ", "            ", "      ---   ", "      ---   " },
        { "      III   ", "      III   ", "           W", "           W", "           W", "      III   ", "      III   " },
        { "      HHH   ", "      HHH  W", "      OOO   ", "PPPPPPOOO  W", "      OOO   ", "      HHH  W", "      HHH   " },
        { "           W", "      HHH   ", " TSST HHH   ", "PTSST OOO  W", " TSST HHH   ", "      HHH   ", "           W" },
        { "           W", "           W", " TSST GGG  W", "PRRRRRRRRRRR", " TSST GGG  W", "           W", "           W" },
        { "           W", "            ", " TSST GGG   ", "PTSST GGG  W", " TSST GGG   ", "            ", "           W" },
        { "            ", "           W", " CCCCCCCCC  ", "PCCCCCCCCC W", " CCCCCCCCC  ", "           W", "            " },
        { "            ", " CCCCCCCCC  ", "C---------CW", "C---------CW", "C---------CW", " CCCCCCCCC  ", "            " },
        { "            ", " CCCC~CCCC  ", "C---------C ", "C---------C ", "C---------C ", " CCCCCCCCC  ", "            " },
        { "            ", " CCCCCCCCC  ", "C---------C ", "C---------C ", "C---------C ", " CCCCCCCCC  ", "            " },
        { "            ", "            ", " CCCCCCCCC  ", " CCCCCCCCC  ", " CCCCCCCCC  ", "            ", "            " },
    };
    // spotless:on

    private int casings;
    private Byte coils;

    public MTEAirCompressor(int id, String name, String nameRegional) {
        super(id, name, nameRegional);
    }

    public MTEAirCompressor(String name) {
        super(name);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tileEntity) {
        return new MTEAirCompressor(mName);
    }

    // ---- structure ----

    /** Advanced Iridium Plated Machine Casing. */
    private static int casingIndex() {
        return GTUtility.getCasingTextureIndex(GregTechAPI.sBlockCasings8, 7);
    }

    /** What the hologram shows if the trigger doesn't say: the lowest solenoids that work. */
    private static ItemStack withSolenoids(ItemStack trigger) {
        ItemStack s = trigger.copy();
        s.stackSize = Math.max(s.stackSize, MIN_TIER - 1);
        return s;
    }

    private static IStructureDefinition<MTEAirCompressor> definition;

    @Override
    public IStructureDefinition<MTEAirCompressor> getStructureDefinition() {
        if (definition == null) definition = StructureDefinition.<MTEAirCompressor>builder()
            .addShape(MAIN, transpose(SHAPE))
            .addElement(
                'C',
                buildHatchAdder(MTEAirCompressor.class).atLeast(Energy, OutputHatch, Maintenance)
                    .casingIndex(casingIndex())
                    .hint(1)
                    .buildAndChain(onElementPass(m -> m.casings++, ofBlock(GregTechAPI.sBlockCasings8, 7))))
            .addElement('H', ofBlock(ModBlocks.blockCasings3Misc, 11)) // Volcanus
            .addElement('O', ofBlock(ModBlocks.blockCasings3Misc, 10)) // Advanced Cryogenic
            .addElement('I', ofBlock(GregTechAPI.sBlockCasings8, 4)) // Extreme Engine Intake
            .addElement('G', ofBlock(GregTechAPI.sBlockCasings14, 7)) // Tension Resistant
            .addElement('R', ofBlock(ModBlocks.blockSpecialMultiCasings, 0)) // Turbine Shaft
            .addElement('W', ofBlock(GregTechAPI.sBlockCasings4, 14)) // Osmiridium
            .addElement('T', ofBlock(GregTechAPI.sBlockCasings10, 0)) // MagTech
            .addElement('P', ofBlock(GregTechAPI.sBlockCasings10, 5)) // Compression Pipe
            .addElement('S', GTStructureChannels.SOLENOID.use(ofSolenoidCoil(MTEAirCompressor::coils, m -> m.coils)))
            .addElement('-', isAir())
            .build();
        return definition;
    }

    private void coils(Byte tier) {
        coils = tier;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(MAIN, withSolenoids(stackSize), hintsOnly, X, Y, Z);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        coils = null;
        return survivalBuildPiece(MAIN, withSolenoids(stackSize), X, Y, Z, elementBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity base, ItemStack stack, List<StructureError> errors) {
        casings = 0;
        coils = null;
        if (!checkPiece(MAIN, X, Y, Z, errors)) return;
        checkCasingMin(errors, casings, MIN_CASINGS);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasOutputHatch(errors);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        String g = EnumChatFormatting.GRAY.toString(),
            any = StatCollector.translateToLocal("gtnhnihilo.mbtt.any_casing");
        tt.addMachineType(StatCollector.translateToLocal("gtnhnihilo.mbtt.air_compressor.type"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.air_compressor.info"))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.air_compressor.rate",
                    EnumChatFormatting.GREEN + String.format("%,d", LITRES) + g))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.air_compressor.power"))
            .addInfo(StatCollector.translateToLocalFormatted("gtnhnihilo.mbtt.air_compressor.thin", THIN))
            .beginStructureBlock(12, 11, 7, true)
            .addController(StatCollector.translateToLocal("gtnhnihilo.mbtt.air_compressor.controller"))
            .addCasingInfoMin(StatCollector.translateToLocal("gt.blockcasings8.7.name"), MIN_CASINGS, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gtplusplus.blockcasings.3.11.name"), 24, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gtplusplus.blockcasings.3.10.name"), 12, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings8.4.name"), 12, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings14.7.name"), 15, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gtplusplus.blockspecialcasings.1.0.name"), 11, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings4.14.name"), 24, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings10.0.name"), 16, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings.cyclotron_coils.name"), 16, true)
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings10.5.name"), 10, false)
            .addEnergyHatch(any, 1)
            .addMaintenanceHatch(any, 1)
            .addOutputHatch(any, 1)
            .addSubChannelUsage(GTStructureChannels.SOLENOID)
            .toolTipFinisher();
        return tt;
    }

    // ---- work ----

    @Override
    public RecipeMap<?> getRecipeMap() {
        return DimensionAirs.INTAKE;
    }

    /** Litres a second with solenoids of this voltage tier. */
    public static long litres(int tier, boolean thin) {
        return ((long) LITRES << (2 * (tier - MIN_TIER))) / (thin ? THIN : 1);
    }

    /** Short enough that each batch fits into an output hatch of the same tier, up to UHV. */
    public static int ticks(int tier) {
        return tier <= 7 ? 5 : tier == 8 ? 2 : 1;
    }

    /** Litres in one batch. */
    public static int batch(int tier, boolean thin) {
        return (int) (litres(tier, thin) * ticks(tier) / 20);
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        if (coils == null) return CheckRecipeResultRegistry.NO_RECIPE;
        World w = getBaseMetaTileEntity().getWorld();
        int tier = coils;
        if (tier < MIN_TIER) return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.weak_solenoids");
        if (getInputVoltageTier() < tier) return CheckRecipeResultRegistry.insufficientMachineTier(tier);
        FluidStack out = new FluidStack(DimensionAirs.here(w), batch(tier, DimensionAirs.isThin(w)));
        if (!canOutputAll(new FluidStack[] { out })) return CheckRecipeResultRegistry.FLUID_OUTPUT_FULL;
        mOutputItems = null;
        mOutputFluids = new FluidStack[] { out };
        mMaxProgresstime = ticks(tier);
        mEUt = -(int) Math.min(Integer.MAX_VALUE, GTValues.VP[tier]);
        mEfficiency = 10000;
        mEfficiencyIncrease = 10000;
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    /** Without it GT takes any output as fitting: a full machine would run on and throw away what it makes. */
    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    // ---- looks ----

    @Override
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GTCEU_LOOP_COMPRESSOR;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity base, ForgeDirection side, ForgeDirection facing, int colorIndex,
        boolean active, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            facing,
            active,
            Textures.BlockIcons.OVERLAY_FRONT_MULTI_COMPRESSOR,
            Textures.BlockIcons.OVERLAY_FRONT_MULTI_COMPRESSOR_GLOW,
            Textures.BlockIcons.OVERLAY_FRONT_MULTI_COMPRESSOR_ACTIVE,
            Textures.BlockIcons.OVERLAY_FRONT_MULTI_COMPRESSOR_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons.getCasingTextureForId(casingIndex());
    }
}
