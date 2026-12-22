package com.skyth.gtnhnihilo.mixins.late;

import java.util.ArrayList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.skyth.gtnhnihilo.recipe.SifterVeins;

import codechicken.nei.recipe.TemplateRecipeHandler;

/** Room on NEI's ore vein page for the Sifter circuit lines (MixinVeinStatRecipe_SifterCircuit). */
@Mixin(targets = "gtneioreplugin.plugin.gregtech5.PluginGT5VeinStat", remap = false)
public abstract class MixinPluginGT5VeinStat_SifterCircuit {

    @Inject(method = "getRecipeHeight", at = @At("RETURN"), cancellable = true)
    private void gtnhnihilo$room(int recipe, CallbackInfoReturnable<Integer> cir) {
        // inherited, so it can't be shadowed here
        ArrayList<TemplateRecipeHandler.CachedRecipe> r = ((TemplateRecipeHandler) (Object) this).arecipes;
        if (recipe < 0 || recipe >= r.size() || !(r.get(recipe) instanceof AccessorVeinStatRecipe a)) return;
        int n = SifterVeins.lines(a.gtnhnihilo$vein().veinName)
            .size();
        if (n > 0) cir.setReturnValue(cir.getReturnValueI() + 4 + n * 10);
    }
}
