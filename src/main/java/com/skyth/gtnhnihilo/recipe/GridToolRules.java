package com.skyth.gtnhnihilo.recipe;

import java.util.Iterator;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.skyth.gtnhnihilo.GTNHNihilo;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.ToolDictNames;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.common.items.IDMetaTool01;
import gregtech.common.items.MetaGeneratedTool01;

/**
 * Cobblestone, gravel and sand (Skyth): the hammer works on them only in the world (mining applies GT's Forge Hammer
 * recipes: cobble -> gravel -> sand -> Dust block), the crafting grid only with a mortar: cobble -> Stone Dust (9 make
 * a Dust block), gravel -> sand, sand -> Quartz Sand (GT's, for glass). So GT's hammer + cobble -> gravel and mortar +
 * gravel -> flint grid recipes go (flint comes from pebbling). Runs at load complete, after GT has added its recipes.
 */
public final class GridToolRules {

    private GridToolRules() {}

    public static void init() {
        ItemStack hammer = MetaGeneratedTool01.INSTANCE
            .getToolWithStats(IDMetaTool01.HARDHAMMER.ID, 1, Materials.Flint, Materials.Wood, null);
        ItemStack mortar = MetaGeneratedTool01.INSTANCE
            .getToolWithStats(IDMetaTool01.MORTAR.ID, 1, Materials.Flint, Materials.Wood, null);
        int removed = 0;
        List<IRecipe> list = CraftingManager.getInstance()
            .getRecipeList();
        for (Iterator<IRecipe> it = list.iterator(); it.hasNext();) {
            IRecipe r = it.next();
            if (r == null || r.getRecipeOutput() == null) continue;
            Object[] in = inputs(r);
            if (in == null) continue;
            Block out = Block.getBlockFromItem(
                r.getRecipeOutput()
                    .getItem());
            boolean gravelFromCobble = out == Blocks.gravel && uses(in, hammer) && usesBlock(in, Blocks.cobblestone);
            boolean flintFromGravel = r.getRecipeOutput()
                .getItem() == Items.flint && uses(in, mortar)
                && usesBlock(in, Blocks.gravel);
            if (gravelFromCobble || flintFromGravel) {
                it.remove();
                removed++;
            }
        }
        ItemStack stoneDust = GTOreDictUnificator.get(OrePrefixes.dust, Materials.Stone, 1);
        if (stoneDust != null) GTModHandler.addShapelessCraftingRecipe(
            stoneDust,
            new Object[] { ToolDictNames.craftingToolMortar, new ItemStack(Blocks.cobblestone) });
        GTModHandler.addShapelessCraftingRecipe(
            new ItemStack(Blocks.sand),
            new Object[] { ToolDictNames.craftingToolMortar, new ItemStack(Blocks.gravel) });
        GTNHNihilo.LOG.info("Grid tool rules: removed {} hammer/mortar grid recipes, added mortar ones", removed);
    }

    private static Object[] inputs(IRecipe r) {
        if (r instanceof ShapedOreRecipe s) return s.getInput();
        if (r instanceof ShapelessOreRecipe s) return s.getInput()
            .toArray();
        if (r instanceof ShapedRecipes s) return s.recipeItems;
        if (r instanceof ShapelessRecipes s) return s.recipeItems.toArray();
        return null;
    }

    private static boolean uses(Object[] in, ItemStack tool) {
        for (Object x : in) if (x != null && Tools.matches(x, tool)) return true;
        return false;
    }

    private static boolean usesBlock(Object[] in, Block b) {
        for (Object x : in) if (x != null && Tools.matches(x, new ItemStack(b))) return true;
        return false;
    }
}
