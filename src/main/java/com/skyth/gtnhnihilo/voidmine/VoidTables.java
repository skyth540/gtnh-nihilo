package com.skyth.gtnhnihilo.voidmine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

import com.skyth.gtnhnihilo.GTNHNihilo;

import bwcrossmod.galacticgreg.VoidMinerUtility;
import galacticgreg.api.ModDimensionDef;
import galacticgreg.api.enums.DimensionDef;
import gregtech.GTMod;
import gregtech.api.objects.GTUODimension;
import gregtech.api.objects.GTUOFluid;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;
import gtneioreplugin.util.DimensionHelper;

/**
 * The data behind the void machines. Nothing here is our own table: every pool is the one GTNH already keeps.
 * <ul>
 * <li>Ores: GT's Void Miner drop maps ({@link VoidMinerUtility#dropMapsByDimName}), i.e. the dimension's real GT veins
 * and weights. Ore blocks are handed out as GT Raw Ore, the item mining the ore gives (same as the sluice).</li>
 * <li>Fluids: GT's underground fluid list ({@code GTMod.proxy.mUndergroundOil}, config/GregTech/UndergroundFluids.cfg),
 * the same per-dimension list the Fluid Drilling Rig reads.</li>
 * <li>Rocket tier of a dimension: the GT ore NEI plugin's tier ({@link DimensionHelper}), the one NEI shows on every
 * vein page.</li>
 * </ul>
 * Tier rule ("only what GTNH allows at that tier"): a dimension of rocket tier T needs a machine of voltage
 * {@link #arrivalVoltage(int)} (T0 LV, T1 Moon HV, T2 Mars EV, T3 and T4 IV: the tier GTNH reaches it at). Our ore
 * machines stop at rocket tier {@link #MAX_ORE_ROCKET_TIER} (T5, LuV: GT's Void Miner is a ZPM machine, so the T5
 * bodies would otherwise have nothing to mine until then).
 */
public final class VoidTables {

    /**
     * Highest rocket tier our ore machines work in: T3 (Asteroids, Ceres, Jupiter's moons, Ross128b), T4 (Io, Venus,
     * Mercury) and T5 (Saturn's and Uranus's moons, Ross128ba: LuV), where GTNH players still mine by hand. GT's Void
     * Miner needs ZPM parts, so it takes over from T6.
     */
    public static final int MAX_ORE_ROCKET_TIER = 5;

    /**
     * True if our ore machines (and the crushed stone pools) serve this table: rocket tier up to
     * {@link #MAX_ORE_ROCKET_TIER}, or an asteroid belt, which GT's Void Miner can't mine at any tier.
     */
    public static boolean ours(OreTable t) {
        return t != null && (t.rocketTier <= MAX_ORE_ROCKET_TIER || t.belt);
    }

    private VoidTables() {}

    /**
     * GT voltage tier needed to work in a dimension of rocket tier 0..9: the tier of the GTNH quest chapter that goes
     * there (T0 LV, T1 HV, T2 EV, T3 IV, T4 IV, T5 LuV, T6 ZPM, T7 UV, T8 UHV, T9 UEV).
     */
    private static final int[] ARRIVAL_VOLTAGE = { 1, 3, 4, 5, 5, 6, 7, 8, 9, 10 };

    public static int arrivalVoltage(int rocketTier) {
        return ARRIVAL_VOLTAGE[Math.max(0, Math.min(rocketTier, ARRIVAL_VOLTAGE.length - 1))];
    }

    // ---------------------------------------------------------------- dimensions

    /** galacticgreg dimension name -> rocket tier; filled in {@link #init()}. */
    private static final Map<String, Integer> ROCKET_TIER = new HashMap<>();
    /** galacticgreg dimension name -> NEI dimension icon block (GT ore plugin). */
    private static final Map<String, Block> DISPLAY = new HashMap<>();
    /** galacticgreg dimension name -> its ore table (Raw Ore), in NEI order. */
    private static final Map<String, OreTable> ORES = new LinkedHashMap<>();

    /** The GT ore plugin's icon of a galacticgreg dimension (any case), or null. */
    public static ItemStack display(String dimName) {
        for (Map.Entry<String, Block> e : DISPLAY.entrySet()) if (e.getKey()
            .equalsIgnoreCase(dimName)) return new ItemStack(e.getValue());
        return null;
    }

