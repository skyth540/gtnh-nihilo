package com.skyth.gtnhnihilo.living;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;

import com.gtnewhorizon.structurelib.StructureLibAPI;
import com.gtnewhorizon.structurelib.alignment.constructable.ChannelDataAccessor;
import com.gtnewhorizon.structurelib.structure.IItemSource;

/**
 * Builds a Biome Shrine's ring with StructureLib's Hologram Projector. Right-click shows where each block goes,
 * shift-right-click places them from the player's inventory (or for free in creative), always half of each of the
 * biome's two blocks.
 */
public final class ShrineBuilder {

    /** The projector's channel for the number of rings. The NEI preview sets it; a shrine has one ring. */
    public static final String CHANNEL = "rings";
    /** The catalyst kind + 1, for a projector used on an empty shrine. */
    public static final String BIOME = "biome";

    private ShrineBuilder() {}

    /** The biome to build for: the catalysts on the shrine, else the projector's biome channel; -1 if neither. */
    private static int type(TileBiomeShrine t, ItemStack trigger) {
        if (t.catalysts != null) return t.catalysts.getItemDamage();
        if (trigger != null && ChannelDataAccessor.hasSubChannel(trigger, BIOME)) {
            int type = ChannelDataAccessor.getChannelData(trigger, BIOME) - 1;
            if (ItemBiomeCatalyst.exists(type)) return type;
        }
        return -1;
    }

    /** Hints (client), or the ring, the catalysts and a full token for free (creative). */
    public static void construct(TileBiomeShrine t, ItemStack trigger, boolean hintsOnly) {
        int type = type(t, trigger);
        if (hintsOnly) {
            hints(t, type);
            return;
        }
        topUp(t, type, null);
        if (t.token == null) t.insert(ItemTravelToken.charged());
        if (type >= 0) build(t, type, Integer.MAX_VALUE, null, null);
    }

    /** Adds a full token and the catalysts and places up to budget blocks from the source; -1 when all is done. */
    public static int survival(TileBiomeShrine t, ItemStack trigger, int budget, IItemSource source,
        EntityPlayer actor) {
        int type = type(t, trigger);
        if (type < 0) type = firstCatalyst(actor);
        int added = topUp(t, type, source);
        if (t.token == null) {
            ItemStack token = source.takeOne(ItemTravelToken::full, false);
            if (token != null) added += t.insert(token);
        }
        if (t.catalysts == null) {
            if (actor != null) actor.addChatMessage(new ChatComponentTranslation("gtnhnihilo.shrine.empty"));
            return -1;
        }
        int placed = build(t, type, budget, source, actor);
        return added > 0 ? Math.max(placed, 0) + added : placed;
    }

    /** The kind of the first catalyst in the player's inventory, or -1. */
    private static int firstCatalyst(EntityPlayer actor) {
        if (actor == null) return -1;
        for (ItemStack s : actor.inventory.mainInventory)
            if (ItemBiomeCatalyst.biome(s) != null) return s.getItemDamage();
        return -1;
    }

    /** Puts catalysts of the kind on the shrine until it has a ritual's worth. Free with no source. */
    private static int topUp(TileBiomeShrine t, int type, IItemSource source) {
        if (type < 0) return 0;
        int added = 0;
        while (t.count() < BiomeShrine.MAX_CATALYSTS) {
            ItemStack one = source == null ? new ItemStack(SkyLiving.biomeCatalyst, 1, type)
                : source.takeOne(s -> ItemBiomeCatalyst.biome(s) != null && s.getItemDamage() == type, false);
            if (one == null) break;
            added += t.insert(one);
        }
        return added;
    }

    private static void hints(TileBiomeShrine t, int type) {
        World w = t.getWorldObj();
        List<int[]> ring = BiomeShrine.ringPositions(t.xCoord, t.yCoord, t.zCoord, 1);
        if (type < 0) { // no biome chosen: only the ring's shape
            for (int[] p : ring) StructureLibAPI.hintParticle(w, p[0], p[1], p[2], StructureLibAPI.getBlockHint(), 0);
            return;
        }
        BiomeShrine.Kind[] kinds = BiomeShrine.ring(type);
        int[] plan = plan(t, ring, kinds);
        for (int i = 0; i < plan.length; i++) if (plan[i] >= 0) {
            int[] p = ring.get(i);
            BiomeShrine.Kind kind = kinds[plan[i]];
            StructureLibAPI.hintParticle(w, p[0], p[1], p[2], kind.block, Math.max(0, kind.meta));
        }
    }

