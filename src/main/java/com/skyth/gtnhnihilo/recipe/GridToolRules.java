package com.skyth.gtnhnihilo.recipe;

import java.util.Iterator;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;

import com.skyth.gtnhnihilo.GTNHNihilo;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.ToolDictNames;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.common.items.IDMetaTool01;
import gregtech.common.items.MetaGeneratedTool01;

/**
 * Cobblestone, gravel and sand: the hammer works on them only in the world (mining applies GT's Forge Hammer
 * recipes: cobble -> gravel -> sand -> Dust block), the crafting grid only with a mortar: cobble -> Stone Dust (9 make
 * a Dust block), gravel -> sand, sand -> Quartz Sand (GT's, for glass). So GT's hammer + cobble -> gravel and mortar +
 * gravel -> flint grid recipes go (flint comes from pebbling). Runs at load complete, after GT has added its recipes.
 */
public final class GridToolRules {

    private GridToolRules() {}

    public static void init() {
        ItemStack hammer = flintTool(IDMetaTool01.HARDHAMMER), mortar = flintTool(IDMetaTool01.MORTAR);
        ItemStack cobble = new ItemStack(Blocks.cobblestone), gravel = new ItemStack(Blocks.gravel);
        int removed = 0;
        List<IRecipe> list = CraftingManager.getInstance()
            .getRecipeList();
        for (Iterator<IRecipe> it = list.iterator(); it.hasNext();) {
            IRecipe r = it.next();
            ItemStack out = r == null ? null : r.getRecipeOutput();
            if (out == null) continue;
            boolean gravelFromCobble = out.getItem() == gravel.getItem() && uses(r, hammer) && uses(r, cobble);
            boolean flintFromGravel = out.getItem() == Items.flint && uses(r, mortar) && uses(r, gravel);
            if (gravelFromCobble || flintFromGravel) {
                it.remove();
                removed++;
            }
        }
        ItemStack stoneDust = GTOreDictUnificator.get(OrePrefixes.dust, Materials.Stone, 1);
        if (stoneDust != null) GTModHandler
            .addShapelessCraftingRecipe(stoneDust, new Object[] { ToolDictNames.craftingToolMortar, cobble });
        GTModHandler.addShapelessCraftingRecipe(
            new ItemStack(Blocks.sand),
            new Object[] { ToolDictNames.craftingToolMortar, gravel });
        GTNHNihilo.LOG.info("Grid tool rules: removed {} hammer/mortar grid recipes, added mortar ones", removed);
    }

    private static ItemStack flintTool(IDMetaTool01 tool) {
        return MetaGeneratedTool01.INSTANCE.getToolWithStats(tool.ID, 1, Materials.Flint, Materials.Wood, null);
    }

    private static boolean uses(IRecipe r, ItemStack s) {
        for (Object x : Tools.ingredients(r)) if (Tools.matches(x, s)) return true;
        return false;
    }
}
