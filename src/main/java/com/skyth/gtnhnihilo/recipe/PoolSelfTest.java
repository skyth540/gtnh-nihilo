package com.skyth.gtnhnihilo.recipe;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.content.ItemMesh;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.content.TileBarrel;

/**
 * Pool contents the quest book relies on (source gaps from the LV-HV and side-line audits), called from SelfTest
 * (-Dgtnhnihilo.selftest=true): Nether extras, end stone dust, planet stone dusts, the Twilight Reclamation pool and
 * the soul sand barrel.
 */
public final class PoolSelfTest {

    public interface Check {

        void check(String name, boolean ok, String detail);
    }

    private PoolSelfTest() {}

    /** Reclamation Bone Meal in water: one of each makes one; a stack of bone meal makes nothing. */
    private static void inWater(WorldServer w, int x, int y, int z, Check c) {
        w.setBlock(x, y, z, Blocks.water, 0, 2);
        int made1 = dropSet(w, x, y, z, 1), out1 = count(w, x, y, z, SkyContent.reclamationBoneMeal);
        clearItems(w, x, y, z);
        int made2 = dropSet(w, x, y, z, 2), out2 = count(w, x, y, z, SkyContent.reclamationBoneMeal);
        clearItems(w, x, y, z);
        w.setBlockToAir(x, y, z);
        c.check(
            "Reclamation Bone Meal: one of each in water makes one; with a stack of bone meal, nothing",
            made1 == 1 && out1 == 1 && made2 == 0 && out2 == 0,
            made1 + "/" + out1 + " then " + made2 + "/" + out2);
    }

    private static int dropSet(WorldServer w, int x, int y, int z, int boneMeal) {
        for (InWaterCrafting.Ingredient in : InWaterCrafting.RECLAMATION) {
            ItemStack s = in.display.copy();
            if (s.getItem() == net.minecraft.init.Items.dye) s.stackSize = boneMeal;
            net.minecraft.entity.item.EntityItem e = new net.minecraft.entity.item.EntityItem(
                w,
                x + 0.5,
                y + 0.3,
                z + 0.5,
                s);
            e.motionX = e.motionY = e.motionZ = 0;
            w.spawnEntityInWorld(e);
        }
        return InWaterCrafting.craftAll(w);
    }

