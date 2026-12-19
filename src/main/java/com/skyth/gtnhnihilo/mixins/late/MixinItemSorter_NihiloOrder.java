package com.skyth.gtnhnihilo.mixins.late;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * NEI sorts a mod's items by item id, which each world assigns in its own order. This mod's items get a fixed order
 * instead, sluices first with the meshes right after them. Other mods' items are not touched.
 */
@Mixin(targets = "codechicken.nei.ItemSorter", remap = false)
public abstract class MixinItemSorter_NihiloOrder {

    private static final String[] gtnhnihilo$ORDER = { "sluice", "sluice_steel", "sluice_aluminium", "sluice_stainless",
        "sluice_titanium", "sluice_tungstensteel", "mesh", "crushed", "dust", "rubble", "twilight_gravel", "cobble_gen",
        "barrel", "crucible", "reclamation_bone_meal", "biome_catalyst", "biome_shrine", "node_seed", "travel_token",
        "dungeon_beacon", "fluid_bucket" };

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
        int ra = gtnhnihilo$rank(a), rb = gtnhnihilo$rank(b);
        if (ra >= 0 && rb >= 0 && ra != rb) cir.setReturnValue(Integer.compare(ra, rb));
        // the Peltier machines are GT machines, sorted by id: show them MV, HV, EV, then the Array
        int pa = gtnhnihilo$peltier(a), pb = gtnhnihilo$peltier(b);
        if (pa >= 0 && pb >= 0 && pa != pb) cir.setReturnValue(Integer.compare(pa, pb));
    }

    private static int gtnhnihilo$peltier(ItemStack s) {
        if (s == null || s.getItem() == null
            || net.minecraft.block.Block.getBlockFromItem(s.getItem()) != gregtech.api.GregTechAPI.sBlockMachines)
            return -1;
        int m = s.getItemDamage();
        if (m == com.skyth.gtnhnihilo.peltier.SkyPeltier.ID_GENERATOR_MV) return 0;
        if (m == com.skyth.gtnhnihilo.peltier.SkyPeltier.ID_GENERATOR) return 1;
        if (m == com.skyth.gtnhnihilo.peltier.SkyPeltier.ID_GENERATOR_EV) return 2;
        if (m == com.skyth.gtnhnihilo.peltier.SkyPeltier.ID_ARRAY) return 3;
        return -1;
    }
}
