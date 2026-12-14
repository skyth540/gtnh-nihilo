package com.skyth.gtnhnihilo.mixins.late;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.skyth.gtnhnihilo.living.DeadBushDrying;

/** The drying rack's any-sapling recipe (DeadBushDrying) matches every sapling, not only an exact stack. */
@Mixin(targets = "tconstruct.library.crafting.DryingRackRecipes$DryingRecipe", remap = false)
public class MixinDryingRecipe_AnySapling {

    @Shadow
    @Final
    public ItemStack input;

    @Inject(method = "matches", at = @At("HEAD"), cancellable = true)
    private void gtnhnihilo$anySapling(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (DeadBushDrying.isAnySapling(input)) cir.setReturnValue(DeadBushDrying.isSapling(stack));
    }
}
