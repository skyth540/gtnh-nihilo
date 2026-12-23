package com.skyth.gtnhnihilo.voidmine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.ofSolenoidCoil;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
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
import gregtech.api.interfaces.INEIPreviewModifier;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;
import gregtech.common.misc.GTStructureChannels;
import gtPlusPlus.core.block.ModBlocks;

/**
 * Atmospheric Processing Plant: takes in the air of the dimension it stands in ({@link DimensionAirs}). It fills the
 * gap between GT's ZPM and UHV Air Intake Hatches. A motor (solenoid windings between MagTech plates) turns a shaft
 * with a flywheel of osmiridium, the heaviest casing metal. The crankcase is Tension Resistant: two pistons pull at it.
 * They draw air through the intakes on their heads. Squeezed air gets hot: Volcanus cylinders vent the heat, with a
 * cryogenic cooler between them. A compression pipe leads down into an iridium tank, which no planet's air corrodes.
 * Where there is no air, the dust of the ground comes in too ({@link com.skyth.gtnhnihilo.content.ItemTinyDust}).
 * <p>
 * The solenoids' tier sets the speed: {@link #LITRES} a second at ZPM, 4x per tier above, for one amp of that tier.
 * <p>
 * The {@link ItemFreezingChip} upgrades it, as GT's Maceration Upgrade Chip does the Industrial Maceration Stack: with
 * Fridge Casings for the cooler, Neutronium Compressor Casings for the cylinders and Coolant Ducts for the pipe it also
 * freezes the air, or freezes and distills it. One ZPM plant's air takes 2,800 Vacuum Freezer recipes at once.
 */
