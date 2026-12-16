package com.skyth.gtnhnihilo.mixins.late;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.skyth.gtnhnihilo.recipe.RockBreakerStones;

import gregtech.api.interfaces.tileentity.IVoidable;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.util.GTRecipe;

/** The Boldarnator makes a planet's stone only on that planet (RockBreakerStones); other recipes are untouched. */
@Mixin(value = ProcessingLogic.class, remap = false)
public abstract class MixinProcessingLogic_PlanetStone {

    @Shadow
    protected IVoidable machine;

    @Inject(method = "validateRecipe", at = @At("HEAD"), cancellable = true)
    private void gtnhnihilo$onItsPlanet(GTRecipe recipe, CallbackInfoReturnable<CheckRecipeResult> cir) {
        if (!RockBreakerStones.planetRecipe(recipe)) return;
        net.minecraft.world.World w = machine instanceof MetaTileEntity m && m.getBaseMetaTileEntity() != null
            ? m.getBaseMetaTileEntity()
                .getWorld()
            : null;
        if (!RockBreakerStones.allowed(recipe, w)) cir.setReturnValue(CheckRecipeResultRegistry.NO_RECIPE);
    }
}
