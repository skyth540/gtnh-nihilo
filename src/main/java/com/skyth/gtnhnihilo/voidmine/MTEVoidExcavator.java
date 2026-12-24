package com.skyth.gtnhnihilo.voidmine;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.Energy;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.enums.HatchElement.OutputBus;
import static gregtech.api.objects.XSTR.XSTR_INSTANCE;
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
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;

/**
 * Void Excavator (IV multiblock): the void world's Ore Drilling Plant. In bulk, the same Raw Ore table as the Void
 * Extractor (GT's own Void Miner table for the dimension): {@link #ORES_PER_CYCLE} ores every 20 s on an IV energy
 * hatch. Works in every dimension up to rocket tier 5: everything GTNH flies to by IV (Asteroids, Ceres, Jupiter's
 * moons, Ross128b; Io, Venus, Mercury) and, with a LuV hatch, the T5 bodies GTNH players still mine by hand (GT's Void
 * Miner needs ZPM parts). Farther out is the job of GTNH's Void Miners. Overclocks like GT's Ore Drilling Plant:
 * each energy hatch tier above IV makes it twice as fast for 4x the EU/t (3.2 Raw Ores a second at LuV, 6.4 at ZPM),
 * which is where an overclocked Ore Drilling Plant IV stands; the Void Miner with noble gases stays far ahead. No
 * batch mode. 3x3x3 of GT's Robust Tungstensteel Machine Casings.
 */
