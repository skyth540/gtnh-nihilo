package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.content.ItemMesh;

import gregtech.GTMod;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.IOreMaterial;
import gregtech.common.GTProxy;
import gregtech.common.WorldgenGTOreLayer;
import gregtech.common.WorldgenGTOreSmallPieces;

/**
 * Sluice ore pools built from GregTech's own worldgen, one dimension at a time: the veins GT generates there give Raw
 * Ores and the small ores give Purified Ore (a small ore drops crushed ore; washing it purifies it).
 * <ul>
 * <li>Each vein is split the way GT fills it ({@link WorldgenGTOreLayer#getOre}): primary, secondary and in-between
 * 2/7 each, sporadic 1/7, at the vein's weight. Small ores count at their amount per chunk against 2.25 x the vein
 * weight, the proportion GT's Void Miner uses.</li>
 * <li>An ore needs the mesh of the pickaxe level that mines it ({@link #meshFor}); a small ore is one level lower, as
 * in GT.</li>
 * <li>The chances add up to the pool's yield, split by those weights.</li>
 * </ul>
 */
public final class WorldgenPools {

    /** Vein weight to the Void Miner's scale: primary + secondary + in-between/8 + sporadic/8 = 2.25. */
    private static final float VEIN_SCALE = 2.25f;

    private WorldgenPools() {}

    /** One drop before scaling: its item, raw weight and mesh. */
    public static final class Entry {

        public final ItemStack stack;
        public float weight;
        public final int mesh;
        /** GT's internal material name ("Chalcopyrite"). */
        public final String material;

        Entry(ItemStack stack, float weight, int mesh, String material) {
            this.stack = stack;
            this.weight = weight;
            this.mesh = mesh;
            this.material = material;
        }
    }

    private static boolean sameDim(String a, String b) {
        return a.replace(" ", "")
            .equalsIgnoreCase(b.replace(" ", ""));
    }

    /** GT generates this vein in the dimension (GT's worldgen name: "Overworld", "moon"). */
    public static boolean inDim(WorldgenGTOreLayer v, String dim) {
        return v.mEnabled && allowed(v.getAllowedDimensions(), dim);
    }

    /** The vein's materials: primary, secondary, in-between, sporadic (any may be null). */
    static IOreMaterial[] materials(WorldgenGTOreLayer v) {
        return new IOreMaterial[] { v.mPrimary, v.mSecondary, v.mBetween, v.mSporadic };
    }

    /** The material's Raw Ore, or null. */
    public static ItemStack rawOre(IOreMaterial m) {
        return m == null ? null : part(m, OrePrefixes.rawOre);
    }

    private static boolean allowed(Set<String> dims, String dim) {
        if (dims == null) return false;
        for (String d : dims) if (sameDim(d, dim)) return true;
        return false;
    }

    /**
     * The weighted drops of one dimension's veins (those the filter takes) and, if wanted, its small ores.
     *
     * @param minMesh the pool's own first mesh (a planet's voltage); no ore asks for less
     */
    public static List<Entry> entries(String dim, Predicate<WorldgenGTOreLayer> veins, boolean smallOres, int minMesh) {
        Map<String, Entry> out = new LinkedHashMap<>();
        for (WorldgenGTOreLayer v : WorldgenGTOreLayer.sList) {
            if (!inDim(v, dim) || !veins.test(v)) continue;
            float w = v.mWeight * VEIN_SCALE;
            vein(out, v.mPrimary, w * 2 / 7f, minMesh);
            vein(out, v.mSecondary, w * 2 / 7f, minMesh);
            vein(out, v.mBetween, w * 2 / 7f, minMesh);
            vein(out, v.mSporadic, w / 7f, minMesh);
        }
        if (smallOres) for (WorldgenGTOreSmallPieces s : WorldgenGTOreSmallPieces.sList) {
            if (!s.mEnabled || !allowed(s.getAllowedDimensions(), dim)) continue;
            IOreMaterial m = s.getMaterial();
            ItemStack p = part(m, OrePrefixes.crushedPurified, OrePrefixes.crushed, OrePrefixes.dustImpure);
            if (p == null) continue;
            add(
                out,
                "small:" + m.getInternalName(),
                p,
                s.mAmount,
                Math.max(minMesh, meshFor(level(m) - 1)),
                m.getInternalName());
        }
        return new ArrayList<>(out.values());
    }

    private static void vein(Map<String, Entry> out, IOreMaterial m, float w, int minMesh) {
        ItemStack raw = rawOre(m);
        if (raw == null) return;
        add(out, "vein:" + m.getInternalName(), raw, w, Math.max(minMesh, meshFor(level(m))), m.getInternalName());
    }

