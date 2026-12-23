package com.skyth.gtnhnihilo;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

public class Config {

    // Modules: every feature can be switched off
    /** Sluices, meshes, barrels, crucibles, Dust, pebbling, Reclamation Bone Meal, the flint hammer recipe. */
    public static boolean sieving = true;
    /** Hammer in the world, mortar in the grid (removes GT's hammer/mortar grid shortcuts). */
    public static boolean gridToolRules = true;
    /** Void Extractor, Void Pump, Void Excavator (need sieving: they are built from meshes). */
    public static boolean voidMachines = true;
    /** Biome Shrine and Genesis Chamber (need sieving: Reclamation Bone Meal). */
    public static boolean livingMachines = true;
    /** Steam Stone Generator and Steam Sluice (the Steam Sluice needs sieving: it washes the sluice pools). */
    public static boolean steamMachines = true;
    /** Dimensional Peltier Generator and Array: free power from the heat difference between two dimensions. */
    public static boolean peltier = true;
    public static boolean voidRescue = true;
    /** Void rescue only on Peaceful; on other difficulties the void kills as usual. */
    public static boolean voidRescuePeacefulOnly = true;
    /** Thaumcraft, Botania and Blood Magic integration (com.skyth.gtnhnihilo.magic); each part needs its mod. */
    public static boolean magicIntegration = true;
    /**
     * Thaumcraft Node Seed: an infusion that plants a small aura node of the essentia used (needs magicIntegration).
     */
    public static boolean nodeSeeds = true;
    /** HV Laser Engraver recipes for the four AE2 inscriber presses from Sky Stone (no meteorites in the void). */
    public static boolean ae2Presses = true;
    /** Optional quest book rework, installed over BetterQuesting's default quests. */
    public static boolean questBook = true;
    /** End Portal Frame and end stone recipes, obelisk placer, steeleaf/knightmetal first sources. */
    public static boolean endgame = true;
    /** Void End: the stock dragon at the centre and Draconic Evolution's chaos islands still generate. */
    public static boolean voidBosses = true;
    /** Rocket landing platform of the body's own stone in every void planet/moon. */
    public static boolean landingPlatform = true;
    /**
     * Stone generation by dimension: lava + blood makes netherrack in the Nether, lava + chorus juice end
     * stone in the End, lava + the body's Void Pump fluid its stone on a planet; chorus juice, fluid blocks and
     * buckets.
     */
    public static boolean stoneGeneration = true;
    /** The End, the Twilight Forest and everything in space have their own air. */
    public static boolean dimensionAirs = true;
    /** The Stone Barrel makes the local planet stone in space too (needs sieving and stoneGeneration). */
    public static boolean planetStoneBarrel = true;
    /** Void Pump fluids GTNH promises but GT's list lacks (Bacterial Sludge on Mars). */
    public static boolean voidPumpExtraFluids = true;
    /** Mossy and Brick Rubble: structure chest loot from the sluice (needs sieving). */
    public static boolean rubble = true;
    /**
     * More items a rubble roll never gives (item specs: modid:name or modid:name@meta), on top of the built-in list in
     * recipe.ChestLoot.
     */
    public static String[] rubbleLootBlacklist = {};
    /** Dungeon beacons: a boss room with the body's own boss and treasure chest (needs Galacticraft). */
    public static boolean dungeonBeacons = true;
    // Void world
    public static boolean voidEnabled = true;
    /** Only worlds of the GTNH Nihilo world type are void; false = every world, whatever its type. */
    public static boolean voidOnlyWorldType = true;
    /**
     * Dimensions whose structure *is* the dimension, so they stay as they are: Thaumcraft Outer Lands (50), Witchery
     * Spirit World / Torment / Mirror (55, 56, 70), Thaumic Horizons pocket plane (69).
     */
    public static int[] voidExcludedDimensions = { 50, 55, 56, 60, 69, 70 }; // 60: Thaumic Tinkerer's Bedrock Dimension
    /**
     * Partial class names of WorldProviders to leave alone: Personal Space (already configurable), Gadomancy's Outer
     * Lands (the eldritch maze).
     */
    public static String[] voidExcludedProviderClasses = { "personalspace", "gadomancy" };
    public static boolean voidRunOriginalGenerator = true;
    /** Mod world generators (class names, partial) that still run in void dimensions: TConstruct's slime islands. */
    public static String[] voidAllowedGenerators = { "tconstruct.world.gen.SlimeIslandGen" };

