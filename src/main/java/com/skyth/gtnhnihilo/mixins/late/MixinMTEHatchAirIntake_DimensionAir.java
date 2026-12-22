package com.skyth.gtnhnihilo.mixins.late;

import net.minecraftforge.fluids.Fluid;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.skyth.gtnhnihilo.content.DimensionAirs;

import gregtech.api.metatileentity.MetaTileEntity;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchAirIntake;

/** The Air Intake Hatches take in the air of the dimension they stand in, as GT's do in the Nether. */
@Mixin(value = MTEHatchAirIntake.class, remap = false)
public abstract class MixinMTEHatchAirIntake_DimensionAir {

    @Inject(method = "getFluidToGenerate", at = @At("HEAD"), cancellable = true)
    private void gtnhnihilo$dimensionAir(CallbackInfoReturnable<Fluid> cir) {
        Fluid air = DimensionAirs.at(
            ((MetaTileEntity) (Object) this).getBaseMetaTileEntity()
                .getWorld());
        if (air != null) cir.setReturnValue(air);
    }
}