public class MTEVoidExcavator extends MTEEnhancedMultiBlockBase<MTEVoidExcavator>
    implements ISurvivalConstructable, ICasingTextureProvider {

    /** gt.blockcasings4 meta 0 = Robust Tungstensteel Machine Casing, texture index 48. */
    public static final int CASING_INDEX = 48;
    public static final int MIN_CASINGS = 14;
    public static final int MIN_VOLTAGE = 5; // IV
    public static final int CYCLE_TICKS = 400;
    public static final int ORES_PER_CYCLE = 32;
    /**
     * Air for one cycle without the speed-up, so {@link AirDrive#LITRES} a second at IV and twice that per tier above.
     */
    static final int AIR_PER_CYCLE = AirDrive.LITRES * CYCLE_TICKS / 20;

    private static final String MAIN = "main";
    private int casings;

    public MTEVoidExcavator(int id, String name, String nameRegional) {
        super(id, name, nameRegional);
    }

    public MTEVoidExcavator(String name) {
        super(name);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tileEntity) {
        return new MTEVoidExcavator(mName);
    }

    // ---- structure ----

    private static IStructureDefinition<MTEVoidExcavator> definition;

    @Override
    public IStructureDefinition<MTEVoidExcavator> getStructureDefinition() {
        if (definition == null) definition = StructureDefinition.<MTEVoidExcavator>builder()
            .addShape(
                MAIN,
                transpose(new String[][] { { "ccc", "ccc", "ccc" }, { "c~c", "c-c", "ccc" }, { "ccc", "ccc", "ccc" } }))
            .addElement(
                'c',
                buildHatchAdder(MTEVoidExcavator.class).atLeast(Energy, OutputBus, Maintenance, InputHatch)
                    .casingIndex(CASING_INDEX)
                    .hint(1)
                    .buildAndChain(onElementPass(m -> m.casings++, ofBlock(GregTechAPI.sBlockCasings4, 0))))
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
        checkHasOutputBus(errors);
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gtnhnihilo.mbtt.void_excavator.type"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.void_excavator.info1"))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.void_excavator.rate",
                    EnumChatFormatting.GOLD + String.valueOf(ORES_PER_CYCLE) + EnumChatFormatting.GRAY,
                    EnumChatFormatting.GREEN + String.valueOf(CYCLE_TICKS / 20) + " s" + EnumChatFormatting.GRAY))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.void_excavator.power",
                    EnumChatFormatting.YELLOW + String.format("%,d", GTValues.VP[MIN_VOLTAGE])
                        + EnumChatFormatting.GRAY))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.void_excavator.far",
                    GTValues.VN[VoidTables.arrivalVoltage(5)]))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.void_excavator.overclock"));
        if (Config.dimensionAirs) tt.addInfo(
            StatCollector
                .translateToLocalFormatted("gtnhnihilo.mbtt.void_excavator.air", AirDrive.DIG_GAS, AirDrive.DIG_LIQUID))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.void_excavator.air_use",
                    EnumChatFormatting.GREEN + String.format("%,d", AirDrive.LITRES) + EnumChatFormatting.GRAY));
        tt.addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.void_excavator.tiers"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.void_excavator.info4"))
            .beginStructureBlock(3, 3, 3, true)
            .addController(StatCollector.translateToLocal("gtnhnihilo.mbtt.front_center"))
            .addCasingInfoMin(
                StatCollector.translateToLocal("gtnhnihilo.mbtt.robust_tungstensteel"),
                MIN_CASINGS,
                false)
            .addEnergyHatch(StatCollector.translateToLocal("gtnhnihilo.mbtt.any_casing"), 1)
            .addMaintenanceHatch(StatCollector.translateToLocal("gtnhnihilo.mbtt.any_casing"), 1)
            .addOutputBus(StatCollector.translateToLocal("gtnhnihilo.mbtt.any_casing"), 1)
            .addInputHatch(StatCollector.translateToLocal("gtnhnihilo.mbtt.any_casing_air"), 1)
            .toolTipFinisher();
        return tt;
    }

    // ---- work ----

    @Override
    public RecipeMap<?> getRecipeMap() {
        return SkyVoid.VOID_ORES;
    }

    /** The air isn't in any recipe, so an Input Hatch that only takes what the recipes use would keep it out. */
    @Override
    protected boolean filtersFluid() {
        return false;
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        World w = getBaseMetaTileEntity().getWorld();
        VoidTables.OreTable t = VoidTables.oreTable(w);
        if (t == null || t.isEmpty()) return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.void_no_ores");
        if (!VoidTables.ours(t)) return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.void_too_far");
        int req = Math.max(MIN_VOLTAGE, VoidTables.arrivalVoltage(t.rocketTier));
        if (getInputVoltageTier() < req) return CheckRecipeResultRegistry.insufficientMachineTier(req);
        // it digs faster on air, not more at once, so the ores still fit the same output bus
        FluidStack air = AirDrive.find(this, AIR_PER_CYCLE / AirDrive.DIG_LIQUID, AIR_PER_CYCLE / AirDrive.DIG_GAS);
        ItemStack[] outs = roll(t, ORES_PER_CYCLE);
        if (!canOutputAll(outs)) return CheckRecipeResultRegistry.ITEM_OUTPUT_FULL;
        if (air != null) depleteInput(air);
        int[] oc = overclock((int) getInputVoltageTier());
        mOutputItems = outs;
        mOutputFluids = null;
        mMaxProgresstime = Math.max(1, oc[0] / AirDrive.times(this, air, AirDrive.DIG_GAS, AirDrive.DIG_LIQUID));
        mEUt = -oc[1];
        mEfficiency = 10000;
        mEfficiencyIncrease = 10000;
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    /**
     * Ticks a cycle takes and its EU/t on an energy hatch of {@code tier}: the IV cycle, then for each tier above IV
     * half the time for 4x the EU/t (GT's Ore Drilling Plant overclock), down to 1 tick.
     */
    public static int[] overclock(int tier) {
        int n = 0;
        while (MIN_VOLTAGE + n < tier && CYCLE_TICKS >> (n + 1) >= 1) n++;
        int ticks = (int) Math.round(CYCLE_TICKS / Math.pow(2, n));
        long eut = GTValues.VP[MIN_VOLTAGE] << (2 * n);
        return new int[] { ticks, (int) Math.min(Integer.MAX_VALUE, eut) };
    }

    /** {@code n} weighted rolls, merged into stacks. */
    public static ItemStack[] roll(VoidTables.OreTable t, int n) {
        List<ItemStack> outs = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            ItemStack o = t.roll(XSTR_INSTANCE);
            boolean merged = false;
            for (ItemStack s : outs) {
                if (GTUtility.areStacksEqual(s, o) && s.stackSize < s.getMaxStackSize()) {
                    s.stackSize++;
                    merged = true;
                    break;
                }
            }
            if (!merged) outs.add(o);
        }
        return outs.toArray(new ItemStack[0]);
    }

    @Override
    public String[] getInfoData() {
        List<String> l = new ArrayList<>(Arrays.asList(super.getInfoData()));
        World w = getBaseMetaTileEntity().getWorld();
        VoidTables.OreTable t = VoidTables.oreTable(w);
        String dim = VoidTables.dimName(w);
        l.add(StatCollector.translateToLocalFormatted("gtnhnihilo.void.dimension", dim == null ? "?" : dim));
        if (t == null || t.isEmpty()) l.add(StatCollector.translateToLocal("gtnhnihilo.void.no_ores"));
        else if (!VoidTables.ours(t)) l.add(StatCollector.translateToLocal("gtnhnihilo.void.too_far"));
        else l.add(StatCollector.translateToLocalFormatted("gtnhnihilo.void.ore_count", t.stacks.size()));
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
            Textures.BlockIcons.OVERLAY_FRONT_ORE_DRILL,
            Textures.BlockIcons.OVERLAY_FRONT_ORE_DRILL_GLOW,
            Textures.BlockIcons.OVERLAY_FRONT_ORE_DRILL_ACTIVE,
            Textures.BlockIcons.OVERLAY_FRONT_ORE_DRILL_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons.getCasingTextureForId(CASING_INDEX);
    }
}
