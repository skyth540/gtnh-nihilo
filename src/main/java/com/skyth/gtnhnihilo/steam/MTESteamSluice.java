package com.skyth.gtnhnihilo.steam;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.isAir;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.transpose;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.ofAnyWater;
import static gregtech.api.util.GTUtility.validMTEList;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.structure.AutoPlaceEnvironment;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.skyth.gtnhnihilo.content.ItemMesh;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.content.SluiceTier;
import com.skyth.gtnhnihilo.recipe.DropTable;
import com.skyth.gtnhnihilo.recipe.SieveRegistry;
import com.skyth.gtnhnihilo.recipe.SkyRecipeMaps;

import gregtech.api.casing.Casings;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.IIconContainer;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.objects.XSTR;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;

/**
 * Steam Sluice: a bank of Bronze Sluices on one steam line. Gravel, sand, Dust, dirt (water) or netherrack (lava) go in
 * the steam input bus with a mesh (not used up; the best one in the bus counts). It washes several blocks at once with
 * exactly the hand sluice's pools ({@link SieveRegistry}), {@value SieveRegistry#FLUID_PER_BLOCK} L of fluid per block.
 * <p>
 * A sluice run, 5 wide, 4 high, 8 long: three troughs step down from the hopper wall at the back to the controller at
 * the front, each walled in glass so you can see the water, with a row of gear boxes under the bottom two that shake
 * the meshes. The troughs fill themselves from the input hatch, {@value #TROUGH_FILL} L a block, like GT's Steam
 * Washer: water, or lava for netherrack and soul sand. Pump the other one in once the first runs out and the troughs
 * boil dry in a puff of steam and refill; it only washes with troughs full of the fluid it uses. The mesh, not the
 * machine, sets what it finds, so it never beats an LV sifting line on content, only on hands.
 */
public class MTESteamSluice extends MTESteamSkyMulti<MTESteamSluice> {

    /** Ticks a batch takes with a String Mesh at low and high pressure. */
    public static final int TICKS_LP = 3200, TICKS_HP = 1600;
    /** Recipe EU/t per block, paid in steam times the pressure factor. */
    private static final int EU_PER_BLOCK = 2;

    /** Fluid it takes to fill one trough block, as GT's Steam Washer. */
    public static final int TROUGH_FILL = 1000;
    /** Trough blocks in the shape (the E's: three troughs, 6 blocks each). */
    public static final int TROUGHS = 18;

    /** World positions of the trough blocks, found by the structure check. */
    private final List<int[]> troughs = new ArrayList<>();
    private int tierGearbox;

    public MTESteamSluice(int id, String name, String nameRegional) {
        super(id, name, nameRegional, 2, 2);
    }

    public MTESteamSluice(String name) {
        super(name, 2, 2);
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
            .addElement('A', casing(MTESteamSluice.class))
            .addElement(
                'G',
                tiered(
                    Casings.BronzeGearBoxCasing,
                    Casings.SteelGearBoxCasing,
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
                AutoPlaceEnvironment env) {
                return PlaceResult.SKIP;
            }
        };
    }

    @Override
    void resetParts() {
        super.resetParts();
        troughs.clear();
        tierGearbox = -1;
    }

    @Override
    boolean partsMatch() {
        return tierGearbox == tierCasing;
    }

    // ---- work ----

    /** The sluice's own NEI pages; GT lists this controller there as a catalyst. */
    @Override
    public RecipeMap<?> getRecipeMap() {
        return SkyRecipeMaps.SLUICE;
    }

    /** Best mesh tier in the input buses, -1 if there is no mesh. */
    private static int meshTier(List<ItemStack> inputs) {
        int best = -1;
        for (ItemStack s : inputs)
            if (s != null && s.getItem() == SkyContent.mesh && s.stackSize > 0) best = Math.max(best, ItemMesh.tier(s));
        return best;
    }

