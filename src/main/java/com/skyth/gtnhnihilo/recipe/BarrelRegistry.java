package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemSeeds;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.oredict.OreDictionary;

/** Wooden and Stone Barrel recipes. */
public final class BarrelRegistry {

    /** fluid in the barrel + item dropped in = output block after {@code ticks}. */
    public static final class Mix {

        public final boolean stoneOnly;
        public final Fluid fluid;
        public final int amount;
        public final ItemStack input;
        public final ItemStack output;
        public final int ticks;

        Mix(boolean stoneOnly, Fluid fluid, int amount, ItemStack input, ItemStack output, int ticks) {
            this.stoneOnly = stoneOnly;
            this.fluid = fluid;
            this.amount = amount;
            this.input = input;
            this.output = output;
            this.ticks = ticks;
        }
    }

    public static final int COMPOST_TICKS = 1200;

    private static final List<Mix> MIXES = new ArrayList<>();

    private BarrelRegistry() {}

    public static List<Mix> mixes() {
        return Collections.unmodifiableList(MIXES);
    }

    public static Mix findMix(boolean stone, Fluid fluid, int amount, ItemStack stack) {
        if (fluid == null || stack == null) return null;
        for (Mix m : MIXES) {
            if (m.stoneOnly && !stone) continue;
            if (m.fluid == fluid && amount >= m.amount && Stacks.matches(m.input, stack)) return m;
        }
        return null;
    }

    /**
     * How much compost (0..1 of a barrel) an item gives, 0 if it can't be composted. Rule-based, so every mod's
     * leaves, saplings, seeds and food work without a list.
     */
    public static float compostValue(ItemStack stack) {
        if (stack == null) return 0;
        Item item = stack.getItem();
        if (item == Items.rotten_flesh || item == Items.spider_eye
            || item == Items.wheat
            || item == Items.reeds
            || item == Items.nether_wart
            || item == Items.egg) return 0.08f;
        // GT++ Raw Human Meat (what Viscera is made from) isn't an ItemFood: 12 fill a barrel
        if (Stacks.matches(humanMeat(), stack)) return 0.084f; // 11 leave it short, the 12th fills it
        if (item instanceof ItemSeeds) return 0.08f;
        if (item instanceof ItemFood) return 0.1f;
        for (int id : OreDictionary.getOreIDs(stack)) {
            String name = OreDictionary.getOreName(id);
            if (name.equals("treeLeaves") || name.equals("treeSapling")) return 0.125f;
            if (name.startsWith("seed") || name.startsWith("crop")
                || name.startsWith("listAllfruit")
                || name.startsWith("listAllveggie")) return 0.08f;
        }
        Block block = Block.getBlockFromItem(item);
        if (block == Blocks.tallgrass || block == Blocks.vine
            || block == Blocks.waterlily
            || block == Blocks.cactus
            || block == Blocks.pumpkin
            || block == Blocks.melon_block
            || block == Blocks.red_flower
            || block == Blocks.yellow_flower
            || block == Blocks.brown_mushroom
            || block == Blocks.red_mushroom
            || block == Blocks.double_plant) return 0.1f;
        return 0;
    }

    /** Raw Human Meat: a barrel with any in it takes twice as long to turn to dirt. */
    public static boolean compostSlow(ItemStack stack) {
        return stack != null && Stacks.matches(humanMeat(), stack);
    }

    private static ItemStack humanMeat;
    private static boolean humanMeatResolved;

    private static ItemStack humanMeat() {
        if (!humanMeatResolved) {
            humanMeat = Stacks.resolve("miscutils:item.BasicMetaFood@0", 1);
            humanMeatResolved = true;
        }
        return humanMeat;
    }

    public static void init() {
        MIXES.clear();
        Fluid water = FluidRegistry.WATER;
        Fluid lava = FluidRegistry.LAVA;
        // Dust block + water -> clay block, fast: the BBF needs about a thousand clay balls.
        MIXES.add(
            new Mix(
                false,
                water,
                250,
                new ItemStack(com.skyth.gtnhnihilo.content.SkyContent.dust),
                new ItemStack(Blocks.clay),
                200));
        // Dirt + water -> Biomes O' Plenty mud (mud quests, mud bricks); no swamp needed.
        ItemStack mud = Stacks.resolve("BiomesOPlenty:mud@0", 1);
        if (mud != null) MIXES.add(new Mix(false, water, 250, new ItemStack(Blocks.dirt), mud, 200));
        Fluid milk = FluidRegistry.getFluid("milk");
        if (milk != null) MIXES.add(new Mix(false, milk, 1000, new ItemStack(Blocks.dirt), slimeBlock(), 1200));
        // Stone Barrel: lava + glowstone -> netherrack, the Steam-age stand-in for GT's Rock Breaker (glowstone
        // catalyst, LV); a dust of glowstone sets four blocks. Obsidian needs no barrel: water next to placed lava
        // makes it, as in vanilla.
        MIXES.add(
            new Mix(true, lava, 1000, new ItemStack(Items.glowstone_dust), new ItemStack(Blocks.netherrack, 1), 100));
        // Stone Barrel: lava + sand -> soul sand, the Steam-age stand-in for the Nether's soul sand.
        // GTNH's own recipes need it from the Nether (LV Mixer: sand + dirt + soulful wax from Spirit/Soul bees; IC2
        // scrap boxes, a rare drop), so a void world has no practical first block. Soul Sand Lilies multiply it later.
        MIXES.add(new Mix(true, lava, 250, new ItemStack(Blocks.sand, 1, 0), new ItemStack(Blocks.soul_sand), 200));
        // GregTech's and Chisel's worldgen stones (marble, basalt, granites, limestone) are Stone Age blocks in a
        // normal world, wanted by building quests and recipes. Lava sets them around a Stone Age catalyst, four a
        // bucket like netherrack; limestone settles out of water.
        ItemStack boneMeal = new ItemStack(Items.dye, 1, 15);
        stone(lava, boneMeal, "gregtech:gt.blockstones@0"); // marble: lime baked by lava
        stone(lava, new ItemStack(Blocks.gravel), "gregtech:gt.blockstones@8"); // basalt
        stone(lava, new ItemStack(Items.flint), "gregtech:gt.blockgranites@0"); // black granite
        stone(lava, new ItemStack(Items.clay_ball), "gregtech:gt.blockgranites@8"); // red granite
        ItemStack limestone = Stacks.resolve("chisel:limestone@0", 4);
        if (limestone != null) MIXES.add(new Mix(false, water, 1000, boneMeal, limestone, 200));
    }

    private static void stone(Fluid lava, ItemStack catalyst, String spec) {
        ItemStack out = Stacks.resolve(spec, 4);
        if (out != null) MIXES.add(new Mix(true, lava, 1000, catalyst, out, 100));
    }

    private static ItemStack slimeBlock() {
        ItemStack tc = Stacks.resolve("TConstruct:slime.gel@1", 1); // green slime block
        return tc != null ? tc : new ItemStack(Items.slime_ball, 4);
    }
}
