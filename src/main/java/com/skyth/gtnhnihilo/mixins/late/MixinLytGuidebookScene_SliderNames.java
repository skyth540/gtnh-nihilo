package com.skyth.gtnhnihilo.mixins.late;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.hfstudio.guidenh.guide.scene.LytGuidebookScene;
import com.hfstudio.guidenh.integration.structurelib.StructureLibSceneMetadata;

/** A structure scene's sliders are named "Solenoid" next to "Tier" and "Layer", not by the raw channel id. */
@Mixin(value = LytGuidebookScene.class, remap = false)
public abstract class MixinLytGuidebookScene_SliderNames {

    @Redirect(
        method = "getStructureLibChannelSliderLabel",
        at = @At(
            value = "INVOKE",
            target = "Lcom/hfstudio/guidenh/integration/structurelib/StructureLibSceneMetadata$ChannelData;getLabel()Ljava/lang/String;"),
        remap = false)
    private String gtnhnihilo$name(StructureLibSceneMetadata.ChannelData channel) {
        String label = channel.getLabel();
        if (label == null || label.isEmpty()) return label;
        return Character.toUpperCase(label.charAt(0)) + label.substring(1)
            .replace('_', ' ');
    }
}