    public static final class OreTable {

        public final String dimName;
        public final int rocketTier;
        public final Block display;
        /** An asteroid belt (Asteroids, Kuiper Belt, Mehen Belt): GT's Void Miner skips it, our table fills in. */
        public boolean belt;
        public final List<ItemStack> stacks = new ArrayList<>();
        public final List<Float> weights = new ArrayList<>();
        private float[] cumulative;
        private float total;

        OreTable(String dimName, int rocketTier, Block display) {
            this.dimName = dimName;
            this.rocketTier = rocketTier;
            this.display = display;
        }

        void add(ItemStack s, float w) {
            if (s == null || w <= 0) return;
            for (int i = 0; i < stacks.size(); i++) {
                if (GTUtility.areStacksEqual(stacks.get(i), s)) {
                    weights.set(i, weights.get(i) + w);
                    return;
                }
            }
            stacks.add(s);
            weights.add(w);
        }

        void bake() {
            // biggest first, like GT's Void Miner page
            List<Integer> idx = new ArrayList<>();
            for (int i = 0; i < stacks.size(); i++) idx.add(i);
            idx.sort((a, b) -> Float.compare(weights.get(b), weights.get(a)));
            List<ItemStack> s2 = new ArrayList<>();
            List<Float> w2 = new ArrayList<>();
            for (int i : idx) {
                s2.add(stacks.get(i));
                w2.add(weights.get(i));
            }
            stacks.clear();
            stacks.addAll(s2);
            weights.clear();
            weights.addAll(w2);
            cumulative = new float[weights.size()];
            total = 0;
            for (int i = 0; i < cumulative.length; i++) cumulative[i] = total += weights.get(i);
        }

        public float chance(int i) {
            return total <= 0 ? 0 : weights.get(i) / total;
        }

        public boolean isEmpty() {
            return stacks.isEmpty();
        }

        /** One weighted roll: a single Raw Ore (or the ore block if the material has no raw ore). */
        public ItemStack roll(Random r) {
            float x = r.nextFloat() * total;
            for (int i = 0; i < cumulative.length; i++) if (x < cumulative[i]) return stacks.get(i)
                .copy();
            return stacks.get(stacks.size() - 1)
                .copy();
        }
    }

    /**
     * After bartworks built the Void Miner drop maps (its loadComplete): read rocket tiers and ore tables. Safe to call
     * twice.
     */
    public static void init() {
        ROCKET_TIER.clear();
        DISPLAY.clear();
        ORES.clear();
        for (DimensionHelper.Dimension d : DimensionHelper.getAllDim()) {
            ModDimensionDef def = DimensionDef.getDefByName(d.internalName());
            if (def == null) continue;
            int tier = parseTier(d.tierKey());
            ROCKET_TIER.putIfAbsent(def.getDimensionName(), tier);
            Block b = gtneioreplugin.plugin.block.ModBlocks.getBlock(d.abbr());
            if (b != null) DISPLAY.putIfAbsent(def.getDimensionName(), b);
        }
        for (Map.Entry<String, Integer> e : ROCKET_TIER.entrySet()) {
            String name = e.getKey();
            OreTable t = new OreTable(name, e.getValue(), DISPLAY.get(name));
            addDrops(t, VoidMinerUtility.dropMapsByDimName.get(name));
            addDrops(t, VoidMinerUtility.extraDropsByDimName.get(name));
            if (t.isEmpty()) addBeltDrops(t);
            if (t.isEmpty()) continue;
            t.bake();
            ORES.put(name, t);
        }
        GTNHNihilo.LOG.info(
            "Void machines: {} dimensions with a rocket tier, {} with an ore table",
            ROCKET_TIER.size(),
            ORES.size());
    }

