package com.skyth.gtnhnihilo;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.skyth.gtnhnihilo.content.CrushedStones;
import com.skyth.gtnhnihilo.content.ItemStringberry;
import com.skyth.gtnhnihilo.recipe.GridToolRules;
import com.skyth.gtnhnihilo.recipe.SifterVeins;
import com.skyth.gtnhnihilo.recipe.SkyRecipeMaps;
import com.skyth.gtnhnihilo.recipe.ToolAssembly;
import com.skyth.gtnhnihilo.voidmine.SkyVoid;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLInterModComms;
import cpw.mods.fml.common.event.FMLLoadCompleteEvent;
import cpw.mods.fml.common.event.FMLMissingMappingsEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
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

    private static final Set<String> RETIRED = new HashSet<>(
        Arrays.asList(
            "gtnhnihilo:sluice_steel",
            "gtnhnihilo:sluice_aluminium",
            "gtnhnihilo:sluice_stainless",
            "gtnhnihilo:sluice_titanium",
            "gtnhnihilo:sluice_tungstensteel",
            "gtnhnihilo:tool_table"));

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
        if (Loader.isModLoaded("Waila")) {
            FMLInterModComms.sendMessage("Waila", "register", "com.skyth.gtnhnihilo.compat.WailaSluice.register");
            FMLInterModComms.sendMessage("Waila", "register", "com.skyth.gtnhnihilo.compat.WailaNihilo.register");
        }
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }

    /** All mods' ore names and recipes are in. */
    @Mod.EventHandler
    public void loadComplete(FMLLoadCompleteEvent event) {
        ToolAssembly.init();
        if (Config.gridToolRules) GridToolRules.init();
        ItemStringberry.loadComplete();
        if (Config.voidMachines) SkyVoid.loadComplete(); // after bartworks' tables
        if (Config.sieving) {
            CrushedStones.init(); // planet stone -> crushed -> dust
            SifterVeins.init(); // GT's Sifter: one recipe per vein
            SkyRecipeMaps.populateOrePools(); // gravel, sand, netherrack pools
        }
    }

    /** Worlds from before the metal sluices were dropped: they disappear without Forge's missing-blocks screen. */
    @Mod.EventHandler
    public void missingMappings(FMLMissingMappingsEvent event) {
        for (FMLMissingMappingsEvent.MissingMapping m : event.get()) if (RETIRED.contains(m.name)) m.ignore();
    }

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        proxy.serverStarted(event);
    }

    @Mod.EventHandler
    public void serverStarting(FMLServerStartingEvent event) {
        proxy.serverStarting(event);
    }
}
