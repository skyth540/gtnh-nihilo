package com.skyth.gtnhnihilo.recipe;

import net.minecraft.item.ItemStack;

import gregtech.api.util.GTUtility;

/** Lookups over SifterVeins' recipes for the self-tests. */
public final class SifterSelfTest {

    private SifterSelfTest() {}

    /** The first Sifter row taking this input that gives this item, or null. */
    public static SifterVeins.Row sifts(ItemStack in, String spec) {
        if (in == null || !Stacks.exists(spec)) return null;
        ItemStack want = Stacks.resolve(spec, 1);
        for (SifterVeins.Row r : SifterVeins.ROWS) {
            if (!GTUtility.areStacksEqual(r.recipe.mInputs[0], in)) continue;
            for (ItemStack o : r.recipe.mOutputs) if (Stacks.matches(o, want)) return r;
        }
        return null;
    }

    /** Lowest voltage any Sifter recipe gives this item at (Integer.MAX_VALUE if none); medium null = any. */
    public static int tier(String medium, String spec) {
        if (!Stacks.exists(spec)) return Integer.MAX_VALUE;
        ItemStack want = Stacks.resolve(spec, 1);
        int best = Integer.MAX_VALUE;
        for (SifterVeins.Row r : SifterVeins.ROWS) {
            if (medium != null && !medium.equals(r.medium)) continue;
            for (ItemStack o : r.recipe.mOutputs) if (Stacks.matches(o, want)) best = Math.min(best, r.tier);
        }
        return best;
    }

    /** How many vein recipes this medium has. */
    public static int veins(String medium) {
        int n = 0;
        for (SifterVeins.Row r : SifterVeins.ROWS) if (medium.equals(r.medium) && r.vein != null) n++;
        return n;
    }
}
