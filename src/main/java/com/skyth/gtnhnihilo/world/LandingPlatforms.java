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
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;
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

    private static final Class<?> SPACE_PROVIDER = VoidWorlds
        .find("micdoodle8.mods.galacticraft.api.prefab.world.gen.WorldProviderSpace");
    private static final Class<?> LANDER = VoidWorlds
        .find("micdoodle8.mods.galacticraft.core.entities.EntityLanderBase");
    private static final Class<?> PARACHEST = VoidWorlds
        .find("micdoodle8.mods.galacticraft.core.entities.EntityParachest");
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

    /** A void planet, moon or asteroid field of Galacticraft and its addons (not a space station). */
    public static boolean isSpace(World w) {
        return SPACE_PROVIDER != null && SPACE_PROVIDER.isInstance(w.provider) && !w.isRemote && VoidWorlds.isVoid(w); // never
                                                                                                                       // true
                                                                                                                       // of
                                                                                                                       // a
                                                                                                                       // station
    }

    private static boolean isCarrier(Entity e) {
        return CARRIER.computeIfAbsent(
            e.getClass(),
            c -> LANDER != null && LANDER.isAssignableFrom(c) || PARACHEST != null && PARACHEST.isAssignableFrom(c));
    }

    // ---------------------------------------------------------------- the platform

    /** Per-dimension record: where the platform is (and whether it was built). */
    public static class Data extends WorldSavedData {

        public boolean built;
        public int x, y, z;
        /** {@link PlatformListener}s store their own flags here. */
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
            extra = t.getCompoundTag("extra");
        }

        @Override
        public void writeToNBT(NBTTagCompound t) {
            t.setBoolean("built", built);
            t.setInteger("x", x);
            t.setInteger("y", y);
            t.setInteger("z", z);
            t.setTag("extra", extra);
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
     * centre, one above the platform), or null if this world gets no platform. One that was taken away, with nothing
     * left under its centre, is built again: arrivals would fall into the void with their cargo.
     */
    public static ChunkCoordinates ensure(World w) {
        if (!Config.landingPlatform || !isSpace(w)) return null;
        Data d = data(w);
        boolean first = !d.built;
        if (first) {
            ChunkCoordinates s = w.getSpawnPoint();
            d.built = true;
            d.x = s.posX;
            d.y = Y;
            d.z = s.posZ;
            d.markDirty();
            GTNHNihilo.LOG
                .info("Landing platform for dimension {} at {}, {}, {}", w.provider.dimensionId, d.x, d.y, d.z);
        }
        if (first || overVoid(w, d.x, d.y, d.z)) build(w, d.x, d.y, d.z);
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
    private static void build(World w, int x, int y, int z) {
        ImmutableBlockMeta stone = PlanetStones.stone(w);
        Block centre = stone == null ? Blocks.cobblestone : stone.getBlock();
        int meta = stone == null ? 0 : stone.getBlockMeta();
        for (int dx = -RADIUS; dx <= RADIUS; dx++) for (int dz = -RADIUS; dz <= RADIUS; dz++) {
            if (!w.isAirBlock(x + dx, y, z + dz)) continue;
            boolean mid = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
            w.setBlock(x + dx, y, z + dz, mid ? centre : Blocks.cobblestone, mid ? meta : 0, 3);
        }
    }

    // ---------------------------------------------------------------- events

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (!e.world.isRemote && isCarrier(e.entity) && isSpace(e.world)) pending.add(e.entity);
    }

    /** Nothing in this column from y down. */
    private static boolean overVoid(World w, int x, int y, int z) {
        for (int i = Math.min(y, w.getHeight() - 1); i >= 0; i--) if (!w.isAirBlock(x, i, z)) return false;
        return true;
    }

    @SubscribeEvent
    public void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        ensure(e.player.worldObj);
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END && !pending.isEmpty()) flushPending();
    }

    /** Runs the queued moves. */
    static void flushPending() {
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

    /**
     * Moves a lander (and its rider) or parachest over the platform, keeping its height. One with ground below
     * (reloaded with its chunk, or coming down over a base) stays on its course.
     */
    private static void steer(Entity e) {
        // a world closed since (single player: back to the menu with a lander still queued) is left alone
        if (e.isDead || !(e.worldObj instanceof WorldServer w)
            || DimensionManager.getWorld(w.provider.dimensionId) != w
            || !overVoid(
                w,
                MathHelper.floor_double(e.posX),
                MathHelper.floor_double(e.posY),
                MathHelper.floor_double(e.posZ)))
            return;
        ChunkCoordinates top = ensure(w);
        if (top == null) return;
        // parachests come down beside the lander, still on the platform
        double tx = top.posX + 0.5 + (PARACHEST != null && PARACHEST.isInstance(e) ? 3 : 0), tz = top.posZ + 0.5;
        int bx = MathHelper.floor_double(tx);
        if (overVoid(w, bx, top.posY - 1, top.posZ)) w.setBlock(bx, top.posY - 1, top.posZ, Blocks.cobblestone);
        // the lander keeps ticking only with its surroundings loaded
        int cx = top.posX >> 4, cz = top.posZ >> 4;
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) w.theChunkProviderServer.loadChunk(cx + i, cz + j);
        moveEntity(w, e, tx, e.posY, tz);
        if (e.riddenByEntity instanceof EntityPlayerMP p) {
            e.updateRiderPosition();
            p.fallDistance = 0;
            if (p.playerNetServerHandler != null) {
                p.playerNetServerHandler.setPlayerLocation(p.posX, p.posY, p.posZ, p.rotationYaw, p.rotationPitch);
                w.getPlayerManager()
                    .updatePlayerPertinentChunks(p);
            }
        }
    }

    /** Sets the position and moves the entity to its new chunk's list right away. */
    private static void moveEntity(WorldServer w, Entity e, double x, double y, double z) {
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
            w.getChunkFromChunkCoords(ncx, ncz)
                .addEntity(e);
        }
    }
}
