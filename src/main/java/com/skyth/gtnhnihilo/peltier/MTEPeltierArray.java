package com.skyth.gtnhnihilo.peltier;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlockAnyMeta;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.onElementPass;
import static gregtech.api.enums.HatchElement.Dynamo;
import static gregtech.api.enums.HatchElement.Maintenance;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.ICasingTextureProvider;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEEnhancedMultiBlockBase;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.common.misc.GTStructureChannels;

/**
 * Dimensional Peltier Array (EV): one end of a two-dimension thermoelectric generator. A Peltier Housing cabinet
 * (controller at the bottom middle, dynamo hatch in the middle, the core inside, a solenoid behind it), then up to
 * {@link #MAX_SLICES} slices (an insulating wall, a coil wall, a junction wall, an air gap, round the solenoid, open on
 * one side, against a
 * housing spine), all on a housing plinth, then an end cap.
 * The pair makes Heat Difference x slices x {@link PeltierHeat#SLICE_PER_HEAT} x coil efficiency EU/t, free, split
 * between the ends with dynamo hatches.
 * <ul>
 * <li>Core: any of Thaumic Relocator, Teleposer, ME Quantum Link Chamber with a Quantum Entangled Singularity, or
 * Dimensional Transceiver. It only has to be there.</li>
 * <li>Coils, Cupronickel to Trinium: the efficiency, Cupronickel 5% .. Trinium 100%.</li>
 * <li>Solenoid Superconductor Coils, MV to ZPM: the most EU/t out, 4 amps of their voltage.</li>
 * </ul>
 * The two ends don't have to match: the pair runs at the weaker one (worse coils, fewer slices, lower solenoid).
 */
