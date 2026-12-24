package com.skyth.gtnhnihilo.mixins.late;

import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.skyth.gtnhnihilo.content.DimensionAirs;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicTank;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchAirIntake;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchFluidGenerator;

/**
 * Where there is no atmosphere the Air Intake Hatches only take in a trace of gas. They also take plain air from a pipe
 * there, or a Large Rocket Engine, which gets its air from these hatches alone, could never run.
 */
@Mixin(value = MTEHatchFluidGenerator.class, remap = false)
public abstract class MixinMTEHatchFluidGenerator_ThinAir {

    @Redirect(
        method = "addFluidToHatch",
        at = @At(
            value = "INVOKE",
            target = "LgtPlusPlus/xmod/gregtech/api/metatileentity/implementations/MTEHatchFluidGenerator;getAmountOfFluidToGenerate()I"))
    private int gtnhnihilo$trace(MTEHatchFluidGenerator self) {
        int usual = self.getAmountOfFluidToGenerate();
        return self instanceof MTEHatchAirIntake ? DimensionAirs.amount(
            self.getBaseMetaTileEntity()
                .getWorld(),
            usual) : usual;
    }

    @Inject(
        method = "canFill(Lnet/minecraftforge/common/util/ForgeDirection;Lnet/minecraftforge/fluids/Fluid;)Z",
        at = @At("HEAD"),
        cancellable = true)
    private void gtnhnihilo$pipedAir(ForgeDirection side, Fluid fluid, CallbackInfoReturnable<Boolean> cir) {
        if (gtnhnihilo$takesPiped(fluid)) cir.setReturnValue(true);
    }

    @Inject(
        method = "fill(Lnet/minecraftforge/common/util/ForgeDirection;Lnet/minecraftforge/fluids/FluidStack;Z)I",
        at = @At("HEAD"),
        cancellable = true)
    private void gtnhnihilo$fillPipedAir(ForgeDirection side, FluidStack in, boolean doFill,
        CallbackInfoReturnable<Integer> cir) {
        if (in == null || in.amount <= 0 || !gtnhnihilo$takesPiped(in.getFluid())) return;
        MTEBasicTank self = (MTEBasicTank) (Object) this;
        FluidStack held = self.getFillableStack();
        // the trace gas it took in itself makes way for piped air, or the first litre would keep all air out
        boolean empty = held == null || held.amount <= 0
            || held.getFluid() != in.getFluid() && !DimensionAirs.isAir(held.getFluid());
        if (!empty && !held.isFluidEqual(in)) {
            cir.setReturnValue(0);
            return;
        }
        int has = empty ? 0 : held.amount, n = Math.min(in.amount, self.getCapacity() - has);
        if (doFill && n > 0) {
            self.setFillableStack(new FluidStack(in.getFluid(), has + n));
            self.getBaseMetaTileEntity()
                .markDirty();
        }
        cir.setReturnValue(Math.max(0, n));
    }

    private boolean gtnhnihilo$takesPiped(Fluid fluid) {
        if (!((Object) this instanceof MTEHatchAirIntake self) || fluid != FluidRegistry.getFluid("air")) return false;
        IGregTechTileEntity te = self.getBaseMetaTileEntity();
        return te != null && te.getWorld() != null && DimensionAirs.isThin(te.getWorld());
    }
}
