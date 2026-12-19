package com.skyth.gtnhnihilo.magic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.content.ItemMesh;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.living.ItemBiomeCatalyst;
import com.skyth.gtnhnihilo.living.SkyLiving;
import com.skyth.gtnhnihilo.recipe.Stacks;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;
import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.crafting.CrucibleRecipe;
import thaumcraft.api.crafting.InfusionRecipe;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchItem;
import thaumcraft.api.research.ResearchPage;

/**
 * Thaumcraft part of the magic integration: the "GTNH Nihilo" Thaumonomicon tab.
 * <ul>
 * <li><b>NIHILO_VOID</b> (free): Thaumaturgy in the Void, a guide to where every early magic resource comes from in a
 * void world, and what the other magic mods add here.</li>
 * <li><b>NIHILO_SOILS</b> (after the Crucible): mycelium, podzol and quicksand. Witchery's Book of Biomes needs all
 * three
 * (GTNH recipe) and the void generates none of them.</li>
 * <li><b>NIHILO_TAINT</b> (after Thaumium): tainted goo and tendrils. Forbidden Magic and Tainted Magic use them, and
 * the only source was killing taint mobs in a tainted biome, which nobody should have to grow on their only island.
 * Brewed from Praecantatio + Perditio (what Vitium is made of), so it needs no Vitium source.</li>
 * <li><b>NIHILO_TWILIGHT</b> (after Infusion): the four Twilight Forest magic tree saplings (Time, Transformation,
 * Mining, Sorting). They only came from Twilight structure chests; here they are infused from a Robust Twilight Oak
 * sapling (Thaumic Tinkerer's Herba infused seeds).</li>
 * <li><b>NIHILO_NODE_SEED</b> (after Infusion + Thaumium, module {@code nodeSeeds}): the Node Seed. The void grows no
 * aura nodes; a seed infused with phials of essentia plants a small pale node of those aspects.</li>
 * <li><b>NIHILO_BIOME_SHRINE</b> (after Infusion, with the living machines): the Biome Shrine, infused from an Arcane
 * Pedestal. Its ritual turns its chunk into a Biome Catalyst's biome.</li>
 * </ul>
 * Plus aspects on every GTNH Nihilo item, so they can be scanned and smelted in the Alchemical Furnace.
 */
public final class ThaumicIntegration {

    public static final String CATEGORY = "GTNHNIHILO";
    public static final String VOID = "NIHILO_VOID", SOILS = "NIHILO_SOILS", TAINT = "NIHILO_TAINT",
        TWILIGHT = "NIHILO_TWILIGHT", NODE_SEED = "NIHILO_NODE_SEED", SHRINE = "NIHILO_BIOME_SHRINE";

    /** Thaumcraft's own research these hang off (TC4 keys, kept by GTNH). */
    public static final String TC_CRUCIBLE = "CRUCIBLE", TC_THAUMIUM = "THAUMIUM", TC_INFUSION = "INFUSION";

    /** Recipes added, by what they make (self-test, report). */
    public static final Map<String, CrucibleRecipe> CRUCIBLE = new LinkedHashMap<>();
    public static final Map<String, InfusionRecipe> INFUSION = new LinkedHashMap<>();
    public static int taggedItems;

    private ThaumicIntegration() {}

    static void init() {
        CRUCIBLE.clear();
        INFUSION.clear();
        ResearchCategories.registerCategory(
            CATEGORY,
            new ResourceLocation("gtnhnihilo", "textures/items/mesh_steel.png"),
            new ResourceLocation("thaumcraft", "textures/gui/gui_researchback.png"));

        ItemStack icon = SkyContent.dust != null ? new ItemStack(SkyContent.dust) : new ItemStack(Blocks.gravel);
        new ResearchItem(VOID, CATEGORY, new AspectList(), 0, 0, 0, icon).setAutoUnlock()
            .setRound()
            .setPages(page(VOID, 1), page(VOID, 2), page(VOID, 3), page(VOID, 4))
            .registerResearchItem();

        soils();
        taint();
        twilight();
        if (NodeSeeds.nodeSeed != null) nodeSeed();
        if (SkyLiving.shrine != null) shrine();
        aspects();
        GTNHNihilo.LOG.info(
            "Thaumcraft: GTNH Nihilo tab, {} crucible + {} infusion recipes{}, aspects on {} items",
            CRUCIBLE.size(),
            INFUSION.size(),
            NodeSeeds.recipe != null ? " + Node Seed" : "",
            taggedItems);
    }

