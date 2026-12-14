package com.skyth.gtnhnihilo.recipe;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.util.WeightedRandom;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraftforge.common.ChestGenHooks;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.voidmine.VoidTables;

/**
 * Structure chest loot for the rubble pools: one roll is one item from Forge's chest table
 * ({@link ChestGenHooks}), the same table a dungeon, mineshaft, temple, village or stronghold chest fills from, so
 * every mod's additions come through and stay up to date. Rolled live, never copied: a table changed by a mod or a
 * script is what the sluice finds.
 * <p>
 * Never: an item on the blacklist ({@link Config#rubbleLootBlacklist}: things that would skip a GTNH tier this
 * early), and never an ore block (the sluice's rule: it becomes GT's Raw Ore).
 */
public final class ChestLoot {

    /** NBT key on the NEI display stack (a vanilla chest) naming the table it stands for. */
    public static final String TAG = "gtnhnihiloLoot";

    /** Tries before a roll gives up on a table that only has blacklisted items. */
    private static final int TRIES = 8;

    /**
     * Always left out: GT's Zero Point Module (jungle temples), a charged ZPM-tier battery that would skip GTNH's
     * whole power ladder if washed up again and again. Everything else in GTNH 2.9.2's tables (logged by the self-test)
     * is what a normal world's chests give in the Stone and Steam Ages anyway, at a far lower rate here.
     */
    private static final String[] BUILT_IN_BLACKLIST = { "gregtech:gt.metaitem.01@32598" };

    private static final List<ItemStack> blacklist = new ArrayList<>();
    private static Method generate;
    private static boolean generateLooked;

    private ChestLoot() {}

    /** The blacklist from the config (item specs, see {@link Stacks}); call once in postInit. */
    public static void init() {
        blacklist.clear();
        List<String> specs = new ArrayList<>(java.util.Arrays.asList(BUILT_IN_BLACKLIST));
        specs.addAll(java.util.Arrays.asList(Config.rubbleLootBlacklist));
        for (String spec : specs) {
            String s = spec.trim();
            if (s.isEmpty()) continue;
            ItemStack st = Stacks.resolve(s.indexOf('@') < 0 && !s.startsWith("ore:") ? s + "@32767" : s, 1);
            if (st != null) blacklist.add(st);
        }
        GTNHNihilo.LOG.info("Rubble loot: {} blacklisted items", blacklist.size());
    }

    public static boolean blacklisted(ItemStack s) {
        if (s == null || s.getItem() == null) return true;
        for (ItemStack b : blacklist) if (Stacks.matches(b, s)) return true;
        return false;
    }

    /**
     * The NEI stand-in for one roll of a table: a chest named after it. {@link com.skyth.gtnhnihilo.client.Tooltips}
     * names it in the reader's language and lists what the table holds.
     */
    public static ItemStack display(String category) {
        ItemStack s = new ItemStack(Blocks.chest);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString(TAG, category);
        NBTTagCompound disp = new NBTTagCompound();
        disp.setString("Name", StatCollector.translateToLocalFormatted("gtnhnihilo.loot.name", tableName(category)));
        tag.setTag("display", disp);
        s.setTagCompound(tag);
        return s;
    }

    /** The table a display stack stands for, or null. */
    public static String category(ItemStack s) {
        return s != null && s.hasTagCompound()
            && s.getTagCompound()
                .hasKey(TAG) ? s.getTagCompound()
                    .getString(TAG) : null;
    }

    public static String tableName(String category) {
        String key = "gtnhnihilo.loot." + category;
        return StatCollector.canTranslate(key) ? StatCollector.translateToLocal(key) : category;
    }

    /** The table's entries as they stand now (enchanted books etc. already given their random form). */
    public static WeightedRandomChestContent[] entries(String category, Random rand) {
        try {
            return ChestGenHooks.getInfo(category)
                .getItems(rand);
        } catch (Throwable t) {
            return new WeightedRandomChestContent[0];
        }
    }

    /** One roll of the table: the stacks a chest would get from one pick (usually one), or an empty list. */
    public static List<ItemStack> roll(String category, Random rand) {
        WeightedRandomChestContent[] items = entries(category, rand);
        if (items.length == 0) return Collections.emptyList();
        for (int i = 0; i < TRIES; i++) {
            WeightedRandomChestContent c = (WeightedRandomChestContent) WeightedRandom.getRandomItem(rand, items);
            if (c == null) continue;
            List<ItemStack> out = new ArrayList<>();
            for (ItemStack s : generate(c, rand)) {
                if (s == null || s.getItem() == null || s.stackSize <= 0 || blacklisted(s)) continue;
                if (SieveRegistry.isOreBlock(s)) { // the sluice gives Raw Ore, never ore blocks
                    ItemStack raw = VoidTables.rawOre(s);
                    if (raw != null) {
                        raw = raw.copy();
                        raw.stackSize = s.stackSize;
                        s = raw;
                    }
                }
                out.add(s);
            }
            if (!out.isEmpty()) return out;
        }
        return Collections.emptyList();
    }

    /** Forge's per-entry hook (enchanted books, mods' own random items), or the plain stack size roll. */
    private static ItemStack[] generate(WeightedRandomChestContent c, Random rand) {
        if (!generateLooked) {
            generateLooked = true;
            try {
                generate = WeightedRandomChestContent.class
                    .getDeclaredMethod("generateChestContent", Random.class, net.minecraft.inventory.IInventory.class);
                generate.setAccessible(true);
            } catch (Throwable t) {
                GTNHNihilo.LOG.warn("Rubble loot: no generateChestContent hook, plain stacks only", t);
            }
        }
        if (generate != null) try {
            ItemStack[] r = (ItemStack[]) generate.invoke(c, rand, new InventoryBasic("loot", false, 27));
            if (r != null) return r;
        } catch (Throwable t) {
            // a mod's entry that needs a real chest: fall back to the plain roll
        }
        return ChestGenHooks
            .generateStacks(rand, c.theItemId, c.theMinimumChanceToGenerateItem, c.theMaximumChanceToGenerateItem);
    }
}
