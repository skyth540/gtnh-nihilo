package com.skyth.gtnhnihilo.recipe;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.skyth.gtnhnihilo.GTNHNihilo;

import gregtech.api.util.GTOreDictUnificator;

/**
 * Turns short item specs into stacks, so the drop tables stay readable data and every entry reuses an item that
 * already exists in the pack (no new items):
 * <ul>
 * <li>{@code minecraft:flint}, {@code minecraft:dye@15}: registry name, optional {@code @meta}</li>
 * <li>{@code ore:rawOreIron}, {@code ore:dustSmallSulfur}: ore dictionary name, GT-unified when GT owns it</li>
 * </ul>
 * Specs that don't resolve (mod missing, typo) are logged once and skipped, never crash.
 */
public final class Stacks {

    /** Specs already warned about; machines resolve specs on the client and the server thread. */
    private static final Set<String> MISSING = ConcurrentHashMap.newKeySet();

    private Stacks() {}

    public static ItemStack resolve(String spec, int amount) {
        ItemStack stack = resolveRaw(spec, amount);
        if (stack == null && MISSING.add(spec)) GTNHNihilo.LOG.warn("Unknown item spec '{}', skipped", spec);
        return stack;
    }

    /** True if the spec resolves (no warning when it doesn't: for fallback chains). */
    public static boolean exists(String spec) {
        return resolveRaw(spec, 1) != null;
    }

    /** One of the first spec that resolves, or null (no warning). */
    public static ItemStack first(String... specs) {
        for (String spec : specs) {
            ItemStack s = resolveRaw(spec, 1);
            if (s != null) return s;
        }
        return null;
    }

    private static ItemStack resolveRaw(String spec, int amount) {
        if (spec.startsWith("ore:")) {
            String name = spec.substring(4);
            ItemStack gt = GTOreDictUnificator.get(name, null, amount, false, false);
            if (gt != null) return gt.copy();
            List<ItemStack> ores = OreDictionary.getOres(name);
            if (ores.isEmpty()) return null;
            ItemStack s = ores.get(0)
                .copy();
            s.stackSize = amount;
            if (s.getItemDamage() == OreDictionary.WILDCARD_VALUE) s.setItemDamage(0);
            return s;
        }
        int meta = 0;
        String name = spec;
        int at = spec.indexOf('@');
        if (at >= 0) {
            name = spec.substring(0, at);
            try {
                meta = Integer.parseInt(spec.substring(at + 1));
            } catch (NumberFormatException e) {
                return null; // a typo in the config's loot blacklist
            }
        }
        Object item = Item.itemRegistry.getObject(name);
        if (item instanceof Item i) return new ItemStack(i, amount, meta);
        Object block = Block.blockRegistry.getObject(name);
        if (block instanceof Block b && b != Blocks.air) {
            Item ib = Item.getItemFromBlock(b);
            if (ib != null) return new ItemStack(ib, amount, meta);
        }
        return null;
    }

    /** Same item and meta (wildcard meta on {@code pattern} matches any). */
    public static boolean matches(ItemStack pattern, ItemStack stack) {
        if (pattern == null || stack == null || pattern.getItem() != stack.getItem()) return false;
        return pattern.getItemDamage() == OreDictionary.WILDCARD_VALUE
            || pattern.getItemDamage() == stack.getItemDamage();
    }
}
