package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.skyth.gtnhnihilo.GTNHNihilo;

/**
 * What Reclamation Bone Meal grows: one or two random plants of the place it is used in. The Overworld is all plains,
 * so its pool holds the overworld plants the pack has no other source for; the Twilight Forest, the Nether and some
 * planets have their own.
 */
public final class ReclamationPool {

    public static final class Entry {

        public final ItemStack stack;
        final int weight;

        Entry(ItemStack stack, int weight) {
            this.stack = stack;
            this.weight = weight;
        }
    }

    /** A weighted list of plants. */
    public static class Pool {

        private final List<Entry> entries = new ArrayList<>();
        private int total;

        Pool() {}

        public List<Entry> entries() {
            return Collections.unmodifiableList(entries);
        }

        void add(String spec, int weight) {
            ItemStack s = Stacks.resolve(spec, 1);
            if (s == null) return;
            entries.add(new Entry(s, weight));
            total += weight;
        }

        void metas(String name, int from, int to, int weight) {
            for (int m = from; m <= to; m++) add(name + "@" + m, weight);
        }

        void clear() {
            entries.clear();
            total = 0;
        }

        /** One plant; the pool must not be empty. */
        ItemStack pick(Random rand) {
            int r = rand.nextInt(total);
            for (Entry e : entries) if ((r -= e.weight) < 0) return e.stack.copy();
            throw new IllegalStateException();
        }

        /** The plants of one use: one, plus a second half the time. None if no mod has a plant for this pool. */
        List<ItemStack> use(Random rand) {
            List<ItemStack> out = new ArrayList<>();
            if (total == 0) return out;
            int n = rand.nextBoolean() ? 2 : 1;
            for (int i = 0; i < n; i++) out.add(pick(rand));
            return out;
        }

        /** For NEI: expected count of this entry per use (capped at 1). */
        float chance(Entry e) {
            return Math.min(1f, ITEMS_PER_USE * e.weight / total);
        }
    }

    /**
     * Trees that only generate on a planet, which a void planet has none of. Keyed by the planet's world provider class
     * (prefix), so a pack without the mod just has no pool.
     */
    public static final class PlanetPool extends Pool {

        final String provider;
        /** key: its NEI page; dim: the GT ore plugin's abbreviation of the planet; ground: its grass block. */
        final String key, dim, ground;

        PlanetPool(String provider, String key, String dim, String ground) {
            this.provider = provider;
            this.key = key;
            this.dim = dim;
            this.ground = ground;
        }
    }

    /**
     * Plants that only grow on one kind of block, from using it on that block in the Overworld: one plant per use, put
     * on the block used on.
     */
    public static final class SoilPool extends Pool {

        public final String key;
        public final List<Block> soils;

        SoilPool(String key, Block... soils) {
            this.key = key;
            this.soils = Arrays.asList(soils);
        }

        public ItemStack roll(Random rand) {
            return pick(rand);
        }

        @Override
        float chance(Entry e) {
            return (float) e.weight / super.total;
        }
    }

    /** Average items per use: one, plus a second half the time. */
    private static final float ITEMS_PER_USE = 1.5f;
    /** Overworld weights are this many times what they're written as, so a plant can be rarer than 1. */
    private static final int SCALE = 5;

    static final Pool OVERWORLD = new Pool(), TWILIGHT = new Pool(), NETHER = new Pool();
    private static final List<PlanetPool> PLANETS = new ArrayList<>();
    private static final List<SoilPool> SOIL_POOLS = new ArrayList<>();

    private ReclamationPool() {}

    public static List<Entry> entries() {
        return OVERWORLD.entries();
    }

    public static List<Entry> netherEntries() {
        return NETHER.entries();
    }

    public static List<PlanetPool> planetPools() {
        return Collections.unmodifiableList(PLANETS);
    }

    public static List<SoilPool> soilPools() {
        return Collections.unmodifiableList(SOIL_POOLS);
    }

