package com.skyth.gtnhnihilo.world;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.BiomeGenBase.SpawnListEntry;
import net.minecraftforge.event.world.WorldEvent;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.GTNHNihilo;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Vanilla's ocean biome spawns no animals, so an ocean world's Overworld (all ocean) would have no pigs, cows, sheep or
 * chickens on any grass you lay down, where a sky world's plains have them. While an ocean world is open, the ocean
 * biome has the plains' animal spawns (they still need lit grass, so the sea itself stays empty).
 */
public class OceanSpawns {

    /** What we added, to take out again when another kind of world is opened: biomes outlive worlds. */
    private final List<SpawnListEntry> added = new ArrayList<>();

    @SubscribeEvent
    @SuppressWarnings("unchecked")
    public void load(WorldEvent.Load e) {
        if (e.world.isRemote || e.world.provider.dimensionId != 0) return;
        BiomeGenBase ocean = BiomeGenBase.getBiome(Config.oceanBiomeId);
        if (ocean == null || ocean == BiomeGenBase.plains) return; // null: oceanBiomeId is no biome
        List<SpawnListEntry> spawns = ocean.getSpawnableList(EnumCreatureType.creature);
        spawns.removeAll(added);
        added.clear();
        if (!VoidWorlds.isOceanOverworld(e.world.provider)) return;
        for (SpawnListEntry s : (List<SpawnListEntry>) BiomeGenBase.plains.getSpawnableList(EnumCreatureType.creature))
            if (spawns.stream()
                .noneMatch(t -> t.entityClass == s.entityClass))
                added.add(new SpawnListEntry(s.entityClass, s.itemWeight, s.minGroupCount, s.maxGroupCount));
        spawns.addAll(added);
        GTNHNihilo.LOG.info("Ocean world: {} animal spawns added to {}", added.size(), ocean.biomeName);
    }
}
