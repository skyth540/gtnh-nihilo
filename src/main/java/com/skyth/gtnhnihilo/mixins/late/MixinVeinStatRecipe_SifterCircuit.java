package com.skyth.gtnhnihilo.mixins.late;

import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.skyth.gtnhnihilo.recipe.SifterVeins;

import codechicken.lib.gui.GuiDraw;
import gtneioreplugin.util.GT5OreLayerHelper;

/** NEI's ore vein page: under the vein, the Sifter circuit for it in each place it sifts out (SifterVeins). */
@Mixin(targets = "gtneioreplugin.plugin.gregtech5.PluginGT5VeinStat$CachedVeinStatRecipe", remap = false)
public abstract class MixinVeinStatRecipe_SifterCircuit {

    @Shadow
    @Final
    private GT5OreLayerHelper.OreLayerWrapper oreVein;

    @Shadow
    @Final
    public int totalHeight;

    @Inject(method = "drawExtra", at = @At("TAIL"))
    private void gtnhnihilo$circuits(CallbackInfo ci) {
        List<String> lines = SifterVeins.lines(oreVein.veinName);
        for (int i = 0; i < lines.size(); i++)
            GuiDraw.drawString(lines.get(i), 2, totalHeight + 2 + i * 10, 0x404040, false);
    }
}