    /**
     * Biome ID used for the whole Overworld (1 = plains, so grass and foliage never change colour). -1 = keep the
     * generator's biomes.
     */
    public static int overworldBiomeId = 1;
    /** Days (24,000 ticks) of world time until a Biome Shrine change wears off; 0 = it lasts. */
    public static int shrineChangeDays = 7;
    /** Hunger cost of one pebbling click (vanilla: block break 0.025, jump 0.2; 4.0 = one hunger point). */
    public static float pebblingExhaustion = 0.1f;

    // Spawn island
    public static int spawnIslandHeight = 64;
    /** Ocean world type: biome of the whole Overworld (0 = ocean) and the top water layer. */
    public static int oceanBiomeId = 0, oceanWaterTop = 63;
    /** Ocean world type: the sea every other dimension gets, "dimension id=fluid:top level" ("other" = the rest). */
    public static String[] oceanSeas = { "-1=lava:31", "1=enderGoo:30", "7=water:31", "other=water:63" };
    /**
     * Peltier heat (°F) of whole dimensions, by name, in place of the biome's: real surface temperatures where there
     * are.
     */
    public static String[] peltierHeatOverrides = { "Venus=872", "Mercury=333", "Horus=125", "Vega B=125",
        "α Centauri Bb=125", "Seth=48", "Mehen Belt=38", "Barnarda E=0", "Barnarda F=0", "Phobos=-40", "Deimos=-40",
        "Mars=-85", "Asteroids=-100", "Ceres=-157", "Anubis=-200", "Io=-202", "Callisto=-218", "Europa=-260",
        "Titan=-290", "Ganymede=-297", "Enceladus=-330", "Oberon=-330", "Miranda=-350", "Proteus=-370",
        "Kuiper Belt=-380", "Pluto=-387", "Triton=-391", "Haumea=-400", "Makemake=-400" };

