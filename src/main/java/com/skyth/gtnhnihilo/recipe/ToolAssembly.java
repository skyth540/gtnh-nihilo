package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.skyth.gtnhnihilo.GTNHNihilo;

import gregtech.api.enums.GTValues;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/**
 * Like GTNH does for its own items: every GTNH Nihilo crafting recipe that uses a tool (knife, saw, hammer...) also has
 * an Assembler recipe with the same parts and no tools.
 */
public final class ToolAssembly {

    private ToolAssembly() {}

    /** Outputs given an Assembler recipe here, for the self-test. */
    public static final List<ItemStack> ADDED = new ArrayList<>();

    public static void init() {
        ADDED.clear();
        List<IRecipe> recipes = new ArrayList<>();
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) recipes.add((IRecipe) o);
        for (IRecipe r : recipes) {
            ItemStack out = r.getRecipeOutput();
            if (out == null || out.getItem() == null) continue;
            String name = String.valueOf(Item.itemRegistry.getNameForObject(out.getItem()));
            if (!name.startsWith(GTNHNihilo.MODID + ":")) continue;
            Object[] in = inputs(r);
            if (in == null) continue;
            // parts: an ItemStack, or an Object[] { ore name, count } for an ore-dictionary ingredient
            java.util.Map<String, Object> parts = new java.util.LinkedHashMap<>();
            java.util.Map<net.minecraftforge.fluids.Fluid, Integer> fluids = new java.util.LinkedHashMap<>();
            boolean tool = false, unknown = false;
            for (Object x : in) {
                if (x == null) continue;
                if (isTool(x)) {
                    tool = true;
                    continue;
                }
                if (x instanceof List<?>l) {
                    String ore = oreName(l);
                    if (ore == null) {
                        unknown = true; // an empty or unnamed list: copying it would need less than the grid
                        break;
                    }
                    Object[] o = (Object[]) parts.computeIfAbsent("ore:" + ore, k -> new Object[] { ore, 0 });
                    o[1] = (Integer) o[1] + 1;
                    continue;
                }
                if (!(x instanceof ItemStack s)) {
                    unknown = true;
                    break;
                }
                net.minecraftforge.fluids.FluidStack f = net.minecraftforge.fluids.FluidContainerRegistry
                    .getFluidForFilledItem(s);
                if (f != null) {
                    fluids.merge(f.getFluid(), f.amount, Integer::sum);
                    continue;
                }
                String key = Item.itemRegistry.getNameForObject(s.getItem()) + "@" + s.getItemDamage();
                ItemStack c = (ItemStack) parts.computeIfAbsent(key, k -> {
                    ItemStack n = s.copy();
                    n.stackSize = 0;
                    return n;
                });
                c.stackSize++;
            }
            // the Assembler has one fluid slot
            if (unknown || !tool || parts.isEmpty() || parts.size() > 8 || fluids.size() > 1 || assembled(out))
                continue;
            List<Object> items = new ArrayList<>(parts.values());
            items.add(GTUtility.getIntegratedCircuit(Math.min(24, parts.size())));
            gregtech.api.util.GTRecipeBuilder b = GTValues.RA.stdBuilder()
                .itemInputs(items.toArray())
                .itemOutputs(out.copy())
                .duration(10 * 20)
                .eut(8);
            for (java.util.Map.Entry<net.minecraftforge.fluids.Fluid, Integer> e : fluids.entrySet())
                b.fluidInputs(new net.minecraftforge.fluids.FluidStack(e.getKey(), e.getValue()));
            b.addTo(RecipeMaps.assemblerRecipes);
            ADDED.add(out.copy());
        }
        GTNHNihilo.LOG.info("Assembler recipes for tool crafting: {}", ADDED.size());
    }

    private static boolean isTool(Object x) {
        if (x instanceof ItemStack s) return Tools.isTool(s);
        if (x instanceof List<?>l) for (Object o : l) if (o instanceof ItemStack s && Tools.isTool(s)) return true;
        return false;
    }

    /** The ore name whose list this is (ShapedOreRecipe keeps OreDictionary's own list), or null. */
    private static String oreName(List<?> l) {
        if (l.isEmpty() || !(l.get(0) instanceof ItemStack first)) return null;
        for (int id : net.minecraftforge.oredict.OreDictionary.getOreIDs(first)) {
            String n = net.minecraftforge.oredict.OreDictionary.getOreName(id);
            if (net.minecraftforge.oredict.OreDictionary.getOres(n) == l) return n;
        }
        return null;
    }

    private static boolean assembled(ItemStack out) {
        for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes())
            for (ItemStack o : r.mOutputs) if (o != null && GTUtility.areStacksEqual(o, out)) return true;
        return false;
    }

    private static Object[] inputs(IRecipe r) {
        if (r instanceof ShapedOreRecipe so) return so.getInput();
        if (r instanceof ShapelessOreRecipe so) return so.getInput()
            .toArray();
        if (r instanceof ShapedRecipes sr) return sr.recipeItems;
        if (r instanceof ShapelessRecipes sl) return sl.recipeItems.toArray();
        return null;
    }
}
