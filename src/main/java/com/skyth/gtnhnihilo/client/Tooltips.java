package com.skyth.gtnhnihilo.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

import com.skyth.gtnhnihilo.content.SkyContent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Tooltips in GTNH's style (grey text, aqua for things) for the mod's blocks that have something NEI doesn't show.
 */
public class Tooltips {

    private static final String G = EnumChatFormatting.GRAY.toString(), A = EnumChatFormatting.AQUA.toString(),
        D = EnumChatFormatting.DARK_GRAY.toString();

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent e) {
        ItemStack s = e.itemStack;
        if (s == null || s.getItem() == null) return;
        List<String> tt = e.toolTip;
        String loot = com.skyth.gtnhnihilo.recipe.ChestLoot.category(s);
        if (loot != null) { // NEI's stand-in for one chest loot roll of a rubble pool
            lootTooltip(loot, tt);
            return;
        }
        Block b = Block.getBlockFromItem(s.getItem());
        if (b != null && b == SkyContent.cobbleGen) {
            tt.add(G + tr("gtnhnihilo.tt.cobble_gen", A, G));
        } else if (b != null && b == SkyContent.twilightGravel) {
            tt.add(G + tr("gtnhnihilo.tt.twilight_gravel"));
        } else if (b != null && b == SkyContent.barrel) {
            barrel(s.getItemDamage() == 1, tt);
        } else if (b != null && b == SkyContent.crucible) {
            crucible(s.getItemDamage(), tt);
        } else if (b != null && b == com.skyth.gtnhnihilo.living.SkyLiving.shrine) {
            shrine(tt);
        }
    }

    private static final String GO = EnumChatFormatting.GOLD.toString(), GR = EnumChatFormatting.GREEN.toString();

    private static String litres(int l) {
        return A + String.format("%,d", l) + G;
    }

    /** Wooden Barrel (TileBarrel): rain, compost, mixes; Stone Barrel: hot fluids and stone generation. */
    private static void barrel(boolean stone, List<String> tt) {
        int cap = com.skyth.gtnhnihilo.content.TileBarrel.CAPACITY;
        if (stone) {
            tt.add(G + tr("gtnhnihilo.tt.barrel.stone_holds", litres(cap)));
            if (com.skyth.gtnhnihilo.Config.stoneGeneration) tt.add(G + tr("gtnhnihilo.tt.barrel.stone_gen"));
        } else {
            tt.add(G + tr("gtnhnihilo.tt.barrel.holds", litres(cap)));
            tt.add(G + tr("gtnhnihilo.tt.barrel.rain", litres(20)));
            tt.add(
                G + tr(
                    "gtnhnihilo.tt.barrel.compost",
                    GR + com.skyth.gtnhnihilo.recipe.BarrelRegistry.COMPOST_TICKS / 20 + " s" + G));
        }
        tt.add(G + tr("gtnhnihilo.tt.barrel.mix"));
        tt.add(G + tr("gtnhnihilo.tt.barrel.hoppers"));
    }

    /** Crucibles (TileCrucible, CrucibleRegistry): meta 0 wooden, 1 fired, 2 unfired. */
    private static void crucible(int meta, List<String> tt) {
        if (meta == com.skyth.gtnhnihilo.content.BlockCrucible.UNFIRED) {
            tt.add(G + tr("gtnhnihilo.tt.crucible.unfired"));
            return;
        }
        int cap = com.skyth.gtnhnihilo.content.TileCrucible.CAPACITY;
        if (meta == 1) {
            tt.add(G + tr("gtnhnihilo.tt.crucible.fired", litres(cap)));
            tt.add(
                G + tr(
                    "gtnhnihilo.tt.crucible.torch",
                    GR + com.skyth.gtnhnihilo.recipe.CrucibleRegistry.TORCH_TICKS / 1200 + " min" + G,
                    litres(com.skyth.gtnhnihilo.recipe.CrucibleRegistry.TORCH_BUDGET)));
            tt.add(
                G + tr(
                    "gtnhnihilo.tt.crucible.fire",
                    GR + com.skyth.gtnhnihilo.recipe.CrucibleRegistry.FIRE_TICKS / 1200 + " min" + G,
                    litres(com.skyth.gtnhnihilo.recipe.CrucibleRegistry.FIRE_BUDGET)));
        } else {
            tt.add(G + tr("gtnhnihilo.tt.crucible.wood", litres(cap)));
            tt.add(G + tr("gtnhnihilo.tt.crucible.wood_rate", litres(40)));
        }
        tt.add(G + tr("gtnhnihilo.tt.crucible.use"));
    }

    /** Biome Shrine (TileBiomeShrine, BiomeShrine): catalysts on it, a ring around it, a wand; Overworld only. */
    private static void shrine(List<String> tt) {
        int[] n = com.skyth.gtnhnihilo.living.BiomeShrine.CATALYSTS;
        tt.add(G + tr("gtnhnihilo.tt.shrine.use"));
        tt.add(G + tr("gtnhnihilo.tt.shrine.take"));
        tt.add(G + tr("gtnhnihilo.tt.shrine.size1", GO + n[0] + G));
        tt.add(G + tr("gtnhnihilo.tt.shrine.ring"));
        tt.add(G + tr("gtnhnihilo.tt.shrine.used"));
        if (com.skyth.gtnhnihilo.Config.shrineChangeDays > 0)
            tt.add(G + tr("gtnhnihilo.tt.shrine.wears", GO + com.skyth.gtnhnihilo.Config.shrineChangeDays + G));
        tt.add(G + tr("gtnhnihilo.tt.shrine.where"));
    }

    /** "Chest loot: Dungeon Chest", what one roll is, and a few of the table's items as it stands now. */
    private static void lootTooltip(String category, List<String> tt) {
        String name = com.skyth.gtnhnihilo.recipe.ChestLoot.tableName(category);
        if (!tt.isEmpty()) tt.set(0, tr("gtnhnihilo.loot.name", name));
        tt.add(G + tr("gtnhnihilo.tt.loot", A + name + G));
        net.minecraft.util.WeightedRandomChestContent[] items = com.skyth.gtnhnihilo.recipe.ChestLoot
            .entries(category, new java.util.Random(category.hashCode()));
        List<String> names = new ArrayList<>();
        int total = 0;
        for (net.minecraft.util.WeightedRandomChestContent c : items) {
            if (c.theItemId == null || com.skyth.gtnhnihilo.recipe.ChestLoot.blacklisted(c.theItemId)) continue;
            total++;
            String n;
            try {
                n = c.theItemId.getDisplayName();
            } catch (Throwable t) {
                continue;
            }
            if (names.size() < 6 && !names.contains(n)) names.add(n);
        }
        if (total > 0) {
            tt.add(G + tr("gtnhnihilo.tt.loot_count", A + total + G));
            tt.add(D + String.join(", ", names) + (total > names.size() ? ", ..." : ""));
        }
    }

    private static String tr(String key, Object... args) {
        return StatCollector.translateToLocalFormatted(key, args);
    }
}
