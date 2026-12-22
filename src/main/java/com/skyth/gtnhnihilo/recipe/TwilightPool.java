package com.skyth.gtnhnihilo.recipe;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import net.minecraft.item.ItemStack;

import com.skyth.gtnhnihilo.GTNHNihilo;

import gregtech.api.interfaces.IOreMaterial;
import gregtech.common.WorldgenGTOreLayer;
import gregtech.common.WorldgenGTOreSmallPieces;

/**
 * The Twilight Forest's side of the ore pools. Its GT ores come from Twilight Gravel in GT's Sifter
 * ({@link SifterVeins}). For the self-test this also reads from GT's own worldgen which ores GT makes in the Twilight
 * Forest and in none of the Overworld, the Nether or the End: no Overworld pool may give those.
 */
public final class TwilightPool {

    /** Id a Twilight Gravel sluice pool would have; there is none (self-test). */
    public static final String TABLE = "twilight_gravel";
    /** Raw Ores per Twilight Gravel, split by GT's weights (the same as Overworld gravel). */
    public static final float ORES_PER_BLOCK = 0.4f;

    /** One ore material GT generates somewhere: its Raw Ore and the dimensions. */
    public static final class Ore {

        public final ItemStack raw;
        public final Set<String> dims = new TreeSet<>();

        Ore(ItemStack raw) {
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

    /** By GT's internal material name. */
    private static final Map<String, Ore> ORES = new LinkedHashMap<>();
    private static final Set<String> DIM_NAMES = new TreeSet<>();
    private static int tfDim = Integer.MIN_VALUE;

    private TwilightPool() {}

    private static boolean isTwilight(String dim) {
        return dim.toLowerCase(Locale.ROOT)
            .replace(" ", "")
            .contains("twilight");
    }

    private static boolean isHome(String dim) {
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

    public static Map<String, Ore> ores() {
        return Collections.unmodifiableMap(ORES);
    }

    public static Set<String> dimensionNames() {
        return Collections.unmodifiableSet(DIM_NAMES);
    }

    /** Reads GT's veins and small ores (GT's lists are empty until load complete). */
    public static void read() {
        ORES.clear();
        DIM_NAMES.clear();
        for (WorldgenGTOreLayer v : WorldgenGTOreLayer.sList)
            if (v.mEnabled) for (IOreMaterial m : WorldgenPools.materials(v)) note(m, v.getAllowedDimensions());
        for (WorldgenGTOreSmallPieces s : WorldgenGTOreSmallPieces.sList)
            if (s.mEnabled) note(s.getMaterial(), s.getAllowedDimensions());
        int tf = 0;
        for (Ore o : ORES.values()) if (o.inTwilight()) tf++;
        GTNHNihilo.LOG.info("Twilight ores: {} GT ore materials, {} in the Twilight Forest", ORES.size(), tf);
    }

    private static void note(IOreMaterial m, Set<String> dims) {
        ItemStack raw = WorldgenPools.rawOre(m);
        if (raw == null || dims == null) return;
        ORES.computeIfAbsent(m.getInternalName(), k -> new Ore(raw.copy())).dims.addAll(dims);
        DIM_NAMES.addAll(dims);
    }

    /** True for a raw ore GT makes in the Twilight Forest and not in the Overworld, the Nether or the End. */
    public static boolean twilightOnly(ItemStack s) {
        for (Ore o : ORES.values()) if (Stacks.matches(o.raw, s)) return o.inTwilight() && !o.inHomeDims();
        return false;
    }
}
