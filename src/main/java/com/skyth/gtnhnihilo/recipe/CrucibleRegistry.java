package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.oredict.OreDictionary;

import com.skyth.gtnhnihilo.content.SkyContent;

/** Wooden Crucible (leaves to water) and Fired Crucible (stone to lava). */
public final class CrucibleRegistry {

    public static final class Melt {

        public final boolean fired;
        public final ItemStack input;
        public final Fluid fluid;
        public final int amount;

        Melt(boolean fired, ItemStack input, Fluid fluid, int amount) {
            this.fired = fired;
            this.input = input;
            this.fluid = fluid;
            this.amount = amount;
        }
    }

    private static final List<Melt> MELTS = new ArrayList<>();

    private CrucibleRegistry() {}

    public static List<Melt> all() {
        return Collections.unmodifiableList(MELTS);
    }

    public static Melt find(boolean fired, ItemStack stack) {
        if (stack == null) return null;
        for (Melt m : MELTS) if (m.fired == fired && Stacks.matches(m.input, stack)) return m;
        if (!fired) { // any mod's leaves and saplings
            for (int id : OreDictionary.getOreIDs(stack)) {
                String n = OreDictionary.getOreName(id);
                if (n.equals("treeLeaves")) return new Melt(false, stack, FluidRegistry.WATER, 250);
                if (n.equals("treeSapling")) return new Melt(false, stack, FluidRegistry.WATER, 100);
            }
        }
        return null;
    }

    /**
     * Lava a torch melts before it burns out, and the ticks it takes per bucket: as long as a steel ingot in the
     * Bricked Blast Furnace (7200).
     */
    public static final int TORCH_BUDGET = 4000, TORCH_TICKS = 7200;
    /** Lava a fire melts before it goes out, and the ticks it takes per bucket (1 minute). */
    public static final int FIRE_BUDGET = 1000, FIRE_TICKS = 1200;

    /**
     * Heat under a fired crucible, as ticks per bucket of lava (0: none): a torch (slow) or fire (fast). Each only
     * lasts for so much lava ({@link #budget}), so a cobblestone generator can't turn a crucible into free lava for
     * power. Lava itself is no heat source. The wooden crucible needs no heat.
     */
    public static int heat(World world, int x, int y, int z) {
        Block b = world.getBlock(x, y, z);
        if (b == Blocks.fire) return FIRE_TICKS;
        return isTorch(b) ? TORCH_TICKS : 0;
    }

    /** How much lava the heat source under a crucible melts before it is used up (0: not a heat source). */
    public static int budget(World world, int x, int y, int z) {
        Block b = world.getBlock(x, y, z);
        if (b == Blocks.fire) return FIRE_BUDGET;
        return isTorch(b) ? TORCH_BUDGET : 0;
    }

    /** A used-up heat source: a torch burns out (breaking it gives the stick back), a fire goes out. */
    public static void burnOut(World world, int x, int y, int z) {
        Block b = world.getBlock(x, y, z);
        if (b == Blocks.fire) world.setBlockToAir(x, y, z);
        else if (isTorch(b)) {
            if (SkyContent.burntTorch != null)
                world.setBlock(x, y, z, SkyContent.burntTorch, world.getBlockMetadata(x, y, z), 3);
            else world.setBlockToAir(x, y, z);
        }
    }

    /** {@link #torchByName} of every block seen under a crucible: crucibles ask every tick. */
    private static final Map<Block, Boolean> TORCHES = new ConcurrentHashMap<>();

    /** Any mod's torch, but not a redstone torch or a burnt-out one. */
    private static boolean isTorch(Block b) {
        return b == Blocks.torch || TORCHES.computeIfAbsent(b, CrucibleRegistry::torchByName);
    }

    private static boolean torchByName(Block b) {
        if (b == Blocks.redstone_torch || b == Blocks.unlit_redstone_torch || b == SkyContent.burntTorch) return false;
        String name = String.valueOf(Block.blockRegistry.getNameForObject(b))
            .toLowerCase(Locale.ROOT);
        return name.contains("torch") && !name.contains("redstone");
    }

    public static void init() {
        MELTS.clear();
        Fluid water = FluidRegistry.WATER;
        Fluid lava = FluidRegistry.LAVA;
        MELTS.add(new Melt(false, new ItemStack(Blocks.leaves, 1, OreDictionary.WILDCARD_VALUE), water, 250));
        MELTS.add(new Melt(false, new ItemStack(Blocks.leaves2, 1, OreDictionary.WILDCARD_VALUE), water, 250));
        MELTS.add(new Melt(false, new ItemStack(Blocks.sapling, 1, OreDictionary.WILDCARD_VALUE), water, 100));
        MELTS.add(new Melt(false, new ItemStack(Blocks.cactus), water, 500));
        MELTS.add(new Melt(false, new ItemStack(Blocks.snow), water, 1000));
        MELTS.add(new Melt(false, new ItemStack(Blocks.ice), water, 1000));
        MELTS.add(new Melt(true, new ItemStack(Blocks.cobblestone), lava, 250));
        MELTS.add(new Melt(true, new ItemStack(Blocks.stone), lava, 250));
        MELTS.add(new Melt(true, new ItemStack(Blocks.gravel), lava, 200));
        MELTS.add(new Melt(true, new ItemStack(Blocks.netherrack), lava, 1000));
        MELTS.add(new Melt(true, new ItemStack(Blocks.obsidian), lava, 1000));
    }
}
