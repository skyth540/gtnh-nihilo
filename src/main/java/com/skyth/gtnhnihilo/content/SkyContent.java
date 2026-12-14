package com.skyth.gtnhnihilo.content;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.skyth.gtnhnihilo.recipe.Stacks;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTUtility;
import gregtech.common.items.IDMetaTool01;
import gregtech.common.items.MetaGeneratedTool01;

/**
 * GTNHNihilo blocks and recipes. Rules (Skyth): reuse what the pack already has, new things only where nothing fits;
 * and craft the GTNH way: GT tools in the grid, metal parts and anything "manufactured" from a GT
 * machine of the right tier, storage blocks only by compressor, nothing hand-made that a real workshop wouldn't.
 * New: Sluice (wood/bronze) + meshes, Barrel (wood/stone), Crucible (wood/unfired/fired), Dust block.
 */
public final class SkyContent {

    public static int shapedRenderId = -1;

    /** GTNH's Unfired Clay Brick (clay balls in a brick form); plain clay where GTNH isn't loaded. */
    public static ItemStack unfiredClayBrick() {
        ItemStack s = com.skyth.gtnhnihilo.recipe.Stacks.resolve("dreamcraft:UnfiredClayBrick", 1);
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
    public static Item reclamationBoneMeal, mesh;
    /** Every sluice tier's block, by tier (Wooden and Bronze share {@link #sluice}). */
    public static final BlockSluice[] SLUICES = new BlockSluice[SluiceTier.COUNT];
    private static final String[] SLUICE_IDS = { null, null, "sluice_steel", "sluice_aluminium", "sluice_stainless",
        "sluice_titanium", "sluice_tungstensteel" };

    private SkyContent() {}

    /** The item of a sluice tier (null when sieving is off). */
    public static ItemStack sluiceStack(int tier) {
        BlockSluice b = SLUICES[Math.max(0, Math.min(SluiceTier.MAX, tier))];
        return b == null ? null : new ItemStack(b, 1, tier - b.firstTier);
    }

    public static void preInit() {
        if (!com.skyth.gtnhnihilo.Config.sieving) return;
        BlockSluice first = new BlockSluice();
        GameRegistry.registerBlock(first, ItemBlockSluice.class, "sluice");
        sluice = first;
        SLUICES[SluiceTier.WOOD] = SLUICES[SluiceTier.BRONZE] = first;
        for (int t = SluiceTier.STEEL; t < SluiceTier.COUNT; t++) {
            SLUICES[t] = new BlockSluice(t);
            GameRegistry.registerBlock(SLUICES[t], ItemBlockSluice.class, SLUICE_IDS[t]);
        }
        crushed = new BlockCrushed();
        GameRegistry.registerBlock(crushed, BlockCrushed.ItemBlockCrushed.class, "crushed");
        if (com.skyth.gtnhnihilo.Config.rubble) {
            rubble = new BlockRubble();
            GameRegistry.registerBlock(rubble, BlockRubble.ItemBlockRubble.class, "rubble");
        }
        barrel = register(new BlockBarrel(), "barrel", true);
        crucible = register(new BlockCrucible(), "crucible", true);
        burntTorch = new BlockBurntTorch();
        GameRegistry.registerBlock(burntTorch, null, "burnt_torch"); // no item: it drops a stick
        dust = register(new BlockDust(), "dust", false);
        cobbleGen = register(new BlockCobbleGen(), "cobble_gen", false);
        if (cpw.mods.fml.common.Loader.isModLoaded("TwilightForest"))
            twilightGravel = register(new BlockTwilightGravel(), "twilight_gravel", false);
        reclamationBoneMeal = new ItemReclamationBoneMeal();
        GameRegistry.registerItem(reclamationBoneMeal, "reclamation_bone_meal");
        mesh = new ItemMesh();
        GameRegistry.registerItem(mesh, "mesh");
        GameRegistry.registerTileEntity(TileSluice.class, "gtnhnihilo:sluice");
        GameRegistry.registerTileEntity(TileBarrel.class, "gtnhnihilo:barrel");
        GameRegistry.registerTileEntity(TileCrucible.class, "gtnhnihilo:crucible");
    }

    private static Block register(Block block, String name, boolean variants) {
        if (variants) GameRegistry.registerBlock(block, ItemBlockVariants.class, name);
        else GameRegistry.registerBlock(block, ItemBlock.class, name);
        return block;
    }

    /** Variant blocks: tile.gtnhnihilo.sluice.wood.name etc. */
    public static class ItemBlockVariants extends ItemBlock {

        public ItemBlockVariants(Block block) {
            super(block);
            setHasSubtypes(true);
            setMaxDamage(0);
        }

        @Override
        public int getMetadata(int meta) {
            return meta;
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            return super.getUnlocalizedName() + "." + ((BlockShaped) field_150939_a).variantName(stack.getItemDamage());
        }
    }

    /**
     * Every registered 1000 L bucket of the fluid that gives its empty bucket back in the grid (vanilla's, Iguana
     * Tweaks' clay buckets and the like).
     */
    public static List<ItemStack> buckets(net.minecraftforge.fluids.Fluid fluid) {
        List<ItemStack> out = new ArrayList<>();
        for (net.minecraftforge.fluids.FluidContainerRegistry.FluidContainerData d : net.minecraftforge.fluids.FluidContainerRegistry
            .getRegisteredFluidContainerData()) {
            if (d.fluid == null || d.fluid.getFluid() != fluid || d.fluid.amount != 1000 || d.filledContainer == null)
                continue;
            ItemStack f = d.filledContainer;
            if (f.getItem() == null || !f.getItem()
                .hasContainerItem(f)) continue;
            String name = String.valueOf(Item.itemRegistry.getNameForObject(f.getItem()));
            if (!name.toLowerCase(java.util.Locale.ROOT)
                .contains("bucket")) continue;
            boolean dup = false;
            for (ItemStack o : out) dup |= ItemStack.areItemStacksEqual(o, f);
            if (!dup) out.add(f.copy());
        }
        // vanilla first, so NEI opens on it
        out.sort(
            (a, b) -> Boolean.compare(
                !a.getItem()
                    .getClass()
                    .getName()
                    .startsWith("net.minecraft"),
                !b.getItem()
                    .getClass()
                    .getName()
                    .startsWith("net.minecraft")));
        return out;
    }

    private static ItemStack ore(OrePrefixes prefix, Materials m, int n) {
        return GTOreDictUnificator.get(prefix, m, n);
    }

    /** GT's Compressor already does something with this dust (4 netherrack/end stone dust -> the stone). */
    private static boolean compressorUses(ItemStack dust) {
        for (gregtech.api.util.GTRecipe r : RecipeMaps.compressorRecipes.getAllRecipes())
            if (r.mInputs != null && r.mInputs.length > 0 && GTUtility.areStacksEqual(r.mInputs[0], dust)) return true;
        return false;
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
            new Object[] { "P  ", "PPk", "FPP", 'P', "plankWood", 'F',
                net.minecraftforge.oredict.OreDictionary.getOres("fenceWood")
                    .isEmpty() ? new ItemStack(Blocks.fence) : "fenceWood" });
        GTModHandler.addCraftingRecipe(
            new ItemStack(sluice, 1, 1),
            new Object[] { "hCw", "DSD", "L L", 'C', ItemList.Casing_BronzePlatedBricks.get(1L), 'D',
                OrePrefixes.plateDouble.get(Materials.Bronze), 'L', OrePrefixes.stickLong.get(Materials.Bronze), 'S',
                new ItemStack(sluice, 1, 0) });
        // Steel and up: the Assembler of the metal's voltage, built like the Bronze Sluice: the sluice below, the
        // tier's machine casing on top, two double plates for the sides, two long rods for legs, and the part for what
        // the tier adds (LV conveyor + pump: pulls blocks and fluid; MV conveyor: the output buffer; HV/EV pumps:
        // faster washing; IV robot arm: the filter).
        Object[][] sluiceTiers = {
            { SluiceTier.STEEL, Materials.Steel, ItemList.Conveyor_Module_LV, ItemList.Electric_Pump_LV,
                TierEU.RECIPE_LV, ItemList.Casing_LV },
            { SluiceTier.ALUMINIUM, Materials.Aluminium, ItemList.Conveyor_Module_MV, null, TierEU.RECIPE_MV,
                ItemList.Casing_MV },
            { SluiceTier.STAINLESS, Materials.StainlessSteel, ItemList.Electric_Pump_HV, null, TierEU.RECIPE_HV,
                ItemList.Casing_HV },
            { SluiceTier.TITANIUM, Materials.Titanium, ItemList.Electric_Pump_EV, null, TierEU.RECIPE_EV,
                ItemList.Casing_EV },
            { SluiceTier.TUNGSTENSTEEL, Materials.TungstenSteel, ItemList.Robot_Arm_IV, null, TierEU.RECIPE_IV,
                ItemList.Casing_IV } };
        for (Object[] m : sluiceTiers) {
            int tier = (Integer) m[0];
            Materials mat = (Materials) m[1];
            ItemStack doubles = ore(OrePrefixes.plateDouble, mat, 2), rods = ore(OrePrefixes.stickLong, mat, 2),
                casing = ((ItemList) m[5]).get(1);
            if (doubles == null || rods == null || casing == null) continue;
            List<ItemStack> in = new ArrayList<>();
            in.add(sluiceStack(tier - 1));
            in.add(casing);
            in.add(doubles);
            in.add(rods);
            in.add(((ItemList) m[2]).get(1));
            if (m[3] != null) in.add(((ItemList) m[3]).get(1));
            GTValues.RA.stdBuilder()
                .itemInputs(in.toArray(new ItemStack[0]))
                .itemOutputs(sluiceStack(tier))
                .duration(20 * 20)
                .eut((Long) m[4])
                .addTo(RecipeMaps.assemblerRecipes);
        }

        // ---- Cobble Generator Frame: lava buckets in the corners, Obzinite Large Plates on the sides, water in the
        // middle; the buckets come back empty ----
        ItemStack obzinite = Stacks.resolve("TConstruct:heavyPlate@15", 1);
        List<ItemStack> water = buckets(net.minecraftforge.fluids.FluidRegistry.WATER),
            lava = buckets(net.minecraftforge.fluids.FluidRegistry.LAVA);
        if (cobbleGen != null && obzinite != null && !water.isEmpty() && !lava.isEmpty()) {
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

        // ---- Crushed stone: 2x2 of the stone's dust; macerated back to 4 dust ----
        for (BlockCrushed.Entry e : BlockCrushed.ENTRIES) {
            ItemStack dustStack = e.dustStack(1);
            if (dustStack == null) continue;
            Object d = e.dust.startsWith("ore:") ? e.dust.substring(4) : dustStack;
            GameRegistry.addRecipe(new ShapedOreRecipe(e.stack(1), "DD", "DD", 'D', d));
            GTValues.RA.stdBuilder()
                .itemInputs(e.stack(1))
                .itemOutputs(e.dustStack(BlockCrushed.DUST_PER_BLOCK))
                .duration(10 * 20)
                .eut(2)
                .addTo(RecipeMaps.maceratorRecipes);
            if (!compressorUses(dustStack)) GTValues.RA.stdBuilder()
                .itemInputs(e.dustStack(BlockCrushed.DUST_PER_BLOCK))
                .itemOutputs(e.stack(1))
                .duration(10 * 20)
                .eut(2)
                .addTo(RecipeMaps.compressorRecipes);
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

        // ---- Meshes: Twig and String woven by hand, metal meshes Assembler only ----
        GTModHandler.addCraftingRecipe(
            new ItemStack(mesh, 1, ItemMesh.TWIG),
            new Object[] { "SSS", "SkS", "SSS", 'S', "stickWood" }); // no leaves: leaf blocks need shears (iron)
        GTModHandler.addCraftingRecipe(
            new ItemStack(mesh, 1, ItemMesh.STRING),
            new Object[] { "TST", "S S", "TST", 'T', new ItemStack(Items.string), 'S', "stickWood" });
        GTModHandler.addCraftingRecipe( // the Stone Age's iron pickaxe: iron rods (file) around a String Mesh
            new ItemStack(mesh, 1, ItemMesh.IRON),
            new Object[] { "RhR", "RMR", "RfR", 'R', "stickIron", 'M', new ItemStack(mesh, 1, ItemMesh.STRING) });
        Object[][] metal = { { ItemMesh.BRONZE, Materials.Bronze, TierEU.RECIPE_LV },
            { ItemMesh.STEEL, Materials.Steel, TierEU.RECIPE_LV },
            { ItemMesh.ALUMINIUM, Materials.Aluminium, TierEU.RECIPE_MV },
            { ItemMesh.STAINLESS, Materials.StainlessSteel, TierEU.RECIPE_HV },
            { ItemMesh.TITANIUM, Materials.Titanium, TierEU.RECIPE_EV },
            { ItemMesh.TUNGSTENSTEEL, Materials.TungstenSteel, TierEU.RECIPE_IV } }; // T3 planet stone dust
        for (Object[] m : metal) {
            Materials mat = (Materials) m[1];
            ItemStack wire = ore(OrePrefixes.wireFine, mat, 16), rods = ore(OrePrefixes.stick, mat, 4);
            if (wire == null || rods == null) continue;
            GTValues.RA.stdBuilder()
                .itemInputs(wire, rods, GTUtility.getIntegratedCircuit(9))
                .itemOutputs(new ItemStack(mesh, 1, (Integer) m[0]))
                .duration(10 * 20)
                .eut((Long) m[2])
                .addTo(RecipeMaps.assemblerRecipes);
        }

        // ---- Barrels and crucibles ----
        GTModHandler
            .addCraftingRecipe(new ItemStack(barrel, 1, 0), new Object[] { "PkP", "P P", "PPP", 'P', "plankWood" }); // no
                                                                                                                     // slab:
                                                                                                                     // GTNH
                                                                                                                     // slabs
                                                                                                                     // need
                                                                                                                     // a
                                                                                                                     // saw
                                                                                                                     // (metal)
        GTModHandler.addCraftingRecipe(
            new ItemStack(barrel, 1, 1),
            new Object[] { "ChC", "C C", "CSC", 'C', "cobblestone", 'S', new ItemStack(Blocks.stone_slab, 1, 0) });
        GTModHandler
            .addCraftingRecipe(new ItemStack(crucible, 1, 0), new Object[] { "LkL", "L L", "LLL", 'L', "logWood" });
        // Unfired Crucible: a Wooden Crucible with unfired clay bricks (GTNH's brick form) left, right and below,
        // Fireclay Dust in the corners and
        // a water bucket on top that wets it; the bucket comes back. Fired in a furnace.
        List<ItemStack> wet = buckets(net.minecraftforge.fluids.FluidRegistry.WATER);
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
        if (!wet.isEmpty()) unfired.getInput()[1] = new ArrayList<>(wet);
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
        // Two routes, one rule (Skyth): in the crafting grid it is instant but costs the tool 400 a craft (GT's own
        // hammer/mortar recipes: cobble -> gravel -> sand, cobble -> Stone Dust; 9 Stone Dust -> Dust block here).
        // In the world it is slow but cheaper: GT's hammer applies Forge Hammer recipes to what it mines, 250 a block,
        // cobble -> gravel -> sand -> Dust block. Later: Forge Hammer, compressor.
        GameRegistry.addRecipe(
            new net.minecraftforge.oredict.ShapedOreRecipe(new ItemStack(dust), "DDD", "DDD", "DDD", 'D', "dustStone"));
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

        // Snow: none here. GTNH's THE NETHER quest offers a snow golem egg (Steam); ice later from the Vacuum Freezer.

        // The GT flint hammer: GT makes the head but skips the hand recipe for flint. Same layout as GT's own.
        ItemStack flintHammer = MetaGeneratedTool01.INSTANCE
            .getToolWithStats(IDMetaTool01.HARDHAMMER.ID, 1, Materials.Flint, Materials.Wood, null);
        if (flintHammer != null) GameRegistry.addRecipe(
            new ShapedOreRecipe(flintHammer, "FF ", "FFS", "FF ", 'F', new ItemStack(Items.flint), 'S', "stickWood"));

        // Chisel's Viscera: a player head wrapped in eight Raw Human Meat (GT++).
        ItemStack humanMeat = com.skyth.gtnhnihilo.recipe.Stacks.resolve("miscutils:item.BasicMetaFood@0", 1);
        ItemStack viscera = com.skyth.gtnhnihilo.recipe.Stacks.resolve("chisel:visceraBlock@0", 1);
        if (humanMeat != null && viscera != null) GameRegistry.addRecipe(
            new ShapedOreRecipe(viscera, "MMM", "MHM", "MMM", 'M', humanMeat, 'H', new ItemStack(Items.skull, 1, 3)));
    }
}
