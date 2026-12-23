package com.skyth.gtnhnihilo.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

import cpw.mods.fml.relauncher.FMLLaunchHandler;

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
        boolean gregtech = loadedMods.contains("gregtech");
        // any sapling dries into a Dead Bush on the drying rack
        if (loadedMods.contains("TConstruct")) mixins.add("MixinDryingRecipe_AnySapling");
        // mobs spawn on Chisel's Block of Rotten Flesh, and it chisels into fresh Viscera but not the other way
        if (loadedMods.contains("chisel")) {
            mixins.add("MixinBlockCarvable_RottenViscera");
            mixins.add("MixinCarving_RottenViscera");
        }
        // planet stones from the Rock Breaker and the Boldarnator only on their own planet
        if (gregtech) {
            mixins.add("MixinMTERockBreaker_PlanetStone");
            mixins.add("MixinProcessingLogic_PlanetStone");
            // the Air Intake Hatches take in the dimension's own air, and Large Rocket Engines run on it
            mixins.add("MixinMTEHatchAirIntake_DimensionAir");
            mixins.add("MixinMTEHatchFluidGenerator_ThinAir");
            mixins.add("MixinMTELargeRocketEngine_DimensionAir");
        }
        if (!FMLLaunchHandler.side()
            .isClient()) return mixins;

        // <ImportPonder loop="true">: the scene plays by itself and starts over at the end
        if (loadedMods.contains("guidenh")) {
            mixins.add("MixinImportPonderElementCompiler_Loop");
            mixins.add("MixinLytGuidebookScene_Loop");
            mixins.add("MixinLytGuidebookScene_SliderNames");
        }
        if (loadedMods.contains("NotEnoughItems")) {
            // NEI lists this mod's items in a fixed order, sluices and meshes together
            mixins.add("MixinItemSorter_NihiloOrder");
            // NEI's ore vein page shows each vein's Sifter circuit
            if (gregtech) {
                mixins.add("AccessorVeinStatRecipe");
                mixins.add("MixinVeinStatRecipe_SifterCircuit");
                mixins.add("MixinPluginGT5VeinStat_SifterCircuit");
            }
        }
        // the Peltier Array's NEI structure page gets a calculator row under its sliders
        if (gregtech && loadedMods.contains("blockrenderer6343")) {
            mixins.add("MixinGuiMultiblockHandler_PeltierCalculator");
            mixins.add("MixinMultiblockHandler_PeltierRecipeFirst");
            mixins.add("MixinMultiblockHandler_PeltierPartsOrder");
        }
        // the top-left readout shows a planet's set Peltier heat
        if (loadedMods.contains("InGameInfoXML")) mixins.add("MixinLocalTemperature_PlanetHeat");
        return mixins;
    }
}