    /** Places the ring's missing blocks; returns how many, 0 if the source has none of them, -1 if nothing is left. */
    private static int build(TileBiomeShrine t, int type, int budget, IItemSource source, EntityPlayer actor) {
        World w = t.getWorldObj();
        List<int[]> ring = BiomeShrine.ringPositions(t.xCoord, t.yCoord, t.zCoord, 1);
        BiomeShrine.Kind[] kinds = BiomeShrine.ring(type);
        int[] plan = plan(t, ring, kinds);
        int placed = 0;
        boolean missing = false, loose = false;
        for (int i = 0; i < plan.length && placed < budget; i++) {
            int[] p = ring.get(i);
            // never breaks the player's blocks
            if (plan[i] < 0 || !w.getBlock(p[0], p[1], p[2])
                .isReplaceable(w, p[0], p[1], p[2])) continue;
            BiomeShrine.Kind kind = kinds[plan[i]];
            if (!stays(w, kind.block, p[0], p[1], p[2])) {
                loose = true;
                continue;
            }
            int meta = take(kind, source, actor);
            if (meta < 0) {
                missing = true;
                continue;
            }
            w.setBlock(p[0], p[1], p[2], kind.block, meta, 3);
            placed++;
        }
        if (placed > 0) return placed;
        if (loose) {
            if (actor != null) actor.addChatMessage(new ChatComponentTranslation("gtnhnihilo.shrine.build_ground"));
            return 0;
        }
        if (!missing) return -1;
        if (actor != null) actor.addChatMessage(new ChatComponentTranslation("gtnhnihilo.shrine.build_missing"));
        return 0;
    }

    /** False where the block would pop off (grass without soil) or fall (sand over the void) and be lost. */
    private static boolean stays(World w, Block b, int x, int y, int z) {
        return b instanceof BlockFalling ? !BlockFalling.func_149831_e(w, x, y - 1, z) : b.canBlockStay(w, x, y, z);
    }

    /**
     * Which of the two blocks (0 or 1) each spot of the ring still needs; -1 where one of them already is, or where the
     * ring has enough of both.
     * <p>
     * The plan is a checkerboard: the same block on all four corners, each side mirrored. It is flipped to agree with
     * the blocks already there; if those fit neither way, the gaps are filled by count instead.
     */
    private static int[] plan(TileBiomeShrine t, List<int[]> ring, BiomeShrine.Kind[] kinds) {
        World w = t.getWorldObj();
        int[] there = new int[ring.size()], have = new int[2], agree = new int[2];
        for (int i = 0; i < there.length; i++) {
            int[] p = ring.get(i);
            Block b = w.getBlock(p[0], p[1], p[2]);
            int m = w.getBlockMetadata(p[0], p[1], p[2]);
            there[i] = kinds[0].matches(b, m) ? 0 : kinds[1].matches(b, m) ? 1 : -1;
            if (there[i] < 0) continue;
            have[there[i]]++;
            agree[parity(p, t) ^ there[i]]++;
        }
        boolean checkerboard = agree[0] == 0 || agree[1] == 0;
        int flip = agree[1] > 0 ? 1 : 0, half = ring.size() / 2;
        int[] plan = new int[ring.size()];
        for (int i = 0; i < plan.length; i++) {
            if (there[i] >= 0) plan[i] = -1;
            else if (checkerboard) plan[i] = parity(ring.get(i), t) ^ flip;
            else {
                plan[i] = have[0] < half ? 0 : have[1] < half ? 1 : -1;
                if (plan[i] >= 0) have[plan[i]]++;
            }
        }
        return plan;
    }

    private static int parity(int[] p, TileBiomeShrine t) {
        return (p[0] - t.xCoord + p[2] - t.zCoord) & 1;
    }

    /** Takes one of the block from the source; the meta to place, or -1 if none. Free with no source. */
    private static int take(BiomeShrine.Kind kind, IItemSource source, EntityPlayer actor) {
        // the meta the block's item places, so leaves come out as player-placed ones that never decay
        if (source == null) return kind.block == Blocks.water ? 0
            : Item.getItemFromBlock(kind.block)
                .getMetadata(Math.max(0, kind.meta));
        if (kind.block == Blocks.water) {
            if (!source.takeOne(new ItemStack(Items.water_bucket), false)) return -1;
            ItemStack empty = new ItemStack(Items.bucket);
            if (actor != null && !actor.inventory.addItemStackToInventory(empty)) actor.worldObj
                .spawnEntityInWorld(new EntityItem(actor.worldObj, actor.posX, actor.posY, actor.posZ, empty));
            return 0;
        }
        ItemStack got = source.takeOne(
            s -> s != null && s.getItem() instanceof ItemBlock ib
                && ib.field_150939_a == kind.block
                && (kind.meta < 0 || s.getItemDamage() == kind.meta),
            false);
        return got == null ? -1
            : got.getItem()
                .getMetadata(got.getItemDamage());
    }
}