    public static void synchronizeConfiguration(File configFile) {
        Configuration c = new Configuration(configFile);

        final String M = "modules";
        c.setCategoryComment(
            M,
            "Switch whole features on or off. Needs a restart; turning off a module with blocks or items removes them from existing worlds.");
        sieving = c.getBoolean(
            "sieving",
            M,
            sieving,
            "Sluices, meshes, barrels, crucibles, the Dust block, pebbling and Reclamation Bone Meal.");
        gridToolRules = c.getBoolean(
            "gridToolRules",
            M,
            gridToolRules,
            "Hammer in the world, mortar in the grid: removes GregTech's hammer cobble->gravel and mortar gravel->flint grid recipes.");
        voidMachines = c.getBoolean(
            "voidMachines",
            M,
            voidMachines,
            "Void Extractor, Void Pump and Void Excavator. Needs sieving.");
        livingMachines = c
            .getBoolean("livingMachines", M, livingMachines, "Biome Shrine and Genesis Chamber. Needs sieving.");
        steamMachines = c.getBoolean(
            "steamMachines",
            M,
            steamMachines,
            "Steam multiblocks: Steam Stone Generator and Steam Sluice. The Steam Sluice needs sieving.");
        peltier = c.getBoolean(
            "peltier",
            M,
            peltier,
            "Dimensional Peltier Generator and Array: free power from the heat difference between two dimensions.");
        voidRescue = c.getBoolean(
            "voidRescue",
            M,
            voidRescue,
            "Falling into the void puts you back on the last solid ground with your items (see voidRescuePeacefulOnly); arrival platforms in void dimensions.");
        voidRescuePeacefulOnly = c.getBoolean(
            "voidRescuePeacefulOnly",
            M,
            voidRescuePeacefulOnly,
            "true: the void only spits you back out on Peaceful; on Easy and up you die and drop your things as usual. false: rescue on every difficulty.");
        endgame = c.getBoolean(
            "endgame",
            M,
            endgame,
            "Machine recipes for what the void can't generate: End Portal Frame (HV Assembler), end stone (HV Chemical Reactor), Thaumcraft obelisk placer (EV Assembler), steeleaf and knightmetal.");
        voidBosses = c.getBoolean(
            "voidBosses",
            M,
            voidBosses,
            "Void End keeps its stock bosses: the End decorator still runs for the centre chunk (Ender Dragon, HEE's if installed) and Draconic Evolution still builds its chaos islands (Chaos Guardian, GT Chaos Locator).");
        magicIntegration = c.getBoolean(
            "magicIntegration",
            M,
            magicIntegration,
            "Magic integration: a GTNH Nihilo Thaumonomicon tab (soils, tainted goo, Twilight magic saplings), Botania mana alchemy and Lexica entry, Blood Magic's Ritual of the Sifting Tide. Each part only runs when its mod is installed.");

        nodeSeeds = c.getBoolean(
            "nodeSeeds",
            M,
            nodeSeeds,
            "Thaumcraft Node Seed: an infusion (GTNH Nihilo tab, after Infusion and Thaumium) whose phials of essentia become a small aura node where the seed is planted. Needs magicIntegration.");
        ae2Presses = c.getBoolean(
            "ae2Presses",
            M,
            ae2Presses,
            "AE2 inscriber presses without meteorites: HV Laser Engraver, Sky Stone + the press's lens (kept), and a Compressor recipe for Sky Stone from 9 Sky Stone Dust. GTNH's own EV iron-block recipes stay.");
        questBook = c.getBoolean(
            "questBook",
            M,
            questBook,
            "Install the GTNH Nihilo quest book (a reworked GTNH 2.9 quest book for void worlds) over config/betterquesting/DefaultQuests. The original is kept as DefaultQuests-original and put back when this is turned off. Existing worlds: run /bq_admin default load.");

        landingPlatform = c.getBoolean(
            "landingPlatform",
            M,
            landingPlatform,
            "Void planets and moons get a 9x9 landing platform (centre of the body's own stone) at their spawn; rocket landers and parachests are steered onto it.");
        stoneGeneration = c.getBoolean(
            "stoneGeneration",
            M,
            stoneGeneration,
            "Every dimension makes its own stone from lava and its signature fluid, in the world like a cobblestone generator: blood -> netherrack in the Nether, chorus juice -> end stone in the End, the body's Void Pump fluid -> its stone on a planet (the last two use their source block up). Adds Chorus Juice and fluid blocks/buckets for the fluids used.");
        dimensionAirs = c.getBoolean(
            "dimensionAirs",
            M,
            dimensionAirs,
            "The End, the Twilight Forest and planets with an atmosphere have their own air, and places without one a trace of gas: GregTech's Air Intake Hatches take it in there instead of plain air, and it can be centrifuged, frozen and distilled like air. Also the Atmospheric Processing Plant.");
        planetStoneBarrel = c.getBoolean(
            "planetStoneBarrel",
            M,
            planetStoneBarrel,
            "The Stone Barrel makes planet stone too: lava (or the body's molten metal) in the barrel, the body's signature fluid poured on top. Needs sieving and stoneGeneration.");
        voidPumpExtraFluids = c.getBoolean(
            "voidPumpExtraFluids",
            M,
            voidPumpExtraFluids,
            "The Void Pump also finds fluids GTNH's quests expect but GregTech's underground fluid list lacks (Bacterial Sludge on Mars, after GT's own fluids).");
        rubble = c.getBoolean(
            "rubble",
            M,
            rubble,
            "Mossy Rubble (hammered mossy cobblestone) and Brick Rubble (hammered cracked stone bricks) wash up the loot of dungeon, mineshaft, village, temple and stronghold chests in the sluice, every mod's additions included. Needs sieving.");
        rubbleLootBlacklist = c.getStringList(
            "lootBlacklist",
            "rubble",
            rubbleLootBlacklist,
            "More items a rubble roll never gives (modid:name, or modid:name@meta for one meta), on top of the built-in GregTech Zero Point Module. The roll picks again instead.");
        dungeonBeacons = c.getBoolean(
            "dungeonBeacons",
            M,
            dungeonBeacons,
            "Dungeon beacons (Assembler, HV to UV): used on the Moon, Mars, Ceres, Io, Enceladus, Proteus or Pluto they build a closed boss room of that body's dungeon brick with its own Galacticraft/GalaxySpace boss and treasure chest, so the rocket schematics of the void planets' missing dungeons can still be won. Needs Galacticraft (GalaxySpace for Ceres and beyond).");
        voidEnabled = c.getBoolean("enabled", "void", voidEnabled, "Make dimensions void (no terrain).");
        voidOnlyWorldType = c.getBoolean(
            "onlyNihiloWorldType",
            "void",
            voidOnlyWorldType,
            "true = only worlds created with the GTNH Nihilo world type are void (World Type button on the Create New World screen, or level-type=gtnhnihilo in server.properties); other worlds keep normal terrain. false = every world is void, whatever its type.");
        voidExcludedDimensions = c
            .get("void", "excludedDimensions", voidExcludedDimensions, "Dimension IDs that keep their normal terrain.")
            .getIntList();
        voidExcludedProviderClasses = c.getStringList(
            "excludedProviderClasses",
            "void",
            voidExcludedProviderClasses,
            "WorldProvider class names (partial, case-sensitive) that keep their normal terrain.");
        voidRunOriginalGenerator = c.getBoolean(
            "runOriginalGenerator",
            "void",
            voidRunOriginalGenerator,
            "Run each dimension's real generator and throw its blocks away, so biomes and structure spawn zones (e.g. Nether fortress blazes) still exist. Turn off only if a dimension's generator misbehaves.");
        voidAllowedGenerators = c.getStringList(
            "allowedWorldGenerators",
            "void",
            voidAllowedGenerators,
            "Mod world generators (IWorldGenerator class names, partial, case-sensitive) that still run in void dimensions; every other mod generator is skipped. Default: TConstruct's floating slime islands, which hang in the sky as in a normal world.");

        pebblingExhaustion = c.getFloat(
            "pebblingExhaustion",
            "balance",
            pebblingExhaustion,
            0f,
            4f,
            "Exhaustion per pebbling click (4.0 = one hunger point; vanilla breaking a block is 0.025, a jump 0.2). The default costs a hunger point every 40 clicks, about two per cobblestone: pebbling is slow on purpose, a way to start, never a way to farm.");
        shrineChangeDays = c.getInt(
            "shrineChangeDays",
            "living",
            shrineChangeDays,
            0,
            100000,
            "Days of world time until a Biome Shrine change wears off and the chunk goes back to its old biome, with a short thunderstorm. Witchery's Brew of Shifting Seasons is the lasting way. 0 = Biome Shrine changes last.");
        overworldBiomeId = c.getInt(
            "overworldBiomeId",
            "void",
            overworldBiomeId,
            -1,
            255,
            "Single biome for the whole Overworld (1 = plains). The Overworld terrain generator is then not run at all. -1 keeps the world type's own biomes.");

        spawnIslandHeight = c.getInt(
            "height",
            "spawnIsland",
            spawnIslandHeight,
            5,
            250,
            "Y level of the starting dirt block (ocean worlds put it in the top water layer, level with the sea).");
        oceanBiomeId = c.getInt(
            "oceanBiomeId",
            "ocean",
            oceanBiomeId,
            -1,
            255,
            "Ocean world type (level-type=gtnhnihilo_ocean): single biome for the whole Overworld (0 = ocean). -1 keeps the world type's own biomes.");
        oceanWaterTop = c.getInt(
            "waterTop",
            "ocean",
            oceanWaterTop,
            1,
            250,
            "Ocean world type: the Overworld is water from y 1 up to this level, on a bedrock floor at y 0. The starting dirt block takes the top water layer, level with the sea.");
        peltierHeatOverrides = c.getStringList(
            "heatOverrides",
            "peltier",
            peltierHeatOverrides,
            "Peltier heat in °F of whole dimensions, as name=heat (the name the game gives the dimension). A dimension listed here has this heat everywhere in it, in place of its biome's. The NEI calculator lists these.");
        oceanSeas = c.getStringList(
            "seas",
            "ocean",
            oceanSeas,
            "Ocean world type: the sea of every other dimension, as dimension id=fluid:top level, on a bedrock floor at y 0 (fluids by Forge name: lava, water, enderGoo...). 'other' covers every dimension not listed; leave it out to keep those void. Planets, moons, space stations and motherships always stay void.");

        if (!sieving) voidMachines = livingMachines = planetStoneBarrel = rubble = false; // meshes, bone meal, barrels
        if (!stoneGeneration) planetStoneBarrel = false;
        if (!magicIntegration) nodeSeeds = false;
        if (!voidEnabled) landingPlatform = false; // only void bodies need one

        if (c.hasChanged()) {
            c.save();
        }
    }
}
