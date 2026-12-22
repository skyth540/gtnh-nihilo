package com.skyth.gtnhnihilo.voidmine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;
import com.mojang.authlib.GameProfile;
import com.skyth.gtnhnihilo.Check;
import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.world.LandingPlatforms;
import com.skyth.gtnhnihilo.world.PlanetStones;

import bwcrossmod.galacticgreg.VoidMinerUtility;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.objects.GTUODimension;
import gregtech.api.objects.GTUOFluid;
import gregtech.api.objects.ItemData;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.SimpleCheckRecipeResult;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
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
        orePages(c);
        endTable(c);
        fluidPages(c);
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
                ItemData d = GTOreDictUnificator.getAssociation(s);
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

    // ---------------------------------------------------------------- NEI pages against real worlds

    /** Every NEI ore page shows a world, and a machine standing in that world digs exactly that page's table. */
    private static void orePages(Check c) {
        StringBuilder bad = new StringBuilder();
        List<VoidTables.OreTable> used = new ArrayList<>();
        for (VoidTables.OreTable t : VoidTables.oreTables()) {
            if (!VoidTables.ours(t)) continue;
            WorldServer w = worldNamed(t.dimName);
            if (w != null && VoidTables.oreTable(w) == t) used.add(t);
            else bad.append(t.dimName)
                .append(w == null ? " (no such world) " : " (its world uses another table) ");
        }
        int pages = 0, ores = 0, want = 0;
        for (GTRecipe r : SkyVoid.VOID_ORES.getAllRecipes()) {
            pages++;
            VoidTables.OreTable table = null;
            for (VoidTables.OreTable t : used) if (r.mInputs.length == 1 && t.display != null
                && r.mInputs[0].getItem() == Item.getItemFromBlock(t.display)) table = t;
            if (table == null) {
                bad.append("page ")
                    .append(r.mInputs.length == 0 ? "without a world" : r.mInputs[0].getDisplayName())
                    .append(' ');
                continue;
            }
            for (ItemStack s : r.mOutputs) {
                ores++;
                if (!has(table, s)) bad.append(s.getDisplayName())
                    .append(" not in ")
                    .append(table.dimName)
                    .append(' ');
            }
        }
        for (VoidTables.OreTable t : used) want += t.stacks.size();
        c.check(
            "every NEI Void Ores page is a world where the machines use that table",
            bad.length() == 0 && pages > 0 && ores == want,
            pages + " pages, " + ores + "/" + want + " ores, " + used.size() + " worlds " + bad);
    }

    /** In the End: GT's Void Miner table for the End, never the ores of the outer End's asteroids. */
    private static void endTable(Check c) {
        VoidTables.OreTable t = VoidTables.oreTable(
            MinecraftServer.getServer()
                .worldServerForDimension(1));
        int gt = 0, missing = 0;
        for (Map<String, VoidMinerUtility.DropMap> maps : Arrays
            .asList(VoidMinerUtility.dropMapsByDimName, VoidMinerUtility.extraDropsByDimName)) {
            VoidMinerUtility.DropMap map = maps.get("The End");
            if (map == null) continue;
            for (GTUtility.ItemId id : map.getInternalMap()
                .keySet()) {
                gt++;
                if (t == null || !has(t, VoidTables.rawOre(id.getItemStack()))) missing++;
            }
        }
        // two of GT's ores can give the same Raw Ore, so the table may be the shorter one
        c.check(
            "the End's ore table = GT's Void Miner table for the End",
            t != null && "The End".equals(t.dimName) && gt > 0 && missing == 0 && t.stacks.size() <= gt,
            (t == null ? "no table" : t.dimName + ", " + t.stacks.size() + " ores") + ", GT "
                + gt
                + ", missing "
                + missing);
    }

    /** Every fluid list in NEI is the one the Void Pump reads in some world, at the voltage NEI shows. */
    private static void fluidPages(Check c) {
        StringBuilder bad = new StringBuilder();
        int lists = 0;
        for (Map.Entry<String, GTUODimension> e : VoidTables.uoDimensions()
            .entrySet()) {
            GTUODimension dim = e.getValue();
            if (VoidTables.pumpFluids(dim)
                .isEmpty()) continue; // no page
            lists++;
            int shown = Math
                .max(MTEVoidPump.MIN_VOLTAGE, VoidTables.arrivalVoltage(VoidTables.rocketTierOfUO(e.getKey(), dim)));
            boolean found = false;
            StringBuilder seen = new StringBuilder();
            for (Integer id : DimensionManager.getStaticDimensionIDs()) {
                if (!dim.Dimension.equals(String.valueOf(id)) && !providerClass(id).contains(dim.Dimension)) continue;
                WorldServer w = MinecraftServer.getServer()
                    .worldServerForDimension(id);
                boolean same = w != null && VoidTables.uoDimension(w) == dim;
                if (same && MTEVoidPump.requiredVoltage(w) == shown) {
                    found = true;
                    break;
                }
                seen.append(id)
                    .append(same ? " needs " + GTValues.VN[MTEVoidPump.requiredVoltage(w)] : " has another list")
                    .append(' ');
            }
            if (!found) bad.append(e.getKey())
                .append(" (NEI ")
                .append(GTValues.VN[shown])
                .append("; ")
                .append(seen)
                .append(") ");
        }
        c.check(
            "every NEI Void Fluids page is a world where the pump finds that list, at that voltage",
            bad.length() == 0 && lists > 0,
            lists + " lists " + bad);
    }

    private static boolean has(VoidTables.OreTable t, ItemStack s) {
        for (ItemStack o : t.stacks) if (GTUtility.areStacksEqual(o, s)) return true;
        return false;
    }

    /** A world by the name GT knows it by: its Galacticraft body or its provider's own name. */
    private static WorldServer worldNamed(String name) {
        WorldServer body = world(name);
        if (body != null) return body;
        for (Integer id : DimensionManager.getStaticDimensionIDs()) {
            try {
                if (name.equals(
                    DimensionManager.createProviderFor(id)
                        .getDimensionName()))
                    return MinecraftServer.getServer()
                        .worldServerForDimension(id);
            } catch (RuntimeException ignored) {} // a provider that needs its world
        }
        return null;
    }

    private static String providerClass(int id) {
        try {
            return DimensionManager.createProviderFor(id)
                .getClass()
                .getName();
        } catch (RuntimeException e) {
            return "";
        }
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
        clear(io, x, y, z, 8);

        Rig rig = new Rig(io, p, x, y, z);
        MTEVoidExcavator exc = rig.exc;
        int dug = rig.dig(), raw = rig.countOf(table);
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
        rig.energy = place(io, p, ItemList.Hatch_Energy_LuV.get(1L), x, y + 1, z);
        exc.checkStructure(true, rig.controller); // the block update that does this in a world comes later than our
                                                  // ticks
        exc.mProgresstime = exc.mMaxProgresstime = 0;
        for (int t = 0; t < 900 && exc.mEUt != -GTValues.VP[6]; t++) {
            rig.emptyBus();
            rig.tick(65536);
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
        clear(w, x, y, z, 3);
        Rig rig = new Rig(w, FakePlayerFactory.get(w, new GameProfile(null, "[SkyVoidTest]")), x, y, z);
        int dug = rig.dig(), raw = rig.countOf(table);
        c.check(
            "Void Excavator in " + label + " digs its Raw Ores",
            table != null && rig.exc.mMachine && dug == MTEVoidExcavator.ORES_PER_CYCLE && raw == dug,
            "table=" + (table == null ? "none" : table.dimName)
                + " formed="
                + rig.exc.mMachine
                + " dug="
                + dug
                + " raw="
                + raw);
        clear(w, x, y, z, 3);
    }

    /** A Void Excavator with an IV energy hatch, an output bus and a maintenance hatch, ticked by hand. */
    private static final class Rig {

        final IGregTechTileEntity controller, bus, maintenance;
        IGregTechTileEntity energy;
        final MTEVoidExcavator exc;

        Rig(WorldServer w, EntityPlayer p, int x, int y, int z) {
            controller = place(w, p, SkyVoid.excavator, x, y, z);
            exc = (MTEVoidExcavator) controller.getMetaTileEntity();
            exc.construct(SkyVoid.excavator, false);
            energy = place(w, p, ItemList.Hatch_Energy_IV.get(1L), x, y + 1, z);
            bus = place(w, p, ItemList.Hatch_Output_Bus_IV.get(1L), x, y - 1, z);
            maintenance = place(w, p, ItemList.Hatch_Maintenance.get(1L), x + 1, y, z);
        }

        void tick(long eu) {
            energy.increaseStoredEnergyUnits(eu, true);
            exc.mWrench = exc.mScrewdriver = exc.mSoftMallet = exc.mHardHammer = exc.mSolderingTool = exc.mCrowbar = true;
            controller.enableWorking();
            for (IGregTechTileEntity te : new IGregTechTileEntity[] { controller, energy, bus, maintenance })
                ((TileEntity) te).updateEntity();
        }

        /** Runs until something is in the output bus; how many items that is. */
        int dig() {
            int dug = 0;
            for (int t = 0; t < 900 && dug == 0; t++) {
                tick(16384);
                for (int i = 0; i < bus.getSizeInventory(); i++) {
                    ItemStack o = bus.getStackInSlot(i);
                    if (o != null) dug += o.stackSize;
                }
            }
            return dug;
        }

        /** Items in the output bus that are in the table. */
        int countOf(VoidTables.OreTable table) {
            int n = 0;
            if (table != null) for (int i = 0; i < bus.getSizeInventory(); i++) {
                ItemStack o = bus.getStackInSlot(i);
                if (o != null) for (ItemStack e : table.stacks) if (GTUtility.areStacksEqual(o, e)) n += o.stackSize;
            }
            return n;
        }

        void emptyBus() {
            for (int i = 0; i < bus.getSizeInventory(); i++) bus.setInventorySlotContents(i, null);
        }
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

    private static void clear(WorldServer w, int x, int y, int z, int east) {
        for (int dx = -2; dx <= east; dx++)
            for (int dy = -2; dy <= 2; dy++) for (int dz = -2; dz <= 3; dz++) w.setBlockToAir(x + dx, y + dy, z + dz);
    }
}
