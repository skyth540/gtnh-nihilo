package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.content.LiquefiedGases;
import com.skyth.gtnhnihilo.world.PlanetStones;

/**
 * Stone generation by dimension: every place makes its own stone from a hot fluid (lava, or the
 * molten metal the body pumps itself) and that place's signature fluid, the way lava and water make cobblestone. One
 * table drives all three routes:
 * <ul>
 * <li><b>In the world</b> (main route): flowing hot fluid touching a source block of the signature fluid turns into
 * the stone (a planet's as lava and water do: falling on it the stone, beside it the surface block, which smelts into
 * the stone), which is mined like a vanilla cobble generator ({@code world.StoneGenWorld}, from the liquid block
 * updates). Cheap stones keep the source, like water does; valuable ones (End stone, planet stones: their dusts sluice
 * into ores) use the source up on 1 formation in {@link Row#perBucket}, so a bucket makes about that many blocks.</li>
 * <li><b>Stone Barrel</b>: hot fluid in the barrel, signature fluid poured on top; same price per block.</li>
 * <li><b>Steam Stone Generator</b>: cheap stones only (circuit {@link Row#steamCircuit}).</li>
 * </ul>
 * Only where the row says: anywhere else the fluids don't react (or do what vanilla does with them).
 */
public final class StoneGenTable {

    public static final String ANY = "any", NETHER = "nether", END = "end", NOT_END = "not_end";
    /** Hot fluid in the barrel and the steam machine per block (in the world the flowing block itself is used). */
    public static final int HOT_PER_BLOCK = 100;
    /** Signature fluid per block of a cheap stone in the Stone Barrel (in the world the source stays). */
    public static final int CHEAP_PER_BLOCK = 100;
    /** Steam Stone Generator, per block of each fluid (cobble's 10 L water + 10 L lava). */
    public static final int STEAM_PER_BLOCK = 10;
    public static final int BARREL_TICKS = 100, CHEAP_TICKS = 40;

    public static final class Row {

        /**
         * {@link #ANY}, {@link #NETHER}, {@link #END}, {@link #NOT_END} or a {@link PlanetStones} body name ("moon").
         */
        public final String where;
        /** Signature fluids (registry names); the first one present is the one NEI shows. */
        public final String[] catalysts;
        /** The hot half: "lava", or the molten fluid the body itself pumps. */
        public final String hot;
        /** Output block id ("minecraft:netherrack") or null: the body's GT stone. */
        private final String output;
        /** 0 = the source is never used up (cheap stone); n = one bucket makes about n blocks. */
        public final int perBucket;
        /** Formed in the world by this mod (false: vanilla does it, e.g. water + lava). */
        public final boolean inWorld;
        public final boolean barrel;
        /** Steam Stone Generator circuit, 0 = not made there. */
        public final int steamCircuit;
        /** Where the signature fluid comes from (NEI). */
        public final String source;

        Row(String where, String[] catalysts, String hot, String output, int perBucket, boolean inWorld, boolean barrel,
            int steamCircuit, String source) {
            this.where = where;
            this.catalysts = catalysts;
            this.hot = hot;
            this.output = output;
            this.perBucket = perBucket;
            this.inWorld = inWorld;
            this.barrel = barrel;
            this.steamCircuit = steamCircuit;
            this.source = source;
        }

        /** {@link #source} for NEI, plus the Vacuum Freezer step for a gas. */
        public String sourceText() {
            for (String n : catalysts)
                if (LiquefiedGases.liquefied(n)) return source + ", liquefied in a Vacuum Freezer";
            return source;
        }

        public boolean cheap() {
            return perBucket <= 0;
        }

        /** Formed in the world by this mod. */
        public boolean formsInWorld() {
            return inWorld;
        }

        /** The Stone Barrel makes this row's stone. */
        public boolean inBarrel() {
            return barrel && (body() == null || Config.planetStoneBarrel);
        }

        public Fluid hotFluid() {
            return FluidRegistry.getFluid(hot);
        }

        /** The signature fluids that exist in this pack. */
        public List<Fluid> catalystFluids() {
            List<Fluid> l = new ArrayList<>();
            for (String n : catalysts) {
                Fluid f = FluidRegistry.getFluid(LiquefiedGases.signature(n));
                if (f != null) l.add(f);
            }
            return l;
        }

        public boolean isCatalyst(Fluid f) {
            if (f == null) return false;
            for (String n : catalysts) if (LiquefiedGases.signature(n)
                .equals(f.getName())) return true;
            return false;
        }

        /** Signature fluid per block in the Stone Barrel. */
        public int barrelCatalyst() {
            return cheap() ? CHEAP_PER_BLOCK : 1000 / perBucket;
        }

        public int barrelTicks() {
            return cheap() ? CHEAP_TICKS : BARREL_TICKS;
        }

        public PlanetStones.Body body() {
            return PlanetStones.byName(where);
        }

