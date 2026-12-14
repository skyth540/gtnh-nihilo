package com.skyth.gtnhnihilo.voidmine;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;
import com.mojang.authlib.GameProfile;
import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.recipe.PoolSelfTest.Check;
import com.skyth.gtnhnihilo.world.LandingPlatforms;
import com.skyth.gtnhnihilo.world.PlanetStones;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.objects.GTUOFluid;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;

/**
 * Self-test of the void machines out in space: the IV reach (rocket tiers 3 and 4: what GTNH flies to by
 * IV), the LuV line where GT's Void Miner takes over (T5+), Raw Ore only, and the landing platforms of the T5-T6
 * bodies. Runs in the real planet worlds of the test server; called from {@code SelfTest}.
 */
public final class VoidSelfTest {

    private VoidSelfTest() {}

    public static void run(Check c) {
        tables(c);
        WorldServer io = world("iojupiter");
        if (io == null) {
            c.check("Io dimension found (void machine space tests need GalaxySpace)", false, "");
            return;
        }
        excavatorOnIo(io, c);
        WorldServer belt = worldByProvider("Asteroids");
        if (belt == null) c.check("Asteroids dimension found", false, "");
        else excavatorDigs(belt, "the Asteroids (belt, rocket tier 3)", c);
        refusedFarOut(c);
        pumpVoltages(io, c);
        if (Config.landingPlatform) farPlatforms(c);
    }

    // ---------------------------------------------------------------- tables and tier gating

    private static void tables(Check c) {
        int t4 = 0, t4raw = 0, t4entries = 0, blocks = 0, far = 0, reachable = 0;
        StringBuilder t4names = new StringBuilder();
        for (VoidTables.OreTable t : VoidTables.oreTables()) {
            if (VoidTables.ours(t)) reachable++;
            if (t.rocketTier == 5 || t.rocketTier == 6) far++;
            if (t.rocketTier != 4) continue;
            t4++;
            t4names.append(t.dimName)
                .append(' ');
            for (ItemStack s : t.stacks) {
                t4entries++;
                if (s.getItem() instanceof ItemBlock) blocks++;
                gregtech.api.objects.ItemData d = GTOreDictUnificator.getAssociation(s);
                if (d != null && d.mPrefix == OrePrefixes.rawOre) t4raw++;
            }
        }
        c.check(
            "rocket tier 4 ore tables (Io, Venus, Mercury) read from GT, as Raw Ore, no ore blocks",
            t4 >= 3 && t4raw * 2 > t4entries && blocks == 0,
            t4 + " tables (" + t4names + "), " + t4raw + " raw of " + t4entries + ", " + blocks + " blocks");
        c.check("GT has ore tables for rocket tier 5-6 bodies (its Void Miner's)", far >= 4, far + " tables");
        c.check(
            "ore machines reach rocket tier 5 (LuV), T6 is ZPM (GT's Void Miner)",
            VoidTables.MAX_ORE_ROCKET_TIER == 5 && VoidTables.arrivalVoltage(VoidTables.MAX_ORE_ROCKET_TIER) == 6
                && VoidTables.arrivalVoltage(VoidTables.MAX_ORE_ROCKET_TIER + 1) == 7,
            "max " + VoidTables.MAX_ORE_ROCKET_TIER);
        StringBuilder belts = new StringBuilder();
        boolean asteroids = false;
        for (VoidTables.OreTable t : VoidTables.oreTables()) if (t.belt) {
            belts.append(t.dimName)
                .append('=')
                .append(t.stacks.size())
                .append(' ');
            if (t.rocketTier == 3 && t.stacks.size() > 5) asteroids = true;
        }
        c.check("asteroid belts (no GT Void Miner table) get ore tables from GT's veins", asteroids, belts.toString());
        int pages = SkyVoid.VOID_ORES.getAllRecipes()
            .size();
        c.check(
            "NEI Void Ores pages for every dimension up to rocket tier 5 and every asteroid belt (long tables on more pages)",
            pages >= reachable,
            pages + "/" + reachable);
    }

    // ---------------------------------------------------------------- Io: IV Excavator yes, EV Extractor no

