package com.skyth.gtnhnihilo.mixins.late;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.skyth.gtnhnihilo.peltier.SkyPeltier;

import blockrenderer6343.integration.nei.MultiblockHandler;

/**
 * The Dimensional Peltier Array's parts list beside its NEI structure page keeps one order, so the coils don't jump
 * to another row when the coil slider changes.
 */
@Mixin(value = MultiblockHandler.class, remap = false)
public abstract class MixinMultiblockHandler_PeltierPartsOrder {

    @Inject(method = "resetPositionedIngredients(Ljava/util/List;)V", at = @At("HEAD"))
    private void gtnhnihilo$partsOrder(List<ItemStack> parts, CallbackInfo ci) {
        if (parts == null) return;
        boolean ours = false;
        for (ItemStack s : parts) if (s != null && block(s) == SkyPeltier.housing) ours = true;
        if (!ours) return;
        try {
            parts.sort(java.util.Comparator.comparingInt(MixinMultiblockHandler_PeltierPartsOrder::rank));
        } catch (UnsupportedOperationException ignored) {}
    }

    /** The core's slot in the parts list holds every core, and the page steps through them. */
    @Inject(method = "resetPositionedIngredients(Ljava/util/List;)V", at = @At("TAIL"))
    private void gtnhnihilo$allCores(List<ItemStack> parts, CallbackInfo ci) {
        com.skyth.gtnhnihilo.client.PeltierCalculator.coreSlot = null;
        if (parts == null) return;
        boolean ours = false;
        for (ItemStack s : parts) if (s != null && block(s) == SkyPeltier.housing) ours = true;
        if (!ours) return;
        List<ItemStack> cores = com.skyth.gtnhnihilo.peltier.MTEPeltierArray.coreStacks();
        List<codechicken.nei.PositionedStack> shown = codechicken.nei.recipe.RecipeCatalysts
            .getRecipeCatalysts(((MultiblockHandler) (Object) this).getOverlayIdentifier());
        for (int i = 0; i < shown.size(); i++) {
            codechicken.nei.PositionedStack p = shown.get(i);
            if (p == null || p.item == null || !isCore(p.item, cores)) continue;
            List<ItemStack> all = new java.util.ArrayList<>();
            for (ItemStack c : cores) {
                ItemStack k = c.copy();
                k.stackSize = p.item.stackSize;
                all.add(k);
            }
            codechicken.nei.PositionedStack cycling = new codechicken.nei.PositionedStack(all, p.relx, p.rely, false);
            try {
                shown.set(i, cycling);
            } catch (UnsupportedOperationException e) {
                return;
            }
            com.skyth.gtnhnihilo.client.PeltierCalculator.coreSlot = cycling;
            return;
        }
    }

    private static boolean isCore(ItemStack s, List<ItemStack> cores) {
        for (ItemStack c : cores) if (c.getItem() == s.getItem() && c.getItemDamage() == s.getItemDamage()) return true;
        return false;
    }

    private static Block block(ItemStack s) {
        return s.getItem() == null ? null : Block.getBlockFromItem(s.getItem());
    }

    /** Controller, housing, insulation, coils, interfaces, solenoids, core, then the rest. */
    private static int rank(ItemStack s) {
        if (s == null) return 9;
        Block b = block(s);
        if (b == gregtech.api.GregTechAPI.sBlockMachines) return s.getItemDamage() == SkyPeltier.ID_ARRAY ? 0 : 8;
        if (b == SkyPeltier.housing) return 1;
        if (b == gtPlusPlus.core.block.ModBlocks.blockSpecialMultiCasings) return 2;
        if (b == gregtech.api.GregTechAPI.sBlockCasings5) return 3;
        if (b == SkyPeltier.junction) return 4;
        if (b == gregtech.api.GregTechAPI.sSolenoidCoilCasings) return 5;
        return 6;
    }
}
