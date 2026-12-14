package com.skyth.gtnhnihilo.mixins.early;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGameOver;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * On the death screen, a quick double click on "Title screen" confirms twice: the first click already left the world,
 * so the second one crashes vanilla on a null world. Ignore the confirm once there is no world.
 */
@Mixin(GuiGameOver.class)
public abstract class MixinGuiGameOver_DoubleClick {

    @Inject(method = "func_73878_a", at = @At("HEAD"), cancellable = true, remap = false)
    private void gtnhnihilo$noWorld(boolean result, int id, CallbackInfo ci) {
        if (Minecraft.getMinecraft().theWorld == null) ci.cancel();
    }
}
