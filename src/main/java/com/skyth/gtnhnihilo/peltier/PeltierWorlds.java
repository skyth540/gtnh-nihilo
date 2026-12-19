package com.skyth.gtnhnihilo.peltier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.item.ItemStack;

import com.skyth.gtnhnihilo.recipe.Stacks;

/**
 * Places a Peltier end can stand, with their heat in °F and an icon, hottest first: the Nether and the End (GT's NEI
 * world icons) and the Overworld biomes (our own icons). For the calculator under the Array's NEI structure page.
 */
public final class PeltierWorlds {

    public static final class Place {

        public final String name;
        /** The world's {@code getDimensionName()}, or null for a biome. */
        public final String dimName;
        public final int heat;
        private final String icon;
        private final int biomeMeta;
        private ItemStack stack;

        Place(String name, String dimName, int heat, String icon, int biomeMeta) {
            this.name = name;
            this.dimName = dimName;
            this.heat = heat;
            this.icon = icon;
            this.biomeMeta = biomeMeta;
        }

        public ItemStack icon() {
            if (stack == null) stack = icon != null ? Stacks.resolve("gtneioreplugin:blockDimensionDisplay_" + icon, 1)
                : new ItemStack(SkyPeltier.biomeDisplay, 1, biomeMeta);
            return stack;
        }
    }

    /** GT's NEI world icon for each planet. */
    private static final java.util.Map<String, String> ICONS = new java.util.HashMap<>();
    static {
        String[] pairs = { "Venus", "Ve", "Io", "Io", "Mercury", "Me", "Horus", "Ho", "Vega B", "VB", "α Centauri Bb",
            "CB", "Seth", "Se", "Mehen Belt", "MB", "Mars", "Ma", "Asteroids", "As", "Phobos", "Ph", "Deimos", "De",
            "Callisto", "Ca", "Ganymede", "Ga", "Titan", "Ti", "Barnarda E", "BE", "Barnarda F", "BF", "Europa", "Eu",
            "Ceres", "Ce", "Enceladus", "En", "Oberon", "Ob", "Miranda", "Mi", "Proteus", "Pr", "Triton", "Tr", "Pluto",
            "Pl", "Haumea", "Ha", "Makemake", "MM", "Kuiper Belt", "KB", "Anubis", "An" };
        for (int i = 0; i < pairs.length; i += 2) ICONS.put(pairs[i], pairs[i + 1]);
    }

    private static List<Place> all;

    private PeltierWorlds() {}

    /** A world, unless one listed before it has the same heat (the End before the planets at 50). */
    private static void world(List<Place> l, String name, String dimName, int heat, String icon) {
        for (Place p : l) if (p.dimName != null && p.heat == heat) return;
        l.add(new Place(name, dimName, heat, icon, 0));
    }

    /** The dimension a place is in: a world's own, or the Overworld for a biome. */
    public static String dimension(Place p) {
        return p.dimName == null ? "Overworld" : p.dimName;
    }

    private static int biome(net.minecraft.world.biome.BiomeGenBase b) {
        return PeltierHeat.biome(b);
    }

    public static List<Place> all() {
        if (all != null) return all;
        List<Place> l = new ArrayList<>();
        world(l, "Nether", "Nether", biome(net.minecraft.world.biome.BiomeGenBase.hell), "Ne");
        world(l, "The End", "The End", biome(net.minecraft.world.biome.BiomeGenBase.sky), "ED");
        // planets: the heats set in the config (peltier.heatOverrides)
        for (java.util.Map.Entry<String, Integer> e : PeltierHeat.overrides()
            .entrySet()) world(l, e.getKey(), e.getKey(), e.getValue(), ICONS.getOrDefault(e.getKey(), "Ow"));
        for (int m = 0; m < BlockBiomeDisplay.NAMES.length; m++) {
            net.minecraft.world.biome.BiomeGenBase b = BlockBiomeDisplay.biome(m);
            l.add(new Place(b.biomeName, null, PeltierHeat.biome(b), null, m));
        }
        // hottest first; a biome after a world of the same heat
        l.sort(
            Comparator.comparingInt((Place p) -> -p.heat)
                .thenComparing(p -> p.dimName == null));
        return all = l;
    }

    /** The place called {@code name}, or the first one. */
    public static int indexOf(String name) {
        List<Place> l = all();
        for (int i = 0; i < l.size(); i++) if (l.get(i).name.equals(name)) return i;
        return 0;
    }
}
