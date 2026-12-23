package com.skyth.gtnhnihilo.content;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidContainerRegistry.FluidContainerData;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.recipe.Stacks;
import com.skyth.gtnhnihilo.world.PlanetStones;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.common.items.IDMetaTool01;
import gregtech.common.items.MetaGeneratedTool01;

/**
 * The sifting blocks and items and their recipes. Rules: reuse what the pack already has, new things only where nothing
 * fits; and craft the GTNH way: GT tools in the grid, metal parts and anything "manufactured" from a GT machine of the
 * right tier, storage blocks only by compressor.
 */
public final class SkyContent {

    public static int shapedRenderId = -1;

    /** GTNH's Unfired Clay Brick (clay balls in a brick form); plain clay where GTNH isn't loaded. */
    public static ItemStack unfiredClayBrick() {
        ItemStack s = Stacks.resolve("dreamcraft:UnfiredClayBrick", 1);
        return s != null ? s : new ItemStack(Items.clay_ball);
    }

    public static final CreativeTabs TAB = new CreativeTabs("gtnhnihilo") {

        @Override
        public Item getTabIconItem() {
            return Item.getItemFromBlock(sluice != null ? sluice : Blocks.cobblestone);
        }
    };

    public static Block sluice, barrel, crucible, dust, crushed, burntTorch;
    /** Cobble Generator Frame; Twilight Gravel (null without the Twilight Forest). */
    public static Block cobbleGen, twilightGravel;
    /** Mossy and Brick Rubble (null when the rubble module is off). */
    public static Block rubble;
    public static Block stringberryBush;
    public static Item reclamationBoneMeal, mesh;
    public static ItemStringberry stringberry;

    private SkyContent() {}

    /** The item of a sluice tier (null when sieving is off). */
    public static ItemStack sluiceStack(int tier) {
        return sluice == null ? null : new ItemStack(sluice, 1, tier);
    }

    public static void preInit() {
        if (!Config.sieving) return;
        sluice = register(new BlockSluice(), "sluice", ItemBlockSluice.class);
        crushed = register(new BlockCrushed(), "crushed", ItemBlockVariants.class);
        if (Config.rubble) rubble = register(new BlockRubble(), "rubble", ItemBlockVariants.class);
        barrel = register(new BlockBarrel(), "barrel", ItemBlockVariants.class);
        crucible = register(new BlockCrucible(), "crucible", ItemBlockVariants.class);
        burntTorch = register(new BlockBurntTorch(), "burnt_torch", null); // no item: it drops a stick
        dust = register(new BlockDust(), "dust", ItemBlock.class);
        cobbleGen = register(new BlockCobbleGen(), "cobble_gen", ItemBlock.class);
        if (Loader.isModLoaded("TwilightForest"))
            twilightGravel = register(new BlockTwilightGravel(), "twilight_gravel", ItemBlock.class);
        stringberryBush = register(new BlockStringberryBush(), "stringberry_bush", BlockStringberryBush.Item.class);
        stringberry = new ItemStringberry();
        GameRegistry.registerItem(stringberry, "stringberry");
        ItemStringberry.registerOres(stringberry);
        reclamationBoneMeal = new ItemReclamationBoneMeal();
        GameRegistry.registerItem(reclamationBoneMeal, "reclamation_bone_meal");
        mesh = new ItemMesh();
        GameRegistry.registerItem(mesh, "mesh");
        GameRegistry.registerTileEntity(TileSluice.class, "gtnhnihilo:sluice");
        GameRegistry.registerTileEntity(TileBarrel.class, "gtnhnihilo:barrel");
        GameRegistry.registerTileEntity(TileCrucible.class, "gtnhnihilo:crucible");
    }

    private static Block register(Block block, String name, Class<? extends ItemBlock> item) {
        return GameRegistry.registerBlock(block, item, name);
    }

    /**
     * Every registered 1000 L bucket of the fluid that gives its empty bucket back in the grid (vanilla's, Iguana
     * Tweaks' clay buckets and the like).
     */
    public static List<ItemStack> buckets(Fluid fluid) {
        List<ItemStack> out = new ArrayList<>();
        for (FluidContainerData d : FluidContainerRegistry.getRegisteredFluidContainerData()) {
            if (d.fluid == null || d.fluid.getFluid() != fluid || d.fluid.amount != 1000 || d.filledContainer == null)
                continue;
            ItemStack f = d.filledContainer;
            if (f.getItem() == null || !f.getItem()
                .hasContainerItem(f)) continue;
            String name = String.valueOf(Item.itemRegistry.getNameForObject(f.getItem()));
            if (!name.toLowerCase(Locale.ROOT)
                .contains("bucket")) continue;
            boolean dup = false;
            for (ItemStack o : out) dup |= ItemStack.areItemStacksEqual(o, f);
            if (!dup) out.add(f.copy());
        }
        // vanilla first, so NEI opens on it
        out.sort(Comparator.comparing(s -> !isVanilla(s)));
        return out;
    }

