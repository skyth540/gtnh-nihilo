package com.skyth.gtnhnihilo.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

/** Mixins into other mods, loaded only when that mod is there. */
@LateMixin
public class GTNHNihiloLateMixins implements ILateMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins.gtnhnihilo.late.json"; // not the manifest's config, which is registered before mods load
    }

    @Override
    public List<String> getMixins(Set<String> loadedMods) {
        List<String> mixins = new ArrayList<>();
        if (loadedMods.contains("guidenh") && cpw.mods.fml.relauncher.FMLLaunchHandler.side()
            .isClient()) {
            // <ImportPonder loop="true">: the scene plays by itself and starts over at the end
            mixins.add("MixinImportPonderElementCompiler_Loop");
            mixins.add("MixinLytGuidebookScene_Loop");
        }
        // any sapling dries into a Dead Bush on the drying rack
        if (loadedMods.contains("TConstruct")) mixins.add("MixinDryingRecipe_AnySapling");
        return mixins;
    }
}
