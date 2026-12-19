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
        if (loadedMods.contains("gregtech") && loadedMods.contains("NotEnoughItems")
            && cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient()) {
            // NEI's ore vein page shows each vein's Sifter circuit
            mixins.add("AccessorVeinStatRecipe");
            mixins.add("MixinVeinStatRecipe_SifterCircuit");
            mixins.add("MixinPluginGT5VeinStat_SifterCircuit");
        }
        // NEI lists this mod's items in a fixed order, sluices and meshes together
        if (loadedMods.contains("NotEnoughItems") && cpw.mods.fml.relauncher.FMLLaunchHandler.side()
            .isClient()) mixins.add("MixinItemSorter_NihiloOrder");
        // the Peltier Array's NEI structure page gets a calculator row under its sliders
        if (loadedMods.contains("blockrenderer6343") && loadedMods.contains("gregtech")
            && cpw.mods.fml.relauncher.FMLLaunchHandler.side()
                .isClient()) {
            mixins.add("MixinGuiMultiblockHandler_PeltierCalculator");
            mixins.add("MixinMultiblockHandler_PeltierRecipeFirst");
            mixins.add("MixinMultiblockHandler_PeltierPartsOrder");
        }
        // the top-left readout shows a planet's set Peltier heat
        if (loadedMods.contains("InGameInfoXML") && cpw.mods.fml.relauncher.FMLLaunchHandler.side()
            .isClient()) mixins.add("MixinLocalTemperature_PlanetHeat");
        // any sapling dries into a Dead Bush on the drying rack
        if (loadedMods.contains("TConstruct")) mixins.add("MixinDryingRecipe_AnySapling");
        // planet stones from the Rock Breaker and the Boldarnator only on their own planet
        if (loadedMods.contains("gregtech")) {
            mixins.add("MixinMTERockBreaker_PlanetStone");
            mixins.add("MixinProcessingLogic_PlanetStone");
        }
        return mixins;
    }
}
