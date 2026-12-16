package com.skyth.gtnhnihilo.mixins.late;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import gtneioreplugin.util.GT5OreLayerHelper;

/** The vein of a page on NEI's ore vein tab. */
@Mixin(targets = "gtneioreplugin.plugin.gregtech5.PluginGT5VeinStat$CachedVeinStatRecipe", remap = false)
public interface AccessorVeinStatRecipe {

    @Accessor("oreVein")
    GT5OreLayerHelper.OreLayerWrapper gtnhnihilo$vein();
}
