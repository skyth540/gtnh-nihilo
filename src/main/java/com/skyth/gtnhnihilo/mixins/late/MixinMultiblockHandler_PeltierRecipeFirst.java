package com.skyth.gtnhnihilo.mixins.late;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.skyth.gtnhnihilo.peltier.SkyPeltier;

import blockrenderer6343.integration.nei.MultiblockHandler;

/**
 * Looking up the recipe of a Peltier Housing or Peltier Junction Casing shows how it is made, not the multiblock it
 * goes in; the multiblock still shows when looking up what the block is used for.
 */
@Mixin(value = MultiblockHandler.class, remap = false)
public abstract class MixinMultiblockHandler_PeltierRecipeFirst {

    @Inject(method = "loadCraftingRecipes(Lnet/minecraft/item/ItemStack;)V", at = @At("HEAD"), cancellable = true)
    private void gtnhnihilo$recipeFirst(ItemStack stack, CallbackInfo ci) {
        if (stack == null || stack.getItem() == null) return;
        Block b = Block.getBlockFromItem(stack.getItem());
        if (b != null && (b == SkyPeltier.housing || b == SkyPeltier.junction)) ci.cancel();
    }
}
