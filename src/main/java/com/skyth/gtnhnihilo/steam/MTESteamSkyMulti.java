package com.skyth.gtnhnihilo.steam;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;

import org.apache.commons.lang3.tuple.Pair;

import com.google.common.collect.ImmutableList;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;

import gregtech.api.casing.Casings;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.base.MTESteamMultiBlockBase;

/**
 * What the two steam multiblocks share: one shape in bronze (low pressure) or steel (high pressure, twice as fast), a
 * steam hatch, steam buses and input hatches anywhere in the casing, 8 parallel at either pressure.
 */
abstract class MTESteamSkyMulti<T extends MTESteamSkyMulti<T>> extends MTESteamMultiBlockBase<T>
    implements ISurvivalConstructable {

    static final int PARALLEL = 8;
    static final int MIN_CASINGS = 45;
    static final String MAIN = "main";

    private final int hOff, vOff;
    /** Casings found by the running structure check. */
    int casings;
    /** Tier of the casing blocks, -1 for none found; the client picks its casing texture by it. */
    int tierCasing = -1;
    /** 1 = low pressure (bronze), 2 = high pressure (steel), 0 = not formed. */
    private int tier;

    MTESteamSkyMulti(int id, String name, String nameRegional, int hOff, int vOff) {
        super(id, name, nameRegional);
        this.hOff = hOff;
        this.vOff = vOff;
    }

    MTESteamSkyMulti(String name, int hOff, int vOff) {
        super(name);
        this.hOff = hOff;
        this.vOff = vOff;
    }

    // ---- structure ----

    /** Plated bricks or steel casings, counted, with the hatches and buses in any of them. */
    static <M extends MTESteamSkyMulti<M>> IStructureElement<M> casing(Class<M> type) {
        return ofChain(
            buildSteamInput(type).casingIndex(Casings.BronzePlatedBricks.textureId)
                .hint(1)
                .build(),
            buildHatchAdder(type)
                .atLeast(SteamHatchElement.InputBus_Steam, SteamHatchElement.OutputBus_Steam, InputHatch)
                .casingIndex(Casings.BronzePlatedBricks.textureId)
                .hint(1)
                .build(),
            onElementPass(
                t -> t.casings++,
                tiered(
                    Casings.BronzePlatedBricks,
                    Casings.SolidSteelMachineCasing,
                    (t, m) -> t.tierCasing = m,
                    t -> t.tierCasing)));
    }

    /** A bronze block (tier 1) or its steel counterpart (tier 2), the same one everywhere. */
    static <M> IStructureElement<M> tiered(Casings bronze, Casings steel, BiConsumer<M, Integer> set,
        Function<M, Integer> get) {
        return ofBlocksTiered(
            (block, meta) -> block == bronze.getBlock() && meta == bronze.getBlockMeta() ? Integer.valueOf(1)
                : block == steel.getBlock() && meta == steel.getBlockMeta() ? Integer.valueOf(2) : null,
            ImmutableList
                .of(Pair.of(bronze.getBlock(), bronze.getBlockMeta()), Pair.of(steel.getBlock(), steel.getBlockMeta())),
            -1,
            set,
            get);
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(MAIN, stackSize, hintsOnly, hOff, vOff, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(MAIN, stackSize, hOff, vOff, 0, elementBudget, env, false, true);
    }

    /** Forgets what the last structure check found. */
    void resetParts() {
        casings = 0;
        tierCasing = -1;
    }

    /** Whether the other tiered blocks found match the casings. */
    abstract boolean partsMatch();

    @Override
    public void checkMachine(IGregTechTileEntity base, ItemStack stack, List<StructureError> errors) {
        resetParts();
        tier = 0;
        if (!checkPiece(MAIN, hOff, vOff, 0, errors)) return;
        checkCasingMin(errors, casings, MIN_CASINGS);
        if (tierCasing < 1 || !partsMatch()) {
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

    public int getTier() {
        return tier;
    }

    @Override
    public int getTierRecipes() {
        return 1;
    }

    @Override
    public int getMaxParallelRecipes() {
        return PARALLEL;
    }

    /**
     * Steam per tick per parallel at each pressure, as GT's steam multis: high pressure uses twice the steam per tick
     * at twice the speed, so the same per block.
     */
    static double steamFactor(int tier) {
        return tier >= 2 ? 2.5 : 1.25;
    }

    @Override
    public String[] getInfoData() {
        List<String> info = new ArrayList<>(Arrays.asList(super.getInfoData()));
        info.add(StatCollector.translateToLocalFormatted("gtpp.infodata.multi.steam.tier", tier));
        info.add(StatCollector.translateToLocalFormatted("gtpp.infodata.multi.steam.parallel", PARALLEL));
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
}
