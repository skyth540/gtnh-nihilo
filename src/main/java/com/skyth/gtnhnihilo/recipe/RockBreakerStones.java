package com.skyth.gtnhnihilo.recipe;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.world.PlanetStones;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.common.tileentities.machines.basic.MTERockBreaker;

/**
 * Planet stones from the Rock Breaker and the Boldarnator, the way cobblestone comes from water and lava: the planet's
 * own pair from {@link StoneGenTable} (its signature fluid and its hot fluid) and nothing used up. Each works only on
 * its own planet: the Rock Breaker makes the stone of the dimension it stands in (MixinMTERockBreaker_PlanetStone), the
 * Boldarnator checks the same in {@link #allowed} (MixinProcessingLogic_PlanetStone).
 * <ul>
 * <li>Speed: {@link #TICKS} at 30 EU/t, set against a GT Miner on a vein with the sifting counted.</li>
 * <li>Rock Breaker: the two fluids as blocks touching its sides (a gas as its liquid from the Vacuum Freezer),
 * circuit {@link #CIRCUIT} so these don't clash with GT's own; on a planet only its own stone
 * matches.</li>
 * <li>Boldarnator: the two fluids in its input hatches, 1 L of each a stone (it doesn't use up its own water and lava
 * either), circuit {@link #CIRCUIT} (GT's own use 1 to 7), the same time; its parallels make it the bulk route.</li>
 * </ul>
 */
public final class RockBreakerStones {

    public static final int CIRCUIT = 8;
    /** GT's LV Miner: 160 ticks an ore block, halving each tier like an overclock. */
    private static final int MINER_TICKS_PER_ORE = 160;
    /** Raw Ores one planet stone sifts to in GT's Sifter (one stone hammers to one crushed stone). */
    private static final float ORES_PER_STONE = 4 * SieveRegistry.PLANET_ORES_PER_DUST;
    /** Infinite and left alone, so a bit slower than a Miner on a vein: 1.5x its time per ore, sifting counted. */
    private static final float SLOWER = 1.5f;
    /** 96 ticks (4.8 s) a stone at LV: 12 s an ore against the Miner's 8. */
    public static final int TICKS = Math.round(MINER_TICKS_PER_ORE * SLOWER * ORES_PER_STONE);

    /** Output item key ("id:meta") -> the body whose stone it is, for the Rock Breaker's dimension check. */
    private static final Map<String, PlanetStones.Body> BY_STONE = new HashMap<>();
    /** The Boldarnator recipes -> their body. */
    private static final Map<GTRecipe, PlanetStones.Body> BY_RECIPE = new IdentityHashMap<>();
    /** How many stones each machine got (self-test). */
    public static int breakerStones, boldarnatorStones;

    private RockBreakerStones() {}

    private static String key(ItemStack s) {
        return s == null || s.getItem() == null ? ""
            : net.minecraft.item.Item.getIdFromItem(s.getItem()) + ":" + s.getItemDamage();
    }

    public static void init() {
        for (StoneGenTable.Row r : StoneGenTable.rows()) {
            PlanetStones.Body b = r.body();
            ItemStack stone = r.output();
            if (b == null || stone == null) continue;
            Fluid hot = r.hotFluid();
            Fluid sig = null, placeable = null;
            for (Fluid f : r.catalystFluids()) {
                if (sig == null) sig = f;
                if (placeable == null && !f.isGaseous() && f.getBlock() != null) placeable = f;
            }
            if (hot == null || sig == null) continue;
            // Anubis and Maahes share a stone: one recipe, either world
            if (BY_STONE.containsKey(key(stone))) continue;
            BY_STONE.put(key(stone), b);
            // a gas comes here as its liquid (LiquefiedGases), which has a block like any other
            Block sigBlock = placeable != null ? placeable.getBlock() : null;
            Block hotBlock = hot.getBlock();
            if (sigBlock != null && hotBlock != null) {
                ItemStack out = stone.copy();
                MTERockBreaker.addRockBreakerRecipe(
                    x -> x.sideBlocks(sigBlock, hotBlock)
                        .circuit(CIRCUIT)
                        .outputItem(out)
                        .duration(TICKS));
                breakerStones++;
            }
            java.util.Collection<GTRecipe> added = GTValues.RA.stdBuilder()
                .itemInputs(GTUtility.getIntegratedCircuit(CIRCUIT))
                .fluidInputs(new FluidStack(sig, 1), new FluidStack(hot, 1))
                .itemOutputs(stone.copy())
                .duration(TICKS)
                .eut(TierEU.RECIPE_LV)
                .addTo(RecipeMaps.multiblockRockBreakerRecipes);
            for (GTRecipe g : added) BY_RECIPE.put(g, b);
            if (!added.isEmpty()) boldarnatorStones++;
        }
        GTNHNihilo.LOG
            .info("Planet stones: {} in the Rock Breaker, {} in the Boldarnator", breakerStones, boldarnatorStones);
    }

    /** Rock Breaker: a planet stone only on its own planet (Anubis and Maahes share theirs); other stones anywhere. */
    public static boolean allowed(ItemStack output, World w) {
        if (!BY_STONE.containsKey(key(output))) return true;
        PlanetStones.Body here = w == null ? null : PlanetStones.body(w);
        return here != null && key(here.stack(1)).equals(key(output));
    }

    /** Boldarnator: false for one of these recipes away from its planet. */
    public static boolean allowed(GTRecipe r, World w) {
        return !BY_RECIPE.containsKey(r) || allowed(r.mOutputs[0], w);
    }

    public static boolean planetRecipe(GTRecipe r) {
        return BY_RECIPE.containsKey(r);
    }
}