    private static void excavatorOnIo(WorldServer io, Check c) {
        VoidTables.OreTable table = VoidTables.oreTable(io);
        c.check(
            "Io's ore table found from inside Io (rocket tier 4)",
            table != null && table.rocketTier == 4 && !table.isEmpty(),
            table == null ? "none for " + VoidTables.dimName(io) : table.dimName + " T" + table.rocketTier);
        ChunkCoordinates s = io.getSpawnPoint();
        int x = s.posX + 40, y = 100, z = s.posZ + 40;
        EntityPlayer p = FakePlayerFactory.get(io, new GameProfile(null, "[SkyVoidTest]"));
        for (int dx = -2; dx <= 8; dx++)
            for (int dy = -2; dy <= 2; dy++) for (int dz = -2; dz <= 3; dz++) io.setBlockToAir(x + dx, y + dy, z + dz);

        IGregTechTileEntity xc = place(io, p, SkyVoid.excavator, x, y, z);
        MTEVoidExcavator exc = (MTEVoidExcavator) xc.getMetaTileEntity();
        exc.construct(SkyVoid.excavator, false);
        IGregTechTileEntity xe = place(io, p, ItemList.Hatch_Energy_IV.get(1L), x, y + 1, z);
        IGregTechTileEntity xo = place(io, p, ItemList.Hatch_Output_Bus_IV.get(1L), x, y - 1, z);
        IGregTechTileEntity xm = place(io, p, ItemList.Hatch_Maintenance.get(1L), x + 1, y, z);
        int dug = 0, raw = 0;
        for (int t = 0; t < 900 && dug == 0; t++) {
            xe.increaseStoredEnergyUnits(16384, true);
            exc.mWrench = exc.mScrewdriver = exc.mSoftMallet = exc.mHardHammer = exc.mSolderingTool = exc.mCrowbar = true;
            exc.getBaseMetaTileEntity()
                .enableWorking();
            tick(xc, xe, xo, xm);
            for (int i = 0; i < xo.getSizeInventory(); i++) {
                ItemStack o = xo.getStackInSlot(i);
                if (o == null) continue;
                dug += o.stackSize;
                if (table != null)
                    for (ItemStack e : table.stacks) if (GTUtility.areStacksEqual(o, e)) raw += o.stackSize;
            }
        }
        c.check(
            "IV Void Excavator on Io digs " + MTEVoidExcavator.ORES_PER_CYCLE + " of Io's Raw Ores",
            exc.mMachine && dug == MTEVoidExcavator.ORES_PER_CYCLE && raw == dug,
            "formed=" + exc.mMachine + " dug=" + dug + " from table=" + raw);

        c.check(
            "IV Void Excavator cycle: " + MTEVoidExcavator.CYCLE_TICKS / 20 + " s at " + GTValues.VP[5] + " EU/t",
            exc.mMaxProgresstime == MTEVoidExcavator.CYCLE_TICKS && exc.mEUt == -GTValues.VP[5],
            "ticks=" + exc.mMaxProgresstime + " eut=" + exc.mEUt);

        // a LuV energy hatch overclocks it like GT's Ore Drilling Plant: half the time, 4x the EU/t
        io.setBlockToAir(x, y + 1, z);
        xe = place(io, p, ItemList.Hatch_Energy_LuV.get(1L), x, y + 1, z);
        exc.checkStructure(true, xc); // the block update that does this in a world comes later than our ticks
        exc.mProgresstime = exc.mMaxProgresstime = 0;
        for (int t = 0; t < 900 && exc.mEUt != -GTValues.VP[6]; t++) {
            xe.increaseStoredEnergyUnits(65536, true);
            for (int i = 0; i < xo.getSizeInventory(); i++) xo.setInventorySlotContents(i, null);
            exc.getBaseMetaTileEntity()
                .enableWorking();
            tick(xc, xe, xo, xm);
        }
        int[] zpm = MTEVoidExcavator.overclock(7), top = MTEVoidExcavator.overclock(14);
        c.check(
            "LuV hatch: Void Excavator twice as fast for 4x the EU/t (ZPM 4x as fast, never under 1 tick)",
            exc.mMachine && exc.mMaxProgresstime == MTEVoidExcavator.CYCLE_TICKS / 2
                && exc.mEUt == -GTValues.VP[6]
                && zpm[0] == MTEVoidExcavator.CYCLE_TICKS / 4
                && zpm[1] == GTValues.VP[7]
                && top[0] >= 1
                && top[1] > 0,
            "formed=" + exc.mMachine
                + " ticks="
                + exc.mMaxProgresstime
                + " eut="
                + exc.mEUt
                + " zpm="
                + zpm[0]
                + "/"
                + zpm[1]
                + " top="
                + top[0]
                + "/"
                + top[1]);

        // an EV Void Extractor is not enough for Io (IV world)
        IGregTechTileEntity ev = place(io, p, SkyVoid.extractors[4], x + 5, y, z);
        int r = ((MTEVoidExtractor) ev.getMetaTileEntity()).checkRecipe(false);
        c.check("EV Void Extractor refuses Io (needs IV)", r == MTEVoidExtractor.OUT_OF_REACH, "result " + r);
    }