    /**
     * GT turns void mining off for the asteroid belts, so its Void Miner builds no table for them, though their veins
     * and small ores are in GT's lists (they fill the asteroids of a normal world). Same weights as GT's own maps:
     * primary and secondary at the vein weight, in-between and sporadic at an eighth, small ores at their amount.
     */
    private static void addBeltDrops(OreTable t) {
        ModDimensionDef def = DimensionDef.getDefByName(t.dimName);
        if (def == null || def.canBeVoidMined()) return;
        for (gregtech.common.WorldgenGTOreLayer l : gregtech.common.WorldgenGTOreLayer.sList) {
            if (!l.mEnabled || !l.getAllowedDimensions()
                .contains(t.dimName)) continue;
            beltDrop(t, l.mPrimary, l.mWeight);
            beltDrop(t, l.mSecondary, l.mWeight);
            beltDrop(t, l.mBetween, l.mWeight / 8f);
            beltDrop(t, l.mSporadic, l.mWeight / 8f);
        }
        for (gregtech.common.WorldgenGTOreSmallPieces l : gregtech.common.WorldgenGTOreSmallPieces.sList) {
            if (!l.mEnabled || !l.getAllowedDimensions()
                .contains(t.dimName)) continue;
            beltDrop(t, l.getMaterial(), l.mAmount);
        }
        t.belt = !t.isEmpty();
    }

    private static void beltDrop(OreTable t, gregtech.api.interfaces.IOreMaterial m, float w) {
        if (m == null) return;
        ItemStack raw;
        try {
            raw = m.getPart(gregtech.api.enums.OrePrefixes.rawOre, 1);
            if (raw == null) raw = m.getPart(gregtech.api.enums.OrePrefixes.ore, 1);
        } catch (RuntimeException e) {
            return; // a material with no ore form: nothing to add
        }
        if (raw != null) t.add(raw.copy(), w);
    }

    private static int parseTier(String key) {
        if (key == null) return 99;
        int i = key.length();
        while (i > 0 && Character.isDigit(key.charAt(i - 1))) i--;
        try {
            return Integer.parseInt(key.substring(i));
        } catch (NumberFormatException e) {
            return 99;
        }
    }

    private static void addDrops(OreTable t, VoidMinerUtility.DropMap map) {
        if (map == null) return;
        for (Map.Entry<GTUtility.ItemId, Float> e : map.getInternalMap()
            .entrySet()) {
            ItemStack ore = e.getKey()
                .getItemStack();
            t.add(rawOre(ore), e.getValue());
        }
    }

    /**
     * GT ore block -> the Raw Ore item mining it gives ("oreIron" -> "rawOreIron"); the block itself otherwise. GT's
     * ore blocks in planet stones carry no ore dictionary name, so GT's ore manager is asked first.
     */
    public static ItemStack rawOre(ItemStack ore) {
        if (ore == null || ore.getItem() == null) return null;
        try {
            gregtech.api.interfaces.IOreMaterial m = gregtech.common.ores.OreManager.getMaterial(ore);
            ItemStack raw = m == null ? null : m.getPart(gregtech.api.enums.OrePrefixes.rawOre, 1);
            if (raw != null) return raw.copy();
        } catch (Throwable ignored) {}
        for (int id : OreDictionary.getOreIDs(ore)) {
            String name = OreDictionary.getOreName(id);
            if (!name.startsWith("ore") || name.length() < 4 || !Character.isUpperCase(name.charAt(3))) continue;
            ItemStack raw = GTOreDictUnificator.get("rawOre" + name.substring(3), null, 1, false, false);
            if (raw != null) return raw.copy();
        }
        ItemStack s = ore.copy();
        s.stackSize = 1;
        return s;
    }

    /** All ore tables, in a stable order (for NEI and the self-test). */
    public static List<OreTable> oreTables() {
        return Collections.unmodifiableList(new ArrayList<>(ORES.values()));
    }

    public static String dimName(World w) {
        ModDimensionDef def = w == null ? null : DimensionDef.getDefForWorld(w);
        return def == null ? null : def.getDimensionName();
    }

    /** Rocket tier of the world the machine stands in; 0 if GT doesn't know it (a home-made dimension). */
    public static int rocketTier(World w) {
        String n = dimName(w);
        Integer t = n == null ? null : ROCKET_TIER.get(n);
        return t == null ? 0 : t;
    }

    /** The ore table of the world, or null if GT has none for it. */
    public static OreTable oreTable(World w) {
        String n = dimName(w);
        return n == null ? null : ORES.get(n);
    }

    // ---------------------------------------------------------------- fluids (Void Pump)

