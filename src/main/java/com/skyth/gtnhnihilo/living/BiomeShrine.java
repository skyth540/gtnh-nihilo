package com.skyth.gtnhnihilo.living;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.recipe.Stacks;

import gregtech.api.util.GTUtility;

/**
 * Biome Shrine rules: which blocks each biome's ring is built from, how many catalysts a ritual takes, and which chunk
 * it covers.
 * <p>
 * The ring is the edge of the 5x5 square around the shrine at the shrine's own height (16 blocks), half one of the
 * biome's two blocks and half the other, in any order. A ritual changes the shrine's own chunk only and uses up the
 * ring.
 */
public final class BiomeShrine {

    /** What the shrine holds and a ritual uses up. */
    public static final int MAX_CATALYSTS = 8;
    /** Catalysts and rings by ritual size. There is one size: the shrine's own chunk. */
    public static final int[] CATALYSTS = { MAX_CATALYSTS };
    public static final int[] RINGS = { 1 };

    /** One kind of ring block: a block and a metadata mask/value (-1 = any metadata). */
    public static final class Kind {

        public final Block block;
        public final int meta, mask;

        Kind(Block block, int meta, int mask) {
            this.block = block;
            this.meta = meta;
            this.mask = mask;
        }

        public boolean matches(Block b, int m) {
            // a water source next to a change turns into flowing_water (still meta 0) while it spreads
            if (block == Blocks.water) return (b == Blocks.water || b == Blocks.flowing_water) && m == 0;
            if (b != block) return false;
            return meta < 0 || (m & mask) == meta;
        }

        /** What NEI's ritual preview lists: n of the block, or water as a fluid (n buckets' worth), not buckets. */
        public ItemStack nei(int n) {
            if (block == Blocks.water)
                return GTUtility.getFluidDisplayStack(new FluidStack(FluidRegistry.WATER, n * 1000), true);
            ItemStack s = display();
            s.stackSize = n;
            return s;
        }

        /** What the quest and the shrine's tooltips show for it. */
        public ItemStack display() {
            if (block == Blocks.water) return new ItemStack(Items.water_bucket);
            return new ItemStack(block, 1, Math.max(0, meta));
        }
    }

    private static Kind k(Block b) {
        return new Kind(b, -1, 0);
    }

    private static Kind k(Block b, int meta) {
        return new Kind(b, meta, 3); // logs and leaves keep the wood type in the low two bits
    }

    private static Kind kExact(Block b, int meta) {
        return new Kind(b, meta, 15);
    }

    private static final Kind[][] BY_TYPE = new Kind[ItemBiomeCatalyst.NAMES.length][];

    /** The two ring kinds of a catalyst type (null if there is no such type). Call from postInit on. */
    public static Kind[] ring(int type) {
        if (!ItemBiomeCatalyst.exists(type)) return null;
        if (BY_TYPE[type] == null) BY_TYPE[type] = findRing(type);
        return BY_TYPE[type];
    }

    private static Kind[] findRing(int type) {
        Kind water = k(Blocks.water);
        return switch (type) {
            case ItemBiomeCatalyst.PLAINS -> new Kind[] { k(Blocks.grass), kExact(Blocks.tallgrass, 1) };
            case ItemBiomeCatalyst.FOREST -> new Kind[] { k(Blocks.log, 0), k(Blocks.leaves, 0) };
            case ItemBiomeCatalyst.BIRCH_FOREST -> new Kind[] { k(Blocks.log, 2), k(Blocks.leaves, 2) };
            case ItemBiomeCatalyst.ROOFED_FOREST -> new Kind[] { k(Blocks.log2, 1), k(Blocks.leaves2, 1) };
            case ItemBiomeCatalyst.TAIGA -> new Kind[] { k(Blocks.log, 1), k(Blocks.leaves, 1) };
            case ItemBiomeCatalyst.MEGA_TAIGA -> new Kind[] { kExact(Blocks.dirt, 2), k(Blocks.log, 1) };
            case ItemBiomeCatalyst.COLD_TAIGA -> new Kind[] { k(Blocks.snow), k(Blocks.leaves, 1) };
            case ItemBiomeCatalyst.ICE_PLAINS -> new Kind[] { k(Blocks.ice), k(Blocks.snow) };
            case ItemBiomeCatalyst.EXTREME_HILLS -> new Kind[] { kExact(Blocks.stone, 0), k(Blocks.gravel) };
            case ItemBiomeCatalyst.JUNGLE -> new Kind[] { k(Blocks.log, 3), k(Blocks.leaves, 3) };
            case ItemBiomeCatalyst.SWAMP -> new Kind[] { mud(), water };
            case ItemBiomeCatalyst.SAVANNA -> new Kind[] { k(Blocks.log2, 0), k(Blocks.grass) };
            case ItemBiomeCatalyst.DESERT -> new Kind[] { kExact(Blocks.sand, 0), k(Blocks.sandstone) };
            case ItemBiomeCatalyst.MESA -> new Kind[] { k(Blocks.hardened_clay), k(Blocks.stained_hardened_clay) };
            case ItemBiomeCatalyst.BEACH -> new Kind[] { kExact(Blocks.sand, 0), water };
            case ItemBiomeCatalyst.RIVER -> new Kind[] { water, k(Blocks.clay) };
            case ItemBiomeCatalyst.OCEAN -> new Kind[] { water, kExact(Blocks.sand, 0) };
            default -> throw new IllegalArgumentException("no ring for catalyst " + type);
        };
    }

