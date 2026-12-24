package com.skyth.gtnhnihilo.living;

import java.lang.reflect.Method;
import java.util.Arrays;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.play.server.S21PacketChunkData;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.Net;

/**
 * Reads and rewrites the biome of a chunk. EndlessIDs (in the pack) keeps biomes in a short array of its own and throws
 * when vanilla's byte array is touched, so writes go to whichever of the two the chunk really uses.
 */
public final class ChunkBiomes {

    /** EndlessIDs' {@code Chunk.getBiomeShortArray()}, or null without EndlessIDs. */
    private static final Method SHORT_ARRAY = shortArrayMethod();

    private ChunkBiomes() {}

    private static Method shortArrayMethod() {
        try {
            return Chunk.class.getMethod("getBiomeShortArray");
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    /** The chunk's live EndlessIDs biome array, or null without EndlessIDs. */
    private static short[] shortArray(Chunk c) {
        if (SHORT_ARRAY == null) return null;
        try {
            return (short[]) SHORT_ARRAY.invoke(c);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("EndlessIDs biome array not readable", e);
        }
    }

    private static void fill(Chunk c, BiomeGenBase b) {
        short[] wide = shortArray(c);
        if (wide != null) Arrays.fill(wide, (short) b.biomeID);
        else Arrays.fill(c.getBiomeArray(), (byte) b.biomeID);
        c.setChunkModified();
    }

    /** Whether every column of the chunk has the biome. */
    public static boolean chunkIs(World w, int cx, int cz, BiomeGenBase b) {
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++) if (w.getBiomeGenForCoords((cx << 4) + x, (cz << 4) + z) != b) return false;
        return true;
    }

    /** Server side: gives the whole chunk the biome and tells the clients, which redraw it. */
    public static void setChunkBiome(World w, int cx, int cz, BiomeGenBase b) {
        fill(w.getChunkFromChunkCoords(cx, cz), b);
        if (w instanceof WorldServer ws) Net.biome(ws, cx, cz, b.biomeID);
    }

    /**
     * Sets only the columns that have biome {@code from} to {@code to}, or to their own id in {@code each} (z * 16 + x)
     * unless that is null, then resends the chunk to the players who see
     * it (the biome packet covers whole chunks only).
     */
    public static void setColumns(World w, int cx, int cz, BiomeGenBase from, BiomeGenBase to, int[] each) {
        Chunk c = w.getChunkFromChunkCoords(cx, cz);
        short[] wide = shortArray(c);
        byte[] narrow = wide == null ? c.getBiomeArray() : null;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            if (w.getBiomeGenForCoords((cx << 4) + x, (cz << 4) + z) != from) continue;
            int i = z << 4 | x, id = each == null ? to.biomeID : each[i];
            if (wide != null) wide[i] = (short) id;
            else narrow[i] = (byte) id;
        }
        c.setChunkModified();
        if (w instanceof WorldServer ws)
            for (Object o : ws.playerEntities) if (o instanceof EntityPlayerMP p && ws.getPlayerManager()
                .isPlayerWatchingChunk(p, cx, cz))
                p.playerNetServerHandler.sendPacket(new S21PacketChunkData(c, true, 65535));
    }

    /** Client side: writes the chunk's biome and redraws it at once. */
    public static void setChunkBiomeClient(World w, int cx, int cz, int biomeId) {
        BiomeGenBase b = BiomeGenBase.getBiome(biomeId);
        if (b == null || !w.getChunkProvider()
            .chunkExists(cx, cz)) return;
        fill(w.getChunkFromChunkCoords(cx, cz), b);
        redrawAngelica(cx, cz);
        // vanilla renderer: one block past each side too, since grass colour blends across chunk edges
        w.markBlockRangeForRenderUpdate((cx << 4) - 1, 0, (cz << 4) - 1, (cx << 4) + 16, 255, (cz << 4) + 16);
    }

    /**
     * Angelica keeps copies of chunk sections and their biomes, and rebuilds the colours only when told the biomes
     * changed. It hears that from vanilla's byte array, not from EndlessIDs'.
     */
    private static void redrawAngelica(int cx, int cz) {
        try {
            Object renderer = Class.forName("com.gtnewhorizons.angelica.rendering.celeritas.CeleritasWorldRenderer")
                .getMethod("getInstanceOrNull")
                .invoke(null);
            if (renderer == null || !(Boolean) renderer.getClass()
                .getMethod("isActive")
                .invoke(renderer)) return;
            Object manager = renderer.getClass()
                .getMethod("getRenderSectionManager")
                .invoke(renderer);
            manager.getClass()
                .getMethod("onBiomesChanged", int.class, int.class)
                .invoke(manager, cx, cz);
        } catch (ClassNotFoundException e) {
            // no Angelica
        } catch (ReflectiveOperationException | LinkageError e) {
            GTNHNihilo.LOG.warn("Angelica did not redraw the biome of chunk {},{}", cx, cz, e);
        }
    }
}
