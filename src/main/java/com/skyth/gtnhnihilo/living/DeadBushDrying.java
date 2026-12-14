package com.skyth.gtnhnihilo.living;

import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import tconstruct.library.crafting.DryingRackRecipes;

/**
 * Any sapling dries into a Dead Bush on a Tinkers' Construct drying rack (Desert and Mesa catalysts need them). The
 * recipe's input is a wildcard sapling, which NEI cycles through; MixinDryingRecipe_AnySapling makes it match every
 * sapling in the ore dictionary.
 */
public final class DeadBushDrying {

    public static final int TICKS = 2400; // 2 minutes

    private DeadBushDrying() {}

    public static void init() {
        DryingRackRecipes.addDryingRecipe(
            new ItemStack(Blocks.sapling, 1, OreDictionary.WILDCARD_VALUE),
            TICKS,
            new ItemStack(Blocks.deadbush));
    }

    /** Whether a recipe input is the any-sapling one. */
    public static boolean isAnySapling(ItemStack input) {
        return input != null && input.getItem() == Item.getItemFromBlock(Blocks.sapling)
            && input.getItemDamage() == OreDictionary.WILDCARD_VALUE;
    }

    /** Any vanilla sapling or anything in the ore dictionary as treeSapling. */
    public static boolean isSapling(ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        if (s.getItem() == Item.getItemFromBlock(Blocks.sapling)) return true;
        int want = OreDictionary.getOreID("treeSapling");
        for (int id : OreDictionary.getOreIDs(s)) if (id == want) return true;
        return false;
    }
}