    /** Every pool there is. */
    static List<Pool> all() {
        List<Pool> l = new ArrayList<>(Arrays.asList(OVERWORLD, TWILIGHT, NETHER));
        l.addAll(SOIL_POOLS);
        l.addAll(PLANETS);
        return l;
    }

    /** True in the Twilight Forest (any dimension id: TF's own world provider). */
    public static boolean isTwilight(World w) {
        return w.provider.getClass()
            .getName()
            .startsWith("twilightforest.");
    }

    /** The planet pool of this world, or null. */
    public static PlanetPool planetPool(World w) {
        String cls = w.provider.getClass()
            .getName();
        for (PlanetPool p : PLANETS) if (cls.startsWith(p.provider)) return p;
        return null;
    }

    /** The pool for using it on this block in the Overworld, or null. */
    public static SoilPool soilPool(Block b) {
        for (SoilPool p : SOIL_POOLS) if (p.soils.contains(b)) return p;
        return null;
    }

    /** One use on grass: from the Twilight Forest's or a planet's own pool there, else the Overworld one. */
    public static List<ItemStack> roll(World w, Random rand) {
        Pool p = isTwilight(w) && !TWILIGHT.entries.isEmpty() ? TWILIGHT : planetPool(w);
        return (p != null ? p : OVERWORLD).use(rand);
    }

    /** One use on netherrack or soul sand in the Nether. */
    public static List<ItemStack> rollNether(Random rand) {
        return NETHER.use(rand);
    }

    public static void init() {
        initOverworld();

        // Twilight Forest: its trees and plants only generate there, and the void TF has none. The magic saplings
        // (time, transformation, miner's, sorting) stay in the Robust Oak's leaf dungeon, as in TF; the Robust Twilight
        // Oak is
        // leaf-dungeon loot in TF, Herba infused seeds from Thaumic Tinkerer; torchberries and liveroot: CropsNH.
        TWILIGHT.clear();
        TWILIGHT.metas("TwilightForest:tile.TFSapling", 0, 3, 2); // sickly, canopy, mangrove, darkwood
        TWILIGHT.add("TwilightForest:tile.TFSapling@9", 1); // Rainbow Oak

        // Nether: plants that only grow there (eyebulb and Natura's glowshrooms: CropsNH)
        NETHER.clear();
        NETHER.add("BiomesOPlenty:flowers2@2", 2); // burning blossom
        NETHER.metas("Natura:NetherBerryBush", 0, 3, 1);

        initSoils();
        initPlanets();
        GTNHNihilo.LOG.info(
            "Reclamation pools: {} Overworld entries (total weight {}), {} Twilight, {} Nether",
            OVERWORLD.entries.size(),
            OVERWORLD.total,
            TWILIGHT.entries.size(),
            NETHER.entries.size());
    }