    /** GT's underground fluid list for a world (null if it has none). */
    public static GTUODimension uoDimension(World w) {
        if (w == null || GTMod.proxy == null || GTMod.proxy.mUndergroundOil == null) return null;
        return GTMod.proxy.mUndergroundOil.GetDimension(w.provider.dimensionId);
    }

    /** The fluids of one dimension, sorted by registry name; circuit N picks entry N-1. */
    public static List<GTUOFluid> pumpFluids(GTUODimension dim) {
        List<GTUOFluid> l = new ArrayList<>();
        if (dim == null) return l;
        List<String> keys = new ArrayList<>(
            dim.getFluids()
                .keySet());
        Collections.sort(keys);
        for (String k : keys) {
            GTUOFluid f = dim.getFluids()
                .get(k);
            if (f != null && f.getFluid() != null) l.add(f);
        }
        // our own supplements go after GT's fluids, so GT's circuit numbers never move
        if (com.skyth.gtnhnihilo.Config.voidPumpExtraFluids) {
            List<GTUOFluid> extra = SUPPLEMENTS.get(norm(dim.Dimension));
            if (extra != null) for (GTUOFluid f : extra) {
                if (f.getFluid() != null && !dim.getFluids()
                    .containsKey(f.Registry)) l.add(f);
            }
        }
        return l;
    }

    /**
     * Fluids the Void Pump finds that GT's underground list (a user config the mod can't ship) lacks, keyed by the
     * list's dimension string. Bacterial Sludge on Mars: GTNH's quests send you to Mars for it (DECISIONS #11).
     */
    private static final Map<String, List<GTUOFluid>> SUPPLEMENTS = new HashMap<>();

    static {
        // GT's own Mars entries: salt water and chlorobenzene, 0-400 L; sludge is the rarer one
        SUPPLEMENTS.computeIfAbsent("mars", k -> new ArrayList<>())
            .add(supplement("bacterialsludge", 0, 200));
    }

    private static GTUOFluid supplement(String registry, int min, int max) {
        GTUOFluid f = new GTUOFluid(new net.minecraftforge.common.config.ConfigCategory(registry));
        f.Registry = registry;
        f.MinAmount = min;
        f.MaxAmount = max;
        f.Chance = 50;
        return f;
    }

    /** Our supplements for one underground-fluid dimension string ("Mars"); for the self-test. */
    public static List<GTUOFluid> supplements(String uoDimension) {
        List<GTUOFluid> l = SUPPLEMENTS.get(norm(uoDimension));
        return l == null ? Collections.emptyList() : Collections.unmodifiableList(l);
    }

    /** Litres per second at the dimension's own voltage: the middle of GT's per-chunk range, never running dry. */
    public static int pumpAmount(GTUOFluid f) {
        return Math.max(1, (f.MinAmount + f.MaxAmount) / 2);
    }

    /** Every dimension GT's underground fluid list knows, keyed by its config name. */
    public static Map<String, GTUODimension> uoDimensions() {
        Map<String, GTUODimension> m = new LinkedHashMap<>();
        if (GTMod.proxy == null || GTMod.proxy.mUndergroundOil == null) return m;
        m.putAll(GTMod.proxy.mUndergroundOil.getDimensionList());
        return m;
    }

    /**
     * Rocket tier of an underground-fluid dimension by its config name/dimension string ("0", "Moon", "BarnardaC"):
     * matched against the galacticgreg names case-insensitively; unknown -> 0.
     */
    public static int rocketTierOfUO(String key, GTUODimension dim) {
        if ("0".equals(dim.Dimension) || "-1".equals(dim.Dimension) || "1".equals(dim.Dimension)) return 0;
        String a = norm(dim.Dimension), b = norm(key);
        for (Map.Entry<String, Integer> e : ROCKET_TIER.entrySet()) {
            String n = norm(e.getKey());
            if (n.equals(a) || n.equals(b)) return e.getValue();
        }
        for (Map.Entry<String, Integer> e : ROCKET_TIER.entrySet()) {
            String n = norm(e.getKey());
            if (n.length() >= 4 && (a.length() >= 4 && (a.contains(n) || n.contains(a))
                || b.length() >= 4 && (b.contains(n) || n.contains(b)))) return e.getValue();
        }
        return 0;
    }

    private static String norm(String s) {
        return s == null ? ""
            : s.toLowerCase()
                .replaceAll("[^a-z0-9]", "");
    }
}