    private static boolean isVanilla(ItemStack s) {
        return s.getItem()
            .getClass()
            .getName()
            .startsWith("net.minecraft");
    }

    private static ItemStack ore(OrePrefixes prefix, Materials m, int n) {
        return GTOreDictUnificator.get(prefix, m, n);
    }

    /**
     * Crafting and GT machine recipes; called in postInit. GT tool letters: k knife, s saw, h hammer, w wrench, d
     * screwdriver.
     */
    public static void recipes() {
        if (sluice == null) return; // sieving off

        // ---- Sluice ----
        GTModHandler.addCraftingRecipe(
            new ItemStack(sluice, 1, 0),
            new Object[] { "P  ", "PPk", "FPP", 'P', "plankWood", 'F', OreDictionary.getOres("fenceWood")
                .isEmpty() ? new ItemStack(Blocks.fence) : "fenceWood" });
        GTModHandler.addCraftingRecipe(
            new ItemStack(sluice, 1, 1),
            new Object[] { "hCw", "DSD", "L L", 'C', ItemList.Casing_BronzePlatedBricks.get(1L), 'D',
                OrePrefixes.plateDouble.get(Materials.Bronze), 'L', OrePrefixes.stickLong.get(Materials.Bronze), 'S',
                new ItemStack(sluice, 1, 0) });

        // ---- Cobble Generator Frame: lava buckets in the corners, Obzinite Large Plates on the sides, water in the
        // middle; the buckets come back empty ----
        ItemStack obzinite = Stacks.resolve("TConstruct:heavyPlate@15", 1);
        List<ItemStack> water = buckets(FluidRegistry.WATER), lava = buckets(FluidRegistry.LAVA);
        if (obzinite != null && !water.isEmpty() && !lava.isEmpty()) {
            ShapedOreRecipe r = new ShapedOreRecipe(
                new ItemStack(cobbleGen),
                "LPL",
                "PWP",
                "LPL",
                'L',
                new ItemStack(Items.lava_bucket),
                'P',
                obzinite,
                'W',
                new ItemStack(Items.water_bucket));
            Object[] in = r.getInput();
            for (int i = 0; i < in.length; i++) {
                if (i == 4) in[i] = new ArrayList<>(water);
                else if (i % 2 == 0) in[i] = new ArrayList<>(lava);
            }
            GameRegistry.addRecipe(r);
        }

        // ---- Crushed stone: the stone in a Forge Hammer (or mined with GT's hammer), like cobblestone to gravel.
        // A planet stone also in the Macerator, and crushed stone macerates to 1 dust: CrushedStones (loadComplete,
        // after GTNH's own Macerator recipes) ----
        for (BlockCrushed.Entry e : BlockCrushed.ENTRIES) {
            ItemStack stone = e.stone();
            if (stone == null || e.stack(1) == null) continue;
            GTValues.RA.stdBuilder()
                .itemInputs(stone)
                .itemOutputs(e.stack(1))
                .duration(10)
                .eut(16)
                .addTo(RecipeMaps.hammerRecipes);
            // the blocks over it too, like cobblestone to gravel
            PlanetStones.Body body = PlanetStones.byName(e.body);
            if (body != null) for (String spec : body.layers()) {
                ItemStack layer = Stacks.resolve(spec, 1);
                if (layer != null) GTValues.RA.stdBuilder()
                    .itemInputs(layer)
                    .itemOutputs(e.stack(1))
                    .duration(10)
                    .eut(16)
                    .addTo(RecipeMaps.hammerRecipes);
            }
        }

        // ---- Rubble: old structures' stone, hammered (Forge Hammer, or GT's hammer in the world); no grid recipe ----
        if (rubble != null) {
            ItemStack[][] rubbleFrom = { { new ItemStack(Blocks.mossy_cobblestone), new ItemStack(rubble, 1, 0) },
                { new ItemStack(Blocks.stonebrick, 1, 1), new ItemStack(rubble, 1, 0) }, // mossy stone bricks
                { new ItemStack(Blocks.stonebrick, 1, 2), new ItemStack(rubble, 1, 1) } }; // cracked: strongholds
            for (ItemStack[] r : rubbleFrom) GTValues.RA.stdBuilder()
                .itemInputs(r[0])
                .itemOutputs(r[1])
                .duration(10)
                .eut(TierEU.RECIPE_LV / 2)
                .addTo(RecipeMaps.hammerRecipes);
        }

        // ---- Meshes: String, Flint and Bronze by hand (from LV, GT's Sifter: SifterVeins) ----
        GTModHandler.addCraftingRecipe(
            new ItemStack(mesh, 1, ItemMesh.STRING),
            new Object[] { "TST", "S S", "TST", 'T', new ItemStack(Items.string), 'S', "stickWood" });
        GTModHandler.addCraftingRecipe( // flint and sticks around a String Mesh
            new ItemStack(mesh, 1, ItemMesh.FLINT),
            new Object[] { "FSF", "SMS", "FSF", 'F', new ItemStack(Items.flint), 'S', "stickWood", 'M',
                new ItemStack(mesh, 1, ItemMesh.STRING) });
        GTModHandler.addCraftingRecipe( // steam age, before any Assembler: bronze rods around a Flint Mesh
            new ItemStack(mesh, 1, ItemMesh.BRONZE),
            new Object[] { "RhR", "RMR", "RfR", 'R', "stickBronze", 'M', new ItemStack(mesh, 1, ItemMesh.FLINT) });

        ItemStringberry.recipes(stringberry);

        // ---- Barrels and crucibles ----
        // no slab: GTNH slabs need a saw (metal)
        GTModHandler
            .addCraftingRecipe(new ItemStack(barrel, 1, 0), new Object[] { "PkP", "P P", "PPP", 'P', "plankWood" });
        GTModHandler.addCraftingRecipe(
            new ItemStack(barrel, 1, 1),
            new Object[] { "ChC", "C C", "CSC", 'C', "cobblestone", 'S', new ItemStack(Blocks.stone_slab, 1, 0) });
        GTModHandler
            .addCraftingRecipe(new ItemStack(crucible, 1, 0), new Object[] { "LkL", "L L", "LLL", 'L', "logWood" });
        // Unfired Crucible: a Wooden Crucible with unfired clay bricks (GTNH's brick form) left, right and below,
        // Fireclay Dust in the corners and a water bucket on top that wets it; the bucket comes back. Fired in a
        // furnace.
        ShapedOreRecipe unfired = new ShapedOreRecipe(
            new ItemStack(crucible, 1, BlockCrucible.UNFIRED),
            "FWF",
            "BCB",
            "FBF",
            'F',
            "dustFireclay",
            'B',
            unfiredClayBrick(),
            'W',
            new ItemStack(Items.water_bucket),
            'C',
            new ItemStack(crucible, 1, 0));
        if (!water.isEmpty()) unfired.getInput()[1] = new ArrayList<>(water);
        GameRegistry.addRecipe(unfired);
        GameRegistry
            .addSmelting(new ItemStack(crucible, 1, BlockCrucible.UNFIRED), new ItemStack(crucible, 1, 1), 0.2f);

        // ---- Stone dust, cobble, Dust block ----
        // Pebbling gives GT Stone Dust; 3 dust + 1 flint = cobblestone (flint binds it).
        GameRegistry.addRecipe(
            new ShapelessOreRecipe(
                new ItemStack(Blocks.cobblestone),
                "dustStone",
                "dustStone",
                "dustStone",
                new ItemStack(Items.flint)));
        // Two routes: in the crafting grid it is instant but costs the tool 400 a craft (GT's own
        // hammer/mortar recipes: cobble -> gravel -> sand, cobble -> Stone Dust; 9 Stone Dust -> Dust block here).
        // In the world it is slow but cheaper: GT's hammer applies Forge Hammer recipes to what it mines, 250 a block,
        // cobble -> gravel -> sand -> Dust block.
        GameRegistry.addRecipe(new ShapedOreRecipe(new ItemStack(dust), "DDD", "DDD", "DDD", 'D', "dustStone"));
        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(Blocks.sand, 1, 0))
            .itemOutputs(new ItemStack(dust))
            .duration(10)
            .eut(TierEU.RECIPE_LV / 2)
            .addTo(RecipeMaps.hammerRecipes);
        ItemStack stoneDust = ore(OrePrefixes.dust, Materials.Stone, 9);
        if (stoneDust != null) GTValues.RA.stdBuilder()
            .itemInputs(stoneDust)
            .itemOutputs(new ItemStack(dust))
            .duration(15 * 20)
            .eut(2)
            .addTo(RecipeMaps.compressorRecipes);

