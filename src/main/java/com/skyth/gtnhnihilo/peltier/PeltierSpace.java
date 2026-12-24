package com.skyth.gtnhnihilo.peltier;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.common.DimensionManager;

/**
 * How far apart in space the two ends of a pair are, counted in rocket tiers: each dimension in space is as far out
 * as the rocket it takes (Galacticraft's tier: the Moon 1, Mars 2, the Asteroids 3, Venus 4 ... Pluto 7, other stars
 * 8), and every dimension that isn't in space (the Overworld, the Nether, the End, the Twilight Forest...) is Earth,
 * 1. The Heat Difference counts {@link #PER_TIER} more per tier between the ends.
 */
public final class PeltierSpace {

    /** Extra Heat Difference per rocket tier between the ends (0.25 = +25%). */
    public static final double PER_TIER = 0.25;
    public static final int EARTH = 1;

    private static Map<Integer, Integer> tiers;
    private static Map<String, Integer> dimByName;

    private PeltierSpace() {}

    /** The Heat Difference multiplier for ends in these two dimensions. */
    public static double bonus(int dimA, int dimB) {
        return 1 + PER_TIER * Math.abs(tier(dimA) - tier(dimB));
    }

    /** The same, for dimensions known by name (the NEI calculator); unknown names are Earth. */
    public static double bonus(String dimA, String dimB) {
        return bonus(dim(dimA), dim(dimB));
    }

    /** The rocket tier a dimension takes, or 1 for one not in space. */
    public static int tier(int dim) {
        Integer t = all().get(dim);
        if (t != null) return t;
        World w = DimensionManager.getWorld(dim);
        return w == null ? EARTH : station(w.provider);
    }

    /** A space station has a dimension of its own, not the one its kind is registered with: ask its world. */
    static int station(WorldProvider p) {
        try {
            Class<?> space = Class.forName("micdoodle8.mods.galacticraft.api.world.IGalacticraftWorldProvider");
            if (!space.isInstance(p)) return EARTH;
            Object body = space.getMethod("getCelestialBody")
                .invoke(p);
            return Math.max(
                EARTH,
                (Integer) body.getClass()
                    .getMethod("getTierRequirement")
                    .invoke(body));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return EARTH;
        }
    }

    /** A dimension's id from the name the game gives it, or 0 (the Overworld) if there is none. */
    public static int dim(String name) {
        if (name == null) return 0;
        if (dimByName == null) {
            Map<String, Integer> m = new HashMap<>();
            for (int id : DimensionManager.getStaticDimensionIDs()) {
                try {
                    WorldProvider p = DimensionManager.createProviderFor(id);
                    if (p != null) m.putIfAbsent(p.getDimensionName(), id);
                } catch (Throwable ignored) {}
            }
            dimByName = m;
        }
        Integer id = dimByName.get(name);
        return id == null ? 0 : id;
    }

    /** Galacticraft's planets, moons and space stations by dimension, read once. */
    private static synchronized Map<Integer, Integer> all() {
        if (tiers != null) return tiers;
        Map<Integer, Integer> m = new HashMap<>();
        try {
            Class<?> g = Class.forName("micdoodle8.mods.galacticraft.api.galaxies.GalaxyRegistry");
            for (String list : new String[] { "getRegisteredPlanets", "getRegisteredMoons",
                "getRegisteredSatellites" }) {
                for (Object body : ((Map<?, ?>) g.getMethod(list)
                    .invoke(null)).values()) {
                    Class<?> c = body.getClass();
                    int dim = (Integer) c.getMethod("getDimensionID")
                        .invoke(body);
                    int tier = (Integer) c.getMethod("getTierRequirement")
                        .invoke(body);
                    if (dim == 0 || tier < 1
                        || !(Boolean) c.getMethod("getReachable")
                            .invoke(body))
                        continue;
                    m.putIfAbsent(dim, tier);
                }
            }
        } catch (Throwable ignored) {}
        return tiers = m;
    }
}
