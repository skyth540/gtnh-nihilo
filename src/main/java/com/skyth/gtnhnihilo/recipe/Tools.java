package com.skyth.gtnhnihilo.recipe;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/** What counts as a crafting tool, and recipe ingredient matching. */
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
        if (s.getItem() instanceof gregtech.api.items.MetaGeneratedTool) return true;
        // a bucket or cell of fluid gives its container back, but it is an ingredient, not a tool
        if (net.minecraftforge.fluids.FluidContainerRegistry.isFilledContainer(s)
            || s.getItem() instanceof net.minecraftforge.fluids.IFluidContainerItem) return false;
        for (int id : OreDictionary.getOreIDs(s)) {
            if (OreDictionary.getOreName(id)
                .startsWith("craftingTool")) return true;
        }
        return s.getMaxStackSize() == 1 && s.getItem()
            .hasContainerItem(s);
    }
}
