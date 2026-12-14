package com.skyth.gtnhnihilo.world;

import java.util.List;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.event.world.WorldEvent;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.GTNHNihilo;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Vanilla's ocean biome spawns no animals, so an ocean world's Overworld (all ocean) would have no pigs, cows, sheep or
 * chickens on any grass you lay down, where a sky world's plains have them. When an ocean world loads, the ocean
 * biome gets the plains' animal spawns (they still need lit grass, so the sea itself stays empty).
 */
public class OceanSpawns {

    @SubscribeEvent
    public void load(WorldEvent.Load e) {
        if (e.world.isRemote || !VoidWorlds.isOceanOverworld(e.world.provider)) return;
        apply();
    }

    @SuppressWarnings("unchecked")
    public static int apply() {
        BiomeGenBase ocean = BiomeGenBase.getBiome(Config.oceanBiomeId);
        if (ocean == null || ocean == BiomeGenBase.plains) return 0;
        List<BiomeGenBase.SpawnListEntry> to = ocean.getSpawnableList(EnumCreatureType.creature);
        int added = 0;
        for (BiomeGenBase.SpawnListEntry s : (List<BiomeGenBase.SpawnListEntry>) BiomeGenBase.plains
            .getSpawnableList(EnumCreatureType.creature)) {
            boolean has = false;
            for (BiomeGenBase.SpawnListEntry t : to) if (t.entityClass == s.entityClass) has = true;
            if (has) continue;
            to.add(new BiomeGenBase.SpawnListEntry(s.entityClass, s.itemWeight, s.minGroupCount, s.maxGroupCount));
            added++;
        }
        if (added > 0) GTNHNihilo.LOG.info("Ocean world: {} animal spawns added to {}", added, ocean.biomeName);
        return added;
    }
}
