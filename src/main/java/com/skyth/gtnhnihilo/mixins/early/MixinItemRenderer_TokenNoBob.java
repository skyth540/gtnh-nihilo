package com.skyth.gtnhnihilo.mixins.early;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.skyth.gtnhnihilo.living.ItemTravelToken;

/**
 * A held Token of Travel changes its damage (the blocks travelled) every few ticks, and vanilla plays the re-equip
 * animation whenever the held stack's damage changes, so the token bobbed down and up as you walked. Keep the same
 * token in the same slot "equipped".
 */
@Mixin(ItemRenderer.class)
public abstract class MixinItemRenderer_TokenNoBob {

    @Shadow(remap = false)
    private ItemStack field_78453_b; // itemToRender

    @Shadow(remap = false)
    private int field_78450_g; // equippedItemSlot

    @Inject(method = "func_78441_a", at = @At("HEAD"), remap = false)
    private void gtnhnihilo$keepToken(CallbackInfo ci) {
        EntityPlayer p = Minecraft.getMinecraft().thePlayer;
        if (p == null || field_78453_b == null || p.inventory.currentItem != field_78450_g) return;
        ItemStack held = p.inventory.getCurrentItem();
        if (held != null && held != field_78453_b
            && held.getItem() instanceof ItemTravelToken
            && field_78453_b.getItem() == held.getItem()) field_78453_b = held;
    }
}
