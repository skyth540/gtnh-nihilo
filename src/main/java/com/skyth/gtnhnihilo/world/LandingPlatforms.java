package com.skyth.gtnhnihilo.world;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.GTNHNihilo;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Rocket landing platform. Galacticraft/GalaxySpace/AmunRa landers start at y 900 over the Overworld
 * launch pad's x/z; in a void body they would fall out of the world with the rocket and cargo. The first time anything
 * arrives in a void space dimension (a player changing dimension, a lander or parachest spawning), a fixed 9x9
 * platform is built at the dimension's spawn x/z, y 64: the centre 3x3 of the body's own GT stone
 * ({@link PlanetStones}), the rest cobblestone. Landers (with their rider) and parachests are moved over it once, on
 * the server tick after they spawn. The platform is the dimension's rescue spot for {@link VoidRescue}.
 * <p>
 * Other mods can add to a platform with {@link #addListener}.
 * <p>
 * Cost: one class lookup (cached) per spawned entity; nothing per tick unless a lander just arrived.
 */
public class LandingPlatforms {

    public static final int Y = 64;
    public static final int RADIUS = 4;
    private static final String DATA = "gtnhnihilo_landing";

    private static final String[] CARRIER_CLASSES = { "micdoodle8.mods.galacticraft.core.entities.EntityLanderBase",
        "micdoodle8.mods.galacticraft.core.entities.EntityParachest" };
    private static Class<?> spaceProvider, orbitProvider, parachest;
    private static final List<Class<?>> carriers = new ArrayList<>();
    private static boolean classesLooked;
    /** entity class -> is it a lander/parachest. Server thread only. */
    private static final Map<Class<?>, Boolean> CARRIER = new IdentityHashMap<>();
    /** Landers/parachests that spawned this tick, moved at the end of the server tick. */
    private static final List<Entity> pending = new ArrayList<>();

    // ---------------------------------------------------------------- hook for other mods

    /**
     * Told about a dimension's landing platform every time it is looked up (a player arriving, a lander or parachest
     * spawning, a void rescue), right after it was built the first time. Server thread only.
     */
    @FunctionalInterface
    public interface PlatformListener {

        /**
         * @param w    the space dimension
         * @param x    platform centre x
         * @param y    platform y (the player stands at y + 1)
         * @param z    platform centre z
         * @param data the platform's saved record: keep your own "done" flags in {@link Data#extra} and call
         *             {@link Data#markDirty()} after changing it, so you build only once per world
         */
        void onPlatform(World w, int x, int y, int z, Data data);
    }

    private static final List<PlatformListener> listeners = new ArrayList<>();

    /** Registers a listener for landing platforms (call during mod loading). */
    public static void addListener(PlatformListener l) {
        listeners.add(l);
    }

    // ---------------------------------------------------------------- which dimensions

    private static void lookClasses() {
        if (classesLooked) return;
        classesLooked = true;
        spaceProvider = find("micdoodle8.mods.galacticraft.api.prefab.world.gen.WorldProviderSpace");
        orbitProvider = find("micdoodle8.mods.galacticraft.api.world.IOrbitDimension");
        parachest = find(CARRIER_CLASSES[1]);
        for (String n : CARRIER_CLASSES) {
            Class<?> c = find(n);
            if (c != null) carriers.add(c);
        }
    }

    private static Class<?> find(String name) {
        try {
            return Class.forName(name, false, LandingPlatforms.class.getClassLoader());
        } catch (Throwable t) {
            return null;
        }
    }

    /** A void planet, moon or asteroid field of Galacticraft and its addons (not a space station). */
    public static boolean isSpace(World w) {
        if (w == null || w.isRemote || !VoidWorlds.isVoid(w)) return false;
        lookClasses();
        return spaceProvider != null && spaceProvider.isInstance(w.provider)
            && (orbitProvider == null || !orbitProvider.isInstance(w.provider));
    }

    private static boolean isCarrier(Entity e) {
        Class<?> c = e.getClass();
        Boolean b = CARRIER.get(c);
        if (b == null) {
            lookClasses();
            b = false;
            for (Class<?> k : carriers) if (k.isAssignableFrom(c)) b = true;
            CARRIER.put(c, b);
        }
        return b;
    }

    // ---------------------------------------------------------------- the platform

    /** Per-dimension record: where the platform is (and whether it was built). */
    public static class Data extends WorldSavedData {

        private static final String[] OWN = { "built", "x", "y", "z" };

        public boolean built;
        public int x, y, z;
        /**
         * Every other key of the saved record, kept as it is: {@link PlatformListener}s store their own flags here
         * (and keys written by older versions survive).
         */
        public NBTTagCompound extra = new NBTTagCompound();

        public Data(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound t) {
            built = t.getBoolean("built");
            x = t.getInteger("x");
            y = t.getInteger("y");
            z = t.getInteger("z");
            extra = (NBTTagCompound) t.copy();
            for (String k : OWN) extra.removeTag(k);
        }

        @Override
        public void writeToNBT(NBTTagCompound t) {
            for (Object k : extra.func_150296_c()) t.setTag(
                (String) k,
                extra.getTag((String) k)
                    .copy());
            t.setBoolean("built", built);
            t.setInteger("x", x);
            t.setInteger("y", y);
            t.setInteger("z", z);
        }
    }

    public static Data data(World w) {
        Data d = (Data) w.perWorldStorage.loadData(Data.class, DATA);
        if (d == null) {
            d = new Data(DATA);
            w.perWorldStorage.setData(DATA, d);
        }
        return d;
    }

    /**
     * Builds the platform the first time (only in void space dimensions) and returns the spot to stand on (its
     * centre, one above the platform), or null if this world gets no platform.
     */
    public static ChunkCoordinates ensure(World w) {
        if (!Config.landingPlatform || !isSpace(w)) return null;
        Data d = data(w);
        if (!d.built) {
            ChunkCoordinates s = w.getSpawnPoint();
            build(w, s.posX, Y, s.posZ);
            d.built = true;
            d.x = s.posX;
            d.y = Y;
            d.z = s.posZ;
            d.markDirty();
            GTNHNihilo.LOG
                .info("Landing platform for dimension {} at {}, {}, {}", w.provider.dimensionId, d.x, d.y, d.z);
        }
        for (PlatformListener l : listeners) {
            try {
                l.onPlatform(w, d.x, d.y, d.z, d);
            } catch (Throwable t) {
                GTNHNihilo.LOG.warn("Landing platform listener {} failed", l, t);
            }
        }
        return new ChunkCoordinates(d.x, d.y + 1, d.z);
    }

    /** 9x9 at y: centre 3x3 the body's stone, the rest cobblestone. Never replaces a block that is already there. */
    public static void build(World w, int x, int y, int z) {
        int[] meta = new int[1];
        Block centre = PlanetStones.platformCentre(w, meta);
        for (int dx = -RADIUS; dx <= RADIUS; dx++) for (int dz = -RADIUS; dz <= RADIUS; dz++) {
            if (!w.isAirBlock(x + dx, y, z + dz)) continue;
            boolean mid = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
            w.setBlock(x + dx, y, z + dz, mid ? centre : Blocks.cobblestone, mid ? meta[0] : 0, 3);
        }
    }

    // ---------------------------------------------------------------- events

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (e.world.isRemote || !isCarrier(e.entity) || !isSpace(e.world)) return;
        if (ensure(e.world) != null && overVoid(e.world, e.entity)) pending.add(e.entity);
    }

    /** Arriving carriers hang over nothing; one parked on something (reloaded with its chunk) stays where it is. */
    private static boolean overVoid(World w, Entity e) {
        int x = MathHelper.floor_double(e.posX), z = MathHelper.floor_double(e.posZ);
        int y = Math.min(MathHelper.floor_double(e.posY), w.getHeight() - 1);
        if (!w.getChunkProvider()
            .chunkExists(x >> 4, z >> 4)) return true;
        for (; y >= 0; y--) if (!w.isAirBlock(x, y, z)) return false;
        return true;
    }

    @SubscribeEvent
    public void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.player instanceof EntityPlayerMP p) ensure(p.worldObj);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || pending.isEmpty()) return;
        List<Entity> now = new ArrayList<>(pending);
        pending.clear();
        for (Entity en : now) {
            try {
                steer(en);
            } catch (Throwable t) {
                GTNHNihilo.LOG.warn("Could not move {} onto the landing platform", en, t);
            }
        }
    }

    /** Runs the queued moves now (self-test). */
    public static void flushPending() {
        new LandingPlatforms().onServerTick(new TickEvent.ServerTickEvent(TickEvent.Phase.END));
    }

    /** Moves a lander (and its rider) or parachest over the platform, keeping its height. */
    public static void steer(Entity e) {
        if (e.isDead || !(e.worldObj instanceof WorldServer w)) return;
        ChunkCoordinates top = ensure(w);
        if (top == null) return;
        lookClasses();
        // parachests come down beside the lander, still on the platform
        double tx = top.posX + 0.5 + (parachest != null && parachest.isInstance(e) ? 3 : 0), tz = top.posZ + 0.5;
        if (Math.abs(e.posX - tx) < 1 && Math.abs(e.posZ - tz) < 1) return;
        // the lander keeps ticking only with its surroundings loaded
        int cx = top.posX >> 4, cz = top.posZ >> 4;
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) w.theChunkProviderServer.loadChunk(cx + i, cz + j);
        moveEntity(w, e, tx, e.posY, tz);
        if (e.riddenByEntity instanceof EntityPlayerMP p) {
            e.updateRiderPosition();
            p.fallDistance = 0;
            if (!(p instanceof FakePlayer) && p.playerNetServerHandler != null) {
                p.playerNetServerHandler.setPlayerLocation(p.posX, p.posY, p.posZ, p.rotationYaw, p.rotationPitch);
                w.getPlayerManager()
                    .updatePlayerPertinentChunks(p);
            }
        }
    }

    /** Sets the position and moves the entity to its new chunk's list right away. */
    static void moveEntity(WorldServer w, Entity e, double x, double y, double z) {
        int ocx = e.chunkCoordX, ocz = e.chunkCoordZ;
        e.setPosition(x, y, z);
        e.prevPosX = e.lastTickPosX = x;
        e.prevPosY = e.lastTickPosY = y;
        e.prevPosZ = e.lastTickPosZ = z;
        int ncx = MathHelper.floor_double(x) >> 4, ncz = MathHelper.floor_double(z) >> 4;
        if (e.addedToChunk && (ocx != ncx || ocz != ncz)) {
            if (w.getChunkProvider()
                .chunkExists(ocx, ocz))
                w.getChunkFromChunkCoords(ocx, ocz)
                    .removeEntity(e);
            Chunk c = w.getChunkFromChunkCoords(ncx, ncz);
            c.addEntity(e);
        }
    }
}
