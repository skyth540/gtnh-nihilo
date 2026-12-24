package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.Check;
import com.skyth.gtnhnihilo.GTNHNihilo;

import cpw.mods.fml.common.ModContainer;
import gregtech.GTMod;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/**
 * Every recipe this mod adds to a map with single-block machines fits the smallest machine that has the voltage for
 * it: item slots (the programmed circuit has its own), one fluid each way, and tanks big enough. Small Macerators and
 * Arc Furnaces give only the first output, of GregTech's own recipes too.
 */
public final class RecipeFitSelfTest {

    private RecipeFitSelfTest() {}

    /** preInit, self-test runs only: GregTech notes which mod adds each recipe. */
    public static void trackOwners() {
        GTMod.proxy.mNEIRecipeOwner = true;
    }

    public static void run(Check c) {
        Map<RecipeMap<?>, List<MTEBasicMachine>> machines = new IdentityHashMap<>();
        for (IMetaTileEntity m : GregTechAPI.METATILEENTITIES) if (m instanceof MTEBasicMachine b) {
            RecipeMap<?> map = b.getRecipeMap();
            if (map != null) machines.computeIfAbsent(map, k -> new ArrayList<>())
                .add(b);
        }
        int seen = 0;
        StringBuilder bad = new StringBuilder();
        for (Map.Entry<RecipeMap<?>, List<MTEBasicMachine>> e : machines.entrySet()) for (GTRecipe r : e.getKey()
            .getAllRecipes()) {
                if (!ours(r) || r.mFakeRecipe) continue;
                seen++;
                boolean firstOnly = e.getKey() == RecipeMaps.maceratorRecipes
                    || e.getKey() == RecipeMaps.arcFurnaceRecipes;
                int lowest = Integer.MAX_VALUE, fits = Integer.MAX_VALUE;
                for (MTEBasicMachine m : e.getValue()) {
                    if (GTValues.V[m.mTier] < r.mEUt) continue;
                    lowest = Math.min(lowest, m.mTier);
                    if (fits(m, r, firstOnly)) fits = Math.min(fits, m.mTier);
                }
                if (fits > lowest) bad.append(e.getKey().unlocalizedName)
                    .append(" -> ")
                    .append(name(r))
                    .append(": ")
                    .append(GTValues.VN[lowest])
                    .append(" too small, fits ")
                    .append(fits > 15 ? "none" : GTValues.VN[fits])
                    .append("; ");
            }
        c.check(
            "recipes: every one of ours fits the smallest machine with the voltage for it",
            seen > 100 && bad.length() == 0,
            seen + " recipes. " + bad);
    }

    private static boolean ours(GTRecipe r) {
        if (r.owners != null)
            for (ModContainer m : r.owners) if (m != null && GTNHNihilo.MODID.equals(m.getModId())) return true;
        return false;
    }

    private static boolean fits(MTEBasicMachine m, GTRecipe r, boolean firstOnly) {
        int in = 0, out = 0;
        for (ItemStack s : r.mInputs) if (s != null && !ItemList.Circuit_Integrated.isStackEqual(s, true, true)) in++;
        for (ItemStack s : r.mOutputs) if (s != null) out++;
        return in <= m.mInputSlotCount && (firstOnly || out <= m.mOutputItems.length)
            && fits(m, r.mFluidInputs)
            && fits(m, r.mFluidOutputs);
    }

    private static boolean fits(MTEBasicMachine m, FluidStack[] fluids) {
        int n = 0;
        for (FluidStack f : fluids) if (f != null) {
            n++;
            if (f.amount > m.getCapacity()) return false;
        }
        return n <= 1;
    }

    private static String name(GTRecipe r) {
        for (ItemStack s : r.mOutputs) if (s != null) return s.getDisplayName();
        for (FluidStack f : r.mFluidOutputs) if (f != null) return f.getLocalizedName();
        return "?";
    }
}