    private static ResearchPage page(String key, int n) {
        return new ResearchPage("tc.research_page." + key + "." + n);
    }

    private static AspectList al(Object... aspectAmount) {
        AspectList l = new AspectList();
        for (int i = 0; i < aspectAmount.length; i += 2) {
            Aspect a = (Aspect) aspectAmount[i];
            if (a != null) l.add(a, (Integer) aspectAmount[i + 1]);
        }
        return l;
    }

    private static CrucibleRecipe crucible(String research, String name, ItemStack out, Object catalyst,
        AspectList aspects) {
        if (out == null || catalyst == null) {
            GTNHNihilo.LOG.warn("Thaumcraft: {} skipped (item missing)", name);
            return null;
        }
        CrucibleRecipe r = ThaumcraftApi.addCrucibleRecipe(research, out, catalyst, aspects);
        CRUCIBLE.put(name, r);
        return r;
    }

    // ---- Soils of the Wilds (Crucible): Witchery's Book of Biomes soils ----

    private static void soils() {
        List<ResearchPage> pages = new ArrayList<>();
        pages.add(page(SOILS, 1));
        CrucibleRecipe r;
        r = crucible(
            SOILS,
            "mycelium",
            SkyMagic.mycelium(1),
            new ItemStack(Blocks.dirt),
            al(Aspect.PLANT, 2, Aspect.DARKNESS, 2, Aspect.ENTROPY, 2));
        if (r != null) pages.add(new ResearchPage(r));
        r = crucible(
            SOILS,
            "podzol",
            SkyMagic.podzol(1),
            new ItemStack(Blocks.dirt),
            al(Aspect.TREE, 2, Aspect.PLANT, 2));
        if (r != null) pages.add(new ResearchPage(r));
        r = crucible(
            SOILS,
            "quicksand",
            SkyMagic.quicksand(1),
            new ItemStack(Blocks.sand),
            al(Aspect.WATER, 2, Aspect.TRAP, 2));
        if (r != null) pages.add(new ResearchPage(r));
        new ResearchItem(
            SOILS,
            CATEGORY,
            al(Aspect.EARTH, 6, Aspect.PLANT, 6, Aspect.EXCHANGE, 3),
            -2,
            2,
            2,
            SkyMagic.mycelium(1)).setParents(VOID)
                .setParentsHidden(TC_CRUCIBLE)
                .setPages(pages.toArray(new ResearchPage[0]))
                .registerResearchItem();
    }

    // ---- Controlled Corruption (Crucible): tainted goo and tendrils without a tainted biome ----

    public static ItemStack taintedGoo() {
        return Stacks.resolve("Thaumcraft:ItemResource@11", 1);
    }

    public static ItemStack taintedTendril() {
        return Stacks.resolve("Thaumcraft:ItemResource@12", 1);
    }

    private static void taint() {
        List<ResearchPage> pages = new ArrayList<>();
        pages.add(page(TAINT, 1));
        CrucibleRecipe r = crucible(
            TAINT,
            "tainted_goo",
            taintedGoo(),
            new ItemStack(Items.slime_ball),
            al(Aspect.MAGIC, 4, Aspect.ENTROPY, 4, Aspect.SLIME, 2));
        if (r != null) pages.add(new ResearchPage(r));
        r = crucible(
            TAINT,
            "tainted_tendril",
            taintedTendril(),
            new ItemStack(Items.string),
            al(Aspect.MAGIC, 2, Aspect.ENTROPY, 2, Aspect.MOTION, 2, Aspect.BEAST, 2));
        if (r != null) pages.add(new ResearchPage(r));
        new ResearchItem(
            TAINT,
            CATEGORY,
            al(Aspect.MAGIC, 6, Aspect.ENTROPY, 6, Aspect.SLIME, 3, Aspect.POISON, 3),
            0,
            3,
            3,
            taintedGoo() != null ? taintedGoo() : new ItemStack(Items.slime_ball)).setParents(VOID)
                .setParentsHidden(TC_CRUCIBLE, TC_THAUMIUM)
                .setPages(pages.toArray(new ResearchPage[0]))
                .registerResearchItem();
    }

