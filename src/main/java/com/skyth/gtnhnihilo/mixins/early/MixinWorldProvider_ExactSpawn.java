package com.skyth.gtnhnihilo.mixins.early;

import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.skyth.gtnhnihilo.world.VoidWorlds;

/**
 * Vanilla scatters new/respawning players up to 20 blocks around the world spawn and drops them onto the top solid
 * block. In a void world that is a fall to your death, so void worlds always use the exact spawn point.
 */
@Mixin(WorldProvider.class)
public abstract class MixinWorldProvider_ExactSpawn {

    @Inject(method = "getRandomizedSpawnPoint", at = @At("HEAD"), cancellable = true, remap = false)
    private void gtnhnihilo$exactSpawn(CallbackInfoReturnable<ChunkCoordinates> cir) {
        World world = ((WorldProvider) (Object) this).worldObj;
        if (world != null && VoidWorlds.isVoid(world)) {
            ChunkCoordinates spawn = world.getSpawnPoint();
            cir.setReturnValue(new ChunkCoordinates(spawn.posX, spawn.posY, spawn.posZ));
        }
    }
}
