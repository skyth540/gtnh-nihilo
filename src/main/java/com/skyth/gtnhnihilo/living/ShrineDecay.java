package com.skyth.gtnhnihilo.living;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.storage.WorldInfo;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.Net;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * A Biome Shrine change wears off after {@link Config#shrineChangeDays} days of world time (never at 0): the chunk goes
 * back to the biome it had before, with a short, heavy thunderstorm. Witchery's Brew of Shifting Seasons is the lasting
 * way.
 * <p>
 * Only columns that still have the shrine's biome go back, so a later Witchery change to part of the chunk stays. A
 * chunk that is not loaded when its time is up goes back when it next loads. A new ritual on the same chunk restarts
 * the timer; it still goes back to the biome from before the first one, unless something else changed the chunk since.
 */
public final class ShrineDecay {

    private static final String DATA = "gtnhnihilo_shrine_changes";
    private static final int CHECK_TICKS = 100;
    /** The storm: world rain and thunder for this long, if it wasn't raining already. */
    private static final int RAIN_TICKS = 400;
    /** Lightning over the chunk: this many strikes, this many ticks apart, in this colour. */
    private static final int STRIKES = 14, STRIKE_EVERY = 4, STRIKE_COLOUR = 0xC8D8FF;

    /** One changed chunk: the shrine's biome, the biome from before, and the world time it goes back. */
    public static final class Change {

        public final int cx, cz, biome, original;
        public final long expires;
        /** The biome of each column from before, if they weren't all the same; else null. */
        final int[] columns;

        Change(int cx, int cz, int biome, int original, long expires) {
            this(cx, cz, biome, original, expires, null);
        }

        Change(int cx, int cz, int biome, int original, long expires, int[] columns) {
            this.cx = cx;
            this.cz = cz;
            this.biome = biome;
            this.original = original;
            this.expires = expires;
            this.columns = columns;
        }
    }

    public static class Data extends WorldSavedData {

        public final Map<Long, Change> changes = new HashMap<>();
        /** Storms running now; not saved. */
        private final List<Storm> storms = new ArrayList<>();

        public Data(String name) {
            super(name);
        }

        @Override
        public void readFromNBT(NBTTagCompound t) {
            changes.clear();
            NBTTagList l = t.getTagList("changes", 10);
            for (int i = 0; i < l.tagCount(); i++) {
                NBTTagCompound c = l.getCompoundTagAt(i);
                Change ch = new Change(
                    c.getInteger("cx"),
                    c.getInteger("cz"),
                    c.getInteger("biome"),
                    c.getInteger("original"),
                    c.getLong("expires"),
                    c.getIntArray("columns").length == 256 ? c.getIntArray("columns") : null);
                changes.put(key(ch.cx, ch.cz), ch);
            }
        }

        @Override
        public void writeToNBT(NBTTagCompound t) {
            NBTTagList l = new NBTTagList();
            for (Change ch : changes.values()) {
                NBTTagCompound c = new NBTTagCompound();
                c.setInteger("cx", ch.cx);
                c.setInteger("cz", ch.cz);
                c.setInteger("biome", ch.biome);
                c.setInteger("original", ch.original);
                c.setLong("expires", ch.expires);
                if (ch.columns != null) c.setIntArray("columns", ch.columns);
                l.appendTag(c);
            }
            t.setTag("changes", l);
        }
    }

    /** A storm running over a chunk that just went back. */
    private static final class Storm {

        final int cx, cz;
        int tick;

        Storm(int cx, int cz) {
            this.cx = cx;
            this.cz = cz;
        }
    }

    private ShrineDecay() {}

    static long key(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xffffffffL);
    }

    public static Data data(World w) {
        Data d = (Data) w.perWorldStorage.loadData(Data.class, DATA);
        if (d == null) {
            d = new Data(DATA);
            w.perWorldStorage.setData(DATA, d);
        }
        return d;
    }

    public static long lifetimeTicks() {
        return Config.shrineChangeDays * 24000L;
    }

    /** Call before the shrine writes its biome: remembers the chunk's biome from before and when it goes back. */
    public static void record(World w, int cx, int cz, BiomeGenBase target) {
        if (Config.shrineChangeDays <= 0) return;
        Data d = data(w);
        Change old = d.changes.get(key(cx, cz));
        int now = w.getBiomeGenForCoords((cx << 4) + 8, (cz << 4) + 8).biomeID;
        boolean again = old != null && old.biome == now;
        int original = again ? old.original : now;
        int[] columns = again ? old.columns : mixed(w, cx, cz);
        if (original == target.biomeID && columns == null) d.changes.remove(key(cx, cz)); // back to the old biome:
                                                                                          // nothing to wear off
        else d.changes.put(
            key(cx, cz),
            new Change(cx, cz, target.biomeID, original, w.getTotalWorldTime() + lifetimeTicks(), columns));
        d.markDirty();
    }

    /** The biome of every column (z * 16 + x), or null if they are all the same. */
    private static int[] mixed(World w, int cx, int cz) {
        int[] columns = new int[256];
        boolean mixed = false;
        for (int i = 0; i < 256; i++) {
            columns[i] = w.getBiomeGenForCoords((cx << 4) + (i & 15), (cz << 4) + (i >> 4)).biomeID;
            mixed |= columns[i] != columns[0];
        }
        return mixed ? columns : null;
    }

    /** The change on this chunk, or null. */
    public static Change get(World w, int cx, int cz) {
        return data(w).changes.get(key(cx, cz));
    }

    /** Sends every expired change in a loaded chunk back. Returns how many went back. */
    public static int revertExpired(WorldServer w) {
        Data d = data(w);
        long now = w.getTotalWorldTime();
        int n = 0;
        for (Iterator<Change> it = d.changes.values()
            .iterator(); it.hasNext();) {
            Change ch = it.next();
            if (ch.expires > now || !w.getChunkProvider()
                .chunkExists(ch.cx, ch.cz)) continue;
            it.remove();
            d.markDirty();
            revert(w, ch);
            n++;
        }
        return n;
    }

    private static void revert(WorldServer w, Change ch) {
        BiomeGenBase from = BiomeGenBase.getBiome(ch.biome), to = BiomeGenBase.getBiome(ch.original);
        if (from == null || to == null) return;
        int still = 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++)
            if (w.getBiomeGenForCoords((ch.cx << 4) + x, (ch.cz << 4) + z) == from) still++;
        if (still == 0) return; // changed again since (Witchery): leave it
        if (still == 256 && ch.columns == null) ChunkBiomes.setChunkBiome(w, ch.cx, ch.cz, to);
        else ChunkBiomes.setColumns(w, ch.cx, ch.cz, from, to, ch.columns);
        GTNHNihilo.LOG.info(
            "Biome Shrine change at chunk {},{} wore off: {} back to {}",
            ch.cx,
            ch.cz,
            from.biomeName,
            to.biomeName);
        storm(w, ch.cx, ch.cz);
    }

    /** World rain and thunder, and a burst of lightning across the chunk, if a player is near enough to see it. */
    private static void storm(WorldServer w, int cx, int cz) {
        double x = (cx << 4) + 8, z = (cz << 4) + 8;
        boolean near = false;
        for (Object o : w.playerEntities)
            if (o instanceof EntityPlayerMP p && p.getDistanceSq(x, p.posY, z) < 160 * 160) near = true;
        if (!near) return;
        WorldInfo info = w.getWorldInfo();
        if (!info.isRaining()) {
            info.setRaining(true);
            info.setRainTime(RAIN_TICKS);
            info.setThundering(true);
            info.setThunderTime(RAIN_TICKS);
        }
        data(w).storms.add(new Storm(cx, cz));
    }

    private static void stormTick(WorldServer w, Storm s) {
        if (s.tick % STRIKE_EVERY != 0) return;
        int x = (s.cx << 4) + w.rand.nextInt(16), z = (s.cz << 4) + w.rand.nextInt(16);
        int y = Math.max(1, w.getHeightValue(x, z));
        Net.bolt(w, x + 0.5, y, z + 0.5, STRIKE_COLOUR);
        // the first crack is heard from anywhere, like vanilla lightning; the rest nearby
        w.playSoundEffect(
            x + 0.5,
            y,
            z + 0.5,
            "ambient.weather.thunder",
            s.tick == 0 ? 10000.0F : 6.0F,
            0.7F + w.rand.nextFloat() * 0.3F);
        if (w.rand.nextInt(3) == 0) w.playSoundEffect(x + 0.5, y, z + 0.5, "random.explode", 2.0F, 0.8F);
    }

    /** Server tick: storms every tick, expiry checks every few seconds (Overworld only). */
    public static final class Ticker {

        @SubscribeEvent
        public void onWorldTick(TickEvent.WorldTickEvent e) {
            if (e.phase != TickEvent.Phase.END || e.world.provider.dimensionId != 0
                || !(e.world instanceof WorldServer w)) return;
            for (Iterator<Storm> it = data(w).storms.iterator(); it.hasNext();) {
                Storm s = it.next();
                stormTick(w, s);
                if (++s.tick >= STRIKES * STRIKE_EVERY) it.remove();
            }
            if (w.getTotalWorldTime() % CHECK_TICKS == 0) revertExpired(w);
        }
    }
}
