package com.skyth.gtnhnihilo.mixins.late;

import net.minecraft.block.Block;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.cricketcraft.chisel.api.carving.ICarvingGroup;
import com.cricketcraft.chisel.api.carving.ICarvingRegistry;
import com.skyth.gtnhnihilo.content.RottenViscera;

/**
 * The Block of Rotten Flesh is in no chisel group, so nothing chisels into it, but it still chisels into the others.
 */
@Mixin(targets = "team.chisel.carving.Carving", remap = false)
public abstract class MixinCarving_RottenViscera {

    @Inject(
        method = "getGroup(Lnet/minecraft/block/Block;I)Lcom/cricketcraft/chisel/api/carving/ICarvingGroup;",
        at = @At("HEAD"),
        cancellable = true)
    private void gtnhnihilo$rottenViscera(Block b, int meta, CallbackInfoReturnable<ICarvingGroup> cir) {
        if (RottenViscera.isRotten(b, meta))
            cir.setReturnValue(((ICarvingRegistry) this).getGroup(b, RottenViscera.FRESH));
    }
}
