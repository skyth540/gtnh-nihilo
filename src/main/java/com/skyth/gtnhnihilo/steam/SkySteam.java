package com.skyth.gtnhnihilo.steam;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.recipe.StoneGenTable;

import gregtech.api.GregTechAPI;
import gregtech.api.casing.Casings;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.gui.modularui.GTUITextures;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBackend;
import gregtech.api.recipe.RecipeMapBuilder;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTUtility;

/**
 * Steam-age multiblocks: the Steam Stone Generator and the Steam Sluice. They fill the gap between the
 * hand-fed Stone Age blocks (Stone Barrel, sluices) and LV electric automation, built like GT's own steam multis
 * (Steam Grinder, Steam Squasher...): Bronze Plated Bricks for low pressure, Solid Steel Machine Casings for high
 * pressure, steam hatch + steam buses, plain input hatches for water and lava.
 * <p>
 * GT MetaTileEntity IDs 17430-17431: free in GT 5.09.54.277 and the rest of the GTNH 2.9.2 pack, between the Void
 * machines (17420-17425) and the living machines (17440-17441).
 */
public final class SkySteam {

    public static final int ID_STONE_GENERATOR = 17430;
    public static final int ID_SLUICE = 17431;

    public static ItemStack stoneGenerator;
    /** null when sieving is off: it washes the sluice pools. */
    public static ItemStack sluice;

    /** Steam Stone Generator recipes: water + lava (+ glowstone) to cobble, stone, netherrack. */
    public static RecipeMap<RecipeMapBackend> STONE;

    // Balance. Recipe EU/t is paid in steam, 1 L per EU, times the pressure factor below.
    // Cobble and the Nether's blood netherrack keep their fluids (shown "NC" in NEI, like GT's Boldarnator):
    // the fluids only have to be in the hatches, the stone has to be made in its dimension, and steam is the cost.
    public static final int GEN_TICKS = 16, GEN_EUT = 16;
    static final String KEPT_NOTE = "Not used up, but the input hatches must hold 8,000 L of each.";

    /** How much of each kept fluid the input hatches must hold: a full ULV Input Hatch. */
    public static final int KEPT_FLUID = 8000;
    public static final int NETHERRACK_TICKS = 100;
    public static final int NETHERRACK_LAVA = 1000, NETHERRACK_PER_DUST = 1;

    private SkySteam() {}

    private static ItemStack machine(int id) {
        return new ItemStack(GregTechAPI.sBlockMachines, 1, id);
    }

    /** preInit: GT MetaTileEntities and the recipe map (built here so its owner mod is GTNHNihilo). */
    public static void register(boolean withSluice) {
        STONE = RecipeMapBuilder.of("gtnhnihilo.recipe.steamstone")
            .maxIO(2, 1, 2, 0)
            .minInputs(1, 1)
            .progressBar(GTUITextures.PROGRESSBAR_ARROW)
            .neiHandlerInfo(b -> b.setDisplayStack(machine(ID_STONE_GENERATOR)))
            .progressBarPos(82, 17)
            .frontend(com.skyth.gtnhnihilo.recipe.SkyRecipeMaps.StoneFrontend::new)
            .neiRecipeComparator(java.util.Comparator.comparingInt(SkySteam::circuitOf))
            .build();
        stoneGenerator = new MTESteamStoneGenerator(
            ID_STONE_GENERATOR,
            "multimachine.gtnhnihilo.steamstonegenerator",
            "Steam Stone Generator").getStackForm(1L);
        if (withSluice) sluice = new MTESteamSluice(ID_SLUICE, "multimachine.gtnhnihilo.steamsluice", "Steam Sluice")
            .getStackForm(1L);
    }