    /** Biomes O' Plenty mud, or dirt without it. */
    private static Kind mud() {
        ItemStack s = Stacks.resolve("BiomesOPlenty:mud@0", 1);
        return s == null ? k(Blocks.dirt) : kExact(Block.getBlockFromItem(s.getItem()), 0);
    }

    /** Ring positions of ring {@code n} (1 = 5x5) around the shrine, as {x, y, z}. */
    public static List<int[]> ringPositions(int x, int y, int z, int n) {
        int r = n + 1;
        List<int[]> l = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++)
            if (Math.abs(dx) == r || Math.abs(dz) == r) l.add(new int[] { x + dx, y, z + dz });
        return l;
    }

    /** How many of each of the two blocks are in the ring. */
    private static int[] count(World w, List<int[]> ring, Kind[] kinds) {
        int[] have = new int[2];
        for (int[] p : ring) {
            Block b = w.getBlock(p[0], p[1], p[2]);
            int m = w.getBlockMetadata(p[0], p[1], p[2]);
            if (kinds[0].matches(b, m)) have[0]++;
            else if (kinds[1].matches(b, m)) have[1]++;
        }
        return have;
    }

    /** Whether ring {@code n} is complete for this catalyst type: half of each of the two blocks, in any order. */
    public static boolean ringComplete(World w, int x, int y, int z, int n, int type) {
        Kind[] kinds = ring(type);
        if (kinds == null) return false;
        int[] have = count(w, ringPositions(x, y, z, n), kinds);
        return have[0] == perKind(n) && have[1] == perKind(n);
    }

    /**
     * What is wrong with ring n: what it needs, then how many of each block are too many or missing and how many spots
     * are empty or hold another block. Example: "The 5x5 ring needs 8 Snow and 8 Spruce Leaves, in any order. 5 too
     * many Snow. 6 more Spruce Leaves needed. 1 spot is empty or holds another block."
     */
    public static IChatComponent ringReport(World w, int x, int y, int z, int n, int type) {
        Kind[] kinds = ring(type);
        int[] have = count(w, ringPositions(x, y, z, n), kinds);
        int half = perKind(n), other = 2 * half - have[0] - have[1], side = 2 * n + 3;
        String[] names = { kinds[0].display()
            .getDisplayName(),
            kinds[1].display()
                .getDisplayName() };
        IChatComponent msg = new ChatComponentTranslation(
            "gtnhnihilo.shrine.ring",
            side + "x" + side,
            half,
            names[0],
            half,
            names[1]);
        for (int k = 0; k < 2; k++) {
            if (have[k] > half) msg.appendSibling(
                new ChatComponentTranslation("gtnhnihilo.shrine.ring_too_many", have[k] - half, names[k]));
            else if (have[k] < half) msg.appendSibling(
                new ChatComponentTranslation("gtnhnihilo.shrine.ring_too_few", half - have[k], names[k]));
        }
        if (other > 0) msg.appendSibling(
            new ChatComponentTranslation(
                other == 1 ? "gtnhnihilo.shrine.ring_other_one" : "gtnhnihilo.shrine.ring_other",
                other));
        return msg;
    }

    /** Blocks of each kind a ring needs: half the ring (8 for the 5x5). */
    public static int perKind(int n) {
        return 4 * (n + 1);
    }

    /** 0 when the catalysts and the 5x5 ring are enough for a ritual, -1 if not. */
    public static int size(World w, int x, int y, int z, int type, int catalysts) {
        return catalysts >= MAX_CATALYSTS && ringComplete(w, x, y, z, 1, type) ? 0 : -1;
    }

    private BiomeShrine() {}
}