public class MTEAtmosphericPlant extends MTEExtendedPowerMultiBlockBase<MTEAtmosphericPlant>
    implements ISurvivalConstructable, INEIPreviewModifier, ICasingTextureProvider {

    public static final int MIN_TIER = 7; // ZPM
    /** 125 at most, so 25 hatches: plain air separates into 10 gases, each in its own. */
    public static final int MIN_CASINGS = 100;
    public static final int LITRES = 4_000_000;
    /** How much slower a trace of gas comes in. */
    public static final int THIN = 100;
    /** Without an atmosphere, a tiny pile of dust comes in with every so many litres: one a second at ZPM. */
    public static final int DUST_LITRES = 40_000;
    private static final int X = 5, Y = 8, Z = 1;

    /** What an upgraded one makes of the air. */
    public static final int GAS = 0, LIQUID = 1, APART = 2;
    /** Amps of the solenoids' tier each of those takes. */
    private static final int[] AMPS = { 1, 8, 16 };

    private static final String MAIN = "main", UPGRADED = "upgraded", CHIP = "freezingChip";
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
    private boolean upgraded;
    /** Taken in since the last pile of dust. */
    private long sinceDust;

    public MTEAtmosphericPlant(int id, String name, String nameRegional) {
        super(id, name, nameRegional);
    }

    public MTEAtmosphericPlant(String name) {
        super(name);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tileEntity) {
        return new MTEAtmosphericPlant(mName);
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

    /** The same shape with the cooler, the cylinders and the pipe swapped. */
    private static String[][] upgradedShape() {
        String[][] s = new String[SHAPE.length][];
        for (int i = 0; i < s.length; i++) {
            s[i] = SHAPE[i].clone();
            for (int j = 0; j < s[i].length; j++) s[i][j] = s[i][j].replace('O', 'F')
                .replace('H', 'N')
                .replace('P', 'D');
        }
        return s;
    }

    private String piece() {
        return upgraded ? UPGRADED : MAIN;
    }

    private static IStructureDefinition<MTEAtmosphericPlant> definition;

    @Override
    public IStructureDefinition<MTEAtmosphericPlant> getStructureDefinition() {
        if (definition == null) definition = StructureDefinition.<MTEAtmosphericPlant>builder()
            .addShape(MAIN, transpose(SHAPE))
            .addShape(UPGRADED, transpose(upgradedShape()))
            .addElement(
                'C',
                buildHatchAdder(MTEAtmosphericPlant.class).atLeast(Energy, OutputHatch, OutputBus, Maintenance)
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
            .addElement('N', ofBlock(GregTechAPI.sBlockCasings10, 6)) // Neutronium Compressor
            .addElement('F', ofBlock(GregTechAPI.sBlockCasings14, 4)) // Fridge
            .addElement('D', ofBlock(GregTechAPI.sBlockCasings10, 9)) // Coolant Duct
            .addElement('S', GTStructureChannels.SOLENOID.use(ofSolenoidCoil(MTEAtmosphericPlant::coils, m -> m.coils)))
            .addElement('-', isAir())
            .build();
        return definition;
    }

    private void coils(Byte tier) {
        coils = tier;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(piece(), withSolenoids(stackSize), hintsOnly, X, Y, Z);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        coils = null;
        return survivalBuildPiece(piece(), withSolenoids(stackSize), X, Y, Z, elementBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity base, ItemStack stack, List<StructureError> errors) {
        casings = 0;
        coils = null;
        if (!checkPiece(piece(), X, Y, Z, errors)) return;
        checkCasingMin(errors, casings, MIN_CASINGS);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasOutputHatch(errors);
    }

    // ---- the upgrade ----

    /** NEI's structure page: the second tier is the upgraded one. */
    @Override
    public void onPreviewConstruct(ItemStack trigger) {
        upgraded = trigger.stackSize >= 2;
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity base, EntityPlayer p, ForgeDirection side, float x, float y,
        float z) {
        ItemStack held = p.getHeldItem();
        if (upgraded || held == null || !(held.getItem() instanceof ItemFreezingChip))
            return super.onRightclick(base, p, side, x, y, z);
        if (base.isServerSide()) {
            upgrade();
            if (!p.capabilities.isCreativeMode && --held.stackSize <= 0) p.setCurrentItemOrArmor(0, null);
            p.inventory.markDirty();
        }
        return true;
    }

    void upgrade() {
        upgraded = true;
        machineMode = LIQUID;
        mUpdated = true; // it has to be rebuilt
        markDirty();
    }

    /** The client draws the hologram, so it has to know. */
    @Override
    public byte getUpdateData() {
        return (byte) (upgraded ? 1 : 0);
    }

    @Override
    public void onValueUpdate(byte value) {
        upgraded = value == 1;
    }

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        super.saveNBTData(nbt);
        nbt.setBoolean(CHIP, upgraded);
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        super.loadNBTData(nbt);
        upgraded = nbt.getBoolean(CHIP);
    }

    /** The chip stays in the controller when it's picked up. */
    @Override
    public void setItemNBT(NBTTagCompound nbt) {
        super.setItemNBT(nbt);
        if (upgraded) nbt.setBoolean(CHIP, true);
    }

    @Override
    public void addAdditionalTooltipInformation(ItemStack stack, List<String> tooltip) {
        super.addAdditionalTooltipInformation(stack, tooltip);
        if (stack.hasTagCompound() && stack.getTagCompound()
            .getBoolean(CHIP))
            tooltip.add(
                1,
                EnumChatFormatting.AQUA + StatCollector.translateToLocal("gtnhnihilo.mbtt.atmospheric_plant.upgraded"));
    }

    @Override
    public boolean supportsMachineModeSwitch() {
        return upgraded;
    }

    @Override
    public int nextMachineMode() {
        return (machineMode + 1) % AMPS.length;
    }

    @Override
    public String getMachineModeKey() {
        return "gtnhnihilo.atmospheric_plant.mode." + machineMode;
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEMultiBlockBaseGui<>(this).withMachineModeIcons(
            GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_COMPRESSING,
            GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_LPF_FLUID,
            GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_DISTILLING);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        String g = EnumChatFormatting.GRAY.toString(),
            any = StatCollector.translateToLocal("gtnhnihilo.mbtt.any_casing");
        tt.addMachineType(StatCollector.translateToLocal("gtnhnihilo.mbtt.atmospheric_plant.type"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.atmospheric_plant.info"))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.atmospheric_plant.rate",
                    EnumChatFormatting.GREEN + String.format("%,d", LITRES) + g))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.atmospheric_plant.power"))
            .addInfo(StatCollector.translateToLocalFormatted("gtnhnihilo.mbtt.atmospheric_plant.thin", THIN))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.atmospheric_plant.dust",
                    String.format("%,d", DUST_LITRES)))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.atmospheric_plant.chip"))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.atmospheric_plant.chip_power",
                    AMPS[LIQUID],
                    AMPS[APART]))
            .beginStructureBlock(12, 11, 7, true)
            .addController(StatCollector.translateToLocal("gtnhnihilo.mbtt.atmospheric_plant.controller"))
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
            .addStructureInfo("")
            .addStructureInfo(
                EnumChatFormatting.AQUA + StatCollector.translateToLocal("gtnhnihilo.mbtt.atmospheric_plant.upgraded"))
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings10.6.name"), 24, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings14.4.name"), 12, false)
            .addCasingInfoExactly(StatCollector.translateToLocal("gt.blockcasings10.9.name"), 10, false)
            .addStructureInfo("")
            .addEnergyHatch(any, 1)
            .addMaintenanceHatch(any, 1)
            .addOutputHatch(any, 1)
            .addOutputBus(StatCollector.translateToLocal("gtnhnihilo.mbtt.atmospheric_plant.bus"), 1)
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
        int mode = upgraded ? machineMode : GAS;
        long eut = GTValues.VP[tier] * AMPS[mode];
        if (getMaxInputEu() < eut) return CheckRecipeResultRegistry.insufficientPower(eut);
        Fluid air = DimensionAirs.here(w);
        int litres = batch(tier, DimensionAirs.isThin(w));
        FluidStack[] out = mode == GAS ? new FluidStack[] { new FluidStack(air, litres) }
            : DimensionAirs.freeze(air, litres, mode == APART, w.rand);
        if (out == null) return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.wont_freeze");
        if (!canOutputAll(out)) return CheckRecipeResultRegistry.FLUID_OUTPUT_FULL;
        ItemStack dust = DimensionAirs.dust(w);
        long since = sinceDust + litres;
        if (dust != null) {
            // even before there is a whole pile, so that it doesn't start and then stop
            if (protectsExcessItem() && getOutputBusses().isEmpty())
                return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.dust_bus");
            dust.stackSize = (int) (since / DUST_LITRES);
        }
        ItemStack[] piles = dust == null || dust.stackSize == 0 ? null : new ItemStack[] { dust };
        if (piles != null && !canOutputAll(piles)) return CheckRecipeResultRegistry.ITEM_OUTPUT_FULL;
        sinceDust = since % DUST_LITRES;
        mOutputItems = piles;
        mOutputFluids = out;
        mMaxProgresstime = ticks(tier);
        lEUt = -eut;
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
