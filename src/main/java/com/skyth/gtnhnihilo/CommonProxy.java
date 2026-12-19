package com.skyth.gtnhnihilo;

import net.minecraftforge.common.MinecraftForge;

import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.recipe.BarrelRegistry;
import com.skyth.gtnhnihilo.recipe.CrucibleRegistry;
import com.skyth.gtnhnihilo.recipe.PebblingHandler;
import com.skyth.gtnhnihilo.recipe.SieveRegistry;
import com.skyth.gtnhnihilo.recipe.SkyRecipeMaps;
import com.skyth.gtnhnihilo.world.SpawnIsland;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;

public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {
        Config.synchronizeConfiguration(event.getSuggestedConfigurationFile());
        GTNHNihilo.LOG.info("GTNHNihilo {} loading", Tags.VERSION);
        QuestBook.sync(event.getModConfigurationDirectory()); // before BetterQuesting reads its default quests
        SkyContent.preInit();
        // blocks the Biome Shrine's lightning throws into the sky; clients run the same flight
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            com.skyth.gtnhnihilo.living.ThrownBlock.class,
            "thrown_block",
            0,
            GTNHNihilo.instance,
            160,
            20,
            false);
        Net.init();
        if (Config.voidEnabled) com.skyth.gtnhnihilo.world.NihiloWorldType.register(); // the void world type
        if (Config.stoneGeneration) com.skyth.gtnhnihilo.content.SkyFluids.preInit(); // chorus juice, fluid blocks
        if (Config.voidMachines) com.skyth.gtnhnihilo.voidmine.SkyVoid.register(); // Void Extractor / Pump / Excavator
        if (Config.livingMachines) com.skyth.gtnhnihilo.living.SkyLiving.register(); // Biome Changer, Genesis Chamber
        if (Config.steamMachines) com.skyth.gtnhnihilo.steam.SkySteam.register(Config.sieving); // Stone Gen, Sluice
        if (Config.peltier) com.skyth.gtnhnihilo.peltier.SkyPeltier.register(); // Dimensional Peltier Generator and
                                                                                // Array
        com.skyth.gtnhnihilo.endgame.DungeonBeacons.register(); // module dungeonBeacons, needs Galacticraft
        if (Config.nodeSeeds) com.skyth.gtnhnihilo.magic.NodeSeeds.preInit(); // item only, with Thaumcraft
        // touch the recipe maps so GT's NEI plugin sees them (owner mod = GTNHNihilo)
        GTNHNihilo.LOG.debug("Recipe map {}", SkyRecipeMaps.SLUICE.unlocalizedName);
    }

    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new SpawnIsland());
        if (Config.livingMachines) FMLCommonHandler.instance()
            .bus()
            .register(new com.skyth.gtnhnihilo.living.ShrineDecay.Ticker()); // Biome Shrine changes wear off
        if (Config.stoneGeneration)
            MinecraftForge.EVENT_BUS.register(new com.skyth.gtnhnihilo.content.FluidNature.Swim());
        MinecraftForge.EVENT_BUS.register(new com.skyth.gtnhnihilo.world.OceanSpawns());
        if (Config.sieving) MinecraftForge.EVENT_BUS.register(new PebblingHandler());
        if (com.skyth.gtnhnihilo.content.SkyContent.sluice != null) // the Tungstensteel sluice's sneak-click filter
            MinecraftForge.EVENT_BUS.register(new com.skyth.gtnhnihilo.content.BlockSluice.SneakUse());
        // gravel <-> Twilight Gravel by where it drops; hammered cobble around a frame flies to the player
        if (com.skyth.gtnhnihilo.content.SkyContent.twilightGravel != null)
            MinecraftForge.EVENT_BUS.register(new com.skyth.gtnhnihilo.content.BlockTwilightGravel.Swap());
        if (com.skyth.gtnhnihilo.content.SkyContent.cobbleGen != null)
            MinecraftForge.EVENT_BUS.register(new com.skyth.gtnhnihilo.content.BlockCobbleGen.Pull());
        MinecraftForge.EVENT_BUS.register(new com.skyth.gtnhnihilo.recipe.VisceraBoneMeal()); // hammered Viscera: bone
                                                                                              // meal
        if (Config.sieving) FMLCommonHandler.instance()
            .bus()
            .register(new com.skyth.gtnhnihilo.recipe.InWaterCrafting()); // Reclamation Bone Meal in water
        if (Config.voidRescue) FMLCommonHandler.instance()
            .bus()
            .register(new com.skyth.gtnhnihilo.world.VoidRescue()); // void rescue, arrival platforms
        if (Config.voidEnabled) MinecraftForge.EVENT_BUS.register(new com.skyth.gtnhnihilo.world.VoidGraves()); // void
                                                                                                                // deaths:
                                                                                                                // grave
                                                                                                                // at
                                                                                                                // spawn
        if (Config.voidEnabled) FMLCommonHandler.instance()
            .bus()
            .register(new com.skyth.gtnhnihilo.world.FortressFinder()); // nearest Nether fortress on arrival
        if (Config.landingPlatform) {
            com.skyth.gtnhnihilo.world.LandingPlatforms lp = new com.skyth.gtnhnihilo.world.LandingPlatforms();
            MinecraftForge.EVENT_BUS.register(lp); // landers and parachests joining a space world
            FMLCommonHandler.instance()
                .bus()
                .register(lp); // player arrivals, moving landers at the end of the tick
        }
    }

    public void postInit(FMLPostInitializationEvent event) {
        if (Config.sieving) {
            PebblingHandler.init();
            SieveRegistry.init();
            BarrelRegistry.init();
            CrucibleRegistry.init();
            com.skyth.gtnhnihilo.recipe.ReclamationPool.init();
            com.skyth.gtnhnihilo.recipe.InWaterCrafting.init();
        }
        SkyContent.recipes();
        com.skyth.gtnhnihilo.recipe.VisceraBoneMeal.init(); // mortar + Viscera: bone meal
        if (Config.stoneGeneration) {
            com.skyth.gtnhnihilo.content.SkyFluids.postInit(); // buckets, chorus juice
            com.skyth.gtnhnihilo.recipe.RockBreakerStones.init();
        }
        if (Config.voidMachines) com.skyth.gtnhnihilo.voidmine.SkyVoid.recipes();
        if (Config.livingMachines) com.skyth.gtnhnihilo.living.SkyLiving.recipes();
        if (Config.endgame) com.skyth.gtnhnihilo.endgame.SkyEndgame.recipes(); // frame, end stone, obelisk, TF metals
        com.skyth.gtnhnihilo.endgame.DungeonBeacons.recipes(); // boss rooms of the void planets
        if (Config.steamMachines) com.skyth.gtnhnihilo.steam.SkySteam.recipes();
        if (Config.peltier) com.skyth.gtnhnihilo.peltier.SkyPeltier.recipes();
        if (Config.sieving) SkyRecipeMaps.populate();
        if (Config.ae2Presses && cpw.mods.fml.common.Loader.isModLoaded("appliedenergistics2"))
            com.skyth.gtnhnihilo.recipe.AE2Presses.recipes();
        if (Config.magicIntegration) com.skyth.gtnhnihilo.magic.SkyMagic.postInit(); // Thaumcraft, Botania, Blood Magic
    }

    public void serverStarting(FMLServerStartingEvent event) {
        if (com.skyth.gtnhnihilo.dev.Showcase.enabled())
            event.registerServerCommand(new com.skyth.gtnhnihilo.dev.Showcase()); // dev only
    }

    public void serverStarted(cpw.mods.fml.common.event.FMLServerStartedEvent event) {
        if (com.skyth.gtnhnihilo.dev.ReachDump.enabled()) com.skyth.gtnhnihilo.dev.ReachDump.run(); // dev only
        if (SelfTest.enabled()) SelfTest.run();
    }

    /** Client: shows a coloured lightning bolt. Nothing on the server. */
    public void colouredBolt(double x, double y, double z, int colour, int linger) {}

    public void chunkBiome(int cx, int cz, int biomeId) {}

    /** Client: a shrine's ritual state arrived (the sky darkens and far lightning plays while one runs nearby). */
    public void shrineRitual(com.skyth.gtnhnihilo.living.TileBiomeShrine t) {}

    public void burst(double x, double y, double z, net.minecraft.nbt.NBTTagCompound fireworks) {}

    /** Client only: shows the Peltier link screen. */
    public void peltierScreen(com.skyth.gtnhnihilo.peltier.PeltierNet.Screen m) {}
}
