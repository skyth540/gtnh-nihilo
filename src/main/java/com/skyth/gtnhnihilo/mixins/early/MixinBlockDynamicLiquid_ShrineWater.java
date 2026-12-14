package com.skyth.gtnhnihilo.mixins.early;

import java.util.Random;

import net.minecraft.block.BlockDynamicLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.skyth.gtnhnihilo.living.ShrineWater;

/** Water in a Biome Shrine's ring only spreads toward the shrine ({@link ShrineWater}). */
@Mixin(BlockDynamicLiquid.class)
public abstract class MixinBlockDynamicLiquid_ShrineWater {

    /** updateTick */
    @Inject(method = "func_149674_a", at = @At("HEAD"), remap = false)
    private void gtnhnihilo$begin(World w, int x, int y, int z, Random r, CallbackInfo ci) {
        if (((BlockDynamicLiquid) (Object) this).getMaterial() == Material.water) ShrineWater.begin(w, x, y, z);
    }

    @Inject(method = "func_149674_a", at = @At("RETURN"), remap = false)
    private void gtnhnihilo$end(World w, int x, int y, int z, Random r, CallbackInfo ci) {
        ShrineWater.end();
    }

    /** flowIntoBlock: sideways flow */
    @Inject(method = "func_149813_h", at = @At("HEAD"), cancellable = true, remap = false)
    private void gtnhnihilo$flow(World w, int x, int y, int z, int level, CallbackInfo ci) {
        if (!ShrineWater.mayFlow(w, x, y, z)) ci.cancel();
    }

    /** liquidCanDisplaceBlock: also asked before flowing down, so ring water needs no floor */
    @Inject(method = "func_149809_q", at = @At("HEAD"), cancellable = true, remap = false)
    private void gtnhnihilo$canFlow(World w, int x, int y, int z, CallbackInfoReturnable<Boolean> cir) {
        if (!ShrineWater.mayFlow(w, x, y, z)) cir.setReturnValue(false);
    }
}
