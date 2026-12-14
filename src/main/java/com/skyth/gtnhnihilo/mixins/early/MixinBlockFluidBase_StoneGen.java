package com.skyth.gtnhnihilo.mixins.early;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraftforge.fluids.BlockFluidBase;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.skyth.gtnhnihilo.world.StoneGenWorld;

/**
 * Stone generation by dimension for Forge fluid blocks used as the hot half (a body's own molten metal):
 * when one is placed or a neighbour changes it checks the stone table, like vanilla lava does with water.
 */
@Mixin(BlockFluidBase.class)
public abstract class MixinBlockFluidBase_StoneGen {

    @Inject(method = "onBlockAdded", at = @At("TAIL"))
    private void gtnhnihilo$added(World world, int x, int y, int z, CallbackInfo ci) {
        if (world.getBlock(x, y, z) == (Object) this) StoneGenWorld.mix(world, x, y, z);
    }

    @Inject(method = "onNeighborBlockChange", at = @At("TAIL"))
    private void gtnhnihilo$neighbour(World world, int x, int y, int z, Block block, CallbackInfo ci) {
        if (world.getBlock(x, y, z) == (Object) this) StoneGenWorld.mix(world, x, y, z);
    }
}
