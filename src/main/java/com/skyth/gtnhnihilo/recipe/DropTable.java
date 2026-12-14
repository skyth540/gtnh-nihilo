package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.item.ItemStack;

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

        Drop(ItemStack stack, float chance, int minTier) {
            this(stack, chance, minTier, null);
        }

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

    /** Fluid the sieve must hold for this table (null = none, e.g. pebbling). */
    public net.minecraftforge.fluids.Fluid fluid;
    /** Tier used by {@link #add} calls; set with {@link #tier(int)}. */
    private int currentTier;

    public DropTable tier(int t) {
        currentTier = t;
        return this;
    }

    public DropTable fluid(net.minecraftforge.fluids.Fluid f) {
        fluid = f;
        return this;
    }

    /** Dimension id the sluice must stand in for this table, or {@link #ANY_DIMENSION}. */
    public int dimension = ANY_DIMENSION;
    public static final int ANY_DIMENSION = Integer.MIN_VALUE;

    /** Binds the table to one dimension: there it replaces the everywhere table of the same block and fluid. */
    public DropTable dimension(int dim, String langKey) {
        dimension = dim;
        dimensionKey = langKey;
        return this;
    }

    /** Lang key of the bound dimension's name. */
    public String dimensionKey;

    public boolean dimensionBound() {
        return dimension != ANY_DIMENSION;
    }

    public int minTier() {
        int m = Integer.MAX_VALUE;
        for (Drop d : drops) m = Math.min(m, d.minTier);
        return m == Integer.MAX_VALUE ? 0 : m;
    }

    public final String id;
    private final List<ItemStack> inputs = new ArrayList<>();
    private final List<Drop> drops = new ArrayList<>();

    public DropTable(String id, ItemStack... inputs) {
        this.id = id;
        for (ItemStack in : inputs) if (in != null) this.inputs.add(in);
    }

    /** Adds a drop from an item spec (see {@link Stacks}); unknown specs are skipped. */
    public DropTable add(String spec, float chance) {
        return add(spec, 1, chance);
    }

    public DropTable add(String spec, int amount, float chance) {
        ItemStack s = Stacks.resolve(spec, amount);
        if (s != null) drops.add(new Drop(s, chance, currentTier));
        return this;
    }

    public DropTable add(ItemStack stack, float chance) {
        if (stack != null) drops.add(new Drop(stack.copy(), chance, currentTier));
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

    /** Takes out the drops the test matches; returns how many went. */
    public int removeDrops(java.util.function.Predicate<Drop> test) {
        int n = drops.size();
        drops.removeIf(test);
        return n - drops.size();
    }

    /** Replaces every drop's item (same chance and tier); returns how many changed. */
    public int mapDrops(java.util.function.UnaryOperator<ItemStack> f) {
        int n = 0;
        for (int i = 0; i < drops.size(); i++) {
            Drop d = drops.get(i);
            ItemStack s = f.apply(d.stack);
            if (s != null && s != d.stack) {
                drops.set(i, new Drop(s, d.chance, d.minTier, d.loot));
                n++;
            }
        }
        return n;
    }

    /** @param bonus extra chance multiplier (1 = normal) */
    public List<ItemStack> roll(Random rand, float bonus) {
        return roll(rand, bonus, Integer.MAX_VALUE / 2);
    }

    /** Rolls with a sieve mesh tier: drops above the tier are skipped. */
    public List<ItemStack> roll(Random rand, float bonus, int tier) {
        List<ItemStack> out = new ArrayList<>();
        for (Drop d : drops) {
            if (tier < d.minTier) continue;
            float c = (tier >= Integer.MAX_VALUE / 2 ? d.chance : d.chanceAt(tier)) * bonus;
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