    // ---- Twilight Grafting (Infusion): the four Twilight Forest magic tree saplings ----

    /** Twilight Forest sapling metas: 4 Robust Twilight Oak, 5 Time, 6 Transformation, 7 Mining, 8 Sorting. */
    public static ItemStack tfSapling(int meta) {
        return Stacks.resolve("TwilightForest:tile.TFSapling@" + meta, 1);
    }

    private static void twilight() {
        ItemStack robust = tfSapling(4);
        ItemStack root = Stacks.resolve("TwilightForest:item.liveRoot", 1);
        if (robust == null || root == null) {
            GTNHNihilo.LOG.info("Thaumcraft: Twilight Forest missing, Twilight Grafting skipped");
            return;
        }
        // Tempus is Magic Bees' aspect (GTNH uses it for the Tree of Time); Motus without Magic Bees
        Aspect time = Aspect.getAspect("tempus");
        if (time == null) time = Aspect.MOTION;
        ItemStack gold = GTOreDictUnificator.get(OrePrefixes.plate, Materials.Gold, 1);
        ItemStack thaumium = GTOreDictUnificator.get(OrePrefixes.plate, Materials.Thaumium, 1);
        ItemStack steel = GTOreDictUnificator.get(OrePrefixes.plate, Materials.Steel, 1);
        ItemStack pick = new ItemStack(Items.diamond_pickaxe);
        ItemStack powder = Stacks.resolve("TwilightForest:item.transformPowder", 1);
        if (powder == null) powder = new ItemStack(Items.ender_pearl);

        List<ResearchPage> pages = new ArrayList<>();
        pages.add(page(TWILIGHT, 1));
        pages.add(page(TWILIGHT, 2));
        graft(
            pages,
            "tree_of_time",
            5,
            robust,
            new ItemStack[] { new ItemStack(Items.clock), gold, root, new ItemStack(Items.clock), gold, root },
            al(time, 32, Aspect.TREE, 24, Aspect.PLANT, 16, Aspect.MAGIC, 16));
        graft(
            pages,
            "tree_of_transformation",
            6,
            robust,
            new ItemStack[] { powder, thaumium, root, powder, thaumium, root },
            al(Aspect.EXCHANGE, 32, Aspect.TREE, 24, Aspect.PLANT, 16, Aspect.MAGIC, 16));
        graft(
            pages,
            "miners_tree",
            7,
            robust,
            new ItemStack[] { pick, steel, root, pick, steel, root },
            al(Aspect.MINE, 32, Aspect.TREE, 24, Aspect.EARTH, 16, Aspect.MAGIC, 16));
        graft(
            pages,
            "sorting_tree",
            8,
            robust,
            new ItemStack[] { new ItemStack(Blocks.chest), new ItemStack(Items.comparator), root,
                new ItemStack(Blocks.chest), new ItemStack(Blocks.hopper), root },
            al(Aspect.ORDER, 32, Aspect.TREE, 24, Aspect.VOID, 16, Aspect.MAGIC, 16));
        new ResearchItem(
            TWILIGHT,
            CATEGORY,
            al(Aspect.TREE, 9, Aspect.MAGIC, 6, Aspect.EXCHANGE, 6, Aspect.PLANT, 6),
            2,
            2,
            3,
            tfSapling(5) != null ? tfSapling(5) : robust).setParents(VOID)
                .setParentsHidden(TC_INFUSION)
                .setPages(pages.toArray(new ResearchPage[0]))
                .registerResearchItem();
    }

    private static void graft(List<ResearchPage> pages, String name, int meta, ItemStack center, ItemStack[] parts,
        AspectList aspects) {
        ItemStack out = tfSapling(meta);
        for (ItemStack p : parts) if (p == null) out = null;
        if (out == null) {
            GTNHNihilo.LOG.warn("Thaumcraft: {} skipped (item missing)", name);
            return;
        }
        InfusionRecipe r = ThaumcraftApi.addInfusionCraftingRecipe(TWILIGHT, out, 5, aspects, center.copy(), parts);
        INFUSION.put(name, r);
        pages.add(new ResearchPage(r));
    }

    // ---- Node Seed (Infusion): a small aura node of the essentia you choose ----