        /** One block of the stone, or null if its mod is missing. */
        public ItemStack output() {
            if (output == null) {
                PlanetStones.Body b = body();
                return b == null ? null : b.stack(1);
            }
            return Stacks.resolve(output, 1);
        }

        /** What forms beside the signature fluid, the way cobblestone does: a planet's surface block, or the stone. */
        public ItemStack beside() {
            PlanetStones.Body b = output == null ? body() : null;
            ItemStack surface = b == null ? null : b.surface();
            return surface != null ? surface : output();
        }

        /** Where it works, for NEI: "the Nether", "Mars". */
        public String place() {
            if (ANY.equals(where)) return "any dimension";
            if (NETHER.equals(where)) return "the Nether";
            if (END.equals(where)) return "the End";
            if (NOT_END.equals(where)) return "anywhere but the End";
            PlanetStones.Body b = body();
            return b == null ? where : b.display;
        }

        public boolean worksIn(World w) {
            if (w == null || w.provider == null) return false;
            if (ANY.equals(where)) return true;
            if (NETHER.equals(where)) return w.provider.dimensionId == -1;
            if (END.equals(where)) return w.provider.dimensionId == 1;
            if (NOT_END.equals(where)) return w.provider.dimensionId != 1;
            PlanetStones.Body b = PlanetStones.body(w);
            return b != null && b.dimName.equals(where);
        }

        /** Rows of this kind are switched on in the config. */
        public boolean enabled() {
            return ANY.equals(where) || Config.stoneGeneration;
        }
    }

    private static final String LAVA = "lava";
    // Planet stones: the body's own GT stone; the dust sluices into that body's ores, so its source is used up.
    private static final int PLANET = 8, END_PER_BUCKET = 12;

    private static Row cheap(String where, String output, String[] fluids, boolean inWorld, boolean barrel, int circuit,
        String source) {
        return new Row(where, fluids, LAVA, output, 0, inWorld, barrel, circuit, source);
    }

    private static Row body(String body, String fluid, String hot, String source) {
        return new Row(body, new String[] { fluid }, hot, null, PLANET, true, true, 0, source);
    }

    // spotless:off
    private static final Row[] ROWS = {
        // Vanilla's own generator, kept as it is: anywhere water exists. SkySteam skips the ANY rows: it adds the
        // Steam Stone Generator's cobblestone (circuit 1) itself, and stone has no steam recipe, so circuit 2 is unused.
        cheap(ANY, "minecraft:cobblestone", new String[] { "water" }, false, false, 1, "Water"),
        cheap(ANY, "minecraft:stone", new String[] { "water" }, false, false, 2, "Water (lava flowing down onto it)"),
        // The Nether has no water (it boils): blood is its "water". TConstruct's smeltery blood (mobs hurt in a
        // smeltery), BoP's hell blood, Blood Magic's life essence; all three are water-like blocks. Source stays.
        cheap(NETHER, "minecraft:netherrack", new String[] { "blood", "hell_blood", "lifeessence" }, true, true, 4,
            "Smeltery blood (TConstruct), hell blood, life essence"),
        // End stone is tungsten/platinum dust: liquid chorus, grown on end stone and juiced at LV.
        new Row(END, new String[] { "chorusjuice" }, LAVA, "minecraft:end_stone", END_PER_BUCKET, true, true, 0,
            "Fluid Extractor (LV): chorus fruit"),
        // Anywhere else chorus juice acts like water: cobblestone, the source kept (obsidian from a lava source).
        cheap(NOT_END, "minecraft:cobblestone", new String[] { "chorusjuice" }, true, false, 0,
            "Fluid Extractor (LV): chorus fruit"),
        // Planets and moons: the fluid that body's Void Pump brings up (GT's underground fluid list); bodies without
        // a list take a sibling's (same system, same tier). Hot half: the body's own molten metal where it pumps one.
        body("moon", "helium-3", LAVA, "Void Pump on the Moon (HV)"),                 // its famous helium-3
        body("mars", "chlorobenzene", LAVA, "Void Pump on Mars (EV)"),                // Mars' own (salt water is the Moon's too)
        body("phobos", "chlorobenzene", LAVA, "Void Pump on Mars (EV)"),              // no list: Mars system
        body("deimos", "chlorobenzene", LAVA, "Void Pump on Mars (EV)"),              // no list: Mars system
        body("asteroids", "molten.iron", LAVA, "Void Pump on Mercury, or molten iron"), // metal asteroids; no list
        body("ceres", "saltwater", LAVA, "Void Pump on Europa (IV)"),                 // Ceres' brines; no list
        body("europa", "saltwater", LAVA, "Void Pump on Europa (IV)"),                // the salt ocean under the ice
        body("ganymed", "oxygen", LAVA, "Void Pump on Callisto (IV)"),                // thin O2 air; no list
        body("callisto", "oxygen", LAVA, "Void Pump on Callisto (IV)"),
        body("iojupiter", "sulfuricacid", "molten.lead", "Void Pump on Io (IV)"),     // sulphur volcanoes, molten lead
        body("venus", "carbondioxide", "molten.lead", "Void Pump on Venus (IV)"),     // CO2 air, molten lead
        body("mercury", "helium-3", "molten.iron", "Void Pump on Mercury (IV)"),      // molten iron core
        body("enceladus", "methane", LAVA, "Void Pump on Titan (LuV)"),               // plume methane; no list
        body("titan", "methane", LAVA, "Void Pump on Titan (LuV)"),                   // methane lakes
        body("miranda", "liquid_hydricsulfur", LAVA, "Void Pump on Miranda (LuV)"),   // its only fluid
        body("oberon", "carbonmonoxide", LAVA, "Void Pump on Oberon (LuV)"),          // its only fluid
        body("proteus", "deuterium", LAVA, "Void Pump on Proteus (ZPM)"),             // its only fluid
        body("triton", "nitrogen", LAVA, "Void Pump on Triton (ZPM)"),                // nitrogen geysers
        body("pluto", "fluorine", LAVA, "Void Pump on Pluto (UV)"),                   // the rare one of its four
        body("haumea", "oxygen", LAVA, "Void Pump on Pluto (UV)"),                    // water-ice crust; no list
        body("makemake", "hydrofluoricacid_gt5u", LAVA, "Void Pump on Makemake (UV)"), // its only fluid
        body("centauribb", "unknowwater", "molten.copper", "Void Pump on Barnarda C (UHV)"), // own molten copper
        body("tcetie", "liquid_extra_heavy_oil", LAVA, "Void Pump on T Ceti E (UHV)"),
        body("vega1", "unknowwater", LAVA, "Void Pump on Barnarda C (UHV)"),          // no list: alien water
        body("barnarda4", "liquidair", LAVA, "Void Pump on Barnarda E (UHV)"),        // its only fluid
        body("barnarda5", "liquidair", "molten.tin", "Void Pump on Barnarda E (UHV)"), // own molten tin
        // Amun-Ra worlds (UEV): no underground fluids at all; GT molten obsidian, the volcanic-glass stand-in.
        body("horus", "molten.obsidian", LAVA, "Fluid Extractor: obsidian"),
        body("anubis", "molten.obsidian", LAVA, "Fluid Extractor: obsidian"),
        body("maahes", "molten.obsidian", LAVA, "Fluid Extractor: obsidian"),
    };
    // spotless:on