    @Override
    public @NotNull CheckRecipeResult checkProcessing() {
        ArrayList<ItemStack> inputs = getStoredInputs();
        int mesh = meshTier(inputs);
        if (mesh < 0) return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.steam_no_mesh");
        if (getTotalSteamStored() <= 0) return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.steam_no_steam");

        Fluid fluid = troughFluid();
        // still filling, or boiling dry for the other fluid
        if (fluid != null && !troughsFullOf(fluid))
            return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.steam_troughs_filling");
        MTEHatchInput hatch = fluid == null ? null : hatchWith(fluid, SieveRegistry.FLUID_PER_BLOCK);
        if (hatch == null) return SimpleCheckRecipeResult.ofFailure("gtnhnihilo.steam_no_wash");

        boolean meshLow = false;
        for (ItemStack s : inputs) {
            if (s == null || s.stackSize <= 0 || s.getItem() == SkyContent.mesh) continue;
            DropTable t = SieveRegistry.find(s, fluid);
            if (t == null) continue;
            if (mesh >= t.minTier()) {
                int n = Math.min(getTrueParallel(), s.stackSize);
                return wash(t, mesh, s, hatch, Math.min(n, hatch.getFluid().amount / SieveRegistry.FLUID_PER_BLOCK));
            }
            meshLow = true;
        }
        return SimpleCheckRecipeResult.ofFailure(meshLow ? "gtnhnihilo.steam_mesh_low" : "gtnhnihilo.steam_no_wash");
    }

    private CheckRecipeResult wash(DropTable t, int mesh, ItemStack input, MTEHatchInput hatch, int n) {
        List<ItemStack> outs = new ArrayList<>();
        for (int i = 0; i < n; i++) for (ItemStack o : t.roll(XSTR.XSTR_INSTANCE, 1f, mesh)) merge(outs, o);
        ItemStack[] out = outs.toArray(new ItemStack[0]);
        if (out.length > 0 && !canOutputAll(out)) return CheckRecipeResultRegistry.ITEM_OUTPUT_FULL;

        input.stackSize -= n;
        hatch.drain(n * SieveRegistry.FLUID_PER_BLOCK, true);
        updateSlots();

        mOutputItems = out;
        mOutputFluids = null;
        mMaxProgresstime = ItemMesh.ticks(getTier() >= 2 ? TICKS_HP : TICKS_LP, mesh);
        mEfficiency = 10000;
        mEfficiencyIncrease = 10000;
        lEUt = -(long) Math.ceil(n * EU_PER_BLOCK * steamFactor(getTier()));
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
    private static boolean washFluid(Fluid f) {
        return f == FluidRegistry.WATER || f == FluidRegistry.LAVA;
    }

    private static boolean isSource(World w, int[] p, Fluid f) {
        return w.getBlock(p[0], p[1], p[2]) == f.getBlock() && w.getBlockMetadata(p[0], p[1], p[2]) == 0;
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
        if (troughs.isEmpty()) return false;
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

    /** The first input hatch with at least this much of the fluid, or null. */
    private MTEHatchInput hatchWith(Fluid f, int amount) {
        for (MTEHatchInput h : validMTEList(mInputHatches)) {
            FluidStack s = h.getFluid();
            if (s != null && s.getFluid() == f && s.amount >= amount) return h;
        }
        return null;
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
                if (s != null && s.getFluid() != now && washFluid(s.getFluid()) && s.amount >= TROUGH_FILL) {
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
            MTEHatchInput h = hatchWith(want, TROUGH_FILL);
            if (h == null) break;
            h.drain(TROUGH_FILL, true);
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
            .addSteamBulkMachineInfo(PARALLEL, 1.0f, (float) steamFactor(1))
            .addInfo(StatCollector.translateToLocal("GT5U.MBTT.Steam.HighPressure"))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.steam_sluice.rate",
                    EnumChatFormatting.GOLD + String.valueOf(PARALLEL) + g,
                    EnumChatFormatting.GREEN + String.valueOf(TICKS_LP / 20) + " s" + g,
                    EnumChatFormatting.GREEN + String.valueOf(TICKS_HP / 20) + " s" + g))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.steam_sluice.mesh_speed",
                    EnumChatFormatting.GREEN + "25%" + g))
            .addInfo(
                StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.mbtt.steam_sluice.mesh_max",
                    meshName(ItemMesh.MAX_TIER) + g))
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
        return SluiceTier.get(SluiceTier.forMesh(mesh))
            .stageColor() + new ItemStack(SkyContent.mesh, 1, mesh).getDisplayName();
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
