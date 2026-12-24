package com.skyth.gtnhnihilo;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.MinecraftForge;

import com.skyth.gtnhnihilo.content.BlockCobbleGen;
import com.skyth.gtnhnihilo.content.BlockStringberryBush;
import com.skyth.gtnhnihilo.content.BlockTwilightGravel;
import com.skyth.gtnhnihilo.content.DimensionAirs;
import com.skyth.gtnhnihilo.content.FluidNature;
import com.skyth.gtnhnihilo.content.LiquefiedGases;
import com.skyth.gtnhnihilo.content.RottenViscera;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.content.SkyFluids;
import com.skyth.gtnhnihilo.dev.ReachDump;
import com.skyth.gtnhnihilo.dev.Showcase;
import com.skyth.gtnhnihilo.endgame.DungeonBeacons;
import com.skyth.gtnhnihilo.endgame.SkyEndgame;
import com.skyth.gtnhnihilo.living.ShrineDecay;
import com.skyth.gtnhnihilo.living.SkyLiving;
import com.skyth.gtnhnihilo.living.ThrownBlock;
import com.skyth.gtnhnihilo.living.TileBiomeShrine;
import com.skyth.gtnhnihilo.magic.NodeSeeds;
import com.skyth.gtnhnihilo.magic.SkyMagic;
import com.skyth.gtnhnihilo.peltier.PeltierNet;
import com.skyth.gtnhnihilo.peltier.SkyPeltier;
import com.skyth.gtnhnihilo.recipe.AE2Presses;
import com.skyth.gtnhnihilo.recipe.BarrelRegistry;
import com.skyth.gtnhnihilo.recipe.CrucibleRegistry;
import com.skyth.gtnhnihilo.recipe.InWaterCrafting;
import com.skyth.gtnhnihilo.recipe.PebblingHandler;
import com.skyth.gtnhnihilo.recipe.RecipeFitSelfTest;
import com.skyth.gtnhnihilo.recipe.ReclamationPool;
import com.skyth.gtnhnihilo.recipe.RockBreakerStones;
import com.skyth.gtnhnihilo.recipe.SieveRegistry;
import com.skyth.gtnhnihilo.recipe.SkyRecipeMaps;
import com.skyth.gtnhnihilo.recipe.VisceraBoneMeal;
import com.skyth.gtnhnihilo.steam.SkySteam;
import com.skyth.gtnhnihilo.voidmine.SkyVoid;
import com.skyth.gtnhnihilo.world.FortressFinder;
import com.skyth.gtnhnihilo.world.LandingPlatforms;
import com.skyth.gtnhnihilo.world.NihiloWorldType;
import com.skyth.gtnhnihilo.world.OceanSpawns;
import com.skyth.gtnhnihilo.world.SpawnIsland;
import com.skyth.gtnhnihilo.world.VoidGraves;
import com.skyth.gtnhnihilo.world.VoidRescue;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.event.FMLServerStartedEvent;
import cpw.mods.fml.common.event.FMLServerStartingEvent;
import cpw.mods.fml.common.eventhandler.EventBus;
import cpw.mods.fml.common.registry.EntityRegistry;

