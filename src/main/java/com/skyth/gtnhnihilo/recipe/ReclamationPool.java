package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.item.ItemStack;

import com.skyth.gtnhnihilo.GTNHNihilo;

/**
 * Reclamation Bone Meal pool: one or two random things that would grow in the Overworld. The Overworld is
 * all plains, so the default pool holds every overworld plant the pack has; Biome Changer patches can get their own
 * pools later. Mod plants are found by registry scan (fruit saplings), so nothing is missed.
 */
public final class ReclamationPool {

    public static final class Entry {

        public final ItemStack stack;
        public final int weight;

        Entry(ItemStack stack, int weight) {
            this.stack = stack;
            this.weight = weight;
        }
    }

    /** Average items per use: one, plus a second half the time. */
    public static final float ITEMS_PER_USE = 1.5f;

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static int total;

    private ReclamationPool() {}

    public static List<Entry> entries() {
        return Collections.unmodifiableList(ENTRIES);
    }

    public static int totalWeight() {
        return total;
    }

    public static List<ItemStack> roll(Random rand) {
        return roll(rand, ENTRIES, total);
    }

    // ---- Twilight Forest pool: used on grass in the Twilight Forest. Its trees and plants only
    // generate there, and the void TF has none: saplings (sickly, canopy, mangrove, darkwood, rainbow oak). The magic
    // saplings (time, transformation, miner's,
    // sorting) stay in the Robust Oak's leaf dungeon, as in TF.
    private static final List<Entry> TWILIGHT = new ArrayList<>();
    private static int twilightTotal;

    public static List<Entry> twilightEntries() {
        return Collections.unmodifiableList(TWILIGHT);
    }

    /** True in the Twilight Forest (any dimension id: TF's own world provider). */
    public static boolean isTwilight(net.minecraft.world.World w) {
        return w != null && w.provider != null
            && w.provider.getClass()
                .getName()
                .startsWith("twilightforest.");
    }

    // ---- Planet pools: trees that only generate on a planet, which a void planet has none of. Keyed by the
    // planet's world provider class (prefix), so a pack without the mod just has no pool.
    public static final class PlanetPool {

        /** key: its NEI page; dim: the GT ore plugin's abbreviation of the planet; ground: its grass block. */
        public final String provider, name, key, dim, ground;
        final List<Entry> entries = new ArrayList<>();
        int total;

        PlanetPool(String provider, String name, String key, String dim, String ground) {
            this.provider = provider;
            this.name = name;
            this.key = key;
            this.dim = dim;
            this.ground = ground;
        }

        public List<Entry> entries() {
            return Collections.unmodifiableList(entries);
        }

        void add(String spec, int weight) {
            ItemStack s = Stacks.resolve(spec, 1);
            if (s == null) return;
            entries.add(new Entry(s, weight));
            total += weight;
        }
    }

    private static final List<PlanetPool> PLANETS = new ArrayList<>();

    public static List<PlanetPool> planetPools() {
        return Collections.unmodifiableList(PLANETS);
    }

    /** The planet pool of this world, or null. */
    public static PlanetPool planetPool(net.minecraft.world.World w) {
        if (w == null || w.provider == null) return null;
        String cls = w.provider.getClass()
            .getName();
        for (PlanetPool p : PLANETS) if (p.total > 0 && cls.startsWith(p.provider)) return p;
        return null;
    }

    /** The pool for where it is used: the Twilight Forest's or a planet's own, else the Overworld one. */
    public static List<ItemStack> roll(net.minecraft.world.World w, Random rand) {
        if (isTwilight(w) && twilightTotal > 0) return roll(rand, TWILIGHT, twilightTotal);
        PlanetPool p = planetPool(w);
        return p != null ? roll(rand, p.entries, p.total) : roll(rand);
    }

    private static List<ItemStack> roll(Random rand, List<Entry> pool, int sum) {
        List<ItemStack> out = new ArrayList<>();
        int n = rand.nextBoolean() ? 2 : 1;
        for (int i = 0; i < n && sum > 0; i++) {
            int r = rand.nextInt(sum);
            for (Entry e : pool) {
                r -= e.weight;
                if (r < 0) {
                    out.add(e.stack.copy());
                    break;
                }
            }
        }
        return out;
    }

    /** Overworld weights are this many times what they're written as, so a plant can be rarer than 1. */
    private static final int SCALE = 5;

    private static void add(String spec, int weight) {
        addRaw(spec, weight * SCALE);
    }

    private static void addRaw(String spec, int weight) {
        ItemStack s = Stacks.resolve(spec, 1);
        if (s != null) add(s, weight);
    }

    private static void add(ItemStack s, int weight) {
        for (Entry e : ENTRIES) if (Stacks.matches(e.stack, s)) return;
        ENTRIES.add(new Entry(s, weight));
        total += weight;
    }