    private static void add(Map<String, Entry> out, String key, ItemStack s, float w, int mesh, String material) {
        Entry e = out.get(key);
        if (e != null) e.weight += w;
        else out.put(key, new Entry(s.copy(), w, mesh, material));
    }

    private static ItemStack part(IOreMaterial m, OrePrefixes... prefixes) {
        for (OrePrefixes p : prefixes) {
            try {
                ItemStack s = m.getPart(p, 1);
                if (s != null && s.getItem() != null) return s;
            } catch (Throwable ignored) {}
        }
        return null;
    }

    /**
     * The pickaxe level GT's ore block of this material needs: GT's harvest level table (GregTech.cfg, which GTNH
     * changes), else the material's tool quality, like {@code GTBlockOre.getHarvestLevel}.
     */
    public static int level(IOreMaterial m) {
        try {
            Materials g = m.getGTMaterial();
            if (g != null && g != Materials._NULL) {
                GTProxy proxy = GTMod.proxy;
                int l = proxy.mChangeHarvestLevels && g.mMetaItemSubID >= 0
                    && g.mMetaItemSubID < proxy.mHarvestLevel.length ? proxy.mHarvestLevel[g.mMetaItemSubID]
                        : g.mToolQuality;
                return Math.max(0, Math.min(proxy.mMaxHarvestLevel, l));
            }
        } catch (Throwable ignored) {}
        ItemStack ore = part(m, OrePrefixes.ore);
        if (ore != null) {
            Block b = Block.getBlockFromItem(ore.getItem());
            if (b != null) return b.getHarvestLevel(ore.getItemDamage());
        }
        return 2;
    }

    /**
     * Mesh of a pickaxe level, by era: 0-1 String, 2 Flint (the Stone Age meshes), 3 and up Bronze, the finest mesh
     * (harder ores are the Sifter's from LV). GTNH's levels put tin and cassiterite at 3 (early tin is cassiterite
     * sand, 1) and diamond at 4: the steam macerator and the Twilight portal crystal want diamonds before LV.
     */
    public static int meshFor(int level) {
        if (level <= 1) return ItemMesh.STRING;
        if (level == 2) return ItemMesh.FLINT;
        return ItemMesh.BRONZE;
    }

    /**
     * Puts the entries of the materials in {@code keep} into the table. The chances of all the entries together add up
     * to perBlock; the ones not kept are the Sifter's.
     */
    public static void fill(DropTable t, List<Entry> entries, float perBlock, Set<String> keep) {
        float total = 0;
        for (Entry e : entries) total += e.weight;
        if (total <= 0) return;
        List<Entry> sorted = new ArrayList<>(entries);
        sorted.sort((a, b) -> Float.compare(b.weight, a.weight));
        for (Entry e : sorted) {
            if (!keep.contains(e.material)) continue;
            float c = perBlock * e.weight / total;
            if (c < 0.00005f) continue;
            t.tier(e.mesh)
                .add(e.stack, c);
        }
    }

    /** A vein that washes out of sand: the mineral sand, cassiterite sand, oilsands and kaolinite veins. */
    public static boolean sandVein(WorldgenGTOreLayer v) {
        String p = v.mPrimary == null ? ""
            : v.mPrimary.getInternalName()
                .toLowerCase(Locale.ROOT);
        return p.endsWith("sand") || p.endsWith("sands") || p.equals("kaolinite");
    }

    /** Logs every vein and small ore material's pickaxe level (self-test reads it). */
    public static void logLevels() {
        Map<String, Integer> lv = new TreeMap<>();
        for (WorldgenGTOreLayer v : WorldgenGTOreLayer.sList)
            for (IOreMaterial m : materials(v)) if (m != null) lv.put(m.getInternalName(), level(m));
        GTNHNihilo.LOG.info("[pools] ore levels: {}", lv);
        Map<String, Integer> veins = new TreeMap<>();
        for (WorldgenGTOreLayer v : WorldgenGTOreLayer.sList) if (v.mEnabled && v.getAllowedDimensions() != null)
            for (String d : v.getAllowedDimensions()) veins.merge(d, 1, Integer::sum);
        GTNHNihilo.LOG.info("[pools] veins per dimension: {}", veins);
    }

    /** Logs a pool's drops (self-test reads it). */
    public static void log(DropTable t) {
        StringBuilder b = new StringBuilder();
        for (DropTable.Drop d : t.getDrops()) b.append(d.stack.getDisplayName())
            .append(String.format(" %.3f%%@%d, ", d.chance * 100, d.minTier));
        GTNHNihilo.LOG.info("[pools] {}: {}", t.id, b);
    }
}
