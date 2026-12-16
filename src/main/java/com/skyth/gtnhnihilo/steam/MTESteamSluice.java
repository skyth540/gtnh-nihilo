package com.skyth.gtnhnihilo.steam;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.enums.HatchElement.InputHatch;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofAnyWater;
import static gregtech.api.util.GTUtility.validMTEList;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.google.common.collect.ImmutableList;
import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.skyth.gtnhnihilo.content.ItemMesh;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.recipe.DropTable;
import com.skyth.gtnhnihilo.recipe.SieveRegistry;
import com.skyth.gtnhnihilo.recipe.SkyRecipeMaps;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrorRegistry;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.base.MTESteamMultiBlockBase;

/**
 * Steam Sluice: a bank of Bronze Sluices on one steam line. Gravel, sand, Dust, dirt (water) or netherrack
 * (lava) go in the steam input bus with a mesh (not used up; the best one in the bus counts, up to Bronze at low
 * pressure and Steel at high pressure, like the hand sluices of those stages); it washes several blocks
 * at once with exactly the hand sluice's pools ({@link SieveRegistry}), {@value SieveRegistry#FLUID_PER_BLOCK} L of
 * fluid per block, like the sluice.
 * <p>
 * A sluice run, 5 wide, 4 high, 8 long: three troughs step down from the hopper wall at the back to the controller at
 * the front, each walled in glass so you can see the water, with a row of gear boxes under the bottom two that shake
 * the meshes. The troughs fill themselves from the input hatch, 1000 L a block, like GT's Steam Washer: water, or lava
 * for netherrack and soul sand. Pump the other one in once the first runs out and the troughs boil dry in a puff of
 * steam and refill; it only washes with troughs full of the fluid it uses. Bronze Plated Bricks + Bronze
 * Gear Box Casings (low pressure: 8 blocks per 160 s), or Solid Steel Machine Casings + Steel Gear Box Casings (high
 * pressure: 8 blocks per 80 s, about 7 Steel Sluices, and with a Steel Mesh close to an LV Void Extractor). The mesh,
 * not the machine, sets what it finds, so it never beats an LV sifting line
 * on content, only on hands.
 */
public class MTESteamSluice extends MTESteamMultiBlockBase<MTESteamSluice> implements ISurvivalConstructable {

    public static final int MIN_CASINGS = 45;
    /** Like GT's steam multis: 8 parallel at either pressure, high pressure twice as fast. */
    public static final int PARALLEL_LP = 8, PARALLEL_HP = 8;
    public static final int TICKS_LP = 3200, TICKS_HP = 1600;
    /** Recipe EU/t per block, paid in steam times the pressure factor. */
    public static final int EU_PER_BLOCK = 2;

    private static final String MAIN = "main";
    private static final int H_OFF = 2, V_OFF = 2, D_OFF = 0;

    /** Fluid it takes to fill one trough block, as GT's Steam Washer. */
    public static final int TROUGH_FILL = 1000;
    /** Trough blocks in the shape (the E's: three troughs, 6 blocks each). */
    public static final int TROUGHS = 18;

    private int casings;
    /** World positions of the trough blocks, found by the structure check. */
    private final List<int[]> troughs = new ArrayList<>();
    private int tierCasing = -1;
    private int tierGearbox = -1;
    private int tier;

    public MTESteamSluice(int id, String name, String nameRegional) {
        super(id, name, nameRegional);
    }

    public MTESteamSluice(String name) {
        super(name);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity tileEntity) {
        return new MTESteamSluice(mName);
    }

    @Override
    public String getMachineType() {
        return StatCollector.translateToLocal("gtnhnihilo.mbtt.steam_sluice.type");
    }

    // ---- structure ----

    private static IStructureDefinition<MTESteamSluice> definition;

