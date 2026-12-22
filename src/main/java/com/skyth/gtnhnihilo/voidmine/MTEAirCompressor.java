package com.skyth.gtnhnihilo.voidmine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofFrame;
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
import gregtech.api.enums.Materials;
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
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.misc.GTStructureChannels;

/**
 * Large Air Compressor: takes in the air of the dimension it stands in ({@link DimensionAirs}), many times what an Air
 * Intake Hatch does. A motor (solenoid windings between titanium plates, which magnets don't pull on) turns a shaft
 * with a heavy tungsten flywheel. Two cylinders draw air through the intakes on their heads. Squeezed air gets hot, so
 * the cylinders are Heat Proof, with a Frost Proof cooler between them. A pipe leads down into a tungstensteel tank.
 * <p>
 * The solenoids' tier sets the speed: {@link #MV_LITRES} a second at MV, 4x per tier above, for one amp of that tier.
 */
public class MTEAirCompressor extends MTEEnhancedMultiBlockBase<MTEAirCompressor>
    implements ISurvivalConstructable, ICasingTextureProvider {

    /** gt.blockcasings4 meta 0 = Robust Tungstensteel Machine Casing, texture index 48. */
    public static final int CASING_INDEX = 48;
    public static final int MIN_CASINGS = 117;
    public static final int MV_LITRES = 1000;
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
        { "           W", "           W", " TSST GGG  W", "PGGGGGGGGGGG", " TSST GGG  W", "           W", "           W" },
        { "           W", "            ", " TSST GGG   ", "PTSST GGG  W", " TSST GGG   ", "            ", "           W" },
        { "            ", "           W", " CCCCCCCCC  ", "PCCCCCCCCC W", " CCCCCCCCC  ", "           W", "            " },
        { "            ", " CCCCCCCCC  ", "C---------CW", "C---------CW", "C---------CW", " CCCCCCCCC  ", "            " },
        { "            ", " CCCC~CCCC  ", "C---------C ", "C---------C ", "C---------C ", " CCCCCCCCC  ", "            " },
        { "            ", " CCCCCCCCC  ", "C---------C ", "C---------C ", "C---------C ", " CCCCCCCCC  ", "            " },
        { "            ", "  F     F   ", " CCCCCCCCC  ", " CCCCCCCCC  ", " CCCCCCCCC  ", "  F     F   ", "            " },
        { "            ", "  F     F   ", "            ", "            ", "            ", "  F     F   ", "            " },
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

    private static IStructureDefinition<MTEAirCompressor> definition;

    @Override
    public IStructureDefinition<MTEAirCompressor> getStructureDefinition() {
        if (definition == null) definition = StructureDefinition.<MTEAirCompressor>builder()
            .addShape(MAIN, transpose(SHAPE))
            .addElement(
                'C',
                buildHatchAdder(MTEAirCompressor.class).atLeast(Energy, OutputHatch, Maintenance)
                    .casingIndex(CASING_INDEX)
                    .hint(1)
                    .buildAndChain(onElementPass(m -> m.casings++, ofBlock(GregTechAPI.sBlockCasings4, 0))))
            .addElement('H', ofBlock(GregTechAPI.sBlockCasings1, 11)) // Heat Proof
            .addElement('O', ofBlock(GregTechAPI.sBlockCasings2, 1)) // Frost Proof
            .addElement('I', ofBlock(GregTechAPI.sBlockCasings4, 13)) // Engine Intake
            .addElement('G', ofBlock(GregTechAPI.sBlockCasings2, 4)) // Titanium Gear Box
            .addElement('T', ofBlock(GregTechAPI.sBlockCasings4, 2)) // Stable Titanium
            .addElement('P', ofBlock(GregTechAPI.sBlockCasings2, 15)) // Tungstensteel Pipe
            .addElement('W', ofBlock(GregTechAPI.sBlockMetal7, 11)) // Block of Tungsten
            .addElement('F', ofFrame(Materials.TungstenSteel))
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
        buildPiece(MAIN, stackSize, hintsOnly, X, Y, Z);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        coils = null;
        return survivalBuildPiece(MAIN, stackSize, X, Y, Z, elementBudget, env, false, true);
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
                    EnumChatFormatting.GREEN + String.format("%,d", MV_LITRES) + g))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.air_compressor.power"))
            .addInfo(StatCollector.translateToLocalFormatted("gtnhnihilo.mbtt.air_compressor.thin", THIN))
            .beginStructureBlock(12, 12, 7, true)
            .addController(StatCollector.translateToLocal("gtnhnihilo.mbtt.air_compressor.controller"))
            .addCasingInfoMin(
                StatCollector.translateToLocal("gtnhnihilo.mbtt.robust_tungstensteel"),
                MIN_CASINGS,
                false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings.11.name"), 24, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings2.1.name"), 12, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings4.13.name"), 12, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings2.4.name"), 26, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings4.2.name"), 16, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings.cyclotron_coils.name"), 16, true)
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings2.15.name"), 10, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gtnhnihilo.mbtt.air_compressor.tungsten"), 24, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gtnhnihilo.mbtt.air_compressor.frame"), 8, false)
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
    public static int litres(int tier, boolean thin) {
        return (MV_LITRES << (2 * (tier - 2))) / (thin ? THIN : 1);
    }

    /** A second, and shorter from UV up, so that each batch fits into an output hatch of the same tier. */
    public static int ticks(int tier) {
        return tier <= 7 ? 20 : tier == 8 ? 5 : 1;
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        if (coils == null) return CheckRecipeResultRegistry.NO_RECIPE;
        World w = getBaseMetaTileEntity().getWorld();
        int tier = coils;
        if (getInputVoltageTier() < tier) return CheckRecipeResultRegistry.insufficientMachineTier(tier);
        FluidStack out = new FluidStack(
            DimensionAirs.here(w),
            litres(tier, DimensionAirs.isThin(w)) / (20 / ticks(tier)));
        if (!canOutputAll(new FluidStack[] { out })) return CheckRecipeResultRegistry.FLUID_OUTPUT_FULL;
        mOutputItems = null;
        mOutputFluids = new FluidStack[] { out };
        mMaxProgresstime = ticks(tier);
        mEUt = -(int) Math.min(Integer.MAX_VALUE, GTValues.VP[tier]);
        mEfficiency = 10000;
        mEfficiencyIncrease = 10000;
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    public boolean supportsVoidProtection() {
        return false;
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
        return Textures.BlockIcons.getCasingTextureForId(CASING_INDEX);
    }
}
