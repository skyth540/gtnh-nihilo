package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import net.minecraft.item.ItemStack;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.content.ItemMesh;

import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.IOreMaterial;
import gregtech.common.WorldgenGTOreLayer;
import gregtech.common.WorldgenGTOreSmallPieces;

/**
 * The Twilight Forest's own sluice pool and the Overworld pools' parity with the real Overworld, both
 * read from GT's own worldgen ({@link WorldgenGTOreLayer} veins, {@link WorldgenGTOreSmallPieces} small ores):
 * <ul>
 * <li>Gravel washed in a sluice <b>standing in the Twilight Forest</b> gives the TF's GT ores, weighted the way GT's
 * Void Miner weighs a dimension (vein primary and secondary at the vein weight, between and sporadic at an eighth,
 * small ores at their amount). The TF has no stone of its own, so the place is the lock, as in the real game: the
 * same gravel washed anywhere else gives the Overworld table.</li>
 * <li>Ores GT generates in the Twilight Forest and in none of the Overworld, the Nether or the End leave the
 * everywhere gravel, sand and Dust pools: Sapphire and Olivine veins, cryolite, the infused Thaumcraft veins, the
 * TF's gem small ores. They come from the TF pool only, like in GTNH.</li>
 * <li>Thaumcraft gating: the infused veins (AquaIgnis, TerraAer, PerditioOrdo: Y 5-20, the bottom of the TF) and
 * amber and cinnabar need a Steel mesh (LV/MV), one step past the TF's shallow veins (Bronze, LV): GTNH's
 * Thaumcraft line opens at LV and its shards come from those deep veins.</li>
 * </ul>
 */
public final class TwilightPool {

    public static final String TABLE = "twilight_gravel";
    /**
     * Raw Ores per gravel washed in the TF at its full mesh, split by GT's weights (the Overworld gravel gives ~0.4).
     */
    public static final float ORES_PER_BLOCK = 0.4f;
    /** Mesh of the TF's veins (LV) and of its deep Thaumcraft veins, amber and cinnabar (LV/MV). */
    public static final int MESH = ItemMesh.BRONZE, THAUM_MESH = ItemMesh.STEEL;

    /** One ore material GT generates somewhere: its Raw Ore, the dimensions, its TF weight and mesh. */
    public static final class Ore {

        public final IOreMaterial material;
        public final ItemStack raw;
        public final java.util.Set<String> dims = new java.util.TreeSet<>();
        public float twilightWeight;
        public int mesh = Integer.MAX_VALUE;

        Ore(IOreMaterial m, ItemStack raw) {
            this.material = m;
            this.raw = raw;
        }

        public boolean inTwilight() {
            for (String d : dims) if (isTwilight(d)) return true;
            return false;
        }

        /** GT also makes it in the Overworld, the Nether or the End. */
        public boolean inHomeDims() {
            for (String d : dims) if (isHome(d)) return true;
            return false;
        }
    }

    private static final Map<String, Ore> ORES = new LinkedHashMap<>();
    private static final java.util.Set<String> DIM_NAMES = new java.util.TreeSet<>();

    private TwilightPool() {}

    public static boolean isTwilight(String dim) {
        return dim != null && dim.toLowerCase(Locale.ROOT)
            .replace(" ", "")
            .contains("twilight");
    }

    public static boolean isHome(String dim) {
        if (dim == null) return false;
        String d = dim.toLowerCase(Locale.ROOT);
        return d.equals("overworld") || d.equals("nether") || d.equals("the end") || d.equals("end");
    }

    /** The Twilight Forest's dimension id (its config), 7 if the mod can't be asked. */
    public static int twilightDimension() {
        if (tfDim == Integer.MIN_VALUE) try {
            tfDim = Class.forName("twilightforest.TwilightForestMod")
                .getField("dimensionID")
                .getInt(null);
        } catch (Throwable t) {
            tfDim = 7;
        }
        return tfDim;
    }

    private static int tfDim = Integer.MIN_VALUE;

    public static Map<String, Ore> ores() {
        return java.util.Collections.unmodifiableMap(ORES);
    }

    public static Set<String> dimensionNames() {
        return java.util.Collections.unmodifiableSet(DIM_NAMES);
    }

    /** Reads GT's veins and small ores (loadComplete: GT's lists are still empty in postInit). */
    public static void read() {
        ORES.clear();
        DIM_NAMES.clear();
        for (WorldgenGTOreLayer v : WorldgenGTOreLayer.sList) {
            if (!v.mEnabled) continue;
            IOreMaterial[] mats = { v.mPrimary, v.mSecondary, v.mBetween, v.mSporadic };
            float[] w = { v.mWeight, v.mWeight, v.mWeight / 8f, v.mWeight / 8f };
            for (int i = 0; i < mats.length; i++) note(mats[i], v.getAllowedDimensions(), w[i]);
        }
        for (WorldgenGTOreSmallPieces s : WorldgenGTOreSmallPieces.sList) {
            if (!s.mEnabled) continue;
            note(s.getMaterial(), s.getAllowedDimensions(), s.mAmount);
        }
        int tf = 0;
        for (Ore o : ORES.values()) if (o.twilightWeight > 0) tf++;
        GTNHNihilo.LOG.info("Twilight pool: {} GT ore materials, {} in the Twilight Forest", ORES.size(), tf);
    }

    private static boolean isThaum(IOreMaterial m) {
        if (m == null) return false;
        String n = m.getInternalName();
        return n != null && n.startsWith("Infused");
    }

    private static void note(IOreMaterial m, Set<String> dims, float weight) {
        if (m == null || dims == null) return;
        ItemStack raw;
        try {
            raw = m.getPart(OrePrefixes.rawOre, 1);
        } catch (Throwable t) {
            return;
        }
        if (raw == null) return;
        Ore o = ORES.computeIfAbsent(m.getInternalName(), k -> new Ore(m, raw.copy()));
        boolean tf = false;
        for (String d : dims) {
            o.dims.add(d);
            DIM_NAMES.add(d);
            tf |= isTwilight(d);
        }
        if (!tf) return;
        o.twilightWeight += weight;
        // the infused ores, amber and cinnabar are Thaumcraft's (its deep TF veins), even where a small ore of them
        // sits shallower; the rest of the TF's ores, deep-vein members or not, are its LV ores
        String n = m.getInternalName();
        o.mesh = isThaum(m) || "Amber".equals(n) || "Cinnabar".equals(n) ? THAUM_MESH : MESH;
    }

    /** Fills the TF gravel pool from the TF's weights. */
    public static void fill(DropTable t) {
        float total = 0;
        for (Ore o : ORES.values()) total += o.twilightWeight;
        if (total <= 0) return;
        List<Ore> sorted = new ArrayList<>(ORES.values());
        sorted.sort((a, b) -> Float.compare(b.twilightWeight, a.twilightWeight));
        for (Ore o : sorted) {
            if (o.twilightWeight <= 0) continue;
            float c = ORES_PER_BLOCK * o.twilightWeight / total;
            if (c < 0.0001f) continue;
            t.tier(o.mesh)
                .add(o.raw, c);
        }
    }

    /** GT's ore material of a raw ore, or null. */
    public static Ore oreOf(ItemStack raw) {
        if (raw == null) return null;
        for (Ore o : ORES.values()) if (Stacks.matches(o.raw, raw)) return o;
        return null;
    }

    /** True for a raw ore GT makes in the Twilight Forest and not in the Overworld, the Nether or the End. */
    public static boolean twilightOnly(ItemStack s) {
        Ore o = oreOf(s);
        return o != null && o.inTwilight() && !o.inHomeDims();
    }
}
