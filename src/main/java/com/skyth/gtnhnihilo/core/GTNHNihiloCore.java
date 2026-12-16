package com.skyth.gtnhnihilo.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.IEarlyMixinLoader;

import cpw.mods.fml.relauncher.IFMLLoadingPlugin;

/** Loads the early (vanilla-class) mixins: void terrain for every dimension and an exact spawn point. */
@IFMLLoadingPlugin.MCVersion("1.7.10")
@IFMLLoadingPlugin.TransformerExclusions({ "com.skyth.gtnhnihilo.core" })
public class GTNHNihiloCore implements IFMLLoadingPlugin, IEarlyMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins.gtnhnihilo.early.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedCoreMods) {
        List<String> mixins = new ArrayList<>();
        mixins.add("MixinWorldServer_VoidTerrain");
        mixins.add("MixinWorldProvider_ExactSpawn");
        mixins.add("MixinGameRegistry_NoWorldgenInVoid");
        mixins.add("MixinWorldProvider_SingleBiome");
        mixins.add("MixinBlockLiquid_StoneGen"); // stone generation by dimension
        mixins.add("MixinBlockFluidBase_StoneGen");
        mixins.add("MixinBlockDynamicLiquid_ShrineWater"); // ring water flows only toward the shrine
        if (cpw.mods.fml.relauncher.FMLLaunchHandler.side()
            .isClient()) {
            mixins.add("MixinGuiGameOver_DoubleClick"); // void deaths: double click on "Title screen"
            mixins.add("MixinWorld_RitualSky"); // Biome Shrine rituals dim the daylight
            mixins.add("MixinItemRenderer_TokenNoBob"); // a held Token of Travel doesn't re-equip as it counts
        }
        return mixins;
    }

    @Override
    public String[] getASMTransformerClass() {
        return null;
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {}

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
