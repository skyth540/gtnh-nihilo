package com.skyth.gtnhnihilo.recipe;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.IFluidContainerItem;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import gregtech.api.items.MetaGeneratedTool;

/** What counts as a crafting tool, and what crafting recipes are made of. */
public final class Tools {

    private Tools() {}

    /** True if the stack fits a recipe ingredient: an ItemStack (wildcard aware) or an ore dictionary list. */
    public static boolean matches(Object ing, ItemStack s) {
        if (s == null) return false;
        if (ing instanceof ItemStack t) return OreDictionary.itemMatches(t, s, false);
        if (ing instanceof List<?>l) {
            for (Object o : l) if (o instanceof ItemStack t && OreDictionary.itemMatches(t, s, false)) return true;
        }
        return false;
    }

    /**
     * True for crafting tools: GT tools, anything ore-dictionaried as a crafting tool, and unstackable items that
     * survive crafting (IC2's forge hammer and cutter, soldering irons, ...).
     */
    public static boolean isTool(ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        if (s.getItem() instanceof MetaGeneratedTool) return true;
        // a bucket or cell of fluid gives its container back, but it is an ingredient, not a tool
        if (FluidContainerRegistry.isFilledContainer(s) || s.getItem() instanceof IFluidContainerItem) return false;
        for (int id : OreDictionary.getOreIDs(s)) {
            if (OreDictionary.getOreName(id)
                .startsWith("craftingTool")) return true;
        }
        return s.getMaxStackSize() == 1 && s.getItem()
            .hasContainerItem(s);
    }

    /** True for a recipe ingredient (an ItemStack or an ore dictionary list) that is a tool. */
    static boolean isToolIngredient(Object ing) {
        if (ing instanceof ItemStack s) return isTool(s);
        if (ing instanceof List<?>l) for (Object o : l) if (o instanceof ItemStack s && isTool(s)) return true;
        return false;
    }

    /**
     * A crafting recipe's ingredients: ItemStacks, ore dictionary lists, null for an empty slot. Empty for a recipe
     * class that doesn't list them.
     */
    static Object[] ingredients(Object recipe) {
        if (recipe instanceof ShapedOreRecipe r) return r.getInput();
        if (recipe instanceof ShapelessOreRecipe r) return r.getInput()
            .toArray();
        if (recipe instanceof ShapedRecipes r) return r.recipeItems;
        if (recipe instanceof ShapelessRecipes r) return r.recipeItems.toArray();
        return new Object[0];
    }
}
