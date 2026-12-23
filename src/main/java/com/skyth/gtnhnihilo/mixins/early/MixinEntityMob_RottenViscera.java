package com.skyth.gtnhnihilo.mixins.early;

import net.minecraft.entity.monster.EntityMob;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.skyth.gtnhnihilo.content.RottenViscera;

/** The monster Rotten Viscera is spawning doesn't mind the light; its other spawn rules stay. */
@Mixin(EntityMob.class)
public abstract class MixinEntityMob_RottenViscera {

    @Inject(method = "isValidLightLevel", at = @At("HEAD"), cancellable = true)
    private void gtnhnihilo$anyLight(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this == RottenViscera.spawning) cir.setReturnValue(true);
    }

    @Inject(method = "getBlockPathWeight", at = @At("HEAD"), cancellable = true)
    private void gtnhnihilo$anyBrightness(int x, int y, int z, CallbackInfoReturnable<Float> cir) {
        if ((Object) this == RottenViscera.spawning) cir.setReturnValue(0f);
    }
}
