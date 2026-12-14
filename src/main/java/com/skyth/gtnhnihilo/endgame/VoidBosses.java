package com.skyth.gtnhnihilo.endgame;

import java.util.Random;

import net.minecraft.block.BlockFalling;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.brandon3055.draconicevolution.api.GeneratorOverride;
import com.skyth.gtnhnihilo.GTNHNihilo;

import cpw.mods.fml.common.Loader;

/**
 * The void End keeps its stock bosses, made by the stock generators. No summon, no new structure.
 * <ul>
 * <li><b>Ender Dragon</b>: the End's own biome decorator runs for chunk (0,0), exactly as the End chunk provider
 * would. In GTNH that is Hardcore Ender Expansion's decorator, which spawns HEE's dragon at (0,128,0); without HEE it
 * is vanilla's. Its other features need end stone underneath (spikes, end powder) or are far from the centre, so in
 * the void only the dragon appears. Killing it builds the exit portal with the egg on top. Later fights: Et Futurum's
 * End crystals on that exit portal, or HEE's temple, which regenerates the End (and this hook runs again).</li>
 * <li><b>Chaos Guardian</b>: Draconic Evolution's chaos-island generator runs for the chunks of each island (the
 * island grid, every "Chaos Island Separation" blocks). Island, crystals and guardian appear as in GTNH, where GT's
 * Chaos Locator finds them.</li>
 * </ul>
 * Called from the void chunk provider's populate step; costs two comparisons for every other chunk.
 */
public final class VoidBosses {

    /** Same reach as Draconic Evolution's own island generator. */
    static final int CHAOS_REACH = 180;
    private static final boolean DE = Loader.isModLoaded("DraconicEvolution");

    private VoidBosses() {}

    public static void populate(World world, int chunkX, int chunkZ) {
        if (world.provider.dimensionId != 1 || world.isRemote) return;
        if (chunkX == 0 && chunkZ == 0) decorateCentre(world);
        if (DE) Chaos.populate(world, chunkX, chunkZ);
    }

    /** Runs the End biome's decorator on chunk (0,0), as ChunkProviderEnd.populate does. */
    private static void decorateCentre(World world) {
        BiomeGenBase biome = world.getBiomeGenForCoords(16, 16);
        BlockFalling.fallInstantly = true;
        try {
            biome.decorate(world, new Random(world.getSeed()), 0, 0);
            GTNHNihilo.LOG.info("Void End: ran the {} decorator on the centre chunk (dragon)", biome.biomeName);
        } catch (Throwable t) {
            GTNHNihilo.LOG.warn("Void End: the End decorator failed on the centre chunk", t);
        } finally {
            BlockFalling.fallInstantly = false;
        }
    }

    /** The island centre whose island reaches this chunk, or null. Null without Draconic Evolution. */
    public static ChunkCoordinates chaosCentre(int chunkX, int chunkZ) {
        return DE ? Chaos.centre(chunkX, chunkZ) : null;
    }

    /** Only loaded when Draconic Evolution is. */
    private static final class Chaos {

        static ChunkCoordinates centre(int chunkX, int chunkZ) {
            ChunkCoordinates c = GeneratorOverride.getNearestChaosIslandCenter(chunkX, chunkZ);
            if (c == null || Math.abs(chunkX * 16 - c.posX) > CHAOS_REACH
                || Math.abs(chunkZ * 16 - c.posZ) > CHAOS_REACH) return null;
            return c;
        }

        static void populate(World world, int chunkX, int chunkZ) {
            ChunkCoordinates c = centre(chunkX, chunkZ);
            if (c == null) return;
            Random r = new Random(world.getSeed() ^ (chunkX * 341873128712L + chunkZ * 132897987541L));
            try {
                GeneratorOverride.generateChaosChunk(world, chunkX, chunkZ, c.posX, c.posZ, r);
            } catch (Throwable t) {
                GTNHNihilo.LOG.warn("Void End: chaos island chunk {},{} failed", chunkX, chunkZ, t);
            }
        }
    }
}
