package com.skyth.gtnhnihilo.magic;

import net.minecraft.item.Item;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Node Seeds (module {@code nodeSeeds}): the way to pick an aura node's aspects in a world that grows no
 * nodes. The item lives here so it can be registered in preInit; its infusion and research are in
 * {@link ThaumicIntegration} with the rest of the GTNH Nihilo tab. Nothing here touches Thaumcraft classes unless
 * Thaumcraft is loaded.
 */
public final class NodeSeeds {

    /** Null without Thaumcraft or with the module off. */
    public static Item nodeSeed;
    /** The registered infusion (null until Thaumcraft's postInit part ran). */
    public static NodeSeedInfusion recipe;

    private NodeSeeds() {}

    /** preInit. */
    public static void preInit() {
        if (!Loader.isModLoaded("Thaumcraft")) return;
        nodeSeed = new ItemNodeSeed();
        GameRegistry.registerItem(nodeSeed, "node_seed");
    }
}
