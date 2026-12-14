package com.skyth.gtnhnihilo.world;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.structure.MapGenNetherBridge;
import net.minecraftforge.common.DimensionManager;

import com.skyth.gtnhnihilo.GTNHNihilo;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

/**
 * Blazes and wither skeletons only spawn inside a Nether fortress's bounds, which the void Nether keeps (the original
 * generator still registers them) but never builds, so there is nothing to see. Entering a void Nether tells the
 * player where the nearest fortress lies. The answer comes from the Nether's own fortress generator (asked chunk by
 * chunk, by reflection through the void wrapper), so mods that move fortresses are taken into account.
 */
public class FortressFinder {

    /** Search radius in chunks around the player. */
    public static final int RADIUS = 64;

    private static Method canSpawn;
    private static boolean methodLooked;

    /** The Nether generator's MapGenNetherBridge, or null. */
    static MapGenNetherBridge generator(WorldServer nether) {
        try {
            IChunkProvider p = nether.theChunkProviderServer.currentChunkProvider;
            if (p instanceof VoidChunkProvider v) p = v.getOriginal();
            for (Class<?> k = p.getClass(); k != null; k = k.getSuperclass())
                for (Field f : k.getDeclaredFields()) if (MapGenNetherBridge.class.isAssignableFrom(f.getType())) {
                    f.setAccessible(true);
                    Object g = f.get(p);
                    if (g != null) return (MapGenNetherBridge) g;
                }
        } catch (Throwable t) {
            GTNHNihilo.LOG.debug("No Nether fortress generator", t);
        }
        return null;
    }

    private static Method canSpawn() {
        if (!methodLooked) {
            methodLooked = true;
            for (Method m : MapGenNetherBridge.class.getDeclaredMethods())
                if (("canSpawnStructureAtCoords".equals(m.getName()) || "func_75047_a".equals(m.getName()))
                    && m.getParameterTypes().length == 2) {
                        m.setAccessible(true);
                        canSpawn = m;
                    }
        }
        return canSpawn;
    }

    /** Chunk [x, z] of the fortress start nearest this block, within RADIUS chunks; or null. */
    public static int[] nearest(WorldServer nether, int blockX, int blockZ) {
        MapGenNetherBridge gen = generator(nether);
        Method can = canSpawn();
        if (gen == null || can == null) return null;
        nether.getChunkFromBlockCoords(blockX, blockZ); // the generator has run once, so its world is set
        int cx = blockX >> 4, cz = blockZ >> 4;
        int[] best = null;
        long bestD = Long.MAX_VALUE;
        try {
            for (int x = cx - RADIUS; x <= cx + RADIUS; x++) for (int z = cz - RADIUS; z <= cz + RADIUS; z++) {
                long dx = x - cx, dz = z - cz, d = dx * dx + dz * dz;
                if (d >= bestD) continue;
                if ((Boolean) can.invoke(gen, x, z)) {
                    bestD = d;
                    best = new int[] { x, z };
                }
            }
        } catch (Throwable t) {
            GTNHNihilo.LOG.debug("Fortress search failed", t);
            return null;
        }
        return best;
    }

    /** Self-test: the void Nether's fortress generator is reachable and places fortresses near the origin. */
    public static void selfTest(com.skyth.gtnhnihilo.living.LivingSelfTest.Check c) {
        WorldServer nether = DimensionManager.getWorld(-1);
        if (nether == null) {
            DimensionManager.initDimension(-1);
            nether = DimensionManager.getWorld(-1);
        }
        if (nether == null || !VoidWorlds.isVoid(nether)) {
            c.check("fortress finder: void Nether loads", false, "");
            return;
        }
        MapGenNetherBridge gen = generator(nether);
        int[] s = nearest(nether, 0, 0);
        c.check(
            "fortress finder: the void Nether's fortress generator gives a fortress near the origin",
            gen != null && canSpawn() != null && s != null,
            (gen == null ? "no generator"
                : gen.getClass()
                    .getName())
                + (s == null ? " none" : " chunk " + s[0] + "," + s[1]));
    }

    @SubscribeEvent
    public void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.toDim != -1 || !(e.player instanceof EntityPlayerMP p) || !(p.worldObj instanceof WorldServer w)) return;
        if (!VoidWorlds.isVoid(w)) return;
        int[] s = nearest(w, MathHelper.floor_double(p.posX), MathHelper.floor_double(p.posZ));
        if (s == null) return;
        int x = (s[0] << 4) + 8, z = (s[1] << 4) + 8;
        ChatComponentTranslation msg = new ChatComponentTranslation("gtnhnihilo.fortress_hint", x, z);
        msg.getChatStyle()
            .setColor(EnumChatFormatting.GOLD);
        p.addChatMessage(msg);
    }
}
