package com.skyth.gtnhnihilo.world;

import net.minecraft.world.WorldType;

/**
 * The GTNH Nihilo world types: pick one on the Create New World screen, or set {@code level-type} in a server's
 * server.properties.
 * <ul>
 * <li>{@code gtnhnihilo}: every dimension is void. Terrain, biomes and structures are the default world type's
 * underneath (the void wrapper throws the blocks away), so nothing else changes.</li>
 * <li>{@code gtnhnihilo_ocean}: the same, except the Overworld is one endless ocean, water from the surface down to a
 * bedrock floor, with the same starting tree on a dirt block at the surface. The other dimensions are void.</li>
 * </ul>
 */
public class NihiloWorldType extends WorldType {

    public static final String NAME = "gtnhnihilo", OCEAN_NAME = "gtnhnihilo_ocean";
    public static NihiloWorldType INSTANCE, OCEAN;

    private NihiloWorldType(String name) {
        super(name);
    }

    public static void register() {
        if (INSTANCE == null) INSTANCE = new NihiloWorldType(NAME);
        if (OCEAN == null) OCEAN = new NihiloWorldType(OCEAN_NAME);
    }

    /** True for a world created with either type (every dimension of it: they share the Overworld's world info). */
    public static boolean is(WorldType t) {
        return t != null && (t == INSTANCE || t == OCEAN);
    }

    /** True for the ocean type. */
    public static boolean isOcean(WorldType t) {
        return t != null && t == OCEAN;
    }

    /** Shows "generator.<name>.info" under the button, like Amplified does. */
    @Override
    public boolean showWorldInfoNotice() {
        return true;
    }
}