    private static void metas(String name, int from, int to, int weight) {
        for (int m = from; m <= to; m++) add(name + "@" + m, weight);
    }

    public static void init() {
        ENTRIES.clear();
        total = 0;
        // Plants with no other source in a void plains world. Not here:
        // Pam's gardens (the Vending Machine sells Gardens lootbags), cane (CropsNH), carrot/potato/pumpkin/melon
        // (sluiced dirt), dandelion/poppy (plain bone meal on grass).
        // Left out: everything CropsNH breeds on crop sticks, straight or through its mutation pools, from crops a sky
        // world already has (dirt sieving gives potato, carrot, pumpkin, melon and cane) without a block under it:
        // spruce, birch, acacia, dark oak, jungle and rubber saplings, bamboo, cactus, cocoa, lily pads, vines, both
        // mushrooms, the small vanilla flowers but the poppy, Glowflower.
        addRaw("harvestcraft:pamcoconutSapling", 1); // the first coconut, rare: a fifth of a 1-weight plant
        // (paperbark: a jungle sapling and paper in a crafting grid)
        // biome-only vanilla plants
        metas("minecraft:double_plant", 0, 5, 1);
        add("minecraft:tallgrass@2", 2); // fern
        // Biomes O' Plenty flowers (Botanic Horizons, Glowflower, Deathbloom...)
        // (13 is the eyebulb, a Nether plant: the Nether pool; 14 and up aren't flowers)
        // (3 is the Glowflower: CropsNH)
        metas("BiomesOPlenty:flowers", 0, 2, 1);
        metas("BiomesOPlenty:flowers", 4, 9, 1);
        // (10 is the Waterlily: only on water; 11 the Enderlotus: the End; 12 the Bromeliad: sand and clay)
        metas("BiomesOPlenty:flowers2", 0, 1, 1);
        metas("BiomesOPlenty:flowers2", 3, 5, 1); // (2 is the burning blossom: Nether)
        metas("BiomesOPlenty:flowers2", 7, 8, 1); // (6 is Miner's Delight: only on stone)
        // Mod plants that only generate in the world
        metas("Natura:BerryBush", 0, 3, 2); // raspberry, blueberry, blackberry, maloberry: the metas a broken bush
                                            // drops
        // (Botania's flowers: Floral Fertilizer)
        // (Thaumcraft's plants: the Vending Machine sells Greatwood and Silverwood saplings and Vishroom, a
        // Silverwood grows Shimmerleaf, the LV Assembler makes Shimmerleaf and Cinderpearl from Glow Flower seeds)
        // Grass seeds are not here: in GTNH they come from hoeing grass (Hunger Overhaul), on any grass block. That
        // covers wheat, Natura barley/cotton and Witchery artichoke, belladonna, mandrake, snowbell, wolfsbane, garlic.
        // (Witchery's wormwood and mindrake: the Witchery Novice lootbag and the Spirit coin trade)
        GTNHNihilo.LOG.info("Reclamation pool: {} entries, total weight {}", ENTRIES.size(), total);

        TWILIGHT.clear();
        twilightTotal = 0;
        for (int m = 0; m <= 3; m++) twilight("TwilightForest:tile.TFSapling@" + m, 2); // sickly, canopy, mangrove,
                                                                                        // darkwood
        // (the Robust Twilight Oak: leaf-dungeon loot in TF, Herba infused seeds from Thaumic Tinkerer)
        twilight("TwilightForest:tile.TFSapling@9", 1); // Rainbow Oak
        // (torchberries and liveroot: CropsNH)
        GTNHNihilo.LOG.info("Reclamation Twilight pool: {} entries", TWILIGHT.size());

        initNether();
        initSoils();

        PLANETS.clear();
        PlanetPool barnarda = new PlanetPool(
            "galaxyspace.BarnardsSystem.planets.barnardaC.",
            "Barnarda C",
            "barnarda",
            "BC",
            "GalaxySpace:barnardaCgrass@0");
        barnarda.add("GalaxySpace:barnardaCsapling@0", 2); // its wood: Raw Radox
        barnarda.add("GalaxySpace:barnardaCgrass@0", 1); // its saplings only grow on Barnarda C grass or dirt
        PLANETS.add(barnarda);
        PlanetPool tcetie = new PlanetPool(
            "galaxyspace.TCetiSystem.planets.tcetiE.",
            "T Ceti E",
            "tcetie",
            "TE",
            "GalaxySpace:tcetieblocks@0");
        tcetie.add("GalaxySpace:tcetiedandelions@0", 2); // T Ceti E Seaweed: Seaweed Extract, Bio Medium, Pico Wafers
        tcetie.add("GalaxySpace:tcetieblocks@0", 1); // its surface block: GT's Seaweed and TCetiE bees need it
        PLANETS.add(tcetie);
        PlanetPool amunra = new PlanetPool(
            "de.katzenpapst.amunra.world.",
            "Amun-Ra's planets",
            "amunra",
            "Mh",
            "GalacticraftAmunRa:tile.methanegrass@0");
        amunra.add("GalacticraftAmunRa:tile.saplings@0", 1); // Virilig
        amunra.add("GalacticraftAmunRa:tile.saplings@1", 1); // Lumipod: Bright Lumipod Extract
        PLANETS.add(amunra);
    }