    private static int count(WorldServer w, int x, int y, int z, net.minecraft.item.Item item) {
        int n = 0;
        for (Object o : w.getEntitiesWithinAABB(
            net.minecraft.entity.item.EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 2, y - 2, z - 2, x + 3, y + 3, z + 3))) {
            net.minecraft.entity.item.EntityItem e = (net.minecraft.entity.item.EntityItem) o;
            if (!e.isDead && e.getEntityItem()
                .getItem() == item) n += e.getEntityItem().stackSize;
        }
        return n;
    }

    private static void clearItems(WorldServer w, int x, int y, int z) {
        for (Object o : w.getEntitiesWithinAABB(
            net.minecraft.entity.item.EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 2, y - 2, z - 2, x + 3, y + 3, z + 3)))
            ((net.minecraft.entity.Entity) o).setDead();
    }

    public static void run(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        DropTable gravel = table("gravel"), nether = table("netherrack"), end = table(SieveRegistry.END_TABLE);
        DropTable sand = table("sand");
        boolean galena = false;
        if (gravel != null) for (DropTable.Drop d : gravel.getDrops())
            galena |= Stacks.matches(d.stack, Stacks.resolve("ore:rawOreGalena", 1));
        c.check(
            "gravel pool: the Overworld's GT ores (chalcopyrite Twig, magnetite String, small-ore tin as purified), no galena",
            has(gravel, "ore:rawOreChalcopyrite", ItemMesh.TWIG) && has(gravel, "ore:rawOreMagnetite", ItemMesh.STRING)
                && has(gravel, "ore:crushedPurifiedTin", ItemMesh.STRING)
                && !galena,
            "");
        c.check(
            "sand pool: the sand veins (cassiterite sand and oilsands at Twig)",
            has(sand, "ore:rawOreCassiteriteSand", ItemMesh.TWIG) && has(sand, "ore:rawOreOilsands", ItemMesh.TWIG),
            "");
        c.check(
            "netherrack pool: cobalt + ardite as GT items (not Tinkers ore blocks), realgar small ore as purified ore",
            hasFirst(nether, ItemMesh.BRONZE, "ore:rawOreCobalt", "ore:crushedCobalt", "ore:dustCobalt")
                && hasFirst(nether, ItemMesh.BRONZE, "ore:rawOreArdite", "ore:crushedArdite", "ore:dustArdite")
                && !has(nether, "TConstruct:SearedBrick@1", ItemMesh.BRONZE)
                && !has(nether, "TConstruct:SearedBrick@2", ItemMesh.BRONZE)
                && has(nether, "ore:crushedPurifiedRealgar", ItemMesh.STRING),
            "");
        // every pool washes a block (crushed for the Nether, the End and the planets), and gives items, not ore blocks
        StringBuilder notBlock = new StringBuilder(), oreBlocks = new StringBuilder();
        int keptModOres = 0;
        for (DropTable t : SieveRegistry.all()) {
            for (ItemStack in : t.getInputs())
                if (!(in.getItem() instanceof net.minecraft.item.ItemBlock)) notBlock.append(t.id)
                    .append(' ');
            for (DropTable.Drop d : t.getDrops()) {
                if (!SieveRegistry.isOreBlock(d.stack)) continue;
                ItemStack raw = com.skyth.gtnhnihilo.voidmine.VoidTables.rawOre(d.stack);
                if (raw != null && !Stacks.matches(d.stack, raw)) oreBlocks.append(t.id)
                    .append(':')
                    .append(d.stack.getDisplayName())
                    .append(' ');
                else keptModOres++; // a mod ore GT has no form of (HEE endium)
            }
        }
        c.check("every sluice pool takes blocks only", notBlock.length() == 0, notBlock.toString());
        c.check(
            "no sluice pool gives an ore block GT has a raw ore for",
            oreBlocks.length() == 0,
            oreBlocks + "(" + keptModOres + " mod ores without a GT form kept)");
        DropTable crushedRack = SieveRegistry.find(
            new ItemStack(SkyContent.crushed, 1, com.skyth.gtnhnihilo.content.BlockCrushed.NETHERRACK),
            FluidRegistry.LAVA);
        c.check(
            "crushed netherrack washes with lava; plain netherrack and end stone dust don't",
            crushedRack == nether && SieveRegistry.find(new ItemStack(Blocks.netherrack)) == null
                && SieveRegistry.find(Stacks.resolve("ore:dustEndstone", 1)) == null,
            "");
        c.check(
            "netherrack pool: the Saltpeter vein (electrotine + alunite) as raw ores",
            has(nether, "ore:rawOreElectrotine", ItemMesh.STRING) && has(nether, "ore:rawOreAlunite", ItemMesh.STRING),
            "");
        c.check(
            "end stone dust pool: HEE drops + the End's GT ores (Stainless)",
            end != null && !end.getInputs()
                .isEmpty()
                && has(end, "HardcoreEnderExpansion:end_powder", ItemMesh.STAINLESS)
                && has(end, "HardcoreEnderExpansion:death_flower", ItemMesh.TITANIUM)
                && has(end, "HardcoreEnderExpansion:endoplasm", ItemMesh.STAINLESS)
                && end.minTier() == ItemMesh.STAINLESS
                && end.getDrops()
                    .size() > 12,
            end == null ? "missing"
                : end.getDrops()
                    .size() + " drops");
        int stones = 0;
        for (String spec : new String[] { "gregtech:gt.blockstones@0", "gregtech:gt.blockstones@8",
            "gregtech:gt.blockgranites@0", "gregtech:gt.blockgranites@8", "chisel:limestone@0" }) {
            ItemStack want = Stacks.resolve(spec, 1);
            for (BarrelRegistry.Mix m : BarrelRegistry.mixes()) if (want != null && m.output.getItem() == want.getItem()
                && m.output.getItemDamage() == want.getItemDamage()) {
                    stones++;
                    break;
                }
        }
        c.check("barrel: marble, basalt, both granites and limestone have a barrel recipe", stones == 5, stones + "/5");
        DropTable moon = table("planet_moon"), mars = table("planet_mars");
        c.check(
            "moon stone dust pool (Stainless) and mars (Titanium)",
            moon != null && moon.minTier() == ItemMesh.STAINLESS
                && moon.getDrops()
                    .size() >= 5
                && mars != null
                && mars.minTier() == ItemMesh.TITANIUM,
            (moon == null ? "no moon"
                : moon.getDrops()
                    .size() + " moon drops")
                + ", "
                + (mars == null ? "no mars"
                    : mars.getDrops()
                        .size() + " mars drops"));
        int planets = 0;
        for (DropTable t : SieveRegistry.all()) if (t.id.startsWith("planet_")) planets++;
        c.check("planet pools", planets >= 8, planets + " bodies");

        // nothing GTNH already hands out (vending, lootbags, villagers, CropsNH, assembler) or gives later
        List<String> stock = new java.util.ArrayList<>();
        for (String spec : STOCK_SOURCED) {
            if (!Stacks.exists(spec)) continue;
            ItemStack want = Stacks.resolve(spec, 1);
            List<ReclamationPool.Entry> pool = new java.util.ArrayList<>(ReclamationPool.entries());
            pool.addAll(ReclamationPool.twilightEntries());
            pool.addAll(ReclamationPool.netherEntries());
            for (ReclamationPool.SoilPool sp : ReclamationPool.soilPools()) pool.addAll(sp.entries);
            for (ReclamationPool.PlanetPool pp : ReclamationPool.planetPools()) pool.addAll(pp.entries());
            for (ReclamationPool.Entry e : pool) if (Stacks.matches(want, e.stack)) stock.add("bone meal: " + spec);
            for (DropTable t : SieveRegistry.all())
                for (DropTable.Drop d : t.getDrops()) if (Stacks.matches(want, d.stack)) stock.add(t.id + ": " + spec);
        }
        c.check("no pool gives what GTNH already hands out or gives later", stock.isEmpty(), String.join(", ", stock));

        boolean rubber = false, spruce = false, garden = false;
        for (ReclamationPool.Entry e : ReclamationPool.entries()) {
            String k = String.valueOf(Item.itemRegistry.getNameForObject(e.stack.getItem()));
            rubber |= k.equals("IC2:blockRubSapling"); // bred on crop sticks instead
            spruce |= k.equals("minecraft:sapling") && e.stack.getItemDamage() == 1; // bred on crop sticks instead
            garden |= k.startsWith("harvestcraft:") && k.endsWith("garden");
        }
        c.check(
            "reclamation pool has no spruce or rubber saplings (bred on crop sticks) or Pam's gardens",
            !rubber && !spruce && !garden,
            rubber + " " + spruce + " " + garden);
        // nothing in the pools that a crafting table makes
        List<String> crafted = new java.util.ArrayList<>();
        List<ReclamationPool.Entry> all = new java.util.ArrayList<>(ReclamationPool.entries());
        all.addAll(ReclamationPool.twilightEntries());
        all.addAll(ReclamationPool.netherEntries());
        for (Object o : net.minecraft.item.crafting.CraftingManager.getInstance()
            .getRecipeList()) {
            ItemStack out = ((net.minecraft.item.crafting.IRecipe) o).getRecipeOutput();
            if (out == null || out.getItem() == null) continue;
            for (ReclamationPool.Entry e : all)
                // coconut sapling: needs a coconut; Rose Bush: six Et Futurum roses
                if (Stacks.matches(e.stack, out) && !(Item.itemRegistry.getNameForObject(out.getItem()) + "")
                    .matches("harvestcraft:pamcoconutSapling|minecraft:double_plant"))
                    crafted.add(e.stack.getDisplayName() + " <- " + ingredients(o));
        }
        {
            // every GTNH Nihilo recipe with a tool in it also has an Assembler recipe
            List<String> missing = new java.util.ArrayList<>();
            for (Object o : net.minecraft.item.crafting.CraftingManager.getInstance()
                .getRecipeList()) {
                ItemStack out = ((net.minecraft.item.crafting.IRecipe) o).getRecipeOutput();
                if (out == null || out.getItem() == null
                    || !String.valueOf(Item.itemRegistry.getNameForObject(out.getItem()))
                        .startsWith("gtnhnihilo:")
                    || !ingredients(o).contains("craftingTool") && !hasTool(o)) continue;
                boolean found = false;
                for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.assemblerRecipes.getAllRecipes())
                    for (ItemStack ro : r.mOutputs)
                        found |= ro != null && gregtech.api.util.GTUtility.areStacksEqual(ro, out);
                if (!found) missing.add(out.getDisplayName());
            }
            c.check(
                "tool crafting recipes have an Assembler recipe",
                missing.isEmpty(),
                com.skyth.gtnhnihilo.recipe.ToolAssembly.ADDED.size() + " added; missing " + missing);
            // a bucket in a grid recipe is an ingredient: no Assembler copy without the fluid
            List<String> dry = new java.util.ArrayList<>();
            for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.assemblerRecipes.getAllRecipes())
                for (ItemStack ro : r.mOutputs) if (ro != null && ro.getItem() != null
                    && (ro.getItem() == Item.getItemFromBlock(com.skyth.gtnhnihilo.content.SkyContent.cobbleGen))
                    && (r.mFluidInputs == null || r.mFluidInputs.length == 0)) dry.add(ro.getDisplayName());
            c.check("no Assembler copy of a grid recipe leaves out its buckets", dry.isEmpty(), dry.toString());
        }
        c.check("reclamation pools have nothing craftable", crafted.isEmpty(), String.join(", ", crafted));
        int planetEntries = 0;
        for (ReclamationPool.PlanetPool pp : ReclamationPool.planetPools()) planetEntries += pp.entries()
            .size();
        c.check(
            "reclamation planet pools (Barnarda C, Amun-Ra, T Ceti E)",
            planetEntries >= 6,
            planetEntries + " entries");
        inWater(w, x + 8, y, z, c);

        // Stone Barrel: lava + sand -> soul sand
        w.setBlock(x, y, z, SkyContent.barrel, 1, 3);
        TileBarrel b = (TileBarrel) w.getTileEntity(x, y, z);
        b.fill(null, new FluidStack(FluidRegistry.LAVA, 1000), true);
        boolean took = b.insert(new ItemStack(Blocks.sand), false);
        for (int t = 0; t < 210; t++) b.updateEntity();
        c.check(
            "stone barrel: lava + sand -> soul sand",
            took && b.output != null && b.output.getItem() == Item.getItemFromBlock(Blocks.soul_sand),
            String.valueOf(b.output));

        // Stone Barrel: lava sets around bone meal into GT marble (the new stones run the same path)
        ItemStack marble = Stacks.resolve("gregtech:gt.blockstones@0", 4);
        w.setBlock(x, y, z + 2, SkyContent.barrel, 1, 3);
        TileBarrel mb = (TileBarrel) w.getTileEntity(x, y, z + 2);
        mb.fill(null, new FluidStack(FluidRegistry.LAVA, 1000), true);
        boolean tookMeal = mb.insert(new ItemStack(net.minecraft.init.Items.dye, 1, 15), false);
        for (int t = 0; t < 210; t++) mb.updateEntity();
        c.check(
            "stone barrel: lava + bone meal -> 4 marble",
            marble != null && tookMeal
                && mb.output != null
                && mb.output.getItem() == marble.getItem()
                && mb.output.getItemDamage() == marble.getItemDamage()
                && mb.output.stackSize == 4,
            String.valueOf(mb.output));
        w.setBlockToAir(x, y, z + 2);
    }

    /**
     * Items GTNH already has a route for in a void world, so no pool may give them. Vending: Greatwood/Silverwood
     * saplings, Vishroom, the Ender, Infernal
     * and Oblivion hives. Lootbags: Witchery Novice (wormwood, mindrake), Steam (spawn eggs). Silverwood and
     * the LV Assembler: Shimmerleaf, Cinderpearl. CropsNH: glowshrooms, thornvine, eyebulb. Too early: the Robust
     * Twilight Oak (leaf-dungeon loot, Herba infused seeds).
     */
    static final String[] STOCK_SOURCED = { "Thaumcraft:blockCustomPlant@0", "Thaumcraft:blockCustomPlant@1",
        "Thaumcraft:blockCustomPlant@2", "Thaumcraft:blockCustomPlant@3", "Thaumcraft:blockCustomPlant@5",
        "witchery:seedswormwood", "witchery:seedsmindrake", "MagicBees:hive@4", "MagicBees:hive@5",
        "Forestry:beehives@5", "Natura:Glowshroom@0", "Natura:Glowshroom@1", "Natura:Glowshroom@2", "Natura:Thornvines",
        "BiomesOPlenty:flowers2@13", "TwilightForest:tile.TFSapling@4", "minecraft:spawn_egg@90",
        "minecraft:spawn_egg@91", "minecraft:spawn_egg@92", "minecraft:spawn_egg@93", "minecraft:spawn_egg@94",
        "minecraft:spawn_egg@95", "minecraft:spawn_egg@96", "minecraft:spawn_egg@98" };

    private static DropTable table(String id) {
        for (DropTable t : SieveRegistry.all()) if (t.id.equals(id)) return t;
        return null;
    }

    /** {@link #has} for the first spec that resolves. */
    private static boolean hasFirst(DropTable t, int tier, String... specs) {
        for (String s : specs) if (Stacks.exists(s)) return has(t, s, tier);
        return false;
    }

    /** The table finds this item with a mesh of this tier (and not below it). */
    private static boolean has(DropTable t, String spec, int tier) {
        ItemStack s = Stacks.resolve(spec, 1);
        if (t == null || s == null) return false;
        for (DropTable.Drop d : t.getDrops()) if (Stacks.matches(d.stack, s) && d.minTier == tier) return true;
        return false;
    }

    private static String ingredients(Object r) {
        Object[] in = r instanceof net.minecraft.item.crafting.ShapedRecipes sr ? sr.recipeItems
            : r instanceof net.minecraft.item.crafting.ShapelessRecipes sl ? sl.recipeItems.toArray()
                : r instanceof net.minecraftforge.oredict.ShapedOreRecipe so ? so.getInput()
                    : r instanceof net.minecraftforge.oredict.ShapelessOreRecipe slo ? slo.getInput()
                        .toArray() : new Object[0];
        StringBuilder b = new StringBuilder(
            r.getClass()
                .getSimpleName() + "[");
        for (Object x : in) {
            if (x instanceof ItemStack st) b.append(Item.itemRegistry.getNameForObject(st.getItem()))
                .append('@')
                .append(st.getItemDamage());
            else if (x instanceof List<?>l && !l.isEmpty() && l.get(0) instanceof ItemStack st) b.append("ore:")
                .append(Item.itemRegistry.getNameForObject(st.getItem()));
            else b.append(x);
            b.append(' ');
        }
        return b.append(']')
            .toString();
    }

    private static boolean hasTool(Object r) {
        Object[] in = r instanceof net.minecraft.item.crafting.ShapedRecipes sr ? sr.recipeItems
            : r instanceof net.minecraft.item.crafting.ShapelessRecipes sl ? sl.recipeItems.toArray()
                : r instanceof net.minecraftforge.oredict.ShapedOreRecipe so ? so.getInput()
                    : r instanceof net.minecraftforge.oredict.ShapelessOreRecipe slo ? slo.getInput()
                        .toArray() : new Object[0];
        for (Object x : in) {
            if (x instanceof ItemStack s && Tools.isTool(s)) return true;
            if (x instanceof List<?>l) for (Object o : l) if (o instanceof ItemStack s && Tools.isTool(s)) return true;
        }
        return false;
    }
}
