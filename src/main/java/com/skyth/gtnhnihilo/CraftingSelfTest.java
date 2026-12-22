package com.skyth.gtnhnihilo;

import static com.skyth.gtnhnihilo.SelfTest.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.skyth.gtnhnihilo.content.ItemMesh;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.recipe.BarrelRegistry;
import com.skyth.gtnhnihilo.recipe.Stacks;
import com.skyth.gtnhnihilo.recipe.VisceraBoneMeal;

import gregtech.api.enums.Materials;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.common.items.IDMetaTool01;
import gregtech.common.items.MetaGeneratedTool01;

/** Crafting table, furnace and machine recipes of the early blocks, and GT tools in the grid and on mined blocks. */
final class CraftingSelfTest {

    private CraftingSelfTest() {}

    static void testCrafting(WorldServer w) {
        ItemStack stoneDust = Stacks.resolve("ore:dustStone", 1);
        ItemStack cobble = craft(w, 2, stoneDust, stoneDust, stoneDust, new ItemStack(Items.flint));
        check(
            "3 stone dust + flint -> cobble",
            cobble != null && cobble.getItem() == Item.getItemFromBlock(Blocks.cobblestone),
            String.valueOf(cobble));
        ItemStack[] nine = new ItemStack[9];
        for (int i = 0; i < 9; i++) nine[i] = stoneDust;
        {
            ItemStack r = craft(w, 3, nine);
            check(
                "9 stone dust pack into a Dust block by hand",
                r != null && r.getItem() == Item.getItemFromBlock(SkyContent.dust),
                String.valueOf(r));
        }
        ItemStack f = new ItemStack(Items.flint), st = new ItemStack(Items.stick);
        ItemStack hammer = craft(w, 3, f, f, null, f, f, st, f, f, null);
        check(
            "flint hammer",
            hammer != null && hammer.getDisplayName()
                .toLowerCase()
                .contains("hammer"),
            hammer == null ? "null" : hammer.getDisplayName());
        ItemStack knife = craft(w, 2, f, null, st, null);
        check(
            "flint knife by hand (Stone Age wood recipes use it)",
            knife != null && knife.getDisplayName()
                .toLowerCase()
                .contains("knife"),
            knife == null ? "null" : knife.getDisplayName());
        ItemStack str = new ItemStack(Items.string);
        ItemStack first = craft(w, 3, str, st, str, st, null, st, str, st, str);
        check(
            "string mesh by hand: 4 string + 4 sticks, the first mesh",
            first != null && first.getItem() == SkyContent.mesh && ItemMesh.tier(first) == ItemMesh.STRING,
            String.valueOf(first));
        ItemStack flintMesh = craft(w, 3, f, st, f, st, first, st, f, st, f);
        check(
            "flint mesh by hand: flint and sticks around a String Mesh",
            flintMesh != null && flintMesh.getItem() == SkyContent.mesh && ItemMesh.tier(flintMesh) == ItemMesh.FLINT,
            String.valueOf(flintMesh));
        for (ItemStack want : new ItemStack[] { new ItemStack(SkyContent.sluice, 1, 0),
            new ItemStack(SkyContent.sluice, 1, 1), new ItemStack(SkyContent.barrel, 1, 0),
            new ItemStack(SkyContent.barrel, 1, 1), new ItemStack(SkyContent.crucible, 1, 0),
            new ItemStack(SkyContent.crucible, 1, 2), new ItemStack(SkyContent.mesh, 1, ItemMesh.FLINT),
            new ItemStack(SkyContent.mesh, 1, ItemMesh.BRONZE) })
            check("crafting recipe for " + want.getDisplayName(), hasCraftingRecipe(want), "");
        check(
            "no crafting recipe for Reclamation Bone Meal (made in water)",
            !hasCraftingRecipe(new ItemStack(SkyContent.reclamationBoneMeal)),
            "");
        check(
            "Assembler makes only the Bronze Mesh",
            countOutputs(RecipeMaps.assemblerRecipes, SkyContent.mesh) == 1,
            meshRecipes());
        check(
            "compressor stone dust -> Dust",
            countOutputs(RecipeMaps.compressorRecipes, Item.getItemFromBlock(SkyContent.dust)) >= 1,
            "");
        check(
            "no machine recipe for Reclamation Bone Meal (made in water only)",
            countOutputs(RecipeMaps.mixerRecipes, SkyContent.reclamationBoneMeal) == 0,
            "");
        ItemStack fired = FurnaceRecipes.smelting()
            .getSmeltingResult(new ItemStack(SkyContent.crucible, 1, 2));
        check("Unfired Crucible smelts to Fired", fired != null && fired.getItemDamage() == 1, String.valueOf(fired));
        String unfiredIn = "none";
        boolean unfiredOk = false;
        for (Object o : CraftingManager.getInstance()
            .getRecipeList())
            if (o instanceof ShapedOreRecipe r && r.getRecipeOutput() != null
                && r.getRecipeOutput()
                    .getItem() == Item.getItemFromBlock(SkyContent.crucible)
                && r.getRecipeOutput()
                    .getItemDamage() == 2) {
                        Object[] in = r.getInput();
                        String dust = in[0] instanceof List<?>l && !l.isEmpty()
                            ? ((ItemStack) l.get(0)).getDisplayName()
                            : String.valueOf(in[0]);
                        String water = in[1] instanceof List<?>l && !l.isEmpty()
                            ? ((ItemStack) l.get(0)).getDisplayName()
                            : String.valueOf(in[1]);
                        String mid = in[4] instanceof ItemStack m ? m.getDisplayName() : String.valueOf(in[4]);
                        int dusts = 0;
                        for (Object x : in) if (x == in[0]) dusts++;
                        unfiredIn = dusts + "x " + dust + " + " + water + " + " + mid;
                        boolean bricks = true;
                        for (int k : new int[] { 3, 5, 7 })
                            bricks &= in[k] instanceof ItemStack bs && bs.getDisplayName()
                                .equals("Unfired Clay Brick");
                        unfiredIn += bricks ? " + 3 unfired clay bricks" : " (no bricks left, right and below)";
                        unfiredOk = dusts == 4 && bricks
                            && dust.contains("Fireclay")
                            && water.contains("Water")
                            && in[4] instanceof ItemStack m
                            && m.getItem() == Item.getItemFromBlock(SkyContent.crucible)
                            && m.getItemDamage() == 0;
                    }
        check(
            "Unfired Crucible: Wooden Crucible, 3 unfired clay bricks, 4 Fireclay Dust, water bucket on top",
            unfiredOk,
            unfiredIn);
        // Fireclay Dust has to be craftable by hand this early
        String fireclayBy = "none";
        for (Object o : CraftingManager.getInstance()
            .getRecipeList())
            if (o instanceof IRecipe r && r.getRecipeOutput() != null
                && GTOreDictUnificator.isItemStackInstanceOf(r.getRecipeOutput(), "dustFireclay")) {
                    StringBuilder sb = new StringBuilder(
                        o.getClass()
                            .getSimpleName() + ":");
                    List<?> ins = o instanceof ShapelessOreRecipe so ? so.getInput()
                        : o instanceof ShapelessRecipes sr ? sr.recipeItems
                            : o instanceof ShapedOreRecipe sh ? Arrays.asList(sh.getInput()) : Collections.emptyList();
                    for (Object x : ins) sb.append(' ')
                        .append(
                            x instanceof ItemStack is ? is.getDisplayName()
                                : x instanceof List<?>l && !l.isEmpty() ? ((ItemStack) l.get(0)).getDisplayName()
                                    : String.valueOf(x));
                    fireclayBy = sb.toString();
                }
        check("Fireclay Dust has a crafting-table recipe", !"none".equals(fireclayBy), fireclayBy);
    }

