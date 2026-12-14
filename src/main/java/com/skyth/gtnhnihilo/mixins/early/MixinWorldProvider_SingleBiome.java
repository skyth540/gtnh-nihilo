package com.skyth.gtnhnihilo.mixins.early;

import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManagerHell;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.skyth.gtnhnihilo.world.VoidWorlds;

/**
 * Makes the void Overworld a single biome (plains by default) on both client and server, so grass colour never changes
 * and the world type's biome generator (RWG etc.) is never consulted.
 */
@Mixin(WorldProvider.class)
public abstract class MixinWorldProvider_SingleBiome {

    @Inject(method = "registerWorld", at = @At("TAIL"))
    private void gtnhnihilo$singleBiome(World world, CallbackInfo ci) {
        WorldProvider self = (WorldProvider) (Object) this;
        BiomeGenBase biome = VoidWorlds.singleBiome(self);
        if (biome != null) {
            self.worldChunkMgr = new WorldChunkManagerHell(biome, biome.rainfall);
        }
    }
}