    public static ItemStack phial(Aspect a) {
        ItemStack p = Stacks.resolve("Thaumcraft:ItemEssence@1", 1);
        if (p == null || a == null || !(p.getItem() instanceof thaumcraft.api.aspects.IEssentiaContainerItem c))
            return null;
        c.setAspects(p, new AspectList().add(a, 8));
        return p;
    }

    private static void nodeSeed() {
        NodeSeeds.recipe = null;
        ItemStack center = Stacks.resolve("Thaumcraft:blockCustomPlant@0", 1); // Greatwood Sapling
        ItemStack salis = Stacks.resolve("Thaumcraft:ItemResource@14", 1);
        ItemStack thaumium = GTOreDictUnificator.get(OrePrefixes.plate, Materials.Thaumium, 1);
        ItemStack fire = phial(Aspect.FIRE), earth = phial(Aspect.EARTH),
            phial = Stacks.resolve("Thaumcraft:ItemEssence@1", 1);
        if (center == null || salis == null || thaumium == null || fire == null || earth == null) {
            GTNHNihilo.LOG.warn("Thaumcraft: Node Seed skipped (item missing)");
            return;
        }
        ItemStack blank = new ItemStack(NodeSeeds.nodeSeed);
        ItemStack example = ItemNodeSeed
            .withAspects(blank, al(Aspect.FIRE, NodeSeedInfusion.PER_PHIAL, Aspect.EARTH, NodeSeedInfusion.PER_PHIAL));
        NodeSeedInfusion r = new NodeSeedInfusion(
            NODE_SEED,
            blank,
            example,
            al(Aspect.MAGIC, 32, Aspect.AURA, 16, Aspect.PLANT, 16, Aspect.ENERGY, 16),
            center,
            new ItemStack[] { salis, thaumium, salis.copy(), thaumium.copy() },
            phial,
            new ItemStack[] { fire, earth });
        ThaumcraftApi.getCraftingRecipes()
            .add(r);
        NodeSeeds.recipe = r;
        tag(blank, Aspect.AURA, 4, Aspect.PLANT, 2, Aspect.MAGIC, 2);

        new ResearchItem(
            NODE_SEED,
            CATEGORY,
            al(Aspect.AURA, 6, Aspect.PLANT, 6, Aspect.MAGIC, 6, Aspect.VOID, 3),
            2,
            -2,
            3,
            example).setParents(VOID)
                .setParentsHidden(TC_INFUSION, TC_THAUMIUM)
                .setPages(page(NODE_SEED, 1), new ResearchPage(r), page(NODE_SEED, 2))
                .registerResearchItem();
    }

    // ---- Biome Shrine (Infusion): the ritual that turns chunks into a catalyst's biome ----

    private static void shrine() {
        ItemStack pedestal = Stacks.resolve("Thaumcraft:blockStoneDevice@1", 1);
        ItemStack greatwood = Stacks.resolve("Thaumcraft:blockMagicalLog@0", 1);
        ItemStack silverwood = Stacks.resolve("Thaumcraft:blockMagicalLog@1", 1);
        ItemStack rbm = SkyContent.reclamationBoneMeal == null ? null : new ItemStack(SkyContent.reclamationBoneMeal);
        ItemStack earth = GTOreDictUnificator.get(OrePrefixes.dust, Materials.InfusedEarth, 1),
            water = GTOreDictUnificator.get(OrePrefixes.dust, Materials.InfusedWater, 1),
            air = GTOreDictUnificator.get(OrePrefixes.dust, Materials.InfusedAir, 1),
            fire = GTOreDictUnificator.get(OrePrefixes.dust, Materials.InfusedFire, 1);
        ItemStack out = new ItemStack(SkyLiving.shrine);
        ItemStack[] parts = { rbm, earth, greatwood, water, rbm, air, silverwood, fire };
        for (ItemStack p : parts) if (p == null) pedestal = null;
        if (pedestal == null) {
            GTNHNihilo.LOG.warn("Thaumcraft: Biome Shrine skipped (item missing)");
            return;
        }
        for (int i = 0; i < parts.length; i++) parts[i] = parts[i].copy();
        InfusionRecipe r = ThaumcraftApi.addInfusionCraftingRecipe(
            SHRINE,
            out,
            4,
            al(Aspect.EARTH, 32, Aspect.PLANT, 32, Aspect.EXCHANGE, 32, Aspect.MAGIC, 16),
            pedestal,
            parts);
        INFUSION.put("biome_shrine", r);
        tag(out, Aspect.EARTH, 4, Aspect.EXCHANGE, 4, Aspect.MAGIC, 2);
        new ResearchItem(
            SHRINE,
            CATEGORY,
            al(Aspect.EARTH, 6, Aspect.PLANT, 6, Aspect.EXCHANGE, 6, Aspect.MAGIC, 3),
            -2,
            -2,
            3,
            out).setParents(VOID)
                .setParentsHidden(TC_INFUSION)
                .setPages(page(SHRINE, 1), new ResearchPage(r), page(SHRINE, 2))
                .registerResearchItem();
    }

