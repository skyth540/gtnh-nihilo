package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.Check;
import com.skyth.gtnhnihilo.Config;

import cpw.mods.fml.common.Loader;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/** Headless checks for the AE2 presses, called from SelfTest. */
public final class AE2SelfTest {

    private AE2SelfTest() {}

    public static void run(Check c) {
        if (!Config.ae2Presses || !Loader.isModLoaded(AE2Presses.AE2)) {
            c.check("ae2: presses module off or AE2 missing, nothing registered", true, "");
            return;
        }
        ItemStack stone = AE2Presses.skyStone(1);

        // what GTNH already had: the Inscriber copy and the EV iron-block engraving (first press is the gap)
        c.check("ae2: GTNH routes still there (Inscriber copy, EV iron-block engraving)", gtnhRoutes(), gtnhDetail());

        // ours: one HV recipe per press, Sky Stone + that press's GTNH lens, right meta out
        List<String> bad = new ArrayList<>();
        for (int i = 0; i < AE2Presses.PRESS_METAS.length; i++) {
            ItemStack press = AE2Presses.press(i), lens = AE2Presses.lens(i);
            GTRecipe r = find(RecipeMaps.laserEngraverRecipes.getAllRecipes(), press, stone);
            if (r == null || r.mOutputs[0].getItemDamage() != AE2Presses.PRESS_METAS[i]
                || r.mOutputs[0].stackSize != 1
                || r.mEUt != TierEU.RECIPE_HV) {
                bad.add(AE2Presses.PRESS_NAMES[i] + " recipe");
                continue;
            }
            // a real HV machine finds it, an MV one doesn't
            ItemStack lens1 = GTUtility.copyAmount(1, lens);
            GTRecipe hv = RecipeMaps.laserEngraverRecipes.findRecipeQuery()
                .items(stone.copy(), lens1)
                .voltage(TierEU.RECIPE_HV)
                .find();
            GTRecipe mv = RecipeMaps.laserEngraverRecipes.findRecipeQuery()
                .items(stone.copy(), lens1)
                .voltage(TierEU.RECIPE_MV)
                .find();
            if (hv != r) bad.add(AE2Presses.PRESS_NAMES[i] + " not found at HV");
            if (mv == r) bad.add(AE2Presses.PRESS_NAMES[i] + " runs at MV");
            // running it eats the sky stone and keeps the lens
            ItemStack s = AE2Presses.skyStone(1), l = GTUtility.copyAmount(1, lens);
            if (!r.isRecipeInputEqual(true, new FluidStack[0], s, l) || s.stackSize != 0 || l.stackSize != 1)
                bad.add(AE2Presses.PRESS_NAMES[i] + " consumption");
        }
        c.check(
            "ae2: HV Laser Engraver makes all 4 presses (meta 13/14/15/19) from Sky Stone, lens kept",
            bad.isEmpty() && AE2Presses.PRESS_RECIPES.size() == 4,
            bad.isEmpty() ? lensNames() : bad.toString());

        // sky stone from the sluice's dust
        GTRecipe comp = AE2Presses.compressorRecipe;
        c.check(
            "ae2: Compressor turns 9 Sky Stone Dust into Sky Stone",
            comp != null && comp.mInputs[0].stackSize == AE2Presses.DUST_PER_SKY_STONE
                && GTUtility.areStacksEqual(comp.mOutputs[0], stone)
                && comp.mOutputs[0].stackSize == 1,
            AE2Presses.compressorAdded ? "ours" : "already in the pack");
        int back = 0;
        GTRecipe mac = RecipeMaps.maceratorRecipes.findRecipeQuery()
            .items(stone.copy())
            .voltage(TierEU.RECIPE_LV)
            .find();
        if (mac != null && mac.mOutputs != null) for (ItemStack o : mac.mOutputs)
            if (GTUtility.areStacksEqual(o, AE2Presses.skyStoneDust(1))) back += o.stackSize;
        c.check(
            "ae2: no dust loop (macerating Sky Stone gives back at most 9 dust)",
            back <= AE2Presses.DUST_PER_SKY_STONE,
            back + " dust");
    }

    private static String lensNames() {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < AE2Presses.LENSES.length; i++) {
            ItemStack l = AE2Presses.lens(i);
            b.append(AE2Presses.PRESS_NAMES[i])
                .append('=')
                .append(l == null ? "?" : l.getDisplayName())
                .append(' ');
        }
        return b.toString()
            .trim();
    }

    private static boolean gtnhRoutes() {
        int ev = 0;
        for (int i = 0; i < AE2Presses.PRESS_METAS.length; i++)
            if (find(RecipeMaps.laserEngraverRecipes.getAllRecipes(), AE2Presses.press(i), ironBlock()) != null) ev++;
        return ev == 4 && inscriberCopies() == 4;
    }

    private static String gtnhDetail() {
        return "inscriber copies " + inscriberCopies();
    }

    private static ItemStack ironBlock() {
        return new ItemStack(Blocks.iron_block);
    }

    /** AE2 Inscriber recipes press + something -> the same press. */
    private static int inscriberCopies() {
        int n = 0;
        try {
            Object api = Class.forName("appeng.api.AEApi")
                .getMethod("instance")
                .invoke(null);
            Object regs = api.getClass()
                .getMethod("registries")
                .invoke(api);
            Object ins = regs.getClass()
                .getMethod("inscriber")
                .invoke(regs);
            Collection<?> recs = (Collection<?>) ins.getClass()
                .getMethod("getRecipes")
                .invoke(ins);
            for (Object r : recs) {
                ItemStack o = (ItemStack) r.getClass()
                    .getMethod("getOutput")
                    .invoke(r);
                for (int i = 0; i < AE2Presses.PRESS_METAS.length; i++)
                    if (GTUtility.areStacksEqual(o, AE2Presses.press(i))) n++;
            }
        } catch (Throwable ignored) {}
        return n;
    }

    /** The recipe making {@code out} (from {@code in}, if given). */
    private static GTRecipe find(Iterable<GTRecipe> recipes, ItemStack out, ItemStack... in) {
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
