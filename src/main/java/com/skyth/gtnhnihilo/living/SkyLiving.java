package com.skyth.gtnhnihilo.living;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.EntityList;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizons.modularui.common.widget.ProgressBar;
import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.recipe.Stacks;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.SoundResource;
import gregtech.api.enums.TierEU;
import gregtech.api.gui.modularui.GTUITextures;
import gregtech.api.metatileentity.implementations.MTEBasicMachineWithRecipe;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBackend;
import gregtech.api.recipe.RecipeMapBuilder;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.common.tileentities.machines.basic.MTEBasicMachineWithRecipeBuilder;

/**
 * The living-world machines, cut down to what GTNH 2.9.2 does not already cover in a void
 * world:
 * <ul>
 * <li><b>Biome Changer</b> (MV, the tier GTNH's own biome tools start at): 8 Biome Catalysts rewrite the biome of
 * its chunk; with Thaumcraft the Biome Shrine's ritual does it instead. Plants, bees and biome tags: the animals are
 * Steam Lootbag spawn eggs.</li>
 * <li><b>Genesis Chamber</b> (HV): grows spawn eggs, only for mobs whose home is a structure that never generates in
 * the void and that have no vending egg, no platform spawn and no structure-zone spawn: the Witchery Coven Witch and
 * the Hardcore Ender Expansion island and dungeon mobs.</li>
 * </ul>
 * Not built: the Wild Garden (Forestry farms, IC2 crops, the Tree Growth Simulator and EIG already automate every
 * plant once Reclamation Bone Meal found the first one), the craftable Broken Spawner (GTNH's own skyblock route is the
 * Robust Twilight Oak leaf dungeon, and EnderIO drops a Broken Spawner from any mined spawner), and the Primitive
 * Incubator (Pam's Animal Trap + quest eggs).
 * <p>
 * GT MetaTileEntity IDs {@link #ID_BIOME_CHANGER} and {@link #ID_GENESIS}: free in GT 5.09.54.277 and the rest of the
 * GTNH 2.9.2 pack (same check as the Bricked Blast Furnace's 17401/17402).
 */
public final class SkyLiving {

    /** MV (the first tier that runs it); the LV, HV, EV and IV machines are {@link #ID_BIOME_CHANGER_OTHERS}. */
    public static final int ID_BIOME_CHANGER = 17440;
    /** LV, HV, EV, IV. */
    public static final int[] ID_BIOME_CHANGER_OTHERS = { 17442, 17443, 17444, 17445 };
    public static final int ID_GENESIS = 17441;

    /**
     * Biome Changer: catalyst in, nothing out; the machine itself paints the chunk. With the shrine its NEI pages are
     * the rituals, the shrine and its ring seen from above (ShrineFrontend). No output slot.
     */
    public static final RecipeMap<RecipeMapBackend> BIOME_CHANGER = RecipeMapBuilder
        .of("gtnhnihilo.recipe.biomechanger")
        .maxIO(
            com.skyth.gtnhnihilo.Config.magicIntegration && cpw.mods.fml.common.Loader.isModLoaded("Thaumcraft")
                ? com.skyth.gtnhnihilo.recipe.SkyRecipeMaps.ShrineFrontend.SLOTS
                : 1,
            0,
            0,
            0)
        .minInputs(1, 0)
        .dontUseProgressBar()
        .neiItemInputsGetter(com.skyth.gtnhnihilo.recipe.SkyRecipeMaps.ShrineFrontend::ritual)
        .neiRecipeBackgroundSize(170, 96)
        .frontend(com.skyth.gtnhnihilo.recipe.SkyRecipeMaps.ShrineFrontend::new)
        .build();

    /** Token of Travel: an empty token, walked full. */
    public static final RecipeMap<RecipeMapBackend> TRAVEL_TOKEN = RecipeMapBuilder.of("gtnhnihilo.recipe.traveltoken")
        .maxIO(1, 1, 0, 0)
        .progressBar(
            gregtech.api.gui.modularui.GTUITextures.PROGRESSBAR_ARROW,
            com.gtnewhorizons.modularui.common.widget.ProgressBar.Direction.RIGHT)
        .frontend(com.skyth.gtnhnihilo.recipe.SkyRecipeMaps.HandFrontend::new)
        .neiHandlerInfo(
            b -> b.setDisplayStack(
                SkyLiving.travelToken == null ? new ItemStack(Items.compass) : ItemTravelToken.charged()))
        .build();