    // ---- Aspects on GTNH Nihilo items: scannable, and Dust feeds the Alchemical Furnace ----

    private static void aspects() {
        taggedItems = 0;
        if (SkyContent.dust != null) tag(new ItemStack(SkyContent.dust), Aspect.EARTH, 1, Aspect.ENTROPY, 1);
        if (SkyContent.reclamationBoneMeal != null) tag(
            new ItemStack(SkyContent.reclamationBoneMeal),
            Aspect.PLANT,
            2,
            Aspect.LIFE,
            2,
            Aspect.EARTH,
            1,
            Aspect.DEATH,
            1);
        if (SkyContent.mesh != null) {
            tag(new ItemStack(SkyContent.mesh, 1, ItemMesh.STRING), Aspect.CLOTH, 1, Aspect.TRAP, 1);
            tag(new ItemStack(SkyContent.mesh, 1, ItemMesh.FLINT), Aspect.EARTH, 1, Aspect.TRAP, 1);
            for (int t = ItemMesh.BRONZE; t <= ItemMesh.MAX_TIER; t++) if (!ItemMesh.retired(t))
                tag(new ItemStack(SkyContent.mesh, 1, t), Aspect.METAL, 2, Aspect.TRAP, 2, Aspect.ORDER, 1);
        }
        if (SkyContent.sluice != null) {
            tag(new ItemStack(SkyContent.sluice, 1, 0), Aspect.TREE, 4, Aspect.WATER, 2, Aspect.MOTION, 2);
            tag(
                new ItemStack(SkyContent.sluice, 1, 1),
                Aspect.METAL,
                4,
                Aspect.WATER,
                2,
                Aspect.MOTION,
                2,
                Aspect.MECHANISM,
                1);
            for (int t = com.skyth.gtnhnihilo.content.SluiceTier.STEEL; t
                < com.skyth.gtnhnihilo.content.SluiceTier.COUNT; t++)
                if (!com.skyth.gtnhnihilo.content.SluiceTier.retired(t)) tag(
                    SkyContent.sluiceStack(t),
                    Aspect.METAL,
                    6,
                    Aspect.WATER,
                    2,
                    Aspect.MOTION,
                    2,
                    Aspect.MECHANISM,
                    2);
        }
        if (SkyContent.barrel != null) {
            tag(new ItemStack(SkyContent.barrel, 1, 0), Aspect.TREE, 4, Aspect.VOID, 2);
            tag(new ItemStack(SkyContent.barrel, 1, 1), Aspect.EARTH, 4, Aspect.VOID, 2);
        }
        if (SkyContent.crucible != null) {
            tag(new ItemStack(SkyContent.crucible, 1, 0), Aspect.TREE, 3, Aspect.VOID, 1, Aspect.WATER, 1);
            tag(new ItemStack(SkyContent.crucible, 1, 1), Aspect.EARTH, 3, Aspect.FIRE, 2, Aspect.VOID, 1);
            tag(new ItemStack(SkyContent.crucible, 1, 2), Aspect.EARTH, 3, Aspect.WATER, 1);
        }
        if (SkyLiving.biomeCatalyst != null) for (int i = 0; i < ItemBiomeCatalyst.NAMES.length; i++)
            tag(new ItemStack(SkyLiving.biomeCatalyst, 1, i), Aspect.EXCHANGE, 2, Aspect.PLANT, 2, Aspect.EARTH, 1);
    }

    private static void tag(ItemStack stack, Object... aspectAmount) {
        Item item = stack.getItem();
        if (item == null) return;
        ThaumcraftApi.registerObjectTag(stack, al(aspectAmount));
        taggedItems++;
    }
}
