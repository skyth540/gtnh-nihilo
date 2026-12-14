package com.skyth.gtnhnihilo.mixins.early;

import net.minecraft.entity.Entity;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.skyth.gtnhnihilo.client.RitualSky;

/** Client: a Biome Shrine ritual nearby dims the daylight, sky and clouds, and brings the stars out. */
@Mixin(World.class)
public abstract class MixinWorld_RitualSky {

    private static float gtnhnihilo$keep() {
        return 1F - RitualSky.DIM * RitualSky.dark;
    }

    @Inject(method = "getSunBrightnessBody", at = @At("RETURN"), cancellable = true, remap = false)
    private void gtnhnihilo$sun(float partial, CallbackInfoReturnable<Float> cir) {
        if (RitualSky.dark > 0) cir.setReturnValue(cir.getReturnValue() * gtnhnihilo$keep());
    }

    @Inject(method = "getStarBrightnessBody", at = @At("RETURN"), cancellable = true, remap = false)
    private void gtnhnihilo$stars(float partial, CallbackInfoReturnable<Float> cir) {
        if (RitualSky.dark > 0) cir.setReturnValue(Math.max(cir.getReturnValue(), 0.5F * RitualSky.dark));
    }

    @Inject(method = "getSkyColorBody", at = @At("RETURN"), remap = false)
    private void gtnhnihilo$sky(Entity e, float partial, CallbackInfoReturnable<Vec3> cir) {
        gtnhnihilo$dim(cir.getReturnValue());
    }

    @Inject(method = "drawCloudsBody", at = @At("RETURN"), remap = false)
    private void gtnhnihilo$clouds(float partial, CallbackInfoReturnable<Vec3> cir) {
        gtnhnihilo$dim(cir.getReturnValue());
    }

    private static void gtnhnihilo$dim(Vec3 v) {
        if (RitualSky.dark <= 0 || v == null) return;
        float k = gtnhnihilo$keep();
        v.xCoord *= k;
        v.yCoord *= k;
        v.zCoord *= k;
    }
}
