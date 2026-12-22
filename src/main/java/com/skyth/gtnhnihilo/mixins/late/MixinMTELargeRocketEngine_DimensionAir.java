package com.skyth.gtnhnihilo.mixins.late;

import net.minecraftforge.fluids.FluidStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.skyth.gtnhnihilo.content.DimensionAirs;

import gtPlusPlus.xmod.gregtech.common.tileentities.machines.multi.production.MTELargeRocketEngine;

/** The Large Rocket Engine takes its air from its Air Intake Hatches: a dimension's own air does as well. */
@Mixin(value = MTELargeRocketEngine.class, remap = false)
public abstract class MixinMTELargeRocketEngine_DimensionAir {

    @Redirect(
        method = "getAir",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraftforge/fluids/FluidStack;isFluidEqual(Lnet/minecraftforge/fluids/FluidStack;)Z"))
    private boolean gtnhnihilo$anyAir(FluidStack held, FluidStack air) {
        return held.isFluidEqual(air) || DimensionAirs.isAir(held.getFluid());
    }
}