    /** Rows per world, by provider and dimension id; asked from liquid updates on the client and the server thread. */
    private static final Map<Class<?>, Map<Integer, List<Row>>> IN_WORLD = new ConcurrentHashMap<>();

    private StoneGenTable() {}

    public static List<Row> rows() {
        List<Row> l = new ArrayList<>();
        for (Row r : ROWS) if (r.enabled()) l.add(r);
        return Collections.unmodifiableList(l);
    }

    public static Row row(String where) {
        for (Row r : ROWS) if (r.where.equals(where) && r.enabled()) return r;
        return null;
    }

    /** Rows this mod forms in the world of {@code w} (cached). */
    public static List<Row> inWorldRows(World w) {
        int id = w.provider.dimensionId;
        Map<Integer, List<Row>> known = IN_WORLD.computeIfAbsent(w.provider.getClass(), k -> new ConcurrentHashMap<>());
        List<Row> l = known.get(id);
        if (l == null) {
            l = new ArrayList<>();
            for (Row r : ROWS) if (r.formsInWorld() && r.enabled() && r.worksIn(w)) l.add(r);
            known.put(id, l);
        }
        return l;
    }

    /** The Stone Barrel row for a signature fluid poured into hot fluid {@code hot} in {@code w}, or null. */
    public static Row barrelRow(World w, Fluid hot, Fluid catalyst) {
        if (hot == null || catalyst == null) return null;
        for (Row r : ROWS) {
            // a pipe asks on every fill: the fluids rule out nearly every row, so they go first
            if (r.isCatalyst(catalyst) && r.hotFluid() == hot && r.enabled() && r.inBarrel() && r.worksIn(w)) return r;
        }
        return null;
    }

    /** A signature fluid of some barrel row (whatever the place): the barrel takes it into its mixing buffer. */
    public static boolean isBarrelCatalyst(Fluid f) {
        for (Row r : ROWS) if (r.barrel && r.enabled() && r.isCatalyst(f)) return true;
        return false;
    }

    /** Every fluid a row uses in the world, hot or signature, lava and water excluded: they need blocks + buckets. */
    public static Set<String> worldFluids() {
        Set<String> s = new LinkedHashSet<>();
        for (Row r : ROWS) {
            if (!r.inWorld) continue;
            if (!LAVA.equals(r.hot)) s.add(r.hot);
            for (String c : r.catalysts) if (!"water".equals(c)) s.add(LiquefiedGases.signature(c));
        }
        return s;
    }

    /** Every row, whatever the config. */
    public static Row[] allRows() {
        return ROWS.clone();
    }
}
