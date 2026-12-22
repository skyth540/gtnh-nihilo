package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.skyth.gtnhnihilo.GTNHNihilo;

import gregtech.api.enums.GTValues;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTUtility;

/**
 * Like GTNH does for its own items: every GTNH Nihilo crafting recipe that uses a tool (knife, saw, hammer...) also has
 * an Assembler recipe with the same parts and no tools.
 */
public final class ToolAssembly {

    private ToolAssembly() {}

    /** Outputs given an Assembler recipe here, for the self-test. */
    public static final List<ItemStack> ADDED = new ArrayList<>();

    /** A crafting grid's contents without its tools. */
    private static final class Parts {

        /** An ItemStack, or an Object[] { ore name, count } for an ore dictionary ingredient. */
        final Map<String, Object> items = new LinkedHashMap<>();
        final Map<Fluid, Integer> fluids = new LinkedHashMap<>();
    }

    public static void init() {
        ADDED.clear();
        List<IRecipe> ours = new ArrayList<>();
        Set<Item> ourItems = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) {
            IRecipe r = (IRecipe) o;
            ItemStack out = r.getRecipeOutput();
            if (out == null || out.getItem() == null) continue;
            String name = String.valueOf(Item.itemRegistry.getNameForObject(out.getItem()));
            if (!name.startsWith(GTNHNihilo.MODID + ":")) continue;
            ours.add(r);
            ourItems.add(out.getItem());
        }
        List<ItemStack> assembled = new ArrayList<>();
        for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes())
            for (ItemStack o : r.mOutputs) if (o != null && ourItems.contains(o.getItem())) assembled.add(o);
        for (IRecipe r : ours) {
            ItemStack out = r.getRecipeOutput();
            Parts parts = parts(Tools.ingredients(r));
            if (parts == null || contains(assembled, out)) continue;
            List<Object> items = new ArrayList<>(parts.items.values());
            items.add(GTUtility.getIntegratedCircuit(items.size()));
            GTRecipeBuilder b = GTValues.RA.stdBuilder()
                .itemInputs(items.toArray())
                .itemOutputs(out.copy())
                .duration(10 * 20)
                .eut(8);
            for (Map.Entry<Fluid, Integer> e : parts.fluids.entrySet())
                b.fluidInputs(new FluidStack(e.getKey(), e.getValue()));
            b.addTo(RecipeMaps.assemblerRecipes);
            ADDED.add(out.copy());
            assembled.add(out);
        }
        GTNHNihilo.LOG.info("Assembler recipes for tool crafting: {}", ADDED.size());
    }

    /** The Assembler's inputs for these ingredients, or null if there is no tool in them or it can't take them. */
    private static Parts parts(Object[] ingredients) {
        Parts p = new Parts();
        boolean tool = false;
        for (Object x : ingredients) {
            if (x == null) continue;
            if (Tools.isToolIngredient(x)) {
                tool = true;
            } else if (x instanceof List<?>l) {
                String ore = oreName(l);
                if (ore == null) return null; // an empty or unnamed list: copying it would need less than the grid
                Object[] o = (Object[]) p.items.computeIfAbsent("ore:" + ore, k -> new Object[] { ore, 0 });
                o[1] = (Integer) o[1] + 1;
            } else if (x instanceof ItemStack s) {
                FluidStack f = FluidContainerRegistry.getFluidForFilledItem(s);
                if (f != null) {
                    p.fluids.merge(f.getFluid(), f.amount, Integer::sum);
                    continue;
                }
                String key = Item.itemRegistry.getNameForObject(s.getItem()) + "@" + s.getItemDamage();
                ItemStack c = (ItemStack) p.items.computeIfAbsent(key, k -> {
                    ItemStack n = s.copy();
                    n.stackSize = 0;
                    return n;
                });
                c.stackSize++;
            } else return null;
        }
        // the Assembler has one fluid slot
        return !tool || p.items.isEmpty() || p.items.size() > 8 || p.fluids.size() > 1 ? null : p;
    }

    /** The ore name whose list this is (ShapedOreRecipe keeps OreDictionary's own list), or null. */
    private static String oreName(List<?> l) {
        if (l.isEmpty() || !(l.get(0) instanceof ItemStack first)) return null;
        for (int id : OreDictionary.getOreIDs(first)) {
            String n = OreDictionary.getOreName(id);
            if (OreDictionary.getOres(n) == l) return n;
        }
        return null;
    }

    private static boolean contains(List<ItemStack> stacks, ItemStack s) {
        for (ItemStack o : stacks) if (GTUtility.areStacksEqual(o, s)) return true;
        return false;
    }
}
