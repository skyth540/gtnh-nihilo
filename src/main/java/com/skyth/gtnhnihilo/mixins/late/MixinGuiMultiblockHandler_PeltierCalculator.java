package com.skyth.gtnhnihilo.mixins.late;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector2i;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.gtnewhorizon.structurelib.alignment.constructable.IConstructable;
import com.skyth.gtnhnihilo.client.PeltierCalculator;

import blockrenderer6343.client.utils.BRButton;
import blockrenderer6343.integration.nei.GuiMultiblockHandler;
import it.unimi.dsi.fastutil.objects.ObjectList;

/**
 * NEI's multiblock structure page: under the Dimensional Peltier Array's sliders, a row that picks the two ends'
 * worlds and shows the pair's EU/t ({@link PeltierCalculator}).
 */
@Mixin(value = GuiMultiblockHandler.class, remap = false)
public abstract class MixinGuiMultiblockHandler_PeltierCalculator {

    @Shadow
    protected IConstructable renderingController;
    @Shadow
    @Final
    protected ObjectList<BRButton> allButtons;
    @Shadow
    protected Vector2i relativeMousePos;

    @Inject(method = "drawMultiblock", at = @At("TAIL"))
    private void gtnhnihilo$draw(int recipe, CallbackInfo ci) {
        PeltierCalculator.draw(renderingController, allButtons, relativeMousePos.x, relativeMousePos.y);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void gtnhnihilo$click(int button, CallbackInfoReturnable<Boolean> cir) {
        if (PeltierCalculator.click(renderingController, button)) cir.setReturnValue(true);
    }

    @Inject(method = "onMouseDragged", at = @At("HEAD"), cancellable = true)
    private void gtnhnihilo$drag(CallbackInfo ci) {
        if (PeltierCalculator.listOpen(renderingController)) ci.cancel();
    }

    @Inject(method = "handleMouseScrollUp", at = @At("HEAD"), cancellable = true)
    private void gtnhnihilo$scroll(int amount, CallbackInfoReturnable<Boolean> cir) {
        if (PeltierCalculator.scroll(renderingController, amount)) cir.setReturnValue(true);
    }

    @Inject(method = "isInsideView", at = @At("HEAD"), cancellable = true)
    private void gtnhnihilo$view(CallbackInfoReturnable<Boolean> cir) {
        if (PeltierCalculator.covers(renderingController)) cir.setReturnValue(false);
    }

    @Inject(method = "getTooltip", at = @At("RETURN"), cancellable = true)
    private void gtnhnihilo$tooltip(CallbackInfoReturnable<List<String>> cir) {
        List<String> mine = PeltierCalculator.tooltip(renderingController);
        // the open list covers the sliders: only its own tooltip
        if (PeltierCalculator.listOpen(renderingController)) {
            cir.setReturnValue(mine);
            return;
        }
        if (mine.isEmpty()) return;
        List<String> l = new ArrayList<>(cir.getReturnValue());
        l.addAll(mine);
        cir.setReturnValue(l);
    }
}
