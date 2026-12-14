package com.skyth.gtnhnihilo.client;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.World;

import com.skyth.gtnhnihilo.GTNHNihilo;

/**
 * Takes away StructureLib's Hologram Projector ghost blocks around a spot. StructureLib keeps them in its client proxy
 * with no call to drop them early, so this goes through reflection; if that ever fails they just fade on their own.
 */
public final class HintCleaner {

    private HintCleaner() {}

    public static void clear(World w, int x, int y, int z, int radius) {
        if (w == null || !w.isRemote) return;
        try {
            Class<?> proxy = Class.forName("com.gtnewhorizon.structurelib.ClientProxy");
            Class<?> info = Class.forName("com.gtnewhorizon.structurelib.ClientProxy$HintParticleInfo");
            Class<?> group = Class.forName("com.gtnewhorizon.structurelib.ClientProxy$HintGroup");
            Field groupsF = proxy.getDeclaredField("allGroups");
            groupsF.setAccessible(true);
            Field hintsF = group.getDeclaredField("hints");
            hintsF.setAccessible(true);
            Field wF = info.getDeclaredField("w"), xF = info.getDeclaredField("x"), yF = info.getDeclaredField("y"),
                zF = info.getDeclaredField("z");
            for (Field f : new Field[] { wF, xF, yF, zF }) f.setAccessible(true);
            Method remove = proxy.getDeclaredMethod("removeGroup", group);
            remove.setAccessible(true);
            List<Object> drop = new ArrayList<>();
            for (Object g : new ArrayList<>((List<?>) groupsF.get(null))) {
                for (Object h : (List<?>) hintsF.get(g)) {
                    if (wF.get(h) != w) continue;
                    if (Math.abs(xF.getInt(h) - x) <= radius && Math.abs(zF.getInt(h) - z) <= radius
                        && Math.abs(yF.getInt(h) - y) <= 4) {
                        drop.add(g);
                        break;
                    }
                }
            }
            List<?> groups = (List<?>) groupsF.get(null);
            Field cur = proxy.getDeclaredField("currentHints");
            cur.setAccessible(true);
            for (Object g : drop) {
                remove.invoke(null, g); // its hints leave the render map
                groups.remove(g);
                if (cur.get(null) == g) cur.set(null, null);
            }
        } catch (Throwable e) {
            GTNHNihilo.LOG.debug("Could not clear the projector's hints", e);
        }
    }
}
