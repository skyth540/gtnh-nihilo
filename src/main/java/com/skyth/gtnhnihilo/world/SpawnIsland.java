package com.skyth.gtnhnihilo.world;

import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenTrees;
import net.minecraftforge.event.world.WorldEvent;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.GTNHNihilo;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** SkyFactory-style start: one dirt block with an oak tree on it, player spawns on top of the tree. */
public class SpawnIsland {

    @SubscribeEvent
    public void onCreateSpawn(WorldEvent.CreateSpawnPosition event) {
        World world = event.world;
        if (world.isRemote || world.provider.dimensionId != 0 || !VoidWorlds.isVoid(world)) {
            return;
        }
        event.setCanceled(true); // skip vanilla's search for a grass block (there is none)

        int x = 0, z = 0, y = spawnY(world);
        world.setBlock(x, y, z, Blocks.dirt);

        Random rand = new Random(world.getSeed());
        boolean grown = false;
        for (int attempt = 0; attempt < 20 && !grown; attempt++) {
            grown = new WorldGenTrees(true).generate(world, rand, x, y + 1, z);
        }
        if (!grown) { // fallback: a plain trunk with a leaf cap
            for (int i = 1; i <= 5; i++) {
                world.setBlock(x, y + i, z, Blocks.log);
            }
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    for (int dy = 4; dy <= 6; dy++) {
                        if (world.isAirBlock(x + dx, y + dy, z + dz)) {
                            world.setBlock(x + dx, y + dy, z + dz, Blocks.leaves);
                        }
                    }
                }
            }
        }

        int top = y + 1; // first air block above the tree
        while (top < world.getHeight() - 2 && !world.isAirBlock(x, top, z)) {
            top++;
        }
        world.getWorldInfo()
            .setSpawnPosition(x, top, z);
        GTNHNihilo.LOG.info("Spawn island created at {},{},{}; spawn on top of the tree at y={}", x, y, z, top);
    }

    /** Height of the starting dirt block: in an ocean world it takes the sea's top layer, level with the water. */
    public static int spawnY(World world) {
        return VoidWorlds.isOceanOverworld(world.provider) ? Config.oceanWaterTop : Config.spawnIslandHeight;
    }
}
