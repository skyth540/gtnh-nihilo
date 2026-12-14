package com.skyth.gtnhnihilo.mixins.late;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.hfstudio.guidenh.guide.scene.LytGuidebookScene;
import com.skyth.gtnhnihilo.client.PonderLoop;

/** Looping scenes play from the start without the play button and start over when they reach the end. */
@Mixin(value = LytGuidebookScene.class, remap = false)
public abstract class MixinLytGuidebookScene_Loop implements PonderLoop {

    @Shadow
    private boolean ponderPaused;
    @Shadow
    private boolean ponderFinished;

    @Unique
    private boolean gtnhnihilo$loop;

    @Shadow
    public abstract void ponderRestart();

    @Override
    public void gtnhnihilo$setLoop() {
        gtnhnihilo$loop = true;
        ponderPaused = false;
    }

    @Inject(method = "ponderTick", at = @At("HEAD"), remap = false)
    private void gtnhnihilo$loopTick(CallbackInfo ci) {
        if (gtnhnihilo$loop && ponderFinished) ponderRestart();
    }

    @Inject(method = "resetInteractiveState", at = @At("TAIL"), remap = false)
    private void gtnhnihilo$playAgain(CallbackInfo ci) {
        if (gtnhnihilo$loop) ponderPaused = false;
    }
}
