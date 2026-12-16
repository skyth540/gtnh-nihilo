package com.skyth.gtnhnihilo.living;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;

import com.gtnewhorizon.structurelib.StructureLibAPI;
import com.gtnewhorizon.structurelib.alignment.constructable.ChannelDataAccessor;
import com.gtnewhorizon.structurelib.structure.IItemSource;

/**
 * Builds a Biome Shrine's rings with StructureLib's Hologram Projector. Right-click shows where each block goes,
 * shift-right-click places them from the player's inventory (or for free in creative), always keeping half of each of
 * the biome's two blocks per ring. The number of rings is the projector's "rings" channel (set with the P button in
 * the NEI preview), else the projector's stack size, else as many as the catalysts on the shrine allow.
 */
public final class ShrineBuilder {

    public static final String CHANNEL = "rings";
    /** The catalyst kind + 1, for a projector used on an empty shrine. */
    public static final String BIOME = "biome";

    /** The biome to build for: the catalysts on the shrine, else the projector's biome channel; -1 if neither. */
    public static int type(TileBiomeShrine t, ItemStack trigger) {
        if (t.catalysts != null) return t.catalysts.getItemDamage();
        if (trigger != null && ChannelDataAccessor.hasSubChannel(trigger, BIOME)) {
            int b = ChannelDataAccessor.getChannelData(trigger, BIOME) - 1;
            if (b >= 0 && BiomeShrine.ring(b) != null) return b;
        }
        return -1;
    }

    private ShrineBuilder() {}

    public static int rings(TileBiomeShrine t, ItemStack trigger) {
        int n = 0;
        if (trigger != null && ChannelDataAccessor.hasSubChannel(trigger, CHANNEL))
            n = ChannelDataAccessor.getChannelData(trigger, CHANNEL);
        if (n <= 0 && trigger != null && trigger.stackSize > 1) n = trigger.stackSize;
        if (n <= 0) {
            n = 1;
            for (int i = 0; i < BiomeShrine.CATALYSTS.length; i++)
                if (t.count() >= BiomeShrine.CATALYSTS[i]) n = BiomeShrine.RINGS[i];
        }
        return Math.max(1, Math.min(BiomeShrine.RINGS[BiomeShrine.RINGS.length - 1], n));
    }

    /** Hints (client) or places for free (creative). */
    public static void construct(TileBiomeShrine t, ItemStack trigger, boolean hintsOnly) {
        if (!hintsOnly) { // creative: free, a full token too
            topUp(t, rings(t, trigger), type(t, trigger), null, null);
            if (t.token == null) t.insert(ItemTravelToken.charged());
        }
        build(t, trigger, hintsOnly, Integer.MAX_VALUE, null, null);
    }

    /** Adds a full token and the catalysts and places up to budget blocks from the source; -1 when all is done. */
    public static int survival(TileBiomeShrine t, ItemStack trigger, int budget, IItemSource source,
        EntityPlayer actor) {
        int added = topUp(t, rings(t, trigger), type(t, trigger), source, actor);
        // a full Token of Travel from the inventory, if the shrine has none
        if (t.token == null && source != null) {
            ItemStack tok = source.takeOne(ItemTravelToken::full, false);
            if (tok != null) added += t.insert(tok);
        }
        if (t.catalysts == null) {
            if (actor != null) actor.addChatMessage(new ChatComponentTranslation("gtnhnihilo.shrine.empty"));
            return -1;
        }
        int placed = build(t, trigger, false, budget, source, actor);
        return added > 0 ? Math.max(placed, 0) + added : placed;
    }

    /**
     * Puts catalysts on the shrine until it has what the ring needs (8): of the kind already on it, else
     * the projector's biome channel, else the first kind in the player's inventory. Free with no source. Returns how
     * many were added.
     */
    static int topUp(TileBiomeShrine t, int rings, int type, IItemSource source, EntityPlayer actor) {
        int want = BiomeShrine.CATALYSTS[rings - 1];
        if (type < 0 && actor != null)
            for (ItemStack s : actor.inventory.mainInventory) if (s != null && s.getItem() instanceof ItemBiomeCatalyst
                && !ItemBiomeCatalyst.retired(s.getItemDamage())) {
                    type = s.getItemDamage();
                    break;
                }
        if (type < 0) return 0;
        final int ty = type;
        int added = 0;
        while (t.count() < want) {
            if (source != null && source
                .takeOne(s -> s != null && s.getItem() instanceof ItemBiomeCatalyst && s.getItemDamage() == ty, false)
                == null) break;
            if (t.insert(new ItemStack(SkyLiving.biomeCatalyst, 1, ty)) <= 0) break;
            added++;
        }
        return added;
    }

