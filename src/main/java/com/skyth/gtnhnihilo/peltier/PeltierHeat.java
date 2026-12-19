package com.skyth.gtnhnihilo.peltier;

import java.lang.reflect.Method;

import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.BiomeGenBase;

/**
 * Heat of a place, for the Peltier generators: the temperature in °F that the top-left readout shows there, the
 * biome's temperature x 100 at that height. Plains 80, desert and the Nether 200, the End 50, ice plains 0, cold taiga
 * -50. It drops a little above y 64. A Biome Shrine changes it. A dimension in the config (peltier.heatOverrides:
 * Venus 872, Mars -85 ...) has one set heat everywhere; any other Galacticraft planet adds its own heat on top of its
 * biome's (its thermal level x 25). Only the difference between the two ends counts.
 * Output is linear in the difference (see {@link #arrayOutput} and {@link #generatorOutput}).
 */
public final class PeltierHeat {

    /** Heat Difference at which a generator reaches 1 amp of its voltage (before its efficiency). */
    public static final int GENERATOR_FULL = 1000;
    /** Peltier Array: EU/t = Heat Difference x slices x this x coil efficiency. */
    public static final int SLICE_PER_HEAT = 10;

    /** Galacticraft thermal level to added heat. */
    public static final int GC_SCALE = 25;

    private PeltierHeat() {}

    /** The Heat Difference a pair counts: the gap in heat times the distance bonus ({@link PeltierSpace}). */
    public static int difference(int heatA, int heatB, double space) {
        return (int) Math.round(Math.abs(heatA - heatB) * space);
    }

    private static java.util.Map<String, Integer> overrides;

    /** Dimensions with a set heat (config peltier.heatOverrides), by name, in the order listed. */
    public static java.util.Map<String, Integer> overrides() {
        if (overrides != null) return overrides;
        java.util.Map<String, Integer> m = new java.util.LinkedHashMap<>();
        for (String line : com.skyth.gtnhnihilo.Config.peltierHeatOverrides) {
            int eq = line.lastIndexOf('=');
            if (eq <= 0) continue;
            try {
                m.put(
                    line.substring(0, eq)
                        .trim(),
                    Integer.parseInt(
                        line.substring(eq + 1)
                            .trim()));
            } catch (NumberFormatException ignored) {}
        }
        return overrides = m;
    }

    /** Heat at a block: °F, as the readout shows it standing there, or the dimension's set heat. */
    public static int at(World w, int x, int y, int z) {
        if (w == null) return 0;
        Integer set = overrides().get(w.provider.getDimensionName());
        if (set != null) return set;
        BiomeGenBase b = w.getBiomeGenForCoords(x, z);
        if (b == null) return 0;
        // the readout passes the position inside the chunk; do the same so the numbers match
        return Math.round(b.getFloatTemperature(x & 15, y, z & 15) * 100) + planet(w.provider);
    }

    /** Heat a Galacticraft planet adds to its biome's, 0 elsewhere. */
    public static int planet(WorldProvider p) {
        Float t = thermal(p);
        return t == null ? 0 : Math.round(t * GC_SCALE);
    }

    /** Galacticraft's {@code getThermalLevelModifier()} of a space world, or null for other worlds. */
    static Float thermal(WorldProvider p) {
        if (p == null || !isGalacticraft(p.getClass())) return null;
        try {
            Method m = p.getClass()
                .getMethod("getThermalLevelModifier");
            return ((Number) m.invoke(p)).floatValue();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static boolean isGalacticraft(Class<?> c) {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) for (Class<?> i : k.getInterfaces()) if (i.getName()
            .equals("micdoodle8.mods.galacticraft.api.world.IGalacticraftWorldProvider")) return true;
        return false;
    }

    /** A biome's heat at sea level. */
    public static int biome(BiomeGenBase b) {
        return Math.round(b.temperature * 100);
    }

    /** Generator efficiency in percent: 100 less 5 per tier (MV 90, HV 85, EV 80). */
    public static int generatorEfficiency(int tier) {
        return 100 - 5 * tier;
    }

    /**
     * EU/t one generator of {@code tier} makes: 1 amp of its voltage at a Heat Difference of 1,000, less in step with a
     * smaller one, times its efficiency. Each generator of a pair makes its own.
     */
    public static long generatorOutput(int diff, int tier) {
        long d = Math.min(Math.abs(diff), GENERATOR_FULL);
        return d * gregtech.api.enums.GTValues.V[tier] * generatorEfficiency(tier) / (GENERATOR_FULL * 100L);
    }

    /**
     * Peltier Array pair: EU/t for the pair. {@code cap} is the most Heat Difference the ends can use (no limit for the
     * Array), {@code slices} and {@code efficiency} (percent) the lower end's.
     */
    public static long arrayOutput(int diff, int cap, int slices, int efficiency) {
        long d = Math.min(Math.abs(diff), cap);
        return (long) SLICE_PER_HEAT * slices * efficiency * d / 100L;
    }

    /** Ticks for a cold end to reach 95% of full power. */
    public static final int WARM_TICKS = 36000;

    /**
     * Warm-up after {@code ticks} more ticks of running, from {@code warm} (0 = cold, 1 = full power). Each tick
     * closes the same share of the gap that is left, so it climbs quickly at first and levels off near full.
     */
    public static double warmUp(double warm, int ticks) {
        double left = (1 - warm) * Math.pow(0.05, (double) ticks / WARM_TICKS);
        return left < 0.001 ? 1 : 1 - left;
    }

    /**
     * Coil efficiency in percent, Cupronickel 5 to Trinium 100 (coils don't limit the Heat Difference): low for the
     * cheap coils, so an easy pair (the Nether and a
     * cold biome) stays a side source until better coils or planets.
     */
    public static final int[] COIL_EFFICIENCY = { 5, 10, 15, 25, 35, 50, 65, 80, 100 };

    public static int coilEfficiency(int coilTier) {
        return coilTier < 1 || coilTier > COIL_EFFICIENCY.length ? 0 : COIL_EFFICIENCY[coilTier - 1];
    }
}
