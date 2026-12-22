package com.skyth.gtnhnihilo.living;

import net.minecraft.world.World;

/**
 * Water in a Biome Shrine's ring only spreads toward the shrine, so a water ring needs no walls around it. A ring
 * position is 2 blocks out (the 5x5) on the shrine's level.
 */
public final class ShrineWater {

    private static final int RING = 2;
    private static final ThreadLocal<Update> UPDATE = new ThreadLocal<>();

    private ShrineWater() {}

    /** The water block being updated. Its shrine is looked up once, however many blocks it may flow into. */
    private static final class Update {

        final int x, y, z;
        boolean looked, inRing;
        int shrineX, shrineZ;

        Update(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        boolean inRing(World w) {
            if (!looked) {
                looked = true;
                findShrine(w);
            }
            return inRing;
        }

        private void findShrine(World w) {
            for (int dx = -RING; dx <= RING; dx++) for (int dz = -RING; dz <= RING; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != RING) continue;
                if (w.getBlock(x + dx, y, z + dz) != SkyLiving.shrine) continue;
                shrineX = x + dx;
                shrineZ = z + dz;
                inRing = true;
                return;
            }
        }
    }

    /** Water at x,y,z is about to update: remember where it is. */
    public static void begin(World w, int x, int y, int z) {
        if (SkyLiving.shrine != null) UPDATE.set(new Update(x, y, z));
    }

    public static void end() {
        UPDATE.remove();
    }

    /** False if the updating water sits in a shrine's ring and (tx,ty,tz) is not closer to that shrine. */
    public static boolean mayFlow(World w, int tx, int ty, int tz) {
        Update u = UPDATE.get();
        if (u == null || !u.inRing(w)) return true;
        return ty == u.y && Math.max(Math.abs(tx - u.shrineX), Math.abs(tz - u.shrineZ)) < RING;
    }
}
