package com.skyth.gtnhnihilo.content;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import com.skyth.gtnhnihilo.GTNHNihilo;

import gregtech.api.enums.GTValues;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/**
 * loadComplete, after GTNH's own Macerator recipes: a planet stone macerates to its crushed stone, and crushed stone
 * to what the stone gave before (one dust and GTNH's byproduct), so dust is never more than one per stone. Crushed
 * netherrack and end stone macerate to one dust; netherrack and end stone themselves keep GTNH's recipe. The Forge
 * Hammer recipes are in SkyContent.
 */
public final class CrushedStones {

    public static int swapped;

    private CrushedStones() {}

    public static void init() {
        swapped = 0;
        for (BlockCrushed.Entry e : BlockCrushed.ENTRIES) {
            ItemStack stone = e.stone(), crushed = e.stack(1);
            if (stone == null || crushed == null) continue;
            boolean planet = e.meta != BlockCrushed.NETHERRACK && e.meta != BlockCrushed.END_STONE;
            List<GTRecipe> stock = new ArrayList<>();
            if (planet) for (GTRecipe r : RecipeMaps.maceratorRecipes.getAllRecipes())
                if (r.mInputs != null && r.mInputs.length == 1 && GTUtility.areStacksEqual(r.mInputs[0], stone))
                    stock.add(r);
            if (!stock.isEmpty()) {
                GTRecipe r = stock.get(0);
                for (GTRecipe s : stock) RecipeMaps.maceratorRecipes.getBackend()
                    .removeRecipe(s);
                GTValues.RA.stdBuilder()
                    .itemInputs(stone.copy())
                    .itemOutputs(crushed.copy())
                    .duration(r.mDuration)
                    .eut(r.mEUt)
                    .addTo(RecipeMaps.maceratorRecipes);
                GTValues.RA.stdBuilder()
                    .itemInputs(crushed.copy())
                    .itemOutputs(r.mOutputs)
                    .outputChances(chances(r))
                    .duration(r.mDuration)
                    .eut(r.mEUt)
                    .addTo(RecipeMaps.maceratorRecipes);
                swapped++;
                continue;
            }
            ItemStack dust = e.dustStack(1);
            if (dust == null) continue;
            if (planet) GTValues.RA.stdBuilder()
                .itemInputs(stone.copy())
                .itemOutputs(crushed.copy())
                .duration(20 * 20)
                .eut(2)
                .addTo(RecipeMaps.maceratorRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(crushed.copy())
                .itemOutputs(dust)
                .duration(20 * 20)
                .eut(2)
                .addTo(RecipeMaps.maceratorRecipes);
        }
        GTNHNihilo.LOG.info("Crushed stone: {} planet stones now macerate to crushed stone", swapped);
    }

    private static int[] chances(GTRecipe r) {
        int[] c = new int[r.mOutputs.length];
        for (int i = 0; i < c.length; i++) c[i] = r.getOutputChance(i);
        return c;
    }
}
