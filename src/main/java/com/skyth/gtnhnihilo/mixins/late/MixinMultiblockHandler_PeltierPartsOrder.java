package com.skyth.gtnhnihilo.mixins.late;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.skyth.gtnhnihilo.client.PeltierCalculator;
import com.skyth.gtnhnihilo.peltier.MTEPeltierArray;
import com.skyth.gtnhnihilo.peltier.SkyPeltier;

import blockrenderer6343.integration.nei.MultiblockHandler;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.RecipeCatalysts;
import gregtech.api.GregTechAPI;
import gtPlusPlus.core.block.ModBlocks;

/**
 * The Dimensional Peltier Array's parts list beside its NEI structure page keeps one order, so the coils don't jump
 * to another row when the coil slider changes.
 */
@Mixin(value = MultiblockHandler.class, remap = false)
public abstract class MixinMultiblockHandler_PeltierPartsOrder {

    @Inject(method = "resetPositionedIngredients(Ljava/util/List;)V", at = @At("HEAD"))
    private void gtnhnihilo$partsOrder(List<ItemStack> parts, CallbackInfo ci) {
        if (!gtnhnihilo$isPeltierArray(parts)) return;
        try {
            parts.sort(Comparator.comparingInt(MixinMultiblockHandler_PeltierPartsOrder::gtnhnihilo$rank));
        } catch (UnsupportedOperationException ignored) {} // a fixed list stays as it is
    }

    /** The core's slot in the parts list holds every core, and the page steps through them. */
    @Inject(method = "resetPositionedIngredients(Ljava/util/List;)V", at = @At("TAIL"))
    private void gtnhnihilo$allCores(List<ItemStack> parts, CallbackInfo ci) {
        PeltierCalculator.coreSlot = null;
        if (!gtnhnihilo$isPeltierArray(parts)) return;
        List<ItemStack> cores = MTEPeltierArray.coreStacks();
        List<PositionedStack> shown = RecipeCatalysts
            .getRecipeCatalysts(((MultiblockHandler) (Object) this).getOverlayIdentifier());
        for (int i = 0; i < shown.size(); i++) {
            PositionedStack p = shown.get(i);
            if (p == null || p.item == null || !gtnhnihilo$isCore(p.item, cores)) continue;
            for (ItemStack c : cores) c.stackSize = p.item.stackSize;
            PositionedStack cycling = new PositionedStack(new ArrayList<>(cores), p.relx, p.rely, false);
            try {
                shown.set(i, cycling);
                PeltierCalculator.coreSlot = cycling;
            } catch (UnsupportedOperationException ignored) {} // a fixed list keeps showing one core
            return;
        }
    }

    private static boolean gtnhnihilo$isPeltierArray(List<ItemStack> parts) {
        if (parts == null) return false;
        for (ItemStack s : parts) if (s != null && gtnhnihilo$block(s) == SkyPeltier.housing) return true;
        return false;
    }

    private static boolean gtnhnihilo$isCore(ItemStack s, List<ItemStack> cores) {
        for (ItemStack c : cores) if (c.getItem() == s.getItem() && c.getItemDamage() == s.getItemDamage()) return true;
        return false;
    }

    private static Block gtnhnihilo$block(ItemStack s) {
        return Block.getBlockFromItem(s.getItem());
    }

    /** Controller, housing, insulation, coils, interfaces, solenoids, core, then the rest. */
    private static int gtnhnihilo$rank(ItemStack s) {
        if (s == null) return 9;
        Block b = gtnhnihilo$block(s);
        if (b == GregTechAPI.sBlockMachines) return s.getItemDamage() == SkyPeltier.ID_ARRAY ? 0 : 8;
        if (b == SkyPeltier.housing) return 1;
        if (b == ModBlocks.blockSpecialMultiCasings) return 2;
        if (b == GregTechAPI.sBlockCasings5) return 3;
        if (b == SkyPeltier.junction) return 4;
        if (b == GregTechAPI.sSolenoidCoilCasings) return 5;
        return 6;
    }
}
