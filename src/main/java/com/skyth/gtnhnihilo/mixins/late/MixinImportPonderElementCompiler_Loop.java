package com.skyth.gtnhnihilo.mixins.late;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.hfstudio.guidenh.guide.compiler.PageCompiler;
import com.hfstudio.guidenh.guide.compiler.tags.MdxAttrs;
import com.hfstudio.guidenh.guide.document.LytErrorSink;
import com.hfstudio.guidenh.guide.scene.CameraSettings;
import com.hfstudio.guidenh.guide.scene.LytGuidebookScene;
import com.hfstudio.guidenh.guide.scene.element.ImportPonderElementCompiler;
import com.hfstudio.guidenh.guide.scene.level.GuidebookLevel;
import com.hfstudio.guidenh.guide.scene.ponder.PonderSceneData;
import com.hfstudio.guidenh.libs.mdast.mdx.model.MdxJsxElementFields;
import com.skyth.gtnhnihilo.client.PonderLoop;

/** Reads {@code loop="true"} on {@code <ImportPonder>}. */
@Mixin(value = ImportPonderElementCompiler.class, remap = false)
public class MixinImportPonderElementCompiler_Loop {

    @Redirect(
        method = "compile",
        at = @At(
            value = "INVOKE",
            target = "Lcom/hfstudio/guidenh/guide/scene/LytGuidebookScene;attachPonderData(Lcom/hfstudio/guidenh/guide/scene/ponder/PonderSceneData;Ljava/util/List;Ljava/util/List;)V"),
        remap = false)
    private void gtnhnihilo$attach(LytGuidebookScene scene, PonderSceneData data, List<?> annotations, List<?> sounds,
        GuidebookLevel level, CameraSettings camera, PageCompiler compiler, LytErrorSink sink, MdxJsxElementFields el) {
        scene.attachPonderData(data, (List) annotations, (List) sounds);
        if ("true".equalsIgnoreCase(MdxAttrs.getString(compiler, sink, el, "loop", "false")))
            ((PonderLoop) scene).gtnhnihilo$setLoop();
    }
}
