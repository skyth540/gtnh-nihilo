package com.skyth.gtnhnihilo.living;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.skyth.gtnhnihilo.recipe.Stacks;

/**
 * Biome Shrine rules: which blocks each biome's ring is built from, how many catalysts and rings each size takes, and
 * which chunks a ritual covers.
 * <p>
 * A ring is the edge of a square around the shrine at the shrine's own height: 5x5 (16 blocks), then 7x7 (24) and 9x9
 * (32) for the bigger rituals. Each ring is half one of the biome's two blocks and half the other, in any order. The
 * ritual uses up the rings it needs.
 */
public final class BiomeShrine {

    /** Catalysts and rings per size: 1 chunk, 2x2 chunks, 3x3 chunks. */
    public static final int[] CATALYSTS = { 8, 48, 112 };
    public static final int[] RINGS = { 1, 2, 3 };
    public static final int[] SIDE = { 1, 2, 3 };
    /** Most catalysts the shrine holds (the 3x3 ritual). */
    public static final int MAX_CATALYSTS = 112;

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
            if (b != block) return false;
            if (block == Blocks.water || block == Blocks.flowing_water) return m == 0;
            return meta < 0 || (m & mask) == meta;
        }

        /** What NEI and the quest show for it. */
        public ItemStack display() {
            if (block == Blocks.water || block == Blocks.flowing_water)
                return new ItemStack(net.minecraft.init.Items.water_bucket);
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

    /** The two ring kinds of each catalyst type (null for a retired type). */
    public static Kind[] ring(int type) {
        Block mud = mud();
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
            case ItemBiomeCatalyst.SWAMP -> new Kind[] { mud != null ? kExact(mud, 0) : k(Blocks.dirt), water };
            case ItemBiomeCatalyst.SAVANNA -> new Kind[] { k(Blocks.log2, 0), k(Blocks.grass) };
            case ItemBiomeCatalyst.DESERT -> new Kind[] { kExact(Blocks.sand, 0), k(Blocks.sandstone) };
            case ItemBiomeCatalyst.MESA -> new Kind[] { k(Blocks.hardened_clay), k(Blocks.stained_hardened_clay) };
            case ItemBiomeCatalyst.BEACH -> new Kind[] { kExact(Blocks.sand, 0), water };
            case ItemBiomeCatalyst.RIVER -> new Kind[] { water, k(Blocks.clay) };
            case ItemBiomeCatalyst.OCEAN -> new Kind[] { water, kExact(Blocks.sand, 0) };
            default -> null;
        };
    }

    private static Block mud() {
        ItemStack s = Stacks.resolve("BiomesOPlenty:mud@0", 1);
        return s == null ? null : Block.getBlockFromItem(s.getItem());
    }

    /** Ring positions of ring {@code n} (1 = 5x5) around the shrine, as {x, y, z}. */
    public static List<int[]> ringPositions(int x, int y, int z, int n) {
        int r = n + 1;
        List<int[]> l = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++)
            if (Math.abs(dx) == r || Math.abs(dz) == r) l.add(new int[] { x + dx, y, z + dz });
        return l;
    }

    /** Whether ring {@code n} is complete for this catalyst type: half of each of the two blocks, in any order. */
    public static boolean ringComplete(World w, int x, int y, int z, int n, int type) {
        Kind[] kinds = ring(type);
        if (kinds == null) return false;
        List<int[]> ps = ringPositions(x, y, z, n);
        int a = 0, b = 0;
        for (int[] p : ps) {
            Block bl = w.getBlock(p[0], p[1], p[2]);
            int m = w.getBlockMetadata(p[0], p[1], p[2]);
            if (kinds[0].matches(bl, m)) a++;
            else if (kinds[1].matches(bl, m)) b++;
            else return false;
        }
        return a == ps.size() / 2 && b == ps.size() / 2;
    }

    /**
     * What is wrong with ring n: what it needs, then how many of each block are too many or missing and how many spots
     * are empty or hold another block. Example: "The 5x5 ring needs 8 Snow and 8 Spruce Leaves, in any order. 5 too
     * many Snow. 6 more Spruce Leaves needed. 1 spot is empty or holds another block."
     */
    public static net.minecraft.util.IChatComponent ringReport(World w, int x, int y, int z, int n, int type) {
        Kind[] kinds = ring(type);
        List<int[]> ps = ringPositions(x, y, z, n);
        int[] have = new int[2];
        int other = 0;
        for (int[] p : ps) {
            Block bl = w.getBlock(p[0], p[1], p[2]);
            int m = w.getBlockMetadata(p[0], p[1], p[2]);
            if (kinds[0].matches(bl, m)) have[0]++;
            else if (kinds[1].matches(bl, m)) have[1]++;
            else other++;
        }
        int half = ps.size() / 2, side = 2 * n + 1 + 2;
        String[] names = { kinds[0].display()
            .getDisplayName(),
            kinds[1].display()
                .getDisplayName() };
        net.minecraft.util.IChatComponent msg = new net.minecraft.util.ChatComponentTranslation(
            "gtnhnihilo.shrine.ring",
            side + "x" + side,
            half,
            names[0],
            half,
            names[1]);
        for (int k = 0; k < 2; k++) {
            if (have[k] > half) msg.appendSibling(
                new net.minecraft.util.ChatComponentTranslation(
                    "gtnhnihilo.shrine.ring_too_many",
                    have[k] - half,
                    names[k]));
            else if (have[k] < half) msg.appendSibling(
                new net.minecraft.util.ChatComponentTranslation(
                    "gtnhnihilo.shrine.ring_too_few",
                    half - have[k],
                    names[k]));
        }
        if (other > 0) msg.appendSibling(
            new net.minecraft.util.ChatComponentTranslation(
                other == 1 ? "gtnhnihilo.shrine.ring_other_one" : "gtnhnihilo.shrine.ring_other",
                other));
        return msg;
    }

    /** Blocks of each kind a ring needs: half the ring (8, 12, 16). */
    public static int perKind(int n) {
        return ringPositions(0, 0, 0, n).size() / 2;
    }

    /**
     * The biggest ritual these catalysts and rings allow: 0 = one chunk, 1 = 2x2, 2 = 3x3; -1 if not even the 5x5 ring
     * is complete.
     */
    public static int size(World w, int x, int y, int z, int type, int catalysts) {
        int size = -1;
        for (int s = 0; s < 3; s++) {
            if (catalysts < CATALYSTS[s] || !ringComplete(w, x, y, z, RINGS[s], type)) break;
            size = s;
        }
        return size;
    }

    /** Chunks a ritual of this size covers: the shrine's chunk, toward the shrine's side of it for 2x2. */
    public static List<int[]> chunks(int x, int z, int size) {
        int cx = x >> 4, cz = z >> 4;
        List<int[]> l = new ArrayList<>();
        if (size == 0) l.add(new int[] { cx, cz });
        else if (size == 1) {
            int ox = (x & 15) < 8 ? -1 : 0, oz = (z & 15) < 8 ? -1 : 0;
            for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) l.add(new int[] { cx + ox + i, cz + oz + j });
        } else for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) l.add(new int[] { cx + i, cz + j });
        return l;
    }

    /** The biome's colour (the catalyst's tint), as 0xRRGGBB. */
    public static int color(int type) {
        return ItemBiomeCatalyst.color(type);
    }

    private BiomeShrine() {}
}