    /** postInit: controller recipes (grid, GT tools) and the Stone Generator's recipes. */
    public static void recipes() {
        // The Stone Barrel scaled up: bronze plates, a bronze gear, bronze pipes, a wrench
        Object core = SkyContent.barrel != null ? new ItemStack(SkyContent.barrel, 1, 1)
            : ItemList.Casing_BronzePlatedBricks.get(1L);
        GTModHandler.addCraftingRecipe(
            stoneGenerator.copy(),
            GTModHandler.RecipeBits.BITSD,
            new Object[] { "PGP", "LBL", "PwP", 'P', OrePrefixes.plate.get(Materials.Bronze), 'G',
                OrePrefixes.gearGt.get(Materials.Bronze), 'L', OrePrefixes.pipeMedium.get(Materials.Bronze), 'B',
                core });
        if (sluice != null) GTModHandler.addCraftingRecipe(
            sluice.copy(),
            GTModHandler.RecipeBits.BITSD,
            new Object[] { "PGP", "LSL", "PhP", 'P', OrePrefixes.plate.get(Materials.Bronze), 'G',
                OrePrefixes.gearGt.get(Materials.Bronze), 'L', OrePrefixes.pipeMedium.get(Materials.Bronze), 'S',
                new ItemStack(SkyContent.sluice, 1, 1) });

        FluidStack lava = new FluidStack(FluidRegistry.LAVA, 0);
        FluidStack water = new FluidStack(FluidRegistry.WATER, 0);
        com.skyth.gtnhnihilo.recipe.SkyRecipeMaps.notes(
            GTValues.RA.stdBuilder()
                .itemInputs(GTUtility.getIntegratedCircuit(1))
                .fluidInputs(water, lava)
                .itemOutputs(new ItemStack(Blocks.cobblestone))
                .duration(GEN_TICKS)
                .eut(GEN_EUT)
                .addTo(STONE),
            KEPT_NOTE);
        // same lava per block as the Stone Barrel (1000 L + 1 glowstone dust = 1 netherrack), just automated
        GTValues.RA.stdBuilder()
            .itemInputs(GTUtility.getIntegratedCircuit(3), new ItemStack(Items.glowstone_dust))
            .fluidInputs(new FluidStack(FluidRegistry.LAVA, NETHERRACK_LAVA))
            .itemOutputs(new ItemStack(Blocks.netherrack, NETHERRACK_PER_DUST))
            .duration(NETHERRACK_TICKS)
            .eut(4)
            .addTo(STONE);
        // Stone generation by dimension: the cheap stones of other places (blood -> netherrack in the
        // Nether), only where the row works; valuable stones (End, planets) are not made by a steam machine.
        for (StoneGenTable.Row r : StoneGenTable.rows()) {
            if (r.steamCircuit <= 0 || StoneGenTable.ANY.equals(r.where) || !r.cheap()) continue;
            ItemStack out = r.output();
            if (out == null || r.hotFluid() == null) continue;
            for (net.minecraftforge.fluids.Fluid c : r.catalystFluids())
                com.skyth.gtnhnihilo.recipe.SkyRecipeMaps.notes(
                    GTValues.RA.stdBuilder()
                        .itemInputs(GTUtility.getIntegratedCircuit(r.steamCircuit))
                        .fluidInputs(new FluidStack(c, 0), new FluidStack(r.hotFluid(), 0))
                        .itemOutputs(out)
                        .duration(GEN_TICKS)
                        .eut(GEN_EUT)
                        .metadata(WHERE, r.where)
                        .addTo(STONE),
                    KEPT_NOTE);
        }
    }

    /** NEI order of the Stone Generator's pages: by programmed circuit (ties keep the order they were added in). */
    private static int circuitOf(gregtech.api.util.GTRecipe r) {
        if (r.mInputs != null) for (ItemStack s : r.mInputs)
            if (s != null && GTUtility.isAnyIntegratedCircuit(s)) return s.getItemDamage();
        return Integer.MAX_VALUE;
    }

    /** Where a Steam Stone Generator recipe works ({@link StoneGenTable.Row#where}); absent = anywhere. */
    public static final gregtech.api.recipe.RecipeMetadataKey<String> WHERE = gregtech.api.recipe.metadata.SimpleRecipeMetadataKey
        .create(String.class, "gtnhnihilo_stone_where");

    /** True if a recipe of the Stone Generator may run in {@code w}. */
    public static boolean worksIn(gregtech.api.util.GTRecipe recipe, net.minecraft.world.World w) {
        String where = recipe.getMetadata(WHERE);
        if (where == null) return true;
        StoneGenTable.Row r = StoneGenTable.row(where);
        return r != null && r.worksIn(w);
    }

    // ---- shared structure helpers: casing tier 1 = bronze (low pressure), 2 = steel (high pressure) ----

    static Integer casingTier(Block block, int meta) {
        return tierOf(block, meta, Casings.BronzePlatedBricks, Casings.SolidSteelMachineCasing);
    }

    static Integer tierOf(Block block, int meta, Casings bronze, Casings steel) {
        if (block == bronze.getBlock() && meta == bronze.getBlockMeta()) return 1;
        if (block == steel.getBlock() && meta == steel.getBlockMeta()) return 2;
        return null;
    }

    /**
     * Steam per tick per parallel at each pressure, as GT's steam multis: high pressure uses twice the steam per tick
     * at twice the speed, so the same per block.
     */
    static double steamFactor(int tier) {
        return tier >= 2 ? 2.5 : 1.25;
    }
}
