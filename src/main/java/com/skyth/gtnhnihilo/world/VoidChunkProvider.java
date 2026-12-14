package com.skyth.gtnhnihilo.world;

import java.util.List;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.util.IProgressUpdate;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

import com.skyth.gtnhnihilo.GTNHNihilo;

/**
 * Empty terrain that keeps everything else about the dimension: its name, biome map, mob spawn lists and structure
 * bounding boxes (e.g. Nether fortress spawn zones). The original generator may still run, but its blocks are thrown
 * away and its decoration step is skipped.
 */
public class VoidChunkProvider implements IChunkProvider {

    private final World world;
    private final IChunkProvider original;
    private final boolean runOriginal;
    private boolean originalFailed;
    /** Ocean-type worlds: the sea this dimension is filled with (water, lava, Ender Goo...), or null for void. */
    private final VoidWorlds.Sea sea;

    public VoidChunkProvider(World world, IChunkProvider original, boolean runOriginal) {
        this.world = world;
        this.original = original;
        this.runOriginal = runOriginal;
        this.sea = VoidWorlds.sea(world);
    }

    public IChunkProvider getOriginal() {
        return original;
    }

    @Override
    public Chunk provideChunk(int chunkX, int chunkZ) {
        if (runOriginal && !originalFailed) {
            try {
                // Let the original generator pick biomes and register structure starts (fortress spawns etc.),
                // then throw its blocks away. The chunk's biome storage is kept as-is: EndlessIDs replaces the
                // vanilla byte[] biome array and crashes if it is read or written the vanilla way.
                Chunk generated = original.provideChunk(chunkX, chunkZ);
                if (generated != null) {
                    clearBlocks(generated);
                    if (sea != null) {
                        fillOcean(generated, sea.block, sea.top);
                        generated.generateSkylightMap();
                    }
                    return generated;
                }
            } catch (Throwable t) {
                originalFailed = true;
                GTNHNihilo.LOG.warn(
                    "Original generator {} failed in dimension {}; using biome-only void from now on",
                    original.getClass()
                        .getName(),
                    world.provider.dimensionId,
                    t);
            }
        }
        // Biomes left unset are filled in lazily from the world's chunk manager.
        Chunk chunk = new Chunk(world, chunkX, chunkZ);
        if (sea != null) fillOcean(chunk, sea.block, sea.top);
        chunk.generateSkylightMap();
        return chunk;
    }

    /** Ocean world type: bedrock at y 0, the sea's fluid from y 1 up to {@code top}. */
    public static void fillOcean(Chunk chunk, net.minecraft.block.Block fluid, int top) {
        ExtendedBlockStorage[] s = chunk.getBlockStorageArray();
        boolean sky = !chunk.worldObj.provider.hasNoSky;
        for (int y = 0; y <= top && (y >> 4) < s.length; y++) {
            if (s[y >> 4] == null) s[y >> 4] = new ExtendedBlockStorage(y & ~15, sky);
            net.minecraft.block.Block b = y == 0 ? net.minecraft.init.Blocks.bedrock : fluid;
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) s[y >> 4].func_150818_a(x, y & 15, z, b);
        }
    }

    @SuppressWarnings("rawtypes")
    private static void clearBlocks(Chunk chunk) {
        chunk.setStorageArrays(new ExtendedBlockStorage[chunk.getBlockStorageArray().length]);
        chunk.chunkTileEntityMap.clear();
        for (List list : chunk.entityLists) {
            list.clear();
        }
        chunk.generateSkylightMap();
    }

    @Override
    public Chunk loadChunk(int chunkX, int chunkZ) {
        return provideChunk(chunkX, chunkZ);
    }

    @Override
    public boolean chunkExists(int chunkX, int chunkZ) {
        return true;
    }

    /**
     * No decoration, ores, trees or structures. Mod world generators are blocked separately. Only the End's stock
     * bosses still generate (dragon, chaos islands; see VoidBosses).
     */
    @Override
    public void populate(IChunkProvider provider, int chunkX, int chunkZ) {
        if (com.skyth.gtnhnihilo.Config.voidBosses)
            com.skyth.gtnhnihilo.endgame.VoidBosses.populate(world, chunkX, chunkZ);
    }

    @Override
    public boolean saveChunks(boolean all, IProgressUpdate progress) {
        return true;
    }

    @Override
    public boolean unloadQueuedChunks() {
        return false;
    }

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public String makeString() {
        return "GTNHNihiloVoid(" + original.makeString() + ")";
    }

    @SuppressWarnings("rawtypes")
    @Override
    public List getPossibleCreatures(EnumCreatureType type, int x, int y, int z) {
        return original.getPossibleCreatures(type, x, y, z);
    }

    @Override
    public ChunkPosition func_147416_a(World world, String structure, int x, int y, int z) {
        return original.func_147416_a(world, structure, x, y, z);
    }

    @Override
    public int getLoadedChunkCount() {
        return 0;
    }

    @Override
    public void recreateStructures(int chunkX, int chunkZ) {
        if (runOriginal && !originalFailed) {
            try {
                original.recreateStructures(chunkX, chunkZ);
            } catch (Throwable t) {
                originalFailed = true;
            }
        }
    }

    @Override
    public void saveExtraData() {
        original.saveExtraData();
    }
}
