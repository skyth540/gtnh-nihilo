package com.skyth.gtnhnihilo;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;

/** GTNH Nihilo: turns GT New Horizons into an all-void skyblock. */
@Mod(
    modid = GTNHNihilo.MODID,
    version = Tags.VERSION,
    name = "GTNH Nihilo",
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "required-after:gregtech;after:bartworks")
public class GTNHNihilo {

    public static final String MODID = "gtnhnihilo";
    public static final Logger LOG = LogManager.getLogger(MODID);

    @SidedProxy(clientSide = "com.skyth.gtnhnihilo.ClientProxy", serverSide = "com.skyth.gtnhnihilo.CommonProxy")
    public static CommonProxy proxy;

    @Mod.Instance(MODID)
    public static GTNHNihilo instance;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
        if (cpw.mods.fml.common.Loader.isModLoaded("Waila")) {
            cpw.mods.fml.common.event.FMLInterModComms
                .sendMessage("Waila", "register", "com.skyth.gtnhnihilo.compat.WailaSluice.register");
            cpw.mods.fml.common.event.FMLInterModComms
                .sendMessage("Waila", "register", "com.skyth.gtnhnihilo.compat.WailaNihilo.register");
        }
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    /** All mods' ore names and recipes are in. */
    @Mod.EventHandler
    public void loadComplete(cpw.mods.fml.common.event.FMLLoadCompleteEvent event) {
        com.skyth.gtnhnihilo.recipe.ToolAssembly.init();
        if (Config.gridToolRules) com.skyth.gtnhnihilo.recipe.GridToolRules.init();
        if (Config.voidMachines) com.skyth.gtnhnihilo.voidmine.SkyVoid.loadComplete(); // after bartworks' tables
        if (Config.sieving) {
            com.skyth.gtnhnihilo.content.CrushedStones.init(); // planet stone -> crushed -> dust
            com.skyth.gtnhnihilo.recipe.SifterVeins.init(); // GT's Sifter: one recipe per vein
            com.skyth.gtnhnihilo.recipe.SkyRecipeMaps.populateOrePools(); // gravel, sand, netherrack pools
        }
    }

    /**
     * Worlds from before the gases were liquefied: their gas blocks become the liquid's. The Tool Crafting Table moved
     * to Sky Horizons: with it installed, old tables become its table.
     */
    @Mod.EventHandler
    public void missingMappings(cpw.mods.fml.common.event.FMLMissingMappingsEvent event) {
        com.skyth.gtnhnihilo.content.LiquefiedGases.remap(event);
        for (cpw.mods.fml.common.event.FMLMissingMappingsEvent.MissingMapping m : event.get()) {
            if (!"gtnhnihilo:tool_table".equals(m.name)) continue;
            net.minecraft.block.Block moved = cpw.mods.fml.common.registry.GameRegistry
                .findBlock("skyhorizons", "tool_table");
            if (moved == null) continue;
            if (m.type == cpw.mods.fml.common.registry.GameRegistry.Type.BLOCK) m.remap(moved);
            else m.remap(net.minecraft.item.Item.getItemFromBlock(moved));
        }
    }

    @Mod.EventHandler
    public void serverStarted(cpw.mods.fml.common.event.FMLServerStartedEvent event) {
        proxy.serverStarted(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        proxy.serverStarting(event);
    }
}