    private static int build(TileBiomeShrine t, ItemStack trigger, boolean hints, int budget, IItemSource source,
        EntityPlayer actor) {
        World w = t.getWorldObj();
        int x = t.xCoord, y = t.yCoord, z = t.zCoord;
        int rings = rings(t, trigger);
        int ty = type(t, trigger);
        BiomeShrine.Kind[] kinds = ty < 0 ? null : BiomeShrine.ring(ty);
        if (kinds == null) {
            // no catalyst and no biome on the projector: show the ring's shape only
            if (hints) for (int n = 1; n <= rings; n++) for (int[] p : BiomeShrine.ringPositions(x, y, z, n))
                StructureLibAPI.hintParticle(w, p[0], p[1], p[2], StructureLibAPI.getBlockHint(), 0);
            return -1;
        }
        int placed = 0, missing = 0;
        boolean todo = false;
        for (int n = 1; n <= rings; n++) {
            List<int[]> ps = BiomeShrine.ringPositions(x, y, z, n);
            int[] have = new int[2];
            for (int[] p : ps) for (int k = 0; k < 2; k++)
                if (kinds[k].matches(w.getBlock(p[0], p[1], p[2]), w.getBlockMetadata(p[0], p[1], p[2]))) {
                    have[k]++;
                    break;
                }
            int half = ps.size() / 2;
            // a checkerboard: the same block on all four corners, each side mirrored, half of each. It is flipped to
            // agree with blocks already there; if those don't fit either way, the gaps are filled by count instead
            int[] agree = new int[2];
            for (int[] p : ps) for (int k = 0; k < 2; k++)
                if (kinds[k].matches(w.getBlock(p[0], p[1], p[2]), w.getBlockMetadata(p[0], p[1], p[2]))) {
                    agree[(parity(p, x, z) ^ k)]++;
                    break;
                }
            int flip = agree[1] > agree[0] ? 1 : 0;
            boolean pattern = agree[1 - flip] == 0;
            for (int[] p : ps) {
                Block b = w.getBlock(p[0], p[1], p[2]);
                int m = w.getBlockMetadata(p[0], p[1], p[2]);
                if (kinds[0].matches(b, m) || kinds[1].matches(b, m)) continue;
                int k = pattern ? parity(p, x, z) ^ flip : have[0] < half ? 0 : have[1] < half ? 1 : -1;
                if (k < 0) continue; // the ring already has its 16 (a wrong block is in the way elsewhere)
                todo = true;
                if (hints) {
                    StructureLibAPI.hintParticle(w, p[0], p[1], p[2], kinds[k].block, Math.max(0, kinds[k].meta));
                    have[k]++;
                    continue;
                }
                if (!b.isReplaceable(w, p[0], p[1], p[2])) continue; // never breaks the player's blocks
                if (placed >= budget) return placed;
                int meta = take(kinds[k], source, actor, w, p);
                if (meta < 0) {
                    missing++;
                    continue;
                }
                w.setBlock(p[0], p[1], p[2], kinds[k].block, meta, 3);
                have[k]++;
                placed++;
            }
        }
        if (missing > 0 && actor != null && placed == 0)
            actor.addChatMessage(new ChatComponentTranslation("gtnhnihilo.shrine.build_missing"));
        return placed > 0 ? placed : todo && missing > 0 ? 0 : -1;
    }

    private static int parity(int[] p, int x, int z) {
        return (p[0] - x + p[2] - z) & 1;
    }

    /** Takes one of the block from the source; the meta to place, or -1 if none. Free with no source. */
    private static int take(BiomeShrine.Kind kind, IItemSource source, EntityPlayer actor, World w, int[] p) {
        if (kind.block == Blocks.water || kind.block == Blocks.flowing_water) {
            if (source != null && !source.takeOne(new ItemStack(Items.water_bucket), false)) return -1;
            if (source != null && actor != null) {
                ItemStack empty = new ItemStack(Items.bucket);
                if (!actor.inventory.addItemStackToInventory(empty))
                    w.spawnEntityInWorld(new EntityItem(w, actor.posX, actor.posY, actor.posZ, empty));
            }
            return 0;
        }
        if (source == null) return placedMeta(kind.block, Math.max(0, kind.meta));
        ItemStack got = source.takeOne(
            s -> s != null && s.getItem() instanceof ItemBlock ib
                && ib.field_150939_a == kind.block
                && (kind.meta < 0 || s.getItemDamage() == kind.meta),
            false);
        if (got == null) return -1;
        return got.getItem()
            .getMetadata(got.getItemDamage());
    }

    /** The meta the block's item places, so leaves come out as player-placed ones that never decay. */
    private static int placedMeta(Block block, int damage) {
        net.minecraft.item.Item item = net.minecraft.item.Item.getItemFromBlock(block);
        return item == null ? damage : item.getMetadata(damage);
    }
}