    /** A formed Void Excavator in this world digs a cycle of its own table's Raw Ores (IV power, more than enough). */
    private static void excavatorDigs(WorldServer w, String label, Check c) {
        VoidTables.OreTable table = VoidTables.oreTable(w);
        ChunkCoordinates s = w.getSpawnPoint();
        int x = s.posX + 40, y = 100, z = s.posZ + 40;
        EntityPlayer p = FakePlayerFactory.get(w, new GameProfile(null, "[SkyVoidTest]"));
        for (int dx = -2; dx <= 3; dx++)
            for (int dy = -2; dy <= 2; dy++) for (int dz = -2; dz <= 3; dz++) w.setBlockToAir(x + dx, y + dy, z + dz);
        IGregTechTileEntity xc = place(w, p, SkyVoid.excavator, x, y, z);
        MTEVoidExcavator exc = (MTEVoidExcavator) xc.getMetaTileEntity();
        exc.construct(SkyVoid.excavator, false);
        IGregTechTileEntity xe = place(w, p, ItemList.Hatch_Energy_IV.get(1L), x, y + 1, z);
        IGregTechTileEntity xo = place(w, p, ItemList.Hatch_Output_Bus_IV.get(1L), x, y - 1, z);
        IGregTechTileEntity xm = place(w, p, ItemList.Hatch_Maintenance.get(1L), x + 1, y, z);
        int dug = 0, raw = 0;
        for (int t = 0; t < 900 && dug == 0; t++) {
            xe.increaseStoredEnergyUnits(16384, true);
            exc.mWrench = exc.mScrewdriver = exc.mSoftMallet = exc.mHardHammer = exc.mSolderingTool = exc.mCrowbar = true;
            exc.getBaseMetaTileEntity()
                .enableWorking();
            tick(xc, xe, xo, xm);
            for (int i = 0; i < xo.getSizeInventory(); i++) {
                ItemStack o = xo.getStackInSlot(i);
                if (o == null) continue;
                dug += o.stackSize;
                if (table != null)
                    for (ItemStack e : table.stacks) if (GTUtility.areStacksEqual(o, e)) raw += o.stackSize;
            }
        }
        c.check(
            "Void Excavator in " + label + " digs its Raw Ores",
            table != null && exc.mMachine && dug == MTEVoidExcavator.ORES_PER_CYCLE && raw == dug,
            "table=" + (table == null ? "none" : table.dimName)
                + " formed="
                + exc.mMachine
                + " dug="
                + dug
                + " raw="
                + raw);
        for (int dx = -2; dx <= 3; dx++)
            for (int dy = -2; dy <= 2; dy++) for (int dz = -2; dz <= 3; dz++) w.setBlockToAir(x + dx, y + dy, z + dz);
    }

    // ---------------------------------------------------------------- T5 ours at LuV, T6: GT's Void Miner

    private static void refusedFarOut(Check c) {
        CheckRecipeResult tooFar = SimpleCheckRecipeResult.ofFailure("gtnhnihilo.void_too_far");
        StringBuilder got = new StringBuilder();
        boolean ok = true;
        int n = 0;
        for (String body : new String[] { "titan", "triton" }) {
            WorldServer w = world(body);
            if (w == null) {
                ok = false;
                got.append(body)
                    .append(": no world ");
                continue;
            }
            ChunkCoordinates s = w.getSpawnPoint();
            int x = s.posX + 40, y = 100, z = s.posZ + 40;
            EntityPlayer p = FakePlayerFactory.get(w, new GameProfile(null, "[SkyVoidTest]"));
            w.setBlockToAir(x, y, z);
            IGregTechTileEntity xc = place(w, p, SkyVoid.excavator, x, y, z);
            CheckRecipeResult r = ((MTEVoidExcavator) xc.getMetaTileEntity()).checkProcessing();
            VoidTables.OreTable t = VoidTables.oreTable(w);
            // Titan (T5) is ours at LuV: without a hatch it wants more voltage, not "too far"; Triton (T6) is too far
            boolean here = t != null && ("titan".equals(body) ? t.rocketTier == 5 && !tooFar.equals(r)
                : t.rocketTier >= 6 && tooFar.equals(r));
            ok &= here;
            n++;
            got.append(body)
                .append(" T")
                .append(t == null ? "?" : String.valueOf(t.rocketTier))
                .append(' ')
                .append(r.getID())
                .append(' ');
            w.setBlockToAir(x, y, z);
        }
        c.check(
            "Void Excavator works on rocket tier 5 (Titan, LuV) and refuses tier 6 (Triton): GT's Void Miner",
            ok && n == 2,
            got.toString());
    }