    /** GT tools in a plain crafting grid and on mined blocks: hammer mining, mortar grinding, Dust blocks, Viscera. */
    static void testGridTools(WorldServer w, EntityPlayer p, int x, int y, int z) {
        ItemStack hammer = MetaGeneratedTool01.INSTANCE
            .getToolWithStats(IDMetaTool01.HARDHAMMER.ID, 1, Materials.Iron, Materials.Wood, null);
        ItemStack mortar = MetaGeneratedTool01.INSTANCE
            .getToolWithStats(IDMetaTool01.MORTAR.ID, 1, Materials.Iron, Materials.Wood, null);
        ItemStack gritDust = Stacks.resolve("ore:dustStone", 1);
        Item dustItem = Item.getItemFromBlock(SkyContent.dust);
        {
            // GT's hammer applies Forge Hammer recipes to what it mines: cobble -> gravel -> sand -> Dust block
            p.inventory.setInventorySlotContents(p.inventory.currentItem, hammer.copy());
            Block[] from = { Blocks.cobblestone, Blocks.gravel, Blocks.sand };
            Item[] to = { Item.getItemFromBlock(Blocks.gravel), Item.getItemFromBlock(Blocks.sand), dustItem };
            StringBuilder bad = new StringBuilder();
            for (int k = 0; k < 3; k++) {
                ArrayList<ItemStack> drops = new ArrayList<>();
                drops.add(new ItemStack(from[k]));
                ForgeEventFactory.fireBlockHarvesting(drops, w, from[k], x + 2, y, z, 0, 0, 1f, false, p);
                boolean got = false;
                for (ItemStack d : drops) got |= d != null && d.getItem() == to[k];
                if (!got) bad.append(from[k].getUnlocalizedName())
                    .append(" -> ")
                    .append(drops)
                    .append("; ");
            }
            check("hammer mining: cobble -> gravel -> sand -> Dust block", bad.length() == 0, bad.toString());
            p.inventory.clearInventory(null, -1);
        }
        {
            ItemStack cob = new ItemStack(Blocks.cobblestone), grav = new ItemStack(Blocks.gravel);
            ItemStack hg = craft(w, 3, hammer, cob), mg = craft(w, 3, mortar, grav), mc = craft(w, 3, mortar, cob);
            check("no hammer in the grid: hammer + cobble crafts nothing", hg == null, String.valueOf(hg));
            check(
                "mortar + gravel -> sand",
                mg != null && mg.getItem() == Item.getItemFromBlock(Blocks.sand),
                String.valueOf(mg));
            check("mortar + cobble -> Stone Dust", mc != null && mc.isItemEqual(gritDust), String.valueOf(mc));
        }
        {
            ItemStack[] nine = new ItemStack[9];
            for (int i = 0; i < 9; i++) nine[i] = gritDust;
            ItemStack b = craft(w, 3, nine);
            check(
                "9 Stone Dust (mortared cobble) pack into a Dust block",
                b != null && b.getItem() == dustItem,
                String.valueOf(b));
        }
        {
            ItemStack meat = Stacks.resolve("miscutils:item.BasicMetaFood@0", 1);
            ItemStack head = new ItemStack(Items.skull, 1, 3);
            ItemStack v = meat == null ? null : craft(w, 3, meat, meat, meat, meat, head, meat, meat, meat, meat);
            check(
                "player head in 8 Raw Human Meat -> Viscera",
                v != null && "chisel:visceraBlock".equals(Item.itemRegistry.getNameForObject(v.getItem())),
                String.valueOf(v));
            float cv = BarrelRegistry.compostValue(meat);
            float sum = 0, sum11 = 0;
            for (int i = 0; i < 12; i++) {
                sum = Math.min(1f, sum + cv);
                if (i == 10) sum11 = sum;
            }
            check(
                "12 Raw Human Meat (not 11) compost into a barrel of dirt, twice as slowly",
                meat != null && sum >= 1f
                    && sum11 < 1f
                    && BarrelRegistry.compostSlow(meat)
                    && !BarrelRegistry.compostSlow(new ItemStack(Items.rotten_flesh)),
                cv + " -> 11: " + sum11 + ", 12: " + sum);
        }
        {
            Block vb = VisceraBoneMeal.viscera();
            ItemStack mortarT = MetaGeneratedTool01.INSTANCE
                .getToolWithStats(IDMetaTool01.MORTAR.ID, 1, Materials.Flint, Materials.Wood, null);
            ItemStack hammerT = MetaGeneratedTool01.INSTANCE
                .getToolWithStats(IDMetaTool01.HARDHAMMER.ID, 1, Materials.Flint, Materials.Wood, null);
            ItemStack bm = vb == null ? null : craft(w, 3, mortarT, new ItemStack(vb));
            check(
                "mortar + Viscera -> 1 bone meal",
                bm != null && bm.getItem() == Items.dye && bm.getItemDamage() == 15 && bm.stackSize == 1,
                String.valueOf(bm));
            boolean isHammer = VisceraBoneMeal.isHammer(hammerT), mortarNot = !VisceraBoneMeal.isHammer(mortarT);
            int got = 0, other = 0;
            if (vb != null) for (int i = 0; i < 400; i++) {
                ArrayList<ItemStack> drops = new ArrayList<>();
                drops.add(new ItemStack(vb));
                hold(p, hammerT);
                BlockEvent.HarvestDropsEvent ev = new BlockEvent.HarvestDropsEvent(
                    0,
                    200,
                    0,
                    w,
                    vb,
                    0,
                    0,
                    1f,
                    drops,
                    p,
                    false);
                new VisceraBoneMeal().onHarvest(ev);
                for (ItemStack d : drops) if (d.getItem() == Items.dye) got++;
                else other++;
            }
            hold(p, null);
            check(
                "hammered Viscera: about half give bone meal, never the block",
                isHammer && mortarNot && got > 150 && got < 250 && other == 0,
                got + "/400 bone meal, " + other + " other, hammer " + isHammer);
        }
    }

    private static String meshRecipes() {
        StringBuilder b = new StringBuilder();
        for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes())
            for (ItemStack o : r.mOutputs) if (o != null && o.getItem() == SkyContent.mesh) {
                b.append(o.getDisplayName())
                    .append(" <-");
                for (ItemStack i : r.mInputs) if (i != null) b.append(' ')
                    .append(i.getDisplayName());
                b.append("; ");
            }
        return b.toString();
    }

    private static int countOutputs(RecipeMap<?> map, Item item) {
        int n = 0;
        for (GTRecipe r : map.getAllRecipes()) for (ItemStack o : r.mOutputs) if (o != null && o.getItem() == item) n++;
        return n;
    }
}