public class MTEPeltierArray extends MTEEnhancedMultiBlockBase<MTEPeltierArray> implements ISurvivalConstructable,
    ICasingTextureProvider, PeltierLink.End, gregtech.api.interfaces.INEIPreviewModifier {

    public static final int KIND = 1;
    public static final int MIN_CASINGS = 90;
    public static final int MAX_SLICES = 16;
    /** Solenoid tiers (index = tier: 1 MV .. 6 ZPM); the solenoid caps the output at 4 amps of its voltage. */
    public static final String[] PIPE_NAMES = { "", "MV Solenoid", "HV Solenoid", "EV Solenoid", "IV Solenoid",
        "LuV Solenoid", "ZPM Solenoid" };

    /** Most EU/t a solenoid tier lets out: 4 amps of its voltage (MV 512 .. ZPM 524,288). */
    public static long solenoidCeiling(int tier) {
        return tier < 1 ? 0 : 4L * gregtech.api.enums.GTValues.V[tier + 1];
    }

    /** Core blocks by tier: mod id and block name. */
    public static final String[][] CORES = { null, { "thaumicbases", "relocator" }, { "AWWayofTime", "blockTeleposer" },
        { "appliedenergistics2", "tile.BlockQuantumLinkChamber" }, { "EnderIO", "blockTransceiver" } };
    public static final String[] CORE_NAMES = { "", "Thaumic Relocator", "Teleposer", "ME Quantum Link Chamber",
        "Dimensional Transceiver" };

    private static final String MAIN = "main", SLICE = "slice", END = "end";
    private static final int CYCLE = 20;

    private int casings;
    private int coreTier = -1, pipeTier = -1;
    /** Coil tier, 1 Cupronickel .. 9 Trinium (-1 none); sets the efficiency ({@link PeltierHeat#coilEfficiency}). */
    private int coilTier = -1;

    /** GT coil blocks by tier (casings5 metadata), Cupronickel to Trinium. */
    private static final int[] COIL_META = { 0, 1, 2, 3, 4, 9, 5, 6, 10 };

    static Integer coilTier(Block b, int meta) {
        if (b != GregTechAPI.sBlockCasings5) return null;
        for (int i = 0; i < COIL_META.length; i++) if (COIL_META[i] == meta) return i + 1;
        return null;
    }

    private static List<Pair<Block, Integer>> coils() {
        List<Pair<Block, Integer>> l = new ArrayList<>();
        for (int m : COIL_META) l.add(Pair.of(GregTechAPI.sBlockCasings5, m));
        return l;
    }

    private int built;
    /** x, z of the slices' air blocks (the biome there sets the heat outside fixed-heat worlds). */
    private final List<int[]> airs = new ArrayList<>();
    /** x, y, z of the junction casings, to tint them. */
    private final List<int[]> junctions = new ArrayList<>();
    /** The junction metadata last set, -1 for not yet. */
    private int tinted = -1;

    private final PeltierLink link = new PeltierLink();
    private PeltierLink.State state = PeltierLink.State.UNNAMED;
    private int otherHeat;
    private long pairOutput;
    /** 0 when cold, 1 at full power; see {@link PeltierHeat#warmUp}. */
    private double warm;
    /** False while a Quantum Link Chamber core has no singularity in it. */
    private boolean singularity = true;
    /** Core tier of the ME Quantum Link Chamber, which needs a Quantum Entangled Singularity inside. */
    private static final int QUANTUM_CORE = 3;

    public MTEPeltierArray(int id, String name, String nameRegional) {
        super(id, name, nameRegional);
    }

    public MTEPeltierArray(String name) {
        super(name);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity te) {
        return new MTEPeltierArray(mName);
    }

    // ---- structure ----

    private static IStructureDefinition<MTEPeltierArray> definition;

    static Integer coreTier(Block b, int meta) {
        for (int t = 1; t < CORES.length; t++) if (b == core(t)) return t;
        return null;
    }

    static Block core(int tier) {
        return cpw.mods.fml.common.registry.GameRegistry.findBlock(CORES[tier][0], CORES[tier][1]);
    }

    /** Every Solenoid Superconductor Coil, MV first, for the hologram's solenoid slider. */
    private static List<Pair<Block, Integer>> solenoids() {
        List<Pair<Block, Integer>> l = new ArrayList<>();
        for (int m = 0; m < PIPE_NAMES.length - 1; m++) l.add(Pair.of(GregTechAPI.sSolenoidCoilCasings, m));
        return l;
    }

    static Integer pipeTier(Block b, int meta) {
        // Solenoid Superconductor Coils MV to ZPM: metadata 0 MV .. 5 ZPM, tier = metadata + 1 (GT's own numbering)
        if (b == GregTechAPI.sSolenoidCoilCasings && meta >= 0 && meta < PIPE_NAMES.length - 1) return meta + 1;
        return null;
    }

    /** Every core block, as items (NEI's parts list cycles them). */
    public static List<ItemStack> coreStacks() {
        List<ItemStack> all = new ArrayList<>();
        for (Pair<Block, Integer> c : cores()) all.add(new ItemStack(c.getLeft(), 1, c.getRight()));
        return all;
    }

    private static List<Pair<Block, Integer>> cores() {
        List<Pair<Block, Integer>> l = new ArrayList<>();
        for (int t = 1; t < CORES.length; t++) {
            Block b = core(t);
            if (b != null) l.add(Pair.of(b, 0));
        }
        if (l.isEmpty()) l.add(Pair.of(Blocks.bedrock, 0)); // none of the four mods: never forms
        return l;
    }

    /** The core spot: any of the core blocks fits, and NEI's block list shows them all in turn. */
    private static IStructureElement<MTEPeltierArray> anyCore() {
        IStructureElement<MTEPeltierArray> tiered = ofBlocksTiered(
            MTEPeltierArray::coreTier,
            cores(),
            -1,
            (t, v) -> t.coreTier = v,
            t -> t.coreTier);
        return new IStructureElement<MTEPeltierArray>() {

            @Override
            public boolean check(MTEPeltierArray t, World w, int x, int y, int z) {
                return tiered.check(t, w, x, y, z);
            }

            @Override
            public boolean spawnHint(MTEPeltierArray t, World w, int x, int y, int z, ItemStack trigger) {
                return tiered.spawnHint(t, w, x, y, z, trigger);
            }

            @Override
            public boolean placeBlock(MTEPeltierArray t, World w, int x, int y, int z, ItemStack trigger) {
                return tiered.placeBlock(t, w, x, y, z, trigger);
            }

            @Override
            public BlocksToPlace getBlocksToPlace(MTEPeltierArray t, World w, int x, int y, int z, ItemStack trigger,
                AutoPlaceEnvironment env) {
                return BlocksToPlace.create(coreStacks());
            }

            @Override
            public PlaceResult survivalPlaceBlock(MTEPeltierArray t, World w, int x, int y, int z, ItemStack trigger,
                AutoPlaceEnvironment env) {
                return tiered.survivalPlaceBlock(t, w, x, y, z, trigger, env);
            }
        };
    }

    /** Air on the slice's outer face, remembered for the biome. */
    private static IStructureElement<MTEPeltierArray> air() {
        return new IStructureElement<MTEPeltierArray>() {

            @Override
            public boolean check(MTEPeltierArray t, World w, int x, int y, int z) {
                if (!w.isAirBlock(x, y, z)) return false;
                t.airs.add(new int[] { x, y, z });
                return true;
            }

            @Override
            public boolean spawnHint(MTEPeltierArray t, World w, int x, int y, int z, ItemStack trigger) {
                return true;
            }

            @Override
            public boolean placeBlock(MTEPeltierArray t, World w, int x, int y, int z, ItemStack trigger) {
                w.setBlockToAir(x, y, z);
                return true;
            }

            @Override
            public PlaceResult survivalPlaceBlock(MTEPeltierArray t, World w, int x, int y, int z, ItemStack trigger,
                com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment env) {
                return w.isAirBlock(x, y, z) ? PlaceResult.SKIP : PlaceResult.REJECT;
            }
        };
    }

    /** Junction casing: any metadata (its face shows the end's heat), remembered so the controller can tint it. */
    private static IStructureElement<MTEPeltierArray> junction() {
        IStructureElement<MTEPeltierArray> base = ofBlockAnyMeta(SkyPeltier.junction, 0);
        return new IStructureElement<MTEPeltierArray>() {

            @Override
            public boolean check(MTEPeltierArray t, World w, int x, int y, int z) {
                if (!base.check(t, w, x, y, z)) return false;
                t.junctions.add(new int[] { x, y, z });
                return true;
            }

            @Override
            public boolean spawnHint(MTEPeltierArray t, World w, int x, int y, int z, ItemStack trigger) {
                return base.spawnHint(t, w, x, y, z, trigger);
            }

            @Override
            public boolean placeBlock(MTEPeltierArray t, World w, int x, int y, int z, ItemStack trigger) {
                return base.placeBlock(t, w, x, y, z, trigger);
            }

            @Override
            public PlaceResult survivalPlaceBlock(MTEPeltierArray t, World w, int x, int y, int z, ItemStack trigger,
                com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment env) {
                return base.survivalPlaceBlock(t, w, x, y, z, trigger, env);
            }
        };
    }

    @Override
    public IStructureDefinition<MTEPeltierArray> getStructureDefinition() {
        if (definition == null) definition = StructureDefinition.<MTEPeltierArray>builder()
            // spotless:off
            // front to back; each layer top to bottom, 7 wide. A cabinet (stepped front, dynamo in the middle,
            // controller at the bottom middle, the core inside behind the dynamo, a solenoid behind the core), then
            // slices: an insulating wall, a coil wall, a junction wall and an air gap, each 3 wide and 5 tall round
            // the solenoid, open on one side, against a housing spine on the other; a plinth under it all; an end cap.
            .addShape(MAIN, new String[][] {
                { "       ", " hhhhh ", " hhhhh ", " hhdhh ", " hhhhh ", " hh~hh ", "hhhhhhh" },
                { " hhhhh ", " hhhhh ", " hhhhh ", " hhChh ", " hhhhh ", " hhhhh ", "hhhhhhh" },
                { " hhhhh ", " hhhhh ", " hhhhh ", " hhphh ", " hhhhh ", " hhhhh ", "hhhhhhh" } })
            .addShape(SLICE, new String[][] {
                { " h     ", " hiii  ", " hiii  ", " hipi  ", " hiii  ", " hiii  ", "hhhhhhh" },
                { " h     ", " hccc  ", " hccc  ", " hcpc  ", " hccc  ", " hccc  ", "hhhhhhh" },
                { " h     ", " hjjj  ", " hjjj  ", " hjpj  ", " hjjj  ", " hjjj  ", "hhhhhhh" },
                { " h     ", " haaa  ", " haaa  ", " hapa  ", " haaa  ", " haaa  ", "hhhhhhh" } })
            .addShape(END, new String[][] {
                { " h     ", " hhhhh ", " hhhhh ", " hhphh ", " hhhhh ", " hhhhh ", "hhhhhhh" } })
            // spotless:on
            .addElement(
                'h',
                buildHatchAdder(MTEPeltierArray.class).atLeast(Maintenance)
                    .casingIndex(SkyPeltier.HOUSING_TEXTURE)
                    .hint(2)
                    .buildAndChain(onElementPass(m -> m.casings++, ofBlock(SkyPeltier.housing, 0))))
            .addElement(
                'd',
                buildHatchAdder(MTEPeltierArray.class).atLeast(Dynamo)
                    .casingIndex(SkyPeltier.HOUSING_TEXTURE)
                    .hint(1)
                    .buildAndChain(onElementPass(m -> m.casings++, ofBlock(SkyPeltier.housing, 0))))
            .addElement(
                'C',
                // any core block: no slider; NEI cycles through all of them
                anyCore())
            .addElement(
                'p',
                GTStructureChannels.SOLENOID.use(
                    ofBlocksTiered(
                        MTEPeltierArray::pipeTier,
                        solenoids(),
                        -1,
                        (t, v) -> t.pipeTier = v,
                        t -> t.pipeTier)))
            .addElement(
                'c',
                GTStructureChannels.HEATING_COIL.use(
                    ofBlocksTiered(MTEPeltierArray::coilTier, coils(), -1, (t, v) -> t.coilTier = v, t -> t.coilTier)))
            .addChannel(GTStructureChannels.STRUCTURE_LENGTH.get(), 1, MAX_SLICES) // the Length slider
            .addElement('j', junction())
            .addElement('i', ofBlock(gtPlusPlus.core.block.ModBlocks.blockSpecialMultiCasings, 8)) // Thermally
                                                                                                   // Insulated Casing
            .addElement('a', air())
            .build();
        return definition;
    }

    private static int sliceDepth(int i) {
        return -(3 + 4 * i);
    }

    /** Slices to build: the Length slider, else the hologram stack size. */
    private static int length(ItemStack stack) {
        return GTStructureChannels.STRUCTURE_LENGTH.getValueLimited(stack, 1, MAX_SLICES);
    }

    @Override
    public void construct(ItemStack stack, boolean hintsOnly) {
        buildPiece(MAIN, stack, hintsOnly, 3, 5, 0);
        int n = length(stack);
        for (int i = 0; i < n; i++) buildPiece(SLICE, stack, hintsOnly, 3, 5, sliceDepth(i));
        buildPiece(END, stack, hintsOnly, 3, 5, sliceDepth(n));
    }

    @Override
    public int survivalConstruct(ItemStack stack, int budget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        int built = survivalBuildPiece(MAIN, stack, 3, 5, 0, budget, env, false, true);
        if (built >= 0) return built;
        int n = length(stack);
        for (int i = 0; i < n; i++) {
            built = survivalBuildPiece(SLICE, stack, 3, 5, sliceDepth(i), budget, env, false, true);
            if (built >= 0) return built;
        }
        return survivalBuildPiece(END, stack, 3, 5, sliceDepth(n), budget, env, false, true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity base, ItemStack stack, List<StructureError> errors) {
        casings = 0;
        coreTier = pipeTier = -1;
        coilTier = -1;
        built = 0;
        airs.clear();
        // the junctions found last time go plain first, so ones the new check doesn't reach don't stay lit
        untint();
        junctions.clear();
        tinted = -1;
        if (!checkPiece(MAIN, 3, 5, 0, errors)) return;
        while (built < MAX_SLICES) {
            int airsBefore = airs.size(), junctionsBefore = junctions.size();
            if (!checkPiece(SLICE, 3, 5, sliceDepth(built))) {
                while (airs.size() > airsBefore) airs.remove(airs.size() - 1);
                while (junctions.size() > junctionsBefore) junctions.remove(junctions.size() - 1);
                break;
            }
            built++;
        }
        if (!checkPiece(END, 3, 5, sliceDepth(built), errors)) return;
        checkCasingMin(errors, casings, MIN_CASINGS);
        // a missing part is named on the controller screen (checkProcessing), not as an unknown tier
    }

    /** NEI's structure page built a preview: read its parts, for the calculator under it. */
    @Override
    public void onPreviewStructureComplete(ItemStack trigger) {
        checkMachine(getBaseMetaTileEntity(), trigger, new ArrayList<>());
        lastPreview = this;
    }

    /**
     * The controller NEI's structure page last built and checked. The page builds the preview with its own copy of
     * the controller, so the calculator reads this one, not the page's template.
     */
    public static MTEPeltierArray lastPreview;

    /** How far the pair has warmed up: 0 cold, 1 full power. */
    public double warm() {
        return warm;
    }

    /** Slices built; every one counts. */
    public int built() {
        return built;
    }

    /** This end's output once fully warmed up (before maintenance problems), for the controller screen. */
    private long fullShare;

    /** EU/t this end puts out right now, after warm-up and maintenance problems. */
    public long outputNow() {
        return mMaxProgresstime > 0 ? (long) mEUt * mEfficiency / 10000 : 0;
    }

    /** EU/t this end will put out once warmed up, with every maintenance problem fixed. */
    public long outputFull() {
        return mMaxProgresstime > 0 ? fullShare : 0;
    }

    /** Heat Difference the pair runs at, for wear: a hotter pair needs maintenance sooner. */
    private int usedDiff;
    private int wearTicks;

    /**
     * GT's own wear, plus more the hotter the pair runs: at a Heat Difference of 75 it wears as fast as any machine,
     * at 150 twice as fast, at 750 ten times as fast.
     */
    @Override
    public boolean doRandomMaintenanceDamage() {
        boolean ok = super.doRandomMaintenanceDamage();
        if (mMaxProgresstime > 0 && usedDiff > 75 && ++wearTicks >= 1000) {
            wearTicks = 0;
            int extra = usedDiff - 75; // GT's roll covers the first 75
            if (getBaseMetaTileEntity().getRandomNumber(6000 * 75) < extra) causeMaintenanceIssue();
        }
        return ok;
    }

    /** Tints every junction's air-side face: blue at the cold end, red at the hot end, plain when idle. */
    private void tint(int state) {
        IGregTechTileEntity b = getBaseMetaTileEntity();
        World w = b.getWorld();
        int side = b.getFrontFacing()
            .getOpposite()
            .ordinal();
        int meta = BlockPeltierJunction.meta(state, side);
        if (meta == tinted) return;
        for (int[] p : junctions)
            if (w.getBlock(p[0], p[1], p[2]) == SkyPeltier.junction && w.getBlockMetadata(p[0], p[1], p[2]) != meta)
                w.setBlockMetadataWithNotify(p[0], p[1], p[2], meta, 2);
        tinted = meta;
    }

    /** Every junction from the last structure check back to plain (server side). */
    private void untint() {
        IGregTechTileEntity b = getBaseMetaTileEntity();
        if (b == null || b.getWorld() == null || !b.isServerSide() || junctions.isEmpty()) return;
        tinted = -1;
        tint(0);
    }

    // ---- the pair ----

    @Override
    public int kind() {
        return KIND;
    }

    @Override
    public IGregTechTileEntity base() {
        return getBaseMetaTileEntity();
    }

    @Override
    public PeltierLink link() {
        return link;
    }

    /**
     * Every part there, and a singularity in a Quantum Link Chamber core: without them the pair makes nothing, and the
     * other end should say this end is not built rather than that both ends are the same heat.
     */
    @Override
    public boolean ready() {
        return mMachine && built > 0 && coreTier > 0 && coilTier > 0 && pipeTier > 0 && singularity;
    }

    @Override
    public int heat() {
        World w = getBaseMetaTileEntity().getWorld();
        if (airs.isEmpty()) return PeltierHeat.at(
            w,
            getBaseMetaTileEntity().getXCoord(),
            getBaseMetaTileEntity().getYCoord(),
            getBaseMetaTileEntity().getZCoord());
        long sum = 0;
        for (int[] a : airs) sum += PeltierHeat.at(w, a[0], a[1], a[2]);
        return Math.round((float) sum / airs.size());
    }

    @Override
    public int cap() {
        return Integer.MAX_VALUE; // the coils set the efficiency, not a limit
    }

    @Override
    public int slices() {
        return built;
    }

    /** The whole machine: the cabinet, every slice and the end cap, 7 wide on the plinth. */
    @Override
    public int[] footprint() {
        IGregTechTileEntity b = getBaseMetaTileEntity();
        ForgeDirection back = b.getFrontFacing()
            .getOpposite();
        int len = 3 + 4 * built;
        int x0 = b.getXCoord(), z0 = b.getZCoord();
        int x1 = x0 + back.offsetX * len, z1 = z0 + back.offsetZ * len;
        int sx = back.offsetX == 0 ? 3 : 0, sz = back.offsetZ == 0 ? 3 : 0;
        return new int[] { Math.min(x0, x1) - sx, Math.min(z0, z1) - sz, Math.max(x0, x1) + sx, Math.max(z0, z1) + sz };
    }

    @Override
    public long ceiling() {
        return solenoidCeiling(pipeTier);
    }

    @Override
    public int efficiency() {
        // any core makes it work; the coils set how well
        if (coreTier == QUANTUM_CORE && !singularity && getBaseMetaTileEntity().isServerSide()) return 0;
        return coreTier < 1 ? 0 : PeltierHeat.coilEfficiency(coilTier);
    }

    @Override
    public boolean outputs() {
        return mMachine && !mDynamoHatches.isEmpty();
    }

    // ---- work ----

    /** The Quantum Link Chamber core (just behind and above the controller) holds a Quantum Entangled Singularity. */
    private boolean singularityInCore() {
        IGregTechTileEntity b = getBaseMetaTileEntity();
        Block chamber = core(QUANTUM_CORE);
        for (int dx = -2; dx <= 2; dx++) for (int dy = -4; dy <= 4; dy++) for (int dz = -2; dz <= 2; dz++) {
            if (b.getBlockOffset(dx, dy, dz) != chamber) continue;
            if (!(b.getTileEntityOffset(dx, dy, dz) instanceof IInventory inv)) continue;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack st = inv.getStackInSlot(i);
                if (st != null && st.getUnlocalizedName()
                    .contains("QuantumEntangledSingularity")) return true;
            }
        }
        return false;
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        String missing = built < 1 ? "no_slices"
            : coreTier < 1 ? "no_core" : pipeTier < 1 ? "no_solenoid" : coilTier < 1 ? "no_coils" : null;
        if (missing != null) {
            pairOutput = 0;
            warm = 0;
            tint(0);
            return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.peltier." + missing);
        }
        if (mMaintenanceHatches.size() != 1) {
            pairOutput = 0;
            warm = 0;
            tint(0);
            return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.peltier.no_maintenance");
        }
        singularity = coreTier != QUANTUM_CORE || singularityInCore();
        if (!singularity) {
            pairOutput = 0;
            warm = 0;
            tint(0);
            return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.peltier.no_singularity");
        }
        PeltierLink.Pair p = PeltierLink.other(this);
        state = p.state;
        if (p.state != PeltierLink.State.OK) {
            pairOutput = 0;
            // the other end not loaded yet (a restart, a chunk loading late) keeps the warmth
            if (p.state != PeltierLink.State.UNLOADED) warm = 0;
            tint(0);
            return SimpleCheckRecipeResult.ofFailure(
                "gtnhnihilo.peltier." + p.state.name()
                    .toLowerCase());
        }
        otherHeat = p.other.heat();
        usedDiff = Math.min(PeltierLink.difference(this, p.other), p.other.cap());
        pairOutput = PeltierLink.pairOutput(this, p.other);
        if (pairOutput <= 0) {
            warm = 0;
            tint(0);
            return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.peltier.no_difference");
        }
        tint(heat() > otherHeat ? BlockPeltierJunction.HOT : BlockPeltierJunction.COLD);
        long mine = PeltierLink.share(this, p.other, pairOutput);
        fullShare = mine;
        mOutputItems = null;
        mOutputFluids = null;
        mMaxProgresstime = CYCLE;
        warm = PeltierHeat.warmUp(warm, CYCLE);
        mEUt = (int) Math.min(Integer.MAX_VALUE, Math.round(mine * warm));
        // each maintenance problem takes 10% off, as in any GT multiblock
        mEfficiency = Math.max(0, 10000 - (getIdealStatus() - getRepairStatus()) * 1000);
        mEfficiencyIncrease = 10000;
        return CheckRecipeResultRegistry.GENERATING;
    }

    /** GT's controller screen with a link button that opens the link screen, the same one the Generator opens. */
    @Override
    protected gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui<?> getGui() {
        return new PeltierArrayGui(this);
    }

    @Override
    public boolean onRightclick(IGregTechTileEntity base, EntityPlayer p, ForgeDirection side, float x, float y,
        float z) {
        if (p.isSneaking() && p.getCurrentEquippedItem() == null) {
            if (base.isServerSide() && p instanceof net.minecraft.entity.player.EntityPlayerMP mp)
                PeltierNet.show(this, mp);
            return true;
        }
        return super.onRightclick(base, p, side, x, y, z);
    }

    @Override
    public void onFirstTick(IGregTechTileEntity base) {
        super.onFirstTick(base);
        if (base.isServerSide()) PeltierLink.register(this);
    }

    @Override
    public void onRemoval() {
        if (getBaseMetaTileEntity().isServerSide()) {
            PeltierLink.unregister(this);
            untint();
        }
        super.onRemoval();
    }

    @Override
    public void saveNBTData(NBTTagCompound n) {
        super.saveNBTData(n);
        link.save(n);
        n.setDouble("peltierWarm", warm);
    }

    @Override
    public void loadNBTData(NBTTagCompound n) {
        super.loadNBTData(n);
        link.load(n);
        warm = n.getDouble("peltierWarm");
    }

    @Override
    public String[] getInfoData() {
        List<String> l = new ArrayList<>();
        for (String s : super.getInfoData()) l.add(s);
        l.add(StatCollector.translateToLocalFormatted("gtnhnihilo.peltier.info.name", link.name));
        l.add(StatCollector.translateToLocalFormatted("gtnhnihilo.peltier.info.heat_here", heat()));
        l.add(
            StatCollector.translateToLocalFormatted(
                "gtnhnihilo.peltier.info.end",
                slices(),
                efficiency(),
                String.format("%,d", ceiling())));
        if (state == PeltierLink.State.OK) {
            l.add(StatCollector.translateToLocalFormatted("gtnhnihilo.peltier.info.heat_there", otherHeat));
            l.add(StatCollector.translateToLocalFormatted("gtnhnihilo.peltier.info.output", pairOutput));
            l.add(StatCollector.translateToLocalFormatted("gtnhnihilo.peltier.info.warm", Math.round(warm * 100)));
            if (PeltierLink.tooClose(this)) l.add(StatCollector.translateToLocal("gtnhnihilo.peltier.info.near"));
        } else l.add(
            StatCollector.translateToLocal(
                "gtnhnihilo.peltier.state." + state.name()
                    .toLowerCase()));
        return l.toArray(new String[0]);
    }

    @Override
    public boolean supportsVoidProtection() {
        return false;
    }

    @Override
    public boolean isCorrectMachinePart(ItemStack stack) {
        return true;
    }

    @Override
    public int getMaxEfficiency(ItemStack stack) {
        return 10000;
    }

    @Override
    public int getDamageToComponent(ItemStack stack) {
        return 0;
    }

    @Override
    public boolean explodesOnComponentBreak(ItemStack stack) {
        return false;
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType(StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.type"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.peltier.info1"))
            .addInfo(
                StatCollector.translateToLocalFormatted("gtnhnihilo.mbtt.peltier.formula", PeltierHeat.SLICE_PER_HEAT))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.peltier.warm"))
            .addSeparator()
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.core"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.coils"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.pipes"))
            .addSeparator()
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.peltier.link"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.peltier.pair"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.peltier.space"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.weakest"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.split"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.peltier.spacing"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.maint"))
            .addInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.glow"))
            .beginVariableStructureBlock(7, 7, 7, 7, 4 + 4, 4 + 4 * MAX_SLICES, false)
            .addStructureInfo(StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.layout"))
            .addController(StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.controller_where"))
            .addCasingInfoMin(
                StatCollector.translateToLocal("tile.gtnhnihilo.peltier_housing.name"),
                MIN_CASINGS,
                false)
            .addOtherStructurePart(
                StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.core_part"),
                StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.core_where"))
            .addOtherStructurePart(
                StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.insulation_part"),
                StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.per_slice"))
            .addOtherStructurePart(
                StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.coil_part"),
                StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.per_slice"))
            .addOtherStructurePart(
                StatCollector.translateToLocal("tile.gtnhnihilo.peltier_junction.name"),
                StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.per_slice"))
            .addOtherStructurePart(
                StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.pipe_part"),
                StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.pipe_where"))
            .addOtherStructurePart(
                StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.air_part"),
                StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.per_slice"))
            .addDynamoHatch(StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.base_casing"), 1)
            .addMaintenanceHatch(StatCollector.translateToLocal("gtnhnihilo.mbtt.peltier.any_housing"), 2)
            .addSubChannelUsage(GTStructureChannels.STRUCTURE_LENGTH)
            .addSubChannelUsage(GTStructureChannels.HEATING_COIL)
            .addSubChannelUsage(GTStructureChannels.SOLENOID)
            .toolTipFinisher();
        return tt;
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
            PeltierIcon.SCREEN,
            PeltierIcon.SCREEN_GLOW,
            PeltierIcon.SCREEN_ACTIVE,
            PeltierIcon.SCREEN_ACTIVE_GLOW);
    }

    @Override
    public ITexture getCasingTexture() {
        return Textures.BlockIcons.getCasingTextureForId(SkyPeltier.HOUSING_TEXTURE);
    }

    /** Any loop: {@link #createSoundLoop} swaps in the Peltier sound. */
    @Override
    protected gregtech.api.enums.SoundResource getActivitySoundLoop() {
        return gregtech.api.enums.SoundResource.GT_MACHINES_MULTI_VACUUM_FREEZER_LOOP;
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    protected gregtech.client.GTSoundLoop createSoundLoop(gregtech.api.enums.SoundResource sound) {
        return com.skyth.gtnhnihilo.client.PeltierSound.loop(getBaseMetaTileEntity());
    }
}