    private static void pumpVoltages(WorldServer io, Check c) {
        List<GTUOFluid> ioFluids = VoidTables.pumpFluids(VoidTables.uoDimension(io));
        WorldServer titan = world("titan"), triton = world("triton");
        int vIo = MTEVoidPump.requiredVoltage(io);
        int vTitan = titan == null ? -1 : MTEVoidPump.requiredVoltage(titan);
        int vTriton = triton == null ? -1 : MTEVoidPump.requiredVoltage(triton);
        c.check(
            "Void Pump: IV on Io (with fluids), LuV on Titan, ZPM on Triton",
            vIo == 5 && !ioFluids.isEmpty() && vTitan == 6 && vTriton == 7,
            "io=" + vIo + " (" + ioFluids.size() + " fluids) titan=" + vTitan + " triton=" + vTriton);
    }

    // ---------------------------------------------------------------- landing platforms out to rocket tier 6

    private static void farPlatforms(Check c) {
        StringBuilder bad = new StringBuilder();
        int n = 0;
        for (PlanetStones.Body b : PlanetStones.BODIES) {
            if (b.tier < 5 || b.tier > 6) continue;
            n++;
            WorldServer w = world(b.dimName);
            ImmutableBlockMeta stone = b.block();
            ChunkCoordinates top = w == null ? null : LandingPlatforms.ensure(w);
            boolean ok = top != null && stone != null
                && w.getBlock(top.posX, LandingPlatforms.Y, top.posZ) == stone.getBlock()
                && w.getBlockMetadata(top.posX, LandingPlatforms.Y, top.posZ) == stone.getBlockMeta();
            if (!ok) bad.append(b.dimName)
                .append(w == null ? "(no world) " : top == null ? "(no platform) " : "(wrong centre) ");
        }
        // Ross128ba (T5, bartworks): no GT stone of its own, a cobblestone platform
        WorldServer ba = worldByProvider("Ross128ba");
        ChunkCoordinates top = ba == null ? null : LandingPlatforms.ensure(ba);
        if (top == null) bad.append(ba == null ? "ross128ba(no world) " : "ross128ba(no platform) ");
        else n++;
        c.check(
            "landing platforms on every rocket tier 5-6 body, centre of its own stone",
            bad.length() == 0 && n >= 7,
            n + " bodies " + bad);
    }

    // ---------------------------------------------------------------- helpers

    private static WorldServer world(String body) {
        Integer id = PlanetStones.dimensionId(body);
        return id == null ? null
            : MinecraftServer.getServer()
                .worldServerForDimension(id);
    }

    /** A dimension by its world provider's class name (bodies outside {@link PlanetStones}). */
    private static WorldServer worldByProvider(String suffix) {
        for (Integer id : DimensionManager.getStaticDimensionIDs()) {
            try {
                WorldProvider p = DimensionManager.createProviderFor(id);
                if (p != null && p.getClass()
                    .getSimpleName()
                    .endsWith(suffix))
                    return MinecraftServer.getServer()
                        .worldServerForDimension(id);
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private static IGregTechTileEntity place(WorldServer w, EntityPlayer p, ItemStack stack, int x, int y, int z) {
        ((ItemBlock) stack.getItem()).placeBlockAt(stack.copy(), p, w, x, y, z, 1, 0.5f, 0.5f, 0.5f, 0);
        IGregTechTileEntity te = (IGregTechTileEntity) w.getTileEntity(x, y, z);
        te.setFrontFacing(ForgeDirection.NORTH);
        return te;
    }

    private static void tick(IGregTechTileEntity... tes) {
        for (IGregTechTileEntity te : tes) ((net.minecraft.tileentity.TileEntity) te).updateEntity();
    }
}