public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {
        Config.synchronizeConfiguration(event.getSuggestedConfigurationFile());
        GTNHNihilo.LOG.info("GTNHNihilo {} loading", Tags.VERSION);
        QuestBook.sync(event.getModConfigurationDirectory()); // before BetterQuesting reads its default quests
        if (SelfTest.enabled()) RecipeFitSelfTest.trackOwners();
        SkyContent.preInit();
        // blocks the Biome Shrine's lightning throws into the sky; clients run the same flight
        EntityRegistry.registerModEntity(ThrownBlock.class, "thrown_block", 0, GTNHNihilo.instance, 160, 20, false);
        Net.init();
        if (Config.voidEnabled) NihiloWorldType.register();
        if (Config.stoneGeneration) SkyFluids.preInit();
        if (Config.dimensionAirs) DimensionAirs.preInit();
        if (event.getSide()
            .isClient()) MinecraftForge.EVENT_BUS.register(new LiquefiedGases.Icons());
        if (Config.voidMachines) SkyVoid.register();
        if (Config.livingMachines) SkyLiving.register();
        if (Config.steamMachines) SkySteam.register(Config.sieving);
        if (Config.peltier) SkyPeltier.register();
        DungeonBeacons.register();
        if (Config.nodeSeeds) NodeSeeds.preInit();
        // touch the recipe maps so GT's NEI plugin sees them (owner mod = GTNHNihilo)
        GTNHNihilo.LOG.debug("Recipe map {}", SkyRecipeMaps.SLUICE.unlocalizedName);
    }

    public void init(FMLInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(new SpawnIsland());
        MinecraftForge.EVENT_BUS.register(new OceanSpawns());
        MinecraftForge.EVENT_BUS.register(new VisceraBoneMeal());
        if (Config.stoneGeneration) {
            MinecraftForge.EVENT_BUS.register(new FluidNature.Swim());
            MinecraftForge.EVENT_BUS.register(new SkyFluids.Scoop());
        }
        if (DungeonBeacons.item != null) MinecraftForge.EVENT_BUS.register(new DungeonBeacons.Relink());
        if (SkyContent.twilightGravel != null) MinecraftForge.EVENT_BUS.register(new BlockTwilightGravel.Swap());
        if (SkyContent.cobbleGen != null) MinecraftForge.EVENT_BUS.register(new BlockCobbleGen.Pull());

        EventBus fml = FMLCommonHandler.instance()
            .bus();
        if (Config.livingMachines) fml.register(new ShrineDecay.Ticker());
        fml.register(new RottenViscera.Rotting());
        if (Config.voidRescue) fml.register(new VoidRescue());
        if (Config.sieving) {
            MinecraftForge.EVENT_BUS.register(new PebblingHandler());
            fml.register(new InWaterCrafting());
        }
        if (Config.voidEnabled) {
            MinecraftForge.EVENT_BUS.register(new VoidGraves());
            fml.register(new FortressFinder());
        }
        if (Config.landingPlatform) {
            LandingPlatforms platforms = new LandingPlatforms();
            MinecraftForge.EVENT_BUS.register(platforms); // landers and parachests joining a space world
            fml.register(platforms); // player arrivals
        }
    }

    public void postInit(FMLPostInitializationEvent event) {
        if (Config.sieving) {
            PebblingHandler.init();
            SieveRegistry.init();
            BarrelRegistry.init();
            CrucibleRegistry.init();
            ReclamationPool.init();
            InWaterCrafting.init();
        }
        SkyContent.recipes();
        VisceraBoneMeal.init();
        if (SkyContent.stringberryBush != null) BlockStringberryBush.copyBerryRules();
        if (VisceraBoneMeal.viscera() != null) RottenViscera.removeFromChisels();
        if (Config.stoneGeneration) {
            SkyFluids.postInit();
            RockBreakerStones.init();
        }
        if (Config.dimensionAirs) DimensionAirs.recipes();
        if (Config.voidMachines) SkyVoid.recipes();
        if (Config.livingMachines) SkyLiving.recipes();
        if (Config.endgame) SkyEndgame.recipes();
        DungeonBeacons.recipes();
        if (Config.steamMachines) SkySteam.recipes();
        if (Config.peltier) SkyPeltier.recipes();
        if (Config.sieving) SkyRecipeMaps.populate();
        if (Config.ae2Presses && Loader.isModLoaded("appliedenergistics2")) AE2Presses.recipes();
        if (Config.magicIntegration) SkyMagic.postInit();
    }

    public void serverStarting(FMLServerStartingEvent event) {
        if (Showcase.enabled()) event.registerServerCommand(new Showcase()); // dev only
    }

    public void serverStarted(FMLServerStartedEvent event) {
        if (ReachDump.enabled()) ReachDump.run(); // dev only
        if (SelfTest.enabled()) SelfTest.run();
    }

    /** Client: shows a coloured lightning bolt. Nothing on the server. */
    public void colouredBolt(double x, double y, double z, int colour, int linger) {}

    public void chunkBiome(int cx, int cz, int biomeId) {}

    /** Client: a shrine's ritual state arrived (the sky darkens and far lightning plays while one runs nearby). */
    public void shrineRitual(TileBiomeShrine t) {}

    public void burst(double x, double y, double z, NBTTagCompound fireworks) {}

    /** Client only: shows the Peltier link screen. */
    public void peltierScreen(PeltierNet.Screen m) {}
}
