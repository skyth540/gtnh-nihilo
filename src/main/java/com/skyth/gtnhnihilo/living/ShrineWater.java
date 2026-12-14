package com.skyth.gtnhnihilo.living;

import net.minecraft.world.World;

/**
 * Water in a Biome Shrine's ring only spreads toward the shrine, so a water ring needs no walls around it. A ring
 * position is 2 to 4 blocks out (5x5, 7x7, 9x9) on the shrine's level.
 */
public final class ShrineWater {

    private static final int MAX_RING = BiomeShrine.RINGS.length + 1;
    private static final ThreadLocal<int[]> SOURCE = new ThreadLocal<>();

    private ShrineWater() {}

    /** Water at x,y,z is about to update: remember where it is. */
    public static void begin(World w, int x, int y, int z) {
        SOURCE.set(SkyLiving.shrine == null ? null : new int[] { x, y, z });
    }

    public static void end() {
        SOURCE.remove();
    }

    /** False if the updating water sits in a shrine's ring and (tx,ty,tz) is not closer to that shrine. */
    public static boolean mayFlow(World w, int tx, int ty, int tz) {
        int[] s = SOURCE.get();
        if (s == null) return true;
        int[] shrine = shrineFor(w, s[0], s[1], s[2]);
        if (shrine == null) return true;
        if (ty != s[1]) return false;
        return dist(shrine, tx, tz) < dist(shrine, s[0], s[2]);
    }

    /** The shrine whose ring holds x,y,z, or null. */
    public static int[] shrineFor(World w, int x, int y, int z) {
        for (int dx = -MAX_RING; dx <= MAX_RING; dx++) for (int dz = -MAX_RING; dz <= MAX_RING; dz++) {
            int d = Math.max(Math.abs(dx), Math.abs(dz));
            if (d < 2) continue;
            if (w.getBlock(x + dx, y, z + dz) == SkyLiving.shrine) return new int[] { x + dx, y, z + dz };
        }
        return null;
    }

    private static int dist(int[] shrine, int x, int z) {
        return Math.max(Math.abs(x - shrine[0]), Math.abs(z - shrine[2]));
    }
}
