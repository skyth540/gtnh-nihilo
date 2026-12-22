package com.skyth.gtnhnihilo.endgame;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.recipe.Stacks;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipeConstants;

/**
 * GT machine recipes for things only world generation gives, and the void world doesn't. GTNH 2.9.2 has no recipe for
 * any of them.
 * <ul>
 * <li>End Portal Frame (HV Assembler) and end stone (HV Chemical Reactor): no strongholds, no End terrain.</li>
 * <li>Obelisk placer, Thaumcraft's eldritch object meta 4 (EV Assembler): obelisks don't generate in the void, and
 * one is the way into the Outer Lands.</li>
 * <li>Steeleaf (LV Mixer -> GT steeleaf dust, which GTNH's alloy smelter already turns into the TF ingot) and
 * knightmetal (MV Assembler with the Lich trophy kept, GTNH's own trophy + salis mundus pattern): labyrinth loot and
 * stronghold mobs are gone. GT defines both as steel + magic, so both start from steel and salis mundus.</li>
 * </ul>
 */
public final class SkyEndgame {

    public static ItemStack endPortalFrame;
    public static ItemStack endStone;
    /** Null when the mod is missing. */
    public static ItemStack obeliskPlacer, steeleafDust, knightmetalIngot;
    /** Twilight Forest boss-egg proof recipes added (5 with Twilight Forest and its GTNH items). */
    public static int twilightProofs;

    private SkyEndgame() {}

    /** postInit. */
    public static void recipes() {
        endPortalFrame = new ItemStack(Blocks.end_portal_frame);
        endStone = new ItemStack(Blocks.end_stone, 4);

        // ---- End access (HV) ----
        GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(Blocks.end_stone, 4),
                new ItemStack(Items.ender_eye),
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.Steel, 2))
            .itemOutputs(endPortalFrame.copy())
            .duration(20 * 20)
            .eut(TierEU.RECIPE_HV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                new ItemStack(Items.glowstone_dust),
                GTOreDictUnificator.get(OrePrefixes.dust, Materials.EnderPearl, 1))
            .fluidInputs(new FluidStack(FluidRegistry.LAVA, 1000))
            .itemOutputs(endStone.copy())
            .duration(20 * 20)
            .eut(TierEU.RECIPE_HV)
            .addTo(GTRecipeConstants.UniversalChemical); // single block and LCR

        // ---- Obelisk placer (EV): runed tablet + eldritch eyes + void metal, Thaumium bound ----
        obeliskPlacer = Stacks.resolve("Thaumcraft:ItemEldritchObject@4", 1);
        ItemStack runedTablet = Stacks.resolve("Thaumcraft:ItemEldritchObject@2", 1);
        ItemStack eldritchEye = Stacks.resolve("Thaumcraft:ItemEldritchObject@0", 2);
        if (obeliskPlacer != null && runedTablet != null && eldritchEye != null) {
            GTValues.RA.stdBuilder()
                .itemInputs(
                    runedTablet,
                    eldritchEye,
                    GTOreDictUnificator.get(OrePrefixes.plate, Materials.Void, 4),
                    new ItemStack(Blocks.obsidian, 8))
                .fluidInputs(Materials.Thaumium.getMolten(576))
                .itemOutputs(obeliskPlacer.copy())
                .duration(60 * 20)
                .eut(TierEU.RECIPE_EV)
                .addTo(RecipeMaps.assemblerRecipes);
        } else obeliskPlacer = null;

        // ---- Twilight Forest metals ----
        ItemStack salis = Stacks.resolve("Thaumcraft:ItemResource@14", 1);
        steeleafDust = GTOreDictUnificator.get(OrePrefixes.dust, Materials.Steeleaf, 1);
        if (salis != null && steeleafDust != null && Stacks.resolve("TwilightForest:item.steeleafIngot", 1) != null) {
            GTValues.RA.stdBuilder()
                .itemInputs(
                    GTOreDictUnificator.get(OrePrefixes.dust, Materials.Steel, 1),
                    new ItemStack(Blocks.leaves, 8, GTValues.W),
                    salis.copy())
                .itemOutputs(steeleafDust.copy())
                .duration(10 * 20)
                .eut(TierEU.RECIPE_LV)
                .addTo(RecipeMaps.mixerRecipes);
        } else steeleafDust = null;

        knightmetalIngot = Stacks.resolve("TwilightForest:item.knightMetal", 1);
        ItemStack lichTrophy = Stacks.resolve("TwilightForest:item.trophy@2", 0); // kept, like GTNH's trophy recipes
        if (salis != null && knightmetalIngot != null && lichTrophy != null) {
            GTValues.RA.stdBuilder()
                .itemInputs(GTOreDictUnificator.get(OrePrefixes.ingot, Materials.Steel, 1), salis.copy(), lichTrophy)
                .itemOutputs(knightmetalIngot.copy())
                .duration(15 * 20)
                .eut(TierEU.RECIPE_MV)
                .addTo(RecipeMaps.assemblerRecipes);
        } else knightmetalIngot = null;

        twilightProofs = TwilightProofs.recipes();
        PlanetSurfaces.recipes();

        GTNHNihilo.LOG.info(
            "Endgame recipes: frame, end stone{}{}{}",
            obeliskPlacer != null ? ", obelisk placer" : "",
            steeleafDust != null ? ", steeleaf" : "",
            knightmetalIngot != null ? ", knightmetal" : "");
    }
}
