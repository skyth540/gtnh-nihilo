package com.skyth.gtnhnihilo.mixins.late;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.skyth.gtnhnihilo.peltier.SkyPeltier;

import codechicken.nei.ItemSorter;
import gregtech.api.GregTechAPI;

/**
 * NEI sorts a mod's items by item id, which each world assigns in its own order. This mod's items get a fixed order
 * instead, sluices first with the meshes right after them, and the Peltier machines go MV, HV, EV, Array. Other mods'
 * items are not touched.
 */
@Mixin(targets = "codechicken.nei.ItemSorter", remap = false)
public abstract class MixinItemSorter_NihiloOrder {

    private static final String[] gtnhnihilo$ORDER = { "sluice", "mesh", "crushed", "dust", "rubble", "twilight_gravel",
        "cobble_gen", "barrel", "crucible", "reclamation_bone_meal", "stringberry_bush", "stringberry",
        "biome_catalyst", "biome_shrine", "node_seed", "travel_token", "dungeon_beacon", "fluid_bucket" };
    private static final int[] gtnhnihilo$PELTIER = { SkyPeltier.ID_GENERATOR_MV, SkyPeltier.ID_GENERATOR,
        SkyPeltier.ID_GENERATOR_EV, SkyPeltier.ID_ARRAY };

    /** Rank of each of this mod's items; -1 for other mods' items. */
    private static final Map<Item, Integer> gtnhnihilo$rank = new ConcurrentHashMap<>();

    private static int gtnhnihilo$rank(ItemStack s) {
        if (s == null || s.getItem() == null) return -1;
        return gtnhnihilo$rank.computeIfAbsent(s.getItem(), item -> {
            Object name = Item.itemRegistry.getNameForObject(item);
            if (!(name instanceof String n) || !n.startsWith("gtnhnihilo:")) return -1;
            n = n.substring("gtnhnihilo:".length());
            for (int i = 0; i < gtnhnihilo$ORDER.length; i++) if (gtnhnihilo$ORDER[i].equals(n)) return i;
            return gtnhnihilo$ORDER.length; // anything not listed (fluid blocks, Peltier parts) after the rest
        });
    }

    @Inject(
        method = "compare(Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemStack;)I",
        at = @At("HEAD"),
        cancellable = true)
    private void gtnhnihilo$order(ItemStack a, ItemStack b, CallbackInfoReturnable<Integer> cir) {
        if (!gtnhnihilo$byId()) return;
        // NEI compares the whole item list with this: most pairs stop at the first test
        int ra = gtnhnihilo$rank(a), rb = ra < 0 ? -1 : gtnhnihilo$rank(b);
        if (ra < 0) {
            ra = gtnhnihilo$peltier(a);
            rb = ra < 0 ? -1 : gtnhnihilo$peltier(b);
        }
        if (rb >= 0 && ra != rb) cir.setReturnValue(Integer.compare(ra, rb));
    }

    /** Only while NEI sorts by id before name and damage: among items sorted by name an order of our own can't fit. */
    private static boolean gtnhnihilo$byId() {
        for (ItemSorter.SortEntry e : ItemSorter.list) {
            if ("id".equals(e.name)) return true;
            if ("name".equals(e.name) || "damage".equals(e.name)) return false;
        }
        return false;
    }

    private static int gtnhnihilo$peltier(ItemStack s) {
        if (s == null) return -1;
        int id = s.getItemDamage();
        for (int i = 0; i < gtnhnihilo$PELTIER.length; i++) if (gtnhnihilo$PELTIER[i] == id)
            return s.getItem() == Item.getItemFromBlock(GregTechAPI.sBlockMachines) ? i : -1;
        return -1;
    }
}
