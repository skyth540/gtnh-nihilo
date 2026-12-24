package com.skyth.gtnhnihilo.voidmine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputBus;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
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
import com.skyth.gtnhnihilo.Config;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.objects.GTUODimension;
import gregtech.api.objects.GTUOFluid;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;

/**
 * Void Pump (MV multiblock): the void world's Fluid/Oil Drilling Rig. No drilling, no running dry: it pulls
 * a never-ending stream of one of the dimension's underground fluids (GT's own per-dimension list, the one the drilling
 * rigs read). A programmed circuit picks the fluid. 3x3x3 of GT's Solid Steel Machine Casings, like the Oil Drilling
 * Rig I.
 * <p>
 * Rate: the middle of GT's per-chunk amount every second at the dimension's voltage (MV at home, HV on the Moon, EV on
 * Mars...), doubling per energy-hatch tier above it for 4x the EU (GT's overclock).
 */
public class MTEVoidPump extends MTEEnhancedMultiBlockBase<MTEVoidPump>
    implements ISurvivalConstructable, ICasingTextureProvider {

    /** gt.blockcasings2 meta 0 = Solid Steel Machine Casing, texture index 16. */
    public static final int CASING_INDEX = 16;
    public static final int MIN_CASINGS = 14;
    public static final int MIN_VOLTAGE = 2; // MV
    public static final int CYCLE_TICKS = 20;

    private static final String MAIN = "main";
    private int casings;

    public MTEVoidPump(int id, String name, String nameRegional) {
        super(id, name, nameRegional);
    }

    public MTEVoidPump(String name) {
        super(name);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tileEntity) {
        return new MTEVoidPump(mName);
    }

    // ---- structure ----

    private static IStructureDefinition<MTEVoidPump> definition;

    @Override
    public IStructureDefinition<MTEVoidPump> getStructureDefinition() {
        if (definition == null) definition = StructureDefinition.<MTEVoidPump>builder()
            .addShape(
                MAIN,
                transpose(new String[][] { { "ccc", "ccc", "ccc" }, { "c~c", "c-c", "ccc" }, { "ccc", "ccc", "ccc" } }))
            .addElement(
                'c',
                buildHatchAdder(MTEVoidPump.class).atLeast(Energy, OutputHatch, Maintenance, InputBus, InputHatch)
                    .casingIndex(CASING_INDEX)
                    .hint(1)
                    .buildAndChain(onElementPass(m -> m.casings++, ofBlock(GregTechAPI.sBlockCasings2, 0))))
            .build();
        return definition;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(MAIN, stackSize, hintsOnly, 1, 1, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(MAIN, stackSize, 1, 1, 0, elementBudget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity base, ItemStack stack, List<StructureError> errors) {
        casings = 0;
        if (!checkPiece(MAIN, 1, 1, 0, errors)) return;
        checkCasingMin(errors, casings, MIN_CASINGS);
        checkHasEnergyHatch(errors);
        checkHasMaintenanceHatch(errors);
        checkHasOutputHatch(errors);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        String g = EnumChatFormatting.GRAY.toString();
        tt.addMachineType(StatCollector.translateToLocal("gtnhnihilo.mbtt.void_pump.type"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.void_pump.info1"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.void_pump.info2"))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.void_pump.rate",
                    EnumChatFormatting.GREEN + String.valueOf(CYCLE_TICKS / 20) + " s" + g))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.void_pump.needs",
                    voltage(MIN_VOLTAGE),
                    voltage(VoidTables.arrivalVoltage(1)),
                    voltage(VoidTables.arrivalVoltage(2))))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.void_pump.power",
                    EnumChatFormatting.YELLOW + String.format("%,d", GTValues.VP[MIN_VOLTAGE]) + g,
                    voltage(MIN_VOLTAGE)))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.void_pump.overclock"));
        if (Config.dimensionAirs) tt.addInfo(
            StatCollector
                .translateToLocalFormatted("gtnhnihilo.mbtt.void_pump.air", AirDrive.PUMP_GAS, AirDrive.PUMP_LIQUID))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.void_pump.air_use",
                    EnumChatFormatting.GREEN + String.format("%,d", AirDrive.LITRES) + g));
        tt.beginStructureBlock(3, 3, 3, true)
            .addController(StatCollector.translateToLocal("gtnhnihilo.mbtt.front_center"))
            .addCasingInfoMin(StatCollector.translateToLocal("gtnhnihilo.mbtt.solid_steel"), MIN_CASINGS, false)
            .addEnergyHatch(StatCollector.translateToLocal("gtnhnihilo.mbtt.any_casing"), 1)
            .addMaintenanceHatch(StatCollector.translateToLocal("gtnhnihilo.mbtt.any_casing"), 1)
            .addOutputHatch(StatCollector.translateToLocal("gtnhnihilo.mbtt.any_casing"), 1)
            .addInputBus(StatCollector.translateToLocal("gtnhnihilo.mbtt.any_casing_circuit"), 1)
            .addInputHatch(StatCollector.translateToLocal("gtnhnihilo.mbtt.any_casing_air"), 1)
            .toolTipFinisher();
        return tt;
    }

    /** A voltage tier's name in GT's tier colour, then grey again. */
    private static String voltage(int tier) {
        return GTValues.TIER_COLORS[tier] + GTValues.VN[tier] + EnumChatFormatting.GRAY;
    }

    // ---- work ----

    @Override
    public RecipeMap<?> getRecipeMap() {
        return SkyVoid.VOID_FLUIDS;
    }

    /** The air isn't in any recipe, so an Input Hatch that only takes what the recipes use would keep it out. */
    @Override
    protected boolean filtersFluid() {
        return false;
    }

    /** Programmed circuit in the controller slot or an input bus; 0 if none. */
    private int circuit() {
        ItemStack c = getControllerSlot();
        if (c != null && GTUtility.isAnyIntegratedCircuit(c)) return c.getItemDamage();
        for (ItemStack s : getStoredInputs())
            if (s != null && GTUtility.isAnyIntegratedCircuit(s)) return s.getItemDamage();
        return 0;
    }

    /** Required voltage tier here: MV, or the dimension's own arrival tier if higher. */
    public static int requiredVoltage(World w) {
        return Math.max(MIN_VOLTAGE, VoidTables.arrivalVoltage(VoidTables.rocketTier(w)));
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        World w = getBaseMetaTileEntity().getWorld();
        GTUODimension dim = VoidTables.uoDimension(w);
        List<GTUOFluid> fluids = VoidTables.pumpFluids(dim);
        if (fluids.isEmpty()) return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.void_no_fluids");
        int req = requiredVoltage(w);
        int hatch = (int) getInputVoltageTier();
        if (hatch < req) return CheckRecipeResultRegistry.insufficientMachineTier(req);
        int c = circuit();
        if (c < 1 || c > fluids.size()) return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.void_circuit");
        GTUOFluid f = fluids.get(c - 1);
        int over = Math.min(hatch - req, 10);
        FluidStack air = hatch < AirDrive.MIN_TIER ? null
            : AirDrive.find(this, AirDrive.litres(hatch), AirDrive.litres(hatch));
        long amount = ((long) VoidTables.pumpAmount(f) << over)
            * AirDrive.times(this, air, AirDrive.PUMP_GAS, AirDrive.PUMP_LIQUID);
        FluidStack out = new FluidStack(f.getFluid(), (int) Math.min(Integer.MAX_VALUE, amount));
        if (!canOutputAll(new FluidStack[] { out })) return CheckRecipeResultRegistry.FLUID_OUTPUT_FULL;
        if (air != null) depleteInput(air);
        mOutputItems = null;
        mOutputFluids = new FluidStack[] { out };
        mMaxProgresstime = CYCLE_TICKS;
        mEUt = -(int) Math.min(Integer.MAX_VALUE, GTValues.VP[Math.min(hatch, GTValues.VP.length - 1)]);
        mEfficiency = 10000;
        mEfficiencyIncrease = 10000;
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    @Override
    public String[] getInfoData() {
        List<String> l = new ArrayList<>(Arrays.asList(super.getInfoData()));
        World w = getBaseMetaTileEntity().getWorld();
        List<GTUOFluid> fluids = VoidTables.pumpFluids(VoidTables.uoDimension(w));
        l.add(
            StatCollector.translateToLocalFormatted(
                "gtnhnihilo.void.pump_needs",
                GTValues.VN[requiredVoltage(w)],
                fluids.size()));
        for (int i = 0; i < fluids.size(); i++) l.add(
            "  #" + (i + 1)
                + ": "
                + new FluidStack(
                    fluids.get(i)
                        .getFluid(),
                    1).getLocalizedName());
        return l.toArray(new String[0]);
    }

    /** Without it GT takes any output as fitting: a full machine would run on and throw away what it makes. */
    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        super.saveNBTData(nbt);
        nbt.setBoolean("waitsWhenFull", true);
    }

    /** Machines from before 1.0.8 saved "void everything", which nobody could choose. */
    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        super.loadNBTData(nbt);
        if (!nbt.hasKey("waitsWhenFull")) setVoidingMode(getDefaultVoidingMode());
    }

    // ---- looks ----

    @Override
    public ITexture[] getTexture(IGregTechTileEntity base, ForgeDirection side, ForgeDirection facing, int colorIndex,
        boolean active, boolean redstoneLevel) {
        return Textures.BlockIcons.createTextureWithCasing(
            this,
            side,
            facing,
            active,
            Textures.BlockIcons.OVERLAY_FRONT_OIL_DRILL,
            Textures.BlockIcons.OVERLAY_FRONT_OIL_DRILL_GLOW,
            Textures.BlockIcons.OVERLAY_FRONT_OIL_DRILL_ACTIVE,
            Textures.BlockIcons.OVERLAY_FRONT_OIL_DRILL_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons.getCasingTextureForId(CASING_INDEX);
    }
}
