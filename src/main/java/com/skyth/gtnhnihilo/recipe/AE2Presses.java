package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import com.skyth.gtnhnihilo.GTNHNihilo;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/**
 * The four AE2 inscriber presses without meteorites.
 * <p>
 * What GTNH 2.9.2 already has (checked at runtime, see {@code AE2SelfTest}): the AE2 Inscriber copies a press (press
 * + iron block, press kept), and an <b>EV</b> Laser Engraver makes each press from an iron block and a lens
 * (Sapphire: Calculation, Yellow Garnet: Engineering, Green Sapphire: Logic, Diamond: Silicon). That EV route was
 * GTNH's fallback for a player who never found a meteorite; everyone else has the presses from the Stone Age on and
 * starts AE2 at HV (the ME Drive, Controller and cards are 480 EU/t Assembler recipes).
 * <p>
 * The void has no meteorites, so it gets the meteorite's own material back at the meteorite's tier: an <b>HV</b>
 * Laser Engraver turns one Sky Stone into a press, with the same lens GTNH uses for that press (lens kept). Sky Stone
 * is compressed from the Sky Stone Dust the Dust pool gives over a Steel Mesh (9 dust, LV Compressor, as every
 * storage block here). The EV iron-block route and the Inscriber copy stay as they are.
 */
public final class AE2Presses {

    public static final String AE2 = "appliedenergistics2";
    /** ItemMultiMaterial metas: Calculation, Engineering, Logic, Silicon press. */
    public static final int[] PRESS_METAS = { 13, 14, 15, 19 };
    public static final String[] PRESS_NAMES = { "calculation", "engineering", "logic", "silicon" };
    /** GTNH's lens for each press (its EV iron-block recipes), so both routes read the same in NEI. */
    public static final Materials[] LENSES = { Materials.Sapphire, Materials.GarnetYellow, Materials.GreenSapphire,
        Materials.Diamond };

    public static final int SKY_STONE_DUST_META = 45;
    public static final int DUST_PER_SKY_STONE = 9;

    /** Recipes added (self-test, report). */
    public static final List<GTRecipe> PRESS_RECIPES = new ArrayList<>();
    public static GTRecipe compressorRecipe;
    /** False when another mod already compresses sky stone dust (then ours is skipped). */
    public static boolean compressorAdded;

    private AE2Presses() {}

    public static ItemStack press(int i) {
        return Stacks.resolve(AE2 + ":item.ItemMultiMaterial@" + PRESS_METAS[i], 1);
    }

    public static ItemStack skyStone(int n) {
        return Stacks.resolve(AE2 + ":tile.BlockSkyStone@0", n);
    }

    public static ItemStack skyStoneDust(int n) {
        return Stacks.resolve(AE2 + ":item.ItemMultiMaterial@" + SKY_STONE_DUST_META, n);
    }

    /** Lens kept in the machine: stack size 0, as GT writes non-consumed inputs. */
    public static ItemStack lens(int i) {
        ItemStack l = GTOreDictUnificator.get(OrePrefixes.lens, LENSES[i], 1); // GT returns null for amount 0
        if (l == null) return null;
        l = l.copy();
        l.stackSize = 0;
        return l;
    }

    /** postInit, only with AE2 loaded. */
    public static void recipes() {
        PRESS_RECIPES.clear();
        compressorRecipe = null;
        compressorAdded = false;
        ItemStack stone = skyStone(1), dust = skyStoneDust(DUST_PER_SKY_STONE);
        if (stone == null || dust == null) {
            GTNHNihilo.LOG.warn("AE2 presses: sky stone not found, skipped");
            return;
        }

        // ---- Sky Stone from its dust (LV Compressor), unless something already does it ----
        GTRecipe existing = null;
        for (GTRecipe r : RecipeMaps.compressorRecipes.getAllRecipes())
            if (r.mInputs != null && r.mInputs.length > 0 && GTUtility.areStacksEqual(r.mInputs[0], dust)) existing = r;
        if (existing == null) {
            GTValues.RA.stdBuilder()
                .itemInputs(dust)
                .itemOutputs(stone)
                .duration(15 * 20)
                .eut(TierEU.RECIPE_LV / 15) // 2 EU/t, GT's storage-block compressor rate
                .addTo(RecipeMaps.compressorRecipes);
            compressorAdded = true;
            existing = find(RecipeMaps.compressorRecipes.getAllRecipes(), stone);
        }
        compressorRecipe = existing;

        // ---- The four presses (HV Laser Engraver, lens kept) ----
        for (int i = 0; i < PRESS_METAS.length; i++) {
            ItemStack out = press(i), lens = lens(i);
            if (out == null || lens == null) {
                GTNHNihilo.LOG.warn("AE2 presses: {} press skipped (item missing)", PRESS_NAMES[i]);
                continue;
            }
            GTValues.RA.stdBuilder()
                .itemInputs(skyStone(1), lens)
                .itemOutputs(out)
                .duration(60 * 20)
                .eut(TierEU.RECIPE_HV)
                .addTo(RecipeMaps.laserEngraverRecipes);
            GTRecipe r = find(RecipeMaps.laserEngraverRecipes.getAllRecipes(), out, stone);
            if (r != null) PRESS_RECIPES.add(r);
        }
        GTNHNihilo.LOG.info(
            "AE2 presses: {} HV Laser Engraver recipes from Sky Stone, sky stone compressor {}",
            PRESS_RECIPES.size(),
            compressorAdded ? "added" : "already present");
    }

    /** The recipe making {@code out} (from {@code in}, if given). */
    static GTRecipe find(Iterable<GTRecipe> recipes, ItemStack out, ItemStack... in) {
        for (GTRecipe r : recipes) {
            if (r.mOutputs == null || r.mOutputs.length == 0 || !GTUtility.areStacksEqual(r.mOutputs[0], out)) continue;
            boolean all = true;
            for (ItemStack want : in) {
                boolean has = false;
                if (r.mInputs != null) for (ItemStack i : r.mInputs) if (GTUtility.areStacksEqual(i, want)) has = true;
                all &= has;
            }
            if (all) return r;
        }
        return null;
    }
}
