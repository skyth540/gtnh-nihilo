package com.skyth.gtnhnihilo.mixins.early;

import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.IChunkProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.skyth.gtnhnihilo.world.VoidWorlds;

/**
 * Every server world asks its WorldProvider for a terrain generator exactly once, here. Wrapping the result makes any
 * dimension (vanilla, Galacticraft, GalaxySpace, Twilight Forest, ...) void without touching each mod.
 */
@Mixin(WorldServer.class)
public abstract class MixinWorldServer_VoidTerrain {

    @Redirect(
        method = "createChunkProvider",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/WorldProvider;createChunkGenerator()Lnet/minecraft/world/chunk/IChunkProvider;"))
    private IChunkProvider gtnhnihilo$voidTerrain(WorldProvider provider) {
        return VoidWorlds.wrap((WorldServer) (Object) this, provider, provider.createChunkGenerator());
    }
}