    private static void initOverworld() {
        Pool p = OVERWORLD;
        p.clear();
        // Plants with no other source in a void plains world. Not here:
        // Pam's gardens (the Vending Machine sells Gardens lootbags), cane (CropsNH), carrot/potato/pumpkin/melon
        // (sluiced dirt), dandelion/poppy (plain bone meal on grass).
        // Left out: everything CropsNH breeds on crop sticks, straight or through its mutation pools, from crops a sky
        // world already has (dirt sieving gives potato, carrot, pumpkin, melon and cane) without a block under it:
        // spruce, birch, acacia, dark oak, jungle and rubber saplings, bamboo, cactus, cocoa, lily pads, vines, both
        // mushrooms, the small vanilla flowers but the poppy, Glowflower.
        p.add("harvestcraft:pamcoconutSapling", 1); // the first coconut, rare: a fifth of a 1-weight plant
        // (paperbark: a jungle sapling and paper in a crafting grid)
        // biome-only vanilla plants
        p.metas("minecraft:double_plant", 0, 5, SCALE);
        p.add("minecraft:tallgrass@2", 2 * SCALE); // fern
        // Biomes O' Plenty flowers (Botanic Horizons, Glowflower, Deathbloom...). Not: 3 the Glowflower (CropsNH), 10
        // the Waterlily (only on water), 11 the Enderlotus (the End), 12 the Bromeliad (sand and clay), 13 the eyebulb
        // (the Nether); 14 and up aren't flowers
        p.metas("BiomesOPlenty:flowers", 0, 2, SCALE);
        p.metas("BiomesOPlenty:flowers", 4, 9, SCALE);
        // not: 2 the burning blossom (the Nether), 6 Miner's Delight (only on stone)
        p.metas("BiomesOPlenty:flowers2", 0, 1, SCALE);
        p.metas("BiomesOPlenty:flowers2", 3, 5, SCALE);
        p.metas("BiomesOPlenty:flowers2", 7, 8, SCALE);
        // raspberry, blueberry, blackberry, maloberry: the metas a broken bush drops
        p.metas("Natura:BerryBush", 0, 3, 2 * SCALE);
        p.add("gtnhnihilo:cotton_bush", 2 * SCALE);
        // (Botania's flowers: Floral Fertilizer)
        // (Thaumcraft's plants: the Vending Machine sells Greatwood and Silverwood saplings and Vishroom, a
        // Silverwood grows Shimmerleaf, the LV Assembler makes Shimmerleaf and Cinderpearl from Glow Flower seeds)
        // Grass seeds are not here: in GTNH they come from hoeing grass (Hunger Overhaul), on any grass block. That
        // covers wheat, Natura barley/cotton and Witchery artichoke, belladonna, mandrake, snowbell, wolfsbane, garlic.
        // (Witchery's wormwood and mindrake: the Witchery Novice lootbag and the Spirit coin trade)
    }

    private static void initSoils() {
        SOIL_POOLS.clear();
        // desert plants (cactus is bred on crop sticks)
        SoilPool sand = new SoilPool("sand", Blocks.sand);
        sand.add("minecraft:deadbush", 2);
        sand.add("BiomesOPlenty:plants@0", 1); // dead grass
        sand.metas("BiomesOPlenty:plants", 2, 3, 1); // desert sprouts, dune grass
        sand.add("BiomesOPlenty:plants@12", 1); // tiny cactus
        sand.add("BiomesOPlenty:flowers@12", 1); // bromeliad
        SOIL_POOLS.add(sand);
        SoilPool stone = new SoilPool("stone", Blocks.stone);
        stone.add("BiomesOPlenty:flowers2@6", 1); // Miner's Delight
        if (!stone.entries()
            .isEmpty()) SOIL_POOLS.add(stone);
    }

    private static void initPlanets() {
        PLANETS.clear();
        PlanetPool barnarda = new PlanetPool(
            "galaxyspace.BarnardsSystem.planets.barnardaC.",
            "barnarda",
            "BC",
            "GalaxySpace:barnardaCgrass@0");
        barnarda.metas("GalaxySpace:barnardaCsapling", 0, 1, 2); // its wood: Raw Radox
        barnarda.add("GalaxySpace:barnardaCgrass@0", 1); // its saplings only grow on Barnarda C grass or dirt
        PlanetPool tcetie = new PlanetPool(
            "galaxyspace.TCetiSystem.planets.tcetiE.",
            "tcetie",
            "TE",
            "GalaxySpace:tcetieblocks@0");
        tcetie.add("GalaxySpace:tcetiedandelions@0", 2); // T Ceti E Seaweed: Seaweed Extract, Bio Medium, Pico Wafers
        tcetie.add("GalaxySpace:tcetieblocks@0", 1); // its surface block: GT's Seaweed and TCetiE bees need it
        PlanetPool amunra = new PlanetPool(
            "de.katzenpapst.amunra.world.",
            "amunra",
            "Mh",
            "GalacticraftAmunRa:tile.baseGrass@0");
        amunra.metas("GalacticraftAmunRa:tile.saplings", 0, 1, 1); // Virilig, Lumipod (Bright Lumipod Extract)
        amunra.add("GalacticraftAmunRa:tile.baseGrass@0", 1); // Redgrass: the Maahes planet block
        for (PlanetPool p : Arrays.asList(barnarda, tcetie, amunra)) if (!p.entries()
            .isEmpty()) PLANETS.add(p);
    }
}