    @Override
    public IStructureDefinition<MTESteamSluice> getStructureDefinition() {
        if (definition == null) definition = StructureDefinition.<MTESteamSluice>builder()
            // spotless:off
            .addShape(MAIN, transpose(new String[][] {
                { "     ", "     ", "     ", "     ", "DDDDD", "DEEED", "DEEED", "AAAAA" },
                { "AAAAA", "     ", "DDDDD", "DEEED", "DEEED", "AAAAA", "AAAAA", "AAAAA" },
                { "AA~AA", "DEEED", "DEEED", "AAAAA", "AAAAA", "A   A", "A   A", "A   A" },
                { "AAAAA", "AGGGA", "AGGGA", "AGGGA", "AGGGA", "A   A", "A   A", "A   A" } }))
            // spotless:on
            .addElement(
                'A',
                ofChain(
                    buildSteamInput(MTESteamSluice.class).casingIndex(Casings.BronzePlatedBricks.textureId)
                        .hint(1)
                        .build(),
                    buildHatchAdder(MTESteamSluice.class)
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
                'G',
                ofBlocksTiered(
                    (b, m) -> SkySteam.tierOf(b, m, Casings.BronzeGearBoxCasing, Casings.SteelGearBoxCasing),
                    ImmutableList.of(
                        Pair.of(Casings.BronzeGearBoxCasing.getBlock(), Casings.BronzeGearBoxCasing.getBlockMeta()),
                        Pair.of(Casings.SteelGearBoxCasing.getBlock(), Casings.SteelGearBoxCasing.getBlockMeta())),
                    -1,
                    (t, m) -> t.tierGearbox = m,
                    t -> t.tierGearbox))
            .addElement('D', chainAllGlasses())
            .addElement('E', trough(ofChain(ofAnyWater(false), isAir())))
            .build();
        return definition;
    }

    /** A trough block: air or any liquid, remembered so the machine can fill it. Building it leaves it to the hatch. */
    private static IStructureElement<MTESteamSluice> trough(IStructureElement<MTESteamSluice> hint) {
        return new IStructureElement<MTESteamSluice>() {

            @Override
            public boolean check(MTESteamSluice t, World w, int x, int y, int z) {
                Block b = w.getBlock(x, y, z);
                if (!w.isAirBlock(x, y, z) && !b.getMaterial()
                    .isLiquid()) return false;
                t.troughs.add(new int[] { x, y, z });
                return true;
            }

            @Override
            public boolean spawnHint(MTESteamSluice t, World w, int x, int y, int z, ItemStack trigger) {
                return hint.spawnHint(t, w, x, y, z, trigger);
            }

            @Override
            public boolean placeBlock(MTESteamSluice t, World w, int x, int y, int z, ItemStack trigger) {
                return true; // the hatch fills it
            }

            @Override
            public PlaceResult survivalPlaceBlock(MTESteamSluice t, World w, int x, int y, int z, ItemStack trigger,
                com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment env) {
                return PlaceResult.SKIP;
            }
        };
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
        troughs.clear();
        tierCasing = tierGearbox = -1;
        tier = 0;
        if (!checkPiece(MAIN, H_OFF, V_OFF, D_OFF, errors)) return;
        checkCasingMin(errors, casings, MIN_CASINGS);
        if (tierCasing < 1 || tierCasing != tierGearbox) {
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

    /** The sluice's own NEI pages; GT lists this controller there as a catalyst. */
    @Override
    public RecipeMap<?> getRecipeMap() {
        return SkyRecipeMaps.SLUICE;
    }

    @Override
    public int getTierRecipes() {
        return 1;
    }

    @Override
    public int getMaxParallelRecipes() {
        return tier >= 2 ? PARALLEL_HP : PARALLEL_LP;
    }

    public int getTier() {
        return tier;
    }

    /** Finest mesh each pressure takes, like the hand sluice of its stage: Bronze at low pressure, Steel at high. */
    public static final int MAX_MESH_LP = ItemMesh.BRONZE, MAX_MESH_HP = ItemMesh.BRONZE;

    public int maxMesh() {
        return tier >= 2 ? MAX_MESH_HP : MAX_MESH_LP;
    }

    /**
     * Best mesh tier in the input buses that this pressure takes; -1 if there is no mesh, -2 if every mesh there is
     * too fine. Pools that need a finer mesh than it takes are not washed (mesh too weak).
     */
    private int meshTier(List<ItemStack> inputs) {
        int best = -1;
        boolean tooFine = false;
        for (ItemStack s : inputs) {
            if (s == null || s.getItem() != SkyContent.mesh || s.stackSize <= 0) continue;
            int t = ItemMesh.tier(s);
            if (t > maxMesh()) tooFine = true;
            else best = Math.max(best, t);
        }
        return best < 0 && tooFine ? -2 : best;
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        ArrayList<ItemStack> inputs = getStoredInputs();
        int mesh = meshTier(inputs);
        if (mesh == -2) return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.steam_mesh_high");
        if (mesh < 0) return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.steam_no_mesh");
        if (getTotalSteamStored() <= 0) return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.steam_no_steam");

        boolean noFluid = true;
        for (ItemStack s : inputs) {
            if (s == null || s.stackSize <= 0 || s.getItem() == SkyContent.mesh) continue;
            for (MTEHatchInput hatch : validMTEList(mInputHatches)) {
                FluidStack f = hatch.getFluid();
                if (f == null || f.amount < SieveRegistry.FLUID_PER_BLOCK) continue;
                if (!troughsFullOf(f.getFluid())) continue; // still filling (or boiling dry for another fluid)
                DropTable t = SieveRegistry.find(s, f.getFluid(), getBaseMetaTileEntity().getWorld());
                if (t == null) continue;
                noFluid = false;
                if (mesh < t.minTier()) continue;
                int n = Math.min(getTrueParallel(), s.stackSize);
                n = Math.min(n, f.amount / SieveRegistry.FLUID_PER_BLOCK);
                return wash(t, mesh, s, hatch, f.getFluid(), n);
            }
        }
        if (noFluid && troughFluid() != null && !troughsFullOf(troughFluid()))
            return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.steam_troughs_filling");
        return noFluid ? SimpleCheckRecipeResult.ofFailure("gtnhnihilo.steam_no_wash")
            : SimpleCheckRecipeResult.ofFailure("gtnhnihilo.steam_mesh_low");
    }

    private CheckRecipeResult wash(DropTable t, int mesh, ItemStack input, MTEHatchInput hatch, Fluid fluid, int n) {
        List<ItemStack> outs = new ArrayList<>();
        for (int i = 0; i < n; i++)
            for (ItemStack o : t.roll(gregtech.api.objects.XSTR.XSTR_INSTANCE, 1f, mesh)) merge(outs, o);
        ItemStack[] out = outs.toArray(new ItemStack[0]);
        if (out.length > 0 && !canOutputAll(out)) return CheckRecipeResultRegistry.ITEM_OUTPUT_FULL;

        input.stackSize -= n;
        hatch.drain(n * SieveRegistry.FLUID_PER_BLOCK, true);
        updateSlots();

        mOutputItems = out;
        mOutputFluids = null;
        mMaxProgresstime = ItemMesh.ticks(tier >= 2 ? TICKS_HP : TICKS_LP, mesh);
        mEfficiency = 10000;
        mEfficiencyIncrease = 10000;
        lEUt = -(long) Math.ceil(n * EU_PER_BLOCK * SkySteam.steamFactor(tier));
        return CheckRecipeResultRegistry.SUCCESSFUL;
    }

    private static void merge(List<ItemStack> outs, ItemStack o) {
        for (ItemStack s : outs)
            if (GTUtility.areStacksEqual(s, o) && s.stackSize + o.stackSize <= s.getMaxStackSize()) {
                s.stackSize += o.stackSize;
                return;
            }
        outs.add(o);
    }

    // ---- the troughs: filled from the hatch, boiled dry to switch fluids ----

    /** Fluids the troughs can hold: what the sluice washes with. */
    static boolean troughFluid(Fluid f) {
        return f == FluidRegistry.WATER || f == FluidRegistry.LAVA;
    }

    private static boolean isSource(World w, int[] p, Fluid f) {
        Block b = f.getBlock();
        return b != null && w.getBlock(p[0], p[1], p[2]) == b && w.getBlockMetadata(p[0], p[1], p[2]) == 0;
    }

    /** The fluid standing in the troughs (water or lava), or null if they are empty. */
    public Fluid troughFluid() {
        World w = getBaseMetaTileEntity().getWorld();
        for (int[] p : troughs) {
            Block b = w.getBlock(p[0], p[1], p[2]);
            if (b == Blocks.water || b == Blocks.flowing_water) return FluidRegistry.WATER;
            if (b == Blocks.lava || b == Blocks.flowing_lava) return FluidRegistry.LAVA;
        }
        return null;
    }

    /** Trough blocks found by the last structure check. */
    public int troughCount() {
        return troughs.size();
    }

    public boolean troughsFullOf(Fluid f) {
        if (troughs.isEmpty() || f == null) return false;
        World w = getBaseMetaTileEntity().getWorld();
        for (int[] p : troughs) if (!isSource(w, p, f)) return false;
        return true;
    }

    private long hatchAmount(Fluid f) {
        long n = 0;
        for (MTEHatchInput h : validMTEList(mInputHatches)) {
            FluidStack s = h.getFluid();
            if (s != null && s.getFluid() == f) n += s.amount;
        }
        return n;
    }

    private boolean drainHatch(Fluid f, int amount) {
        for (MTEHatchInput h : validMTEList(mInputHatches)) {
            FluidStack s = h.getFluid();
            if (s != null && s.getFluid() == f && s.amount >= amount) {
                h.drain(amount, true);
                return true;
            }
        }
        return false;
    }

    /**
     * Once a second: keep the troughs full of the fluid in the hatch. If the hatch holds only the other wash fluid, the
     * troughs boil dry (steam, a fizz) and fill with that one, so water and lava never meet.
     */
    public void tendTroughs() {
        if (troughs.isEmpty()) return;
        World w = getBaseMetaTileEntity().getWorld();
        Fluid now = troughFluid();
        Fluid want = now;
        if (now == null || hatchAmount(now) < SieveRegistry.FLUID_PER_BLOCK) {
            for (MTEHatchInput h : validMTEList(mInputHatches)) {
                FluidStack s = h.getFluid();
                if (s != null && s.getFluid() != now && troughFluid(s.getFluid()) && s.amount >= TROUGH_FILL) {
                    want = s.getFluid();
                    break;
                }
            }
        }
        if (want == null) return;
        if (now != null && want != now) {
            for (int[] p : troughs) {
                w.setBlockToAir(p[0], p[1], p[2]);
                steam(w, p);
            }
            int[] mid = troughs.get(troughs.size() / 2);
            w.playSoundEffect(mid[0] + 0.5, mid[1] + 0.5, mid[2] + 0.5, "random.fizz", 1.0f, 0.8f);
        }
        for (int[] p : troughs) {
            if (isSource(w, p, want)) continue;
            if (!drainHatch(want, TROUGH_FILL)) break;
            w.setBlock(p[0], p[1], p[2], want.getBlock(), 0, 2);
        }
    }

    private static void steam(World w, int[] p) {
        if (w instanceof WorldServer ws)
            ws.func_147487_a("cloud", p[0] + 0.5, p[1] + 0.7, p[2] + 0.5, 6, 0.3, 0.2, 0.3, 0.02);
    }

    @Override
    public void onPostTick(IGregTechTileEntity base, long tick) {
        super.onPostTick(base, tick);
        if (base.isServerSide() && mMachine && tick % 20 == 0) tendTroughs();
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
                    "gtnhnihilo.mbtt.steam_sluice.rate",
                    EnumChatFormatting.GOLD + String.valueOf(PARALLEL_LP) + g,
                    EnumChatFormatting.GREEN + String.valueOf(TICKS_LP / 20) + " s" + g,
                    EnumChatFormatting.GREEN + String.valueOf(TICKS_HP / 20) + " s" + g))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.steam_sluice.mesh_speed",
                    EnumChatFormatting.GREEN + "25%" + g))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.steam_sluice.mesh_max",
                    meshName(MAX_MESH_LP) + g,
                    meshName(MAX_MESH_HP) + g))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.steam_sluice.info2"))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.steam_sluice.fluid",
                    EnumChatFormatting.AQUA + String.valueOf(SieveRegistry.FLUID_PER_BLOCK) + g))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.steam_sluice.troughs",
                    EnumChatFormatting.GOLD + String.valueOf(TROUGHS) + g,
                    EnumChatFormatting.AQUA + String.format("%,d", TROUGH_FILL) + g,
                    EnumChatFormatting.AQUA + String.format("%,d", TROUGHS * TROUGH_FILL) + g))
            .beginStructureBlock(5, 4, 8, false)
            .addController(StatCollector.translateToLocal("gtnhnihilo.mbtt.front_center"))
            .addSteamHatch("1", any, 1)
            .addSteamInputBus("1+ (blocks + mesh)", any, 1)
            .addSteamOutputBus("1+", any, 1)
            .addInputHatch("1+ (water or lava)", any, 1)
            .addCasing("22", StatCollector.translateToLocal("gtnhnihilo.mbtt.steam_sluice.glass"), false)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.Basic"))
            .addCasing(MIN_CASINGS + "+", Casings.BronzePlatedBricks.getLocalizedName(), false)
            .addCasing("12", Casings.BronzeGearBoxCasing.getLocalizedName(), false)
            .addStructureInfo("")
            .addStructureInfo(StatCollector.translateToLocal("GT5U.MBTT.Tiers.HighPressure"))
            .addCasing(MIN_CASINGS + "+", Casings.SolidSteelMachineCasing.getLocalizedName(), false)
            .addCasing("12", Casings.SteelGearBoxCasing.getLocalizedName(), false)
            .toolTipFinisher();
        return tt;
    }

    /** A mesh's name in its sluice stage's colour. */
    private static String meshName(int mesh) {
        return com.skyth.gtnhnihilo.content.SluiceTier.get(com.skyth.gtnhnihilo.content.SluiceTier.forMesh(mesh))
            .stageColor() + new ItemStack(SkyContent.mesh, 1, mesh).getDisplayName();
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

    // ---- looks: GT's casings and the Steam Purifier (washer) front ----

    @Override
    protected IIconContainer getActiveOverlay() {
        return Textures.BlockIcons.OVERLAY_FRONT_STEAM_WASHER_ACTIVE;
    }

    @Override
    protected IIconContainer getInactiveOverlay() {
        return Textures.BlockIcons.OVERLAY_FRONT_STEAM_WASHER;
    }

    @Override
    protected IIconContainer getActiveGlowOverlay() {
        return Textures.BlockIcons.OVERLAY_FRONT_STEAM_WASHER_ACTIVE_GLOW;
    }

    @Override
    protected IIconContainer getInactiveGlowOverlay() {
        return Textures.BlockIcons.OVERLAY_FRONT_STEAM_WASHER_GLOW;
    }
}