    /** Genesis Chamber: an egg, biomass and the mob's materials grow its spawn egg. */
    public static final RecipeMap<RecipeMapBackend> GENESIS = RecipeMapBuilder.of("gtnhnihilo.recipe.genesis")
        .maxIO(6, 1, 1, 0)
        .minInputs(2, 1)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW, ProgressBar.Direction.RIGHT)
        .frontend(com.skyth.gtnhnihilo.recipe.SkyRecipeMaps.NoLogoFrontend::new)
        .build();

    public static Item biomeCatalyst;
    /** Token of Travel: walked full, one per Biome Shrine ritual. */
    public static Item travelToken;
    public static ItemStack biomeChanger, genesisChamber;
    /** Biome Shrine (with Thaumcraft): the ritual that replaces the Biome Changer machine. */
    public static net.minecraft.block.Block shrine;
    /** Biome Changers by tier, LV (1) to IV (5); the recipes need MV, higher tiers run them faster. */
    public static final ItemStack[] BIOME_CHANGERS = new ItemStack[6];

    /** Egg recipes that were added, by mob key (for the self-test and the report). */
    public static final Map<String, ItemStack> EGGS = new LinkedHashMap<>();

    private SkyLiving() {}

    /** preInit: items, GT MetaTileEntities, recipe maps (built now so GT's NEI plugin credits GTNHNihilo). */
    public static void register() {
        biomeCatalyst = new ItemBiomeCatalyst();
        GameRegistry.registerItem(biomeCatalyst, "biome_catalyst");
        // the shrine's recipe is Thaumcraft infusion: without the magic integration the Biome Changers stay
        if (com.skyth.gtnhnihilo.Config.magicIntegration && cpw.mods.fml.common.Loader.isModLoaded("Thaumcraft")) {
            shrine = com.skyth.gtnhnihilo.magic.BlockBiomeShrine.create();
            travelToken = new ItemTravelToken();
            GameRegistry.registerItem(travelToken, "travel_token");
        }
        String[] names = { null, "Basic", "Advanced", "Advanced", "Advanced", "Elite" };
        for (int t = 1; t <= 5; t++) {
            int id = t == 2 ? ID_BIOME_CHANGER : ID_BIOME_CHANGER_OTHERS[t == 1 ? 0 : t - 2];
            String suffix = t == 2 ? "" : "." + GTValues.VN[t].toLowerCase();
            String regional = names[t] + " Biome Changer" + (t == 3 ? " II" : t == 4 ? " III" : "");
            BIOME_CHANGERS[t] = new MTEBiomeChanger(
                id,
                "basicmachine.gtnhnihilo.biomechanger" + suffix,
                regional,
                t,
                BIOME_CHANGER).getStackForm(1L);
        }
        biomeChanger = BIOME_CHANGERS[2];
        MTEBasicMachineWithRecipe genesis = MTEBasicMachineWithRecipeBuilder.builder(ID_GENESIS)
            .setName("basicmachine.gtnhnihilo.genesis", "Genesis Chamber")
            .setTier(3)
            .setDescription(
                new String[] { "Grows a spawn egg from an egg, 1,000 L of Biomass and the mob's materials",
                    "Only for mobs whose home never generates in the void:",
                    "the Coven Witch (Witchery) and Hardcore Ender Expansion's island and dungeon mobs" })
            .setRecipes(GENESIS)
            .setSlotsCount(6, 1)
            .setSound(SoundResource.GTCEU_LOOP_REPLICATOR)
            .setOverlays("REPLICATOR")
            .setFluidSlots(true, false)
            .build();
        genesisChamber = genesis.getStackForm(1L);
    }

    private static ItemStack ore(OrePrefixes p, Materials m, int n) {
        return GTOreDictUnificator.get(p, m, n);
    }

    private static ItemStack rbm(int n) {
        return new ItemStack(SkyContent.reclamationBoneMeal, n);
    }

    /** postInit. */
    public static void recipes() {
        if (cpw.mods.fml.common.Loader.isModLoaded("TConstruct")) DeadBushDrying.init(); // any sapling to a Dead Bush
        // ---- Token of Travel (MV Assembler): a clock, a diamond and a compass with gold plates ----
        if (travelToken != null) GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(net.minecraft.init.Items.clock),
                new ItemStack(net.minecraft.init.Items.compass),
                ore(OrePrefixes.gem, Materials.Diamond, 1),
                ore(OrePrefixes.plate, Materials.Gold, 6))
            .itemOutputs(new ItemStack(travelToken))
            .duration(20 * 20)
            .eut(TierEU.RECIPE_MV)
            .addTo(RecipeMaps.assemblerRecipes);
        // ---- Biome Changers (Assembler, each at its own tier) ----
        ItemList[] hulls = { null, ItemList.Hull_LV, ItemList.Hull_MV, ItemList.Hull_HV, ItemList.Hull_EV,
            ItemList.Hull_IV };
        ItemList[] emitters = { null, ItemList.Emitter_LV, ItemList.Emitter_MV, ItemList.Emitter_HV,
            ItemList.Emitter_EV, ItemList.Emitter_IV };
        Materials[] circuits = { null, Materials.LV, Materials.MV, Materials.HV, Materials.EV, Materials.IV };
        Materials[] cables = { null, Materials.Tin, Materials.Copper, Materials.Gold, Materials.Aluminium,
            Materials.Tungsten };
        // (retired with the Biome Shrine: the machines stay registered so placed ones keep their blocks)
        if (shrine == null) for (int t = 1; t <= 5; t++) GTValues.RA.stdBuilder()
            .itemInputs(
                hulls[t].get(1),
                emitters[t].get(2),
                ore(OrePrefixes.circuit, circuits[t], 2),
                ore(OrePrefixes.cableGt01, cables[t], 2),
                rbm(8))
            .itemOutputs(BIOME_CHANGERS[t].copy())
            .duration(30 * 20)
            .eut(GTValues.VP[t])
            .addTo(RecipeMaps.assemblerRecipes);

        // ---- Biome catalysts (MV Mixer): a stack of the biome's own blocks and plants, Reclamation Bone Meal and a
        // fluid (Biomass for living land, Salt Water for the sea) ----
        FluidStack biomass = Materials.Biomass.getFluid(1000), biomass2 = Materials.Biomass.getFluid(2000);
        FluidStack salt = Materials.SaltWater.getFluid(4000), salt8 = Materials.SaltWater.getFluid(8000);
        FluidStack water = new FluidStack(FluidRegistry.WATER, 4000);
        ItemStack mud = Stacks.resolve("BiomesOPlenty:mud@0", 16);
        // plus 4 each of two infused dusts (Twilight Forest's deep Thaumcraft veins) for the biome's aspects
        catalyst(
            ItemBiomeCatalyst.PLAINS,
            biomass,
            new ItemStack(Blocks.dirt, 32),
            new ItemStack(Items.wheat_seeds, 16),
            new ItemStack(Blocks.tallgrass, 16, 1),
            new ItemStack(Blocks.red_flower, 8),
            rbm(4));
        catalyst(
            ItemBiomeCatalyst.FOREST,
            biomass,
            new ItemStack(Blocks.sapling, 8, 0),
            new ItemStack(Blocks.sapling, 8, 2),
            new ItemStack(Blocks.log, 16, 0),
            ore(OrePrefixes.dust, Materials.Wood, 16),
            rbm(4));
        catalyst(
            ItemBiomeCatalyst.BIRCH_FOREST,
            biomass,
            new ItemStack(Blocks.sapling, 16, 2),
            new ItemStack(Blocks.log, 16, 2),
            ore(OrePrefixes.dust, Materials.Wood, 16),
            rbm(4));
        catalyst(
            ItemBiomeCatalyst.ROOFED_FOREST,
            biomass2,
            new ItemStack(Blocks.sapling, 16, 5),
            new ItemStack(Blocks.log2, 16, 1),
            new ItemStack(Blocks.red_mushroom, 8),
            new ItemStack(Blocks.brown_mushroom, 8),
            rbm(4));
        catalyst(
            ItemBiomeCatalyst.TAIGA,
            biomass,
            new ItemStack(Blocks.sapling, 16, 1),
            new ItemStack(Blocks.log, 16, 1),
            new ItemStack(Blocks.tallgrass, 8, 2),
            rbm(4));
        catalyst(
            ItemBiomeCatalyst.MEGA_TAIGA,
            biomass2,
            new ItemStack(Blocks.sapling, 32, 1),
            new ItemStack(Blocks.log, 32, 1),
            new ItemStack(Blocks.mossy_cobblestone, 8),
            new ItemStack(Blocks.tallgrass, 8, 2),
            new ItemStack(Blocks.brown_mushroom, 8),
            rbm(4));
        catalyst(
            ItemBiomeCatalyst.COLD_TAIGA,
            biomass,
            new ItemStack(Blocks.sapling, 16, 1),
            new ItemStack(Blocks.snow, 16),
            new ItemStack(Blocks.tallgrass, 8, 2),
            rbm(4));
        catalyst(
            ItemBiomeCatalyst.ICE_PLAINS,
            water,
            new ItemStack(Blocks.snow, 32),
            new ItemStack(Blocks.ice, 16),
            ore(OrePrefixes.dust, Materials.Ice, 16),
            rbm(4));
        catalyst(
            ItemBiomeCatalyst.EXTREME_HILLS,
            water,
            new ItemStack(Blocks.stone, 32),
            new ItemStack(Blocks.gravel, 16),
            new ItemStack(Blocks.sapling, 8, 1),
            ore(OrePrefixes.dust, Materials.Emerald, 1),
            rbm(4));
        catalyst(
            ItemBiomeCatalyst.JUNGLE,
            biomass2,
            new ItemStack(Blocks.sapling, 16, 3),
            new ItemStack(Blocks.log, 16, 3),
            new ItemStack(Blocks.vine, 16),
            new ItemStack(Items.dye, 8, 3),
            new ItemStack(Blocks.melon_block, 4),
            rbm(4));
        catalyst(
            ItemBiomeCatalyst.SWAMP,
            biomass2,
            mud != null ? mud : new ItemStack(Blocks.dirt, 16),
            new ItemStack(Blocks.vine, 16),
            new ItemStack(Blocks.waterlily, 8),
            new ItemStack(Items.slime_ball, 4),
            new ItemStack(Blocks.brown_mushroom, 4),
            rbm(4));
        catalyst(
            ItemBiomeCatalyst.SAVANNA,
            biomass,
            new ItemStack(Blocks.sapling, 16, 4),
            new ItemStack(Blocks.log2, 16, 0),
            new ItemStack(Blocks.tallgrass, 16, 1),
            new ItemStack(Blocks.hardened_clay, 8),
            rbm(4));
        // 500 L of any oil: one recipe, NEI cycles the oils
        List<FluidStack> oils = new ArrayList<>();
        for (Materials oil : DESERT_OILS) {
            FluidStack f = oil.getFluid(500);
            if (f != null) oils.add(f);
        }
        catalyst(
            ItemBiomeCatalyst.DESERT,
            new gregtech.api.objects.SubstituteFluidStack(oils.toArray(new FluidStack[0])),
            new ItemStack(Blocks.sand, 32),
            new ItemStack(Blocks.sandstone, 16),
            new ItemStack(Blocks.cactus, 8),
            new ItemStack(Blocks.deadbush, 4),
            rbm(4));
        catalyst(
            ItemBiomeCatalyst.MESA,
            null,
            new ItemStack(Blocks.hardened_clay, 32),
            new ItemStack(Blocks.stained_hardened_clay, 16, 1),
            new ItemStack(Blocks.stained_hardened_clay, 8, 4),
            new ItemStack(Blocks.deadbush, 4),
            ore(OrePrefixes.dust, Materials.Gold, 2),
            rbm(4));
        catalyst(
            ItemBiomeCatalyst.BEACH,
            salt,
            new ItemStack(Blocks.sand, 32),
            new ItemStack(Blocks.gravel, 8),
            new ItemStack(Items.clay_ball, 16),
            rbm(4));
        catalyst(
            ItemBiomeCatalyst.RIVER,
            water,
            new ItemStack(Items.clay_ball, 16),
            new ItemStack(Blocks.gravel, 16),
            new ItemStack(Items.reeds, 8),
            new ItemStack(Items.fish, 4),
            rbm(4));
        // (no mushroom island: mooshrooms are Steam Lootbag spawn eggs)
        catalyst(
            ItemBiomeCatalyst.OCEAN,
            salt8,
            new ItemStack(Blocks.sand, 16),
            new ItemStack(Blocks.gravel, 16),
            new ItemStack(Items.clay_ball, 16),
            new ItemStack(Items.dye, 4, 0),
            rbm(4));

        // ---- Token of Travel (NEI): walked from empty to full ----
        if (travelToken != null) GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(travelToken))
            .itemOutputs(ItemTravelToken.charged())
            .duration(0)
            .eut(0)
            .setNEIDesc(
                com.skyth.gtnhnihilo.recipe.SkyRecipeMaps.nei(
                    String.format("Walk %,d blocks", ItemTravelToken.FULL),
                    "Not riding, flying or swimming",
                    "One token fills at a time",
                    "A shrine ritual uses it up"))
            .fake()
            .ignoreCollision()
            .addTo(TRAVEL_TOKEN);

        // (Biome Shrine rituals: NEI shows them in 3D, RitualPreview; no flat pages)

        // ---- Biome Changer runs (without Thaumcraft): as many catalysts a chunk as the shrine's single chunk ----
        if (shrine == null) for (int i = 0; i < ItemBiomeCatalyst.NAMES.length; i++) {
            if (ItemBiomeCatalyst.retired(i)) continue;
            ItemStack c = new ItemStack(biomeCatalyst, BiomeShrine.CATALYSTS[0], i);
            GTValues.RA.stdBuilder()
                .itemInputs(c)
                .duration(20 * 20)
                .eut(TierEU.RECIPE_MV)
                .setNEIDesc(
                    com.skyth.gtnhnihilo.recipe.SkyRecipeMaps.nei(
                        "Turns its chunk into " + ItemBiomeCatalyst.biome(c).biomeName + ".",
                        "Overworld only. Not used if the chunk already has that biome."))
                .addTo(BIOME_CHANGER);
        }

        // ---- Genesis Chamber (HV Assembler) ----
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_HV.get(1),
                ItemList.Robot_Arm_HV.get(2),
                ItemList.Emitter_HV.get(2),
                ItemList.Sensor_HV.get(2),
                ore(OrePrefixes.circuit, Materials.HV, 2),
                ore(OrePrefixes.plate, Materials.StainlessSteel, 4))
            .itemOutputs(genesisChamber.copy())
            .duration(60 * 20)
            .eut(TierEU.RECIPE_HV)
            .addTo(RecipeMaps.assemblerRecipes);

        genesisRecipes();
    }

    /** The two infused dusts (Thaumcraft aspects) of each catalyst type. */
    private static Materials[] aspects(int type) {
        Materials terra = Materials.InfusedEarth, aer = Materials.InfusedAir, ignis = Materials.InfusedFire,
            aqua = Materials.InfusedWater, ordo = Materials.InfusedOrder, perditio = Materials.InfusedEntropy;
        return switch (type) {
            case ItemBiomeCatalyst.PLAINS, ItemBiomeCatalyst.SAVANNA, ItemBiomeCatalyst.EXTREME_HILLS -> new Materials[] {
                terra, aer };
            case ItemBiomeCatalyst.FOREST, ItemBiomeCatalyst.BIRCH_FOREST, ItemBiomeCatalyst.TAIGA, ItemBiomeCatalyst.JUNGLE -> new Materials[] {
                terra, ordo };
            case ItemBiomeCatalyst.SWAMP, ItemBiomeCatalyst.ROOFED_FOREST, ItemBiomeCatalyst.MEGA_TAIGA -> new Materials[] {
                terra, perditio };
            case ItemBiomeCatalyst.DESERT, ItemBiomeCatalyst.MESA -> new Materials[] { terra, ignis };
            case ItemBiomeCatalyst.COLD_TAIGA, ItemBiomeCatalyst.ICE_PLAINS -> new Materials[] { ordo, aqua };
            case ItemBiomeCatalyst.OCEAN, ItemBiomeCatalyst.RIVER -> new Materials[] { aer, aqua };
            case ItemBiomeCatalyst.BEACH -> new Materials[] { terra, aqua };
            default -> new Materials[0];
        };
    }

    /** The oils the desert catalyst takes, 500 L of any one. */
    public static final Materials[] DESERT_OILS = { Materials.Oil, Materials.OilLight, Materials.OilMedium,
        Materials.OilHeavy, Materials.OilExtraHeavy };

    /** fluid: null, a FluidStack, or a SubstituteFluidStack (any one of several). */
    private static void catalyst(int type, Object fluid, ItemStack... base) {
        List<ItemStack> all = new ArrayList<>(java.util.Arrays.asList(base));
        for (Materials m : aspects(type)) all.add(ore(OrePrefixes.dust, m, 4));
        ItemStack[] inputs = all.toArray(new ItemStack[0]);
        for (ItemStack i : inputs) if (i == null) {
            GTNHNihilo.LOG.warn("Biome catalyst {}: an input is missing, no recipe", ItemBiomeCatalyst.NAMES[type]);
            return;
        }
        var b = GTValues.RA.stdBuilder()
            .itemInputs(inputs)
            .itemOutputs(new ItemStack(biomeCatalyst, 2, type))
            .duration(30 * 20)
            .eut(TierEU.RECIPE_MV);
        if (fluid instanceof FluidStack f) b.fluidInputs(f.copy());
        else if (fluid != null) b.fluidInputs(fluid);
        b.addTo(RecipeMaps.mixerRecipes);
    }

    // ---- Genesis Chamber eggs ----

    static final String HEE = "chylex.hee.entity.mob.";

    /**
     * One row per mob. Inputs never include a drop that only this mob gives: an egg (Animal Trap or
     * chickens), 1000 L Biomass (Brewery) and materials that fit the mob, all reachable by HV.
     */
    private static void genesisRecipes() {
        EGGS.clear();
        List<ItemStack> witchery = new ArrayList<>();
        for (String key : new String[] { "mandrakeroot", "belladonna", "wolfsbane" })
            witchery.add(witcheryIngredient(key, 2));
        egg(
            "coven_witch",
            "com.emoniph.witchery.entity.EntityCovenWitch",
            witchery.get(0),
            witchery.get(1),
            witchery.get(2),
            new ItemStack(Items.glowstone_dust, 4),
            new ItemStack(Items.glass_bottle, 2));
        egg(
            "ender_guardian",
            HEE + "EntityMobEnderGuardian",
            new ItemStack(Blocks.obsidian, 8),
            new ItemStack(Items.ender_pearl, 4),
            new ItemStack(Blocks.end_stone, 4));
        egg(
            "endermage",
            HEE + "EntityMobEndermage",
            new ItemStack(Items.ender_pearl, 4),
            new ItemStack(Items.gold_ingot, 4),
            new ItemStack(Items.dye, 8, 4));
        egg(
            "angry_enderman",
            HEE + "EntityMobAngryEnderman",
            new ItemStack(Items.ender_pearl, 8),
            new ItemStack(Items.blaze_powder, 4));
        egg(
            "fire_golem",
            HEE + "EntityMobFireGolem",
            new ItemStack(Items.blaze_rod, 4),
            new ItemStack(Items.magma_cream, 4),
            new ItemStack(Blocks.netherrack, 8));
        egg(
            "scorching_lens",
            HEE + "EntityMobScorchingLens",
            new ItemStack(Items.blaze_powder, 4),
            ore(OrePrefixes.lens, Materials.Glass, 1),
            new ItemStack(Items.ender_eye, 2));
        egg(
            "haunted_miner",
            HEE + "EntityMobHauntedMiner",
            new ItemStack(Items.blaze_powder, 4),
            new ItemStack(Blocks.obsidian, 8),
            ore(OrePrefixes.plate, Materials.Steel, 4));
        egg(
            "louse",
            HEE + "EntityMobLouse",
            new ItemStack(Blocks.stonebrick, 8),
            new ItemStack(Items.ender_pearl, 4),
            new ItemStack(Items.spider_eye, 4));
        // HEE's two mini-bosses guard island structures (tower tops, Fiery Island puzzles) the void End doesn't have
        egg(
            "ender_eye",
            "chylex.hee.entity.boss.EntityMiniBossEnderEye",
            new ItemStack(Items.ender_eye, 8),
            new ItemStack(Blocks.obsidian, 16),
            new ItemStack(Items.blaze_rod, 4));
        egg(
            "fire_fiend",
            "chylex.hee.entity.boss.EntityMiniBossFireFiend",
            new ItemStack(Items.blaze_rod, 8),
            new ItemStack(Items.magma_cream, 8),
            Stacks.resolve("HardcoreEnderExpansion:igneous_rock", 4));
        GTNHNihilo.LOG.info("Genesis Chamber: {} spawn egg recipes", EGGS.size());
    }

    private static void egg(String key, String entityClass, ItemStack... materials) {
        ItemStack egg = spawnEgg(entityClass);
        List<ItemStack> in = new ArrayList<>();
        in.add(new ItemStack(Items.egg));
        for (ItemStack m : materials) {
            if (m == null) {
                GTNHNihilo.LOG.warn("Genesis Chamber: missing material for {}, recipe skipped", key);
                return;
            }
            in.add(m);
        }
        if (egg == null) {
            GTNHNihilo.LOG.warn("Genesis Chamber: no spawn egg for {} ({}), recipe skipped", key, entityClass);
            return;
        }
        GTValues.RA.stdBuilder()
            .itemInputs(in.toArray(new ItemStack[0]))
            .fluidInputs(Materials.Biomass.getFluid(1000))
            .itemOutputs(egg)
            .duration(30 * 20)
            .eut(TierEU.RECIPE_HV)
            .addTo(GENESIS);
        EGGS.put(key, egg);
    }

    /**
     * The pack's own spawn egg for a mob: HEE's spawn egg item for HEE mobs, otherwise the vanilla spawn egg with the
     * mob's egg id (Witchery registers its eggs there). Null if the mod is missing.
     */
    public static ItemStack spawnEgg(String className) {
        Class<?> cls;
        try {
            cls = Class.forName(className);
        } catch (Throwable t) {
            return null;
        }
        if (className.startsWith("chylex.hee.")) {
            Item hee = GameRegistry.findItem("HardcoreEnderExpansion", "spawn_eggs");
            if (hee == null) return null;
            try {
                int dmg = (Integer) Class.forName("chylex.hee.item.ItemSpawnEggs")
                    .getMethod("getDamageForMob", Class.class)
                    .invoke(null, cls);
                return dmg < 0 ? null : new ItemStack(hee, 1, dmg);
            } catch (Throwable t) {
                GTNHNihilo.LOG.warn("HEE spawn egg lookup failed for {}", className, t);
                return null;
            }
        }
        for (Object id : EntityList.entityEggs.keySet()) {
            Class<?> c = EntityList.getClassFromID((Integer) id);
            if (c == cls) return new ItemStack(Items.spawn_egg, 1, (Integer) id);
        }
        return null;
    }

    /** Witchery's ingredient item by the end of its unlocalized name (Witchery assigns the metas in code). */
    static ItemStack witcheryIngredient(String key, int n) {
        Item item = GameRegistry.findItem("witchery", "ingredient");
        if (item == null) return null;
        for (int meta = 0; meta < 512; meta++) {
            ItemStack s = new ItemStack(item, n, meta);
            String name;
            try {
                name = item.getUnlocalizedName(s);
            } catch (Throwable t) {
                continue;
            }
            if (name != null && name.toLowerCase()
                .endsWith(key)) return s;
        }
        return null;
    }

    /** Headless checks; {@code check} is SelfTest's recorder. */
    public static void selfTest(net.minecraft.world.WorldServer w, net.minecraft.entity.player.EntityPlayer p, int x,
        int y, int z, LivingSelfTest.Check check) {
        LivingSelfTest.run(w, p, x, y, z, check);
    }
}
