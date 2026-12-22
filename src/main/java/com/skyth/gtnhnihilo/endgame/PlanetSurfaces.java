package com.skyth.gtnhnihilo.endgame;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraftforge.fluids.FluidRegistry;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.content.BlockCrushed;
import com.skyth.gtnhnihilo.recipe.Stacks;
import com.skyth.gtnhnihilo.world.PlanetStones;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;

/**
 * Recipes for the blocks over a body's stone ({@link PlanetStones.Body#layers}), which the Eye of Harmony's planet
 * blocks need. They follow stone and cobblestone: the body's fluids make the surface block ({@code StoneGenTable}), it
 * smelts into the stone, and the Compressor presses four of the stone's dust into it, or it into the next block down.
 * Macerating one gives a single dust back, so nothing loops.
 */
public final class PlanetSurfaces {

    /** Item spec of every block that got a recipe, and what it makes. */
    static final Map<String, ItemStack> MADE = new LinkedHashMap<>();

    private PlanetSurfaces() {}

    static int expected() {
        int n = 3 - 1; // dense ice and two Toxic Everglades soils; Horus stone has no dust to press
        for (PlanetStones.Body b : PlanetStones.BODIES) n += b.layers()
            .size();
        return n;
    }

    /** Ice doesn't smelt into rock. */
    private static boolean icy(PlanetStones.Body b) {
        return "europa".equals(b.dimName) || "enceladus".equals(b.dimName) || "pluto".equals(b.dimName);
    }

    /** postInit. */
    static void recipes() {
        MADE.clear();
        for (PlanetStones.Body b : PlanetStones.BODIES) {
            if (b.layers()
                .isEmpty()) continue;
            ItemStack stone = b.stack(1);
            BlockCrushed.Entry crushed = BlockCrushed.forStone(stone);
            ItemStack from = crushed == null ? null : crushed.dustStack(4);
            for (String layer : b.layers()) {
                from = compress(from, layer);
                ItemStack block = Stacks.resolve(layer, 1);
                if (block != null && stone != null && !icy(b)) FurnaceRecipes.smelting()
                    .func_151394_a(block, stone.copy(), 0.1f);
            }
        }
        // Crusted Dust breaks into dust, as snow does into snowballs; back again, 4 a block like snow
        ItemStack mote = Stacks.first("GalacticraftAmunRa:item.baseItem@2");
        if (mote != null) mote.stackSize = 4;
        compress(mote, "GalacticraftAmunRa:tile.baseBlockGround@1");
        compress(Stacks.first("BiomesOPlenty:hardIce@0"), "GalacticraftMars:tile.denseIce@0");
        ItemStack earth = bathe(new ItemStack(Blocks.dirt), "ToxicEverglades:blockDarkWorldGround@0");
        bathe(earth, "ToxicEverglades:blockDarkWorldGround2@0");
        GTNHNihilo.LOG.info("Planet surfaces: {} of {} blocks", MADE.size(), expected());
    }

    /** Presses it into the block; the block, or null if either is missing. */
    private static ItemStack compress(ItemStack from, String spec) {
        ItemStack out = from == null ? null : Stacks.resolve(spec, 1);
        if (out == null) return null;
        GTValues.RA.stdBuilder()
            .itemInputs(from)
            .itemOutputs(out)
            .duration(15 * 20)
            .eut(2)
            .addTo(RecipeMaps.compressorRecipes);
        MADE.put(spec, out);
        return out;
    }

    /** Soaks it in stagnant waste water, the Everglades' own sea. */
    private static ItemStack bathe(ItemStack from, String spec) {
        String waste = "stagnantwastewater";
        boolean fluid = FluidRegistry.isFluidRegistered(waste);
        ItemStack out = from == null || !fluid ? null : Stacks.resolve(spec, 1);
        if (out == null) return null;
        GTValues.RA.stdBuilder()
            .itemInputs(from)
            .fluidInputs(FluidRegistry.getFluidStack(waste, 1000))
            .itemOutputs(out)
            .duration(15 * 20)
            .eut(TierEU.RECIPE_LV)
            .addTo(RecipeMaps.chemicalBathRecipes);
        MADE.put(spec, out);
        return out;
    }
}
