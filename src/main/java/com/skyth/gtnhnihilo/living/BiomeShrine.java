package com.skyth.gtnhnihilo.living;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.skyth.gtnhnihilo.recipe.Stacks;

/**
 * Biome Shrine rules: which blocks each biome's ring is built from, how many catalysts a ritual takes, and which chunk
 * it covers.
 * <p>
 * The ring is the edge of the 5x5 square around the shrine at the shrine's own height (16 blocks), half one of the
 * biome's two blocks and half the other, in any order. A ritual changes the shrine's own chunk only and uses up the
 * ring.
 */
public final class BiomeShrine {

    /** Catalysts and rings a ritual takes. One size only: the shrine's own chunk. */
    public static final int[] CATALYSTS = { 8 };
    public static final int[] RINGS = { 1 };
    public static final int[] SIDE = { 1 };
    /** Most catalysts the shrine holds: one ritual's worth. */
    public static final int MAX_CATALYSTS = 8;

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
            if (block == Blocks.water || block == Blocks.flowing_water)
                return (b == Blocks.water || b == Blocks.flowing_water) && m == 0;
            if (b != block) return false;
            return meta < 0 || (m & mask) == meta;
        }

        /** What NEI's ritual preview lists: n of the block, or water as a fluid (n buckets' worth), not buckets. */
        public ItemStack nei(int n) {
            if (block == Blocks.water || block == Blocks.flowing_water)
                return gregtech.api.util.GTUtility.getFluidDisplayStack(
                    new net.minecraftforge.fluids.FluidStack(net.minecraftforge.fluids.FluidRegistry.WATER, n * 1000),
                    true);
            ItemStack s = display();
            s.stackSize = n;
            return s;
        }

        /** What the quest and the shrine's tooltips show for it. */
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

    /** Blocks of each kind a ring needs: half the ring (8 for the 5x5). */
    public static int perKind(int n) {
        return ringPositions(0, 0, 0, n).size() / 2;
    }

    /** 0 when the catalysts and the 5x5 ring are enough for a ritual, -1 if not. */
    public static int size(World w, int x, int y, int z, int type, int catalysts) {
        int size = -1;
        for (int s = 0; s < CATALYSTS.length; s++) {
            if (catalysts < CATALYSTS[s] || !ringComplete(w, x, y, z, RINGS[s], type)) break;
            size = s;
        }
        return size;
    }

    /** The chunk a ritual covers: the shrine's own. */
    public static List<int[]> chunks(int x, int z, int size) {
        List<int[]> l = new ArrayList<>();
        l.add(new int[] { x >> 4, z >> 4 });
        return l;
    }

    /** The biome's colour (the catalyst's tint), as 0xRRGGBB. */
    public static int color(int type) {
        return ItemBiomeCatalyst.color(type);
    }

    private BiomeShrine() {}
}
