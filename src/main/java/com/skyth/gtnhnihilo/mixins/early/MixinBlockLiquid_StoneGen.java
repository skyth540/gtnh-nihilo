package com.skyth.gtnhnihilo.mixins.early;

import net.minecraft.block.BlockLiquid;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.skyth.gtnhnihilo.world.StoneGenWorld;

/**
 * Stone generation by dimension: vanilla lava's mixing check (run when lava is placed or a neighbour
 * changes) first asks the dimension's stone table, e.g. flowing lava + blood in the Nether = netherrack.
 */
@Mixin(BlockLiquid.class)
public abstract class MixinBlockLiquid_StoneGen {

    @Inject(method = "func_149805_n", at = @At("HEAD"), cancellable = true, remap = false)
    private void gtnhnihilo$stoneGen(World world, int x, int y, int z, CallbackInfo ci) {
        if (StoneGenWorld.mix(world, x, y, z)) ci.cancel();
    }
}
