package com.skyth.gtnhnihilo.endgame;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.recipe.Stacks;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTUtility;

/**
 * Twilight Forest boss eggs come from the Vending Machine, and each trade wants a "proof" block you keep. In GTNH you
 * pick those up in the boss's structure; in the void there are no structures, and the only recipes for them need the
 * very boss they unlock (Mazestone and Underbrick from that boss's trophy, the smoking block from Ur-Ghast carminite).
 * These recipes make each proof from the previous boss's trophy, which is kept, so the bosses unlock in their usual
 * order: Naga (LV), Lich (MV), Minoshroom (MV), Hydra (HV), Knight Phantom (HV). The Ur-Ghast, Alpha Yeti and Snow
 * Queen proofs (encased towerwood, the phantom helm, fiery tears, the aurora pillar) are already craftable or dropped.
 */
public final class TwilightProofs {

    private TwilightProofs() {}

    /** postInit. Returns how many recipes were added (0 without Twilight Forest). */
    public static int recipes() {
        int n = 0;
        ItemStack stoneBricks = new ItemStack(Blocks.stonebrick, 8);

        // Naga: Nagastone, from stone bricks and a Twilight Oak log (proof you've been to the Twilight Forest)
        ItemStack nagastone = Stacks.resolve("TwilightForest:tile.TFNagastoneBody", 8);
        ItemStack twilightLog = Stacks.resolve("TwilightForest:tile.TFLog@0", 1);
        if (nagastone != null && twilightLog != null) {
            GTValues.RA.stdBuilder()
                .itemInputs(stoneBricks.copy(), twilightLog, GTUtility.getIntegratedCircuit(9))
                .itemOutputs(nagastone)
                .duration(10 * 20)
                .eut(TierEU.RECIPE_LV)
                .addTo(RecipeMaps.assemblerRecipes);
            n++;
        }

        // Lich: a Lich Bone from bones, Naga Trophy kept (Death Tomes, its other source, only spawn in Lich towers)
        ItemStack lichBone = Stacks.resolve("dreamcraft:LichBone", 1);
        ItemStack nagaTrophy = Stacks.resolve("TwilightForest:item.trophy@1", 0);
        if (lichBone != null && nagaTrophy != null) {
            GTValues.RA.stdBuilder()
                .itemInputs(new ItemStack(Items.bone, 16), nagaTrophy, GTUtility.getIntegratedCircuit(9))
                .itemOutputs(lichBone)
                .duration(30 * 20)
                .eut(TierEU.RECIPE_MV)
                .addTo(RecipeMaps.assemblerRecipes);
            n++;
        }

        // Minoshroom: Mazestone Mosaic from stone bricks, Lich Trophy kept
        ItemStack mazestone = Stacks.resolve("TwilightForest:tile.TFMazestone@6", 8);
        ItemStack lichTrophy = Stacks.resolve("TwilightForest:item.trophy@2", 0);
        if (mazestone != null && lichTrophy != null) {
            GTValues.RA.stdBuilder()
                .itemInputs(stoneBricks.copy(), lichTrophy, GTUtility.getIntegratedCircuit(9))
                .itemOutputs(mazestone)
                .duration(20 * 20)
                .eut(TierEU.RECIPE_MV)
                .addTo(RecipeMaps.assemblerRecipes);
            n++;
        }

        // Hydra: the smoking block with blaze rods in place of carminite (the Ur-Ghast's, a later boss); GTNH's own
        // recipe turns it into the Fire Jet
        ItemStack smokingBlock = Stacks.resolve("TwilightForest:tile.TFFireJet@0", 1);
        ItemStack smoker = Stacks.resolve("etfuturum:smoker", 1);
        ItemStack castleBrick = Stacks.resolve("TwilightForest:tile.CastleBrick@3", 1);
        if (smokingBlock != null && smoker != null && castleBrick != null) {
            GTValues.RA.stdBuilder()
                .itemInputs(smoker, new ItemStack(Items.blaze_rod, 2), castleBrick, GTUtility.getIntegratedCircuit(9))
                .fluidInputs(new FluidStack(FluidRegistry.WATER, 1000))
                .itemOutputs(smokingBlock)
                .duration(12 * 20)
                .eut(TierEU.RECIPE_HV)
                .addTo(RecipeMaps.assemblerRecipes);
            n++;
        }

        // Knight Phantom: Underbrick from stone bricks, Hydra Trophy kept
        ItemStack underbrick = Stacks.resolve("TwilightForest:tile.TFUnderBrick@0", 8);
        ItemStack hydraTrophy = Stacks.resolve("TwilightForest:item.trophy@0", 0);
        if (underbrick != null && hydraTrophy != null) {
            GTValues.RA.stdBuilder()
                .itemInputs(stoneBricks.copy(), hydraTrophy, GTUtility.getIntegratedCircuit(9))
                .itemOutputs(underbrick)
                .duration(20 * 20)
                .eut(TierEU.RECIPE_HV)
                .addTo(RecipeMaps.assemblerRecipes);
            n++;
        }

        GTNHNihilo.LOG.info("Twilight Forest boss proofs: {} recipes", n);
        return n;
    }
}