    // ---- Nether pool: used on netherrack or soul sand in the Nether. Plants that only grow there.
    private static final List<Entry> NETHER = new ArrayList<>();
    private static int netherTotal;

    public static List<Entry> netherEntries() {
        return Collections.unmodifiableList(NETHER);
    }

    public static List<ItemStack> rollNether(Random rand) {
        return roll(rand, NETHER, netherTotal);
    }

    private static void nether(String spec, int weight) {
        ItemStack s = Stacks.resolve(spec, 1);
        if (s == null) return;
        NETHER.add(new Entry(s, weight));
        netherTotal += weight;
    }

    private static void initNether() {
        NETHER.clear();
        netherTotal = 0;
        // (eyebulb and Natura's glowshrooms: CropsNH)
        nether("BiomesOPlenty:flowers2@2", 2); // burning blossom
        for (int m = 0; m <= 3; m++) nether("Natura:NetherBerryBush@" + m, 1);
        GTNHNihilo.LOG.info("Reclamation Nether pool: {} entries", NETHER.size());
    }

    private static void twilight(String spec, int weight) {
        ItemStack s = Stacks.resolve(spec, 1);
        if (s == null) return;
        TWILIGHT.add(new Entry(s, weight));
        twilightTotal += weight;
    }

    /**
     * Plants that only grow on one kind of block, from using it on that block in the Overworld: one plant per use, put
     * on the block used on.
     */
    public static final class SoilPool {

        public final String key;
        public final List<net.minecraft.block.Block> soils;
        public final List<Entry> entries = new ArrayList<>();
        int total;

        SoilPool(String key, net.minecraft.block.Block... soils) {
            this.key = key;
            this.soils = java.util.Arrays.asList(soils);
        }

        SoilPool add(String spec, int weight) {
            ItemStack st = Stacks.resolve(spec, 1);
            if (st != null) {
                entries.add(new Entry(st, weight));
                total += weight;
            }
            return this;
        }

        public ItemStack roll(Random rand) {
            int r = rand.nextInt(total);
            for (Entry e : entries) if ((r -= e.weight) < 0) return e.stack.copy();
            return entries.get(0).stack.copy();
        }
    }

    private static final List<SoilPool> SOIL_POOLS = new ArrayList<>();

    public static List<SoilPool> soilPools() {
        return Collections.unmodifiableList(SOIL_POOLS);
    }

    /** The pool for using it on this block in the Overworld, or null. */
    public static SoilPool soilPool(net.minecraft.block.Block b) {
        for (SoilPool p : SOIL_POOLS) if (p.soils.contains(b)) return p;
        return null;
    }

    private static void initSoils() {
        SOIL_POOLS.clear();
        // sand: desert plants (cactus is bred on crop sticks)
        SoilPool sand = new SoilPool("sand", net.minecraft.init.Blocks.sand).add("minecraft:deadbush", 2)
            .add("BiomesOPlenty:plants@0", 1) // dead grass
            .add("BiomesOPlenty:plants@2", 1) // desert sprouts
            .add("BiomesOPlenty:plants@3", 1) // dune grass
            .add("BiomesOPlenty:plants@12", 1) // tiny cactus
            .add("BiomesOPlenty:flowers@12", 1); // bromeliad
        // stone: Miner's Delight
        SoilPool stone = new SoilPool("stone", net.minecraft.init.Blocks.stone).add("BiomesOPlenty:flowers2@6", 1);
        for (SoilPool p : new SoilPool[] { sand, stone }) if (!p.entries.isEmpty()) SOIL_POOLS.add(p);
    }

    /** For NEI: expected count of this entry per use (capped at 1). */
    public static float chance(Entry e) {
        for (SoilPool p : SOIL_POOLS) if (p.entries.contains(e)) return (float) e.weight / p.total;
        int sum = TWILIGHT.contains(e) ? twilightTotal : NETHER.contains(e) ? netherTotal : total;
        for (PlanetPool p : PLANETS) if (p.entries.contains(e)) sum = p.total;
        return sum == 0 ? 0 : Math.min(1f, ITEMS_PER_USE * e.weight / sum);
    }
}