        // Reclamation Bone Meal: no recipe here. It is made only in water, one of each (InWaterCrafting): it stands in
        // for the grind of exploring, so there is no machine shortcut (droppers or AE2 planes can feed the water).

        // The GT flint hammer: GT makes the head but skips the hand recipe for flint. Same layout as GT's own.
        ItemStack flintHammer = MetaGeneratedTool01.INSTANCE
            .getToolWithStats(IDMetaTool01.HARDHAMMER.ID, 1, Materials.Flint, Materials.Wood, null);
        if (flintHammer != null) GameRegistry.addRecipe(
            new ShapedOreRecipe(flintHammer, "FF ", "FFS", "FF ", 'F', new ItemStack(Items.flint), 'S', "stickWood"));

        // Chisel's Viscera: a player head wrapped in eight Raw Human Meat (GT++).
        ItemStack humanMeat = Stacks.resolve("miscutils:item.BasicMetaFood@0", 1);
        ItemStack viscera = Stacks.resolve("chisel:visceraBlock@0", 1);
        if (humanMeat != null && viscera != null) GameRegistry.addRecipe(
            new ShapedOreRecipe(viscera, "MMM", "MHM", "MMM", 'M', humanMeat, 'H', new ItemStack(Items.skull, 1, 3)));
    }
}
