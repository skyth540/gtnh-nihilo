package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.UnaryOperator;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;

/**
 * A list of independent chance drops for one or more inputs (sieve pools, pebbling). Each drop is rolled on its own,
 * like GT's chanced outputs, so NEI shows the same percentages the block uses.
 */
public final class DropTable {

    public static final class Drop {

        public final ItemStack stack;
        /** 0..1 */
        public final float chance;
        /** Lowest sieve mesh tier that finds it (0 for everything outside sieves). */
        public final int minTier;
        /**
         * Chest loot table ({@link ChestLoot}) this drop rolls instead of giving {@link #stack}, or null. The stack is
         * then only NEI's stand-in.
         */
        public final String loot;

        Drop(ItemStack stack, float chance, int minTier, String loot) {
            this.stack = stack;
            this.chance = chance;
            this.minTier = minTier;
            this.loot = loot;
        }

        /** Chance with a mesh of this tier: 0 below minTier, +5% per tier above it (finer meshes are mainly faster). */
        public float chanceAt(int tier) {
            return tier < minTier ? 0f : chance * (1f + 0.05f * (tier - minTier));
        }
    }

    public final String id;
    /** Fluid the sieve must hold for this table (null = none, e.g. pebbling). */
    public Fluid fluid;
    private final List<ItemStack> inputs = new ArrayList<>();
    private final List<Drop> drops = new ArrayList<>();
    /** Tier used by {@link #add} calls; set with {@link #tier(int)}. */
    private int currentTier;

    public DropTable(String id, ItemStack... inputs) {
        this.id = id;
        for (ItemStack in : inputs) if (in != null) this.inputs.add(in);
    }

    public DropTable tier(int t) {
        currentTier = t;
        return this;
    }

    public DropTable fluid(Fluid f) {
        fluid = f;
        return this;
    }

    /** Adds a drop from an item spec (see {@link Stacks}); unknown specs are skipped. */
    public DropTable add(String spec, float chance) {
        return add(Stacks.resolve(spec, 1), chance);
    }

    public DropTable add(ItemStack stack, float chance) {
        if (stack != null) drops.add(new Drop(stack.copy(), chance, currentTier, null));
        return this;
    }

    /**
     * A dynamic drop: each hit is one pick from Forge's chest table {@code category} (dungeonChest, ...), whatever the
     * mods put there; NEI shows a chest named after the table.
     */
    public DropTable addLoot(String category, float chance) {
        drops.add(new Drop(ChestLoot.display(category), chance, currentTier, category));
        return this;
    }

    public int minTier() {
        int m = Integer.MAX_VALUE;
        for (Drop d : drops) m = Math.min(m, d.minTier);
        return m == Integer.MAX_VALUE ? 0 : m;
    }

    public boolean accepts(ItemStack stack) {
        for (ItemStack in : inputs) if (Stacks.matches(in, stack)) return true;
        return false;
    }

    public List<ItemStack> getInputs() {
        return Collections.unmodifiableList(inputs);
    }

    public List<Drop> getDrops() {
        return Collections.unmodifiableList(drops);
    }

    /** Replaces every drop's item (same chance and tier); returns how many changed. */
    int mapDrops(UnaryOperator<ItemStack> f) {
        int n = 0;
        for (int i = 0; i < drops.size(); i++) {
            Drop d = drops.get(i);
            ItemStack s = f.apply(d.stack);
            if (s != d.stack) {
                drops.set(i, new Drop(s, d.chance, d.minTier, d.loot));
                n++;
            }
        }
        return n;
    }

    /**
     * Rolls every drop a mesh of this tier finds.
     *
     * @param bonus chance multiplier (1 = normal)
     */
    public List<ItemStack> roll(Random rand, float bonus, int tier) {
        List<ItemStack> out = new ArrayList<>();
        for (Drop d : drops) {
            if (tier < d.minTier) continue;
            float c = d.chanceAt(tier) * bonus;
            while (c >= 1f) { // chances over 100% give guaranteed extra items
                give(d, rand, out);
                c -= 1f;
            }
            if (rand.nextFloat() < c) give(d, rand, out);
        }
        return out;
    }

    private static void give(Drop d, Random rand, List<ItemStack> out) {
        if (d.loot != null) out.addAll(ChestLoot.roll(d.loot, rand));
        else out.add(d.stack.copy());
    }
}
