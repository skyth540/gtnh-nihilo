package com.skyth.gtnhnihilo.mixins.early;

import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.skyth.gtnhnihilo.world.VoidWorlds;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Mod world generators (GT ores and End asteroids, Natura clouds, Thaumcraft trees, meteors, ...) run after terrain
 * population. In void dimensions none of them may place anything, except the few on the allow list (TConstruct's slime
 * islands, which float in the sky anyway).
 */
@Mixin(value = GameRegistry.class, remap = false)
public abstract class MixinGameRegistry_NoWorldgenInVoid {

    @Inject(method = "generateWorld", at = @At("HEAD"), cancellable = true)
    private static void gtnhnihilo$noWorldgen(int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator,
        IChunkProvider chunkProvider, CallbackInfo ci) {
        if (VoidWorlds.isVoid(world)) {
            ci.cancel();
            VoidWorlds.runAllowedGenerators(chunkX, chunkZ, world, chunkGenerator, chunkProvider);
        }
    }
}
