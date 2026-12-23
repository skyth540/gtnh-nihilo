package com.skyth.gtnhnihilo.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.content.BlockCrucible;
import com.skyth.gtnhnihilo.content.RottenViscera;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.content.TileBarrel;
import com.skyth.gtnhnihilo.content.TileCrucible;
import com.skyth.gtnhnihilo.living.BiomeShrine;
import com.skyth.gtnhnihilo.living.SkyLiving;
import com.skyth.gtnhnihilo.recipe.BarrelRegistry;
import com.skyth.gtnhnihilo.recipe.ChestLoot;
import com.skyth.gtnhnihilo.recipe.CrucibleRegistry;
import com.skyth.gtnhnihilo.recipe.VisceraBoneMeal;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Tooltips in GTNH's style (grey text, aqua for things) for the mod's blocks that have something NEI doesn't show.
 */
public class Tooltips {

    private static final String G = EnumChatFormatting.GRAY.toString(), A = EnumChatFormatting.AQUA.toString(),
        D = EnumChatFormatting.DARK_GRAY.toString(), GO = EnumChatFormatting.GOLD.toString(),
        GR = EnumChatFormatting.GREEN.toString();

    /** The loot lines last worked out: a tooltip is asked for every frame, and the table's items are rolled anew. */
    private String lootShown;
    private long lootAt;
    private List<String> lootLines;

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent e) {
        ItemStack s = e.itemStack;
        if (s == null || s.getItem() == null) return;
        List<String> tt = e.toolTip;
        String loot = ChestLoot.category(s);
        if (loot != null) { // NEI's stand-in for one chest loot roll of a rubble pool
            long now = System.currentTimeMillis();
            if (!loot.equals(lootShown) || now - lootAt > 1000) {
                lootLines = lootLines(loot);
                lootShown = loot;
                lootAt = now;
            }
            if (!tt.isEmpty()) tt.set(0, tr("gtnhnihilo.loot.name", ChestLoot.tableName(loot)));
            tt.addAll(lootLines);
            return;
        }
        Block b = Block.getBlockFromItem(s.getItem());
        if (b == null) return;
        if (b == SkyContent.cobbleGen) {
            tt.add(G + tr("gtnhnihilo.tt.cobble_gen", A, G));
        } else if (b == SkyContent.twilightGravel) {
            tt.add(G + tr("gtnhnihilo.tt.twilight_gravel"));
        } else if (b == SkyContent.stringberryBush) {
            tt.add(G + tr("gtnhnihilo.tt.stringberry_bush"));
        } else if (b == VisceraBoneMeal.viscera()) {
            if (s.getItemDamage() == RottenViscera.FRESH) tt.add(G + tr("gtnhnihilo.tt.viscera"));
            else if (s.getItemDamage() == RottenViscera.ROTTEN) {
                // Chisel says on all of its blocks that mobs cannot spawn there
                String none = tr("item.chisel.nomobspawnsonthisblock.desc"),
                    more = G + tr("gtnhnihilo.tt.viscera.rotten");
                tt.removeIf(line -> line.contains(none));
                tt.add(more);
            }
        } else if (b == SkyContent.barrel) {
            barrel(s.getItemDamage() == 1, tt);
        } else if (b == SkyContent.crucible) {
            crucible(s.getItemDamage(), tt);
        } else if (b == SkyLiving.shrine) {
            shrine(tt);
        }
    }

    private static String litres(int l) {
        return A + String.format("%,d", l) + G;
    }

    /** Wooden Barrel (TileBarrel): rain, compost, mixes; Stone Barrel: hot fluids and stone generation. */
    private static void barrel(boolean stone, List<String> tt) {
        int cap = TileBarrel.CAPACITY;
        if (stone) {
            tt.add(G + tr("gtnhnihilo.tt.barrel.stone_holds", litres(cap)));
            if (Config.stoneGeneration) tt.add(G + tr("gtnhnihilo.tt.barrel.stone_gen"));
        } else {
            tt.add(G + tr("gtnhnihilo.tt.barrel.holds", litres(cap)));
            tt.add(G + tr("gtnhnihilo.tt.barrel.rain", litres(20)));
            tt.add(G + tr("gtnhnihilo.tt.barrel.compost", GR + BarrelRegistry.COMPOST_TICKS / 20 + " s" + G));
        }
        tt.add(G + tr("gtnhnihilo.tt.barrel.mix"));
        tt.add(G + tr("gtnhnihilo.tt.barrel.hoppers"));
    }

    /** Crucibles (TileCrucible, CrucibleRegistry): meta 0 wooden, 1 fired, 2 unfired. */
    private static void crucible(int meta, List<String> tt) {
        if (meta == BlockCrucible.UNFIRED) {
            tt.add(G + tr("gtnhnihilo.tt.crucible.unfired"));
            return;
        }
        int cap = TileCrucible.CAPACITY;
        if (meta == 1) {
            tt.add(G + tr("gtnhnihilo.tt.crucible.fired", litres(cap)));
            tt.add(
                G + tr(
                    "gtnhnihilo.tt.crucible.torch",
                    GR + CrucibleRegistry.TORCH_TICKS / 1200 + " min" + G,
                    litres(CrucibleRegistry.TORCH_BUDGET)));
            tt.add(
                G + tr(
                    "gtnhnihilo.tt.crucible.fire",
                    GR + CrucibleRegistry.FIRE_TICKS / 1200 + " min" + G,
                    litres(CrucibleRegistry.FIRE_BUDGET)));
        } else {
            tt.add(G + tr("gtnhnihilo.tt.crucible.wood", litres(cap)));
            tt.add(G + tr("gtnhnihilo.tt.crucible.wood_rate", litres(40)));
        }
        tt.add(G + tr("gtnhnihilo.tt.crucible.use"));
    }

    /** Biome Shrine (TileBiomeShrine, BiomeShrine): catalysts on it, a ring around it, a wand; Overworld only. */
    private static void shrine(List<String> tt) {
        int[] n = BiomeShrine.CATALYSTS;
        tt.add(G + tr("gtnhnihilo.tt.shrine.use"));
        tt.add(G + tr("gtnhnihilo.tt.shrine.take"));
        tt.add(G + tr("gtnhnihilo.tt.shrine.size1", GO + n[0] + G));
        tt.add(G + tr("gtnhnihilo.tt.shrine.ring"));
        tt.add(G + tr("gtnhnihilo.tt.shrine.used"));
        if (Config.shrineChangeDays > 0) tt.add(G + tr("gtnhnihilo.tt.shrine.wears", GO + Config.shrineChangeDays + G));
        tt.add(G + tr("gtnhnihilo.tt.shrine.where"));
    }

    /** What one roll is, and a few of the table's items as it stands now. */
    private static List<String> lootLines(String category) {
        List<String> tt = new ArrayList<>(), names = new ArrayList<>();
        tt.add(G + tr("gtnhnihilo.tt.loot", A + ChestLoot.tableName(category) + G));
        int total = 0;
        for (WeightedRandomChestContent c : ChestLoot.entries(category, new Random(category.hashCode()))) {
            if (c.theItemId == null || ChestLoot.blacklisted(c.theItemId)) continue;
            total++;
            if (names.size() == 6) continue;
            try {
                String n = c.theItemId.getDisplayName();
                if (!names.contains(n)) names.add(n);
            } catch (RuntimeException e) {} // another mod's item that can't name itself is only counted
        }
        if (total > 0) {
            tt.add(G + tr("gtnhnihilo.tt.loot_count", A + total + G));
            tt.add(D + String.join(", ", names) + (total > names.size() ? ", ..." : ""));
        }
        return tt;
    }

    private static String tr(String key, Object... args) {
        return StatCollector.translateToLocalFormatted(key, args);
    }
}
