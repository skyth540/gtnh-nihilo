package com.skyth.gtnhnihilo.peltier;

import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.IIconContainer;

/** One of our block textures for GT's machine overlays, registered with GT's own block icons. */
public final class PeltierIcon implements IIconContainer, Runnable {

    /** The controllers' terminal: off, on (animated), and the glowing parts of each. */
    public static final PeltierIcon SCREEN = new PeltierIcon("peltier_screen"),
        SCREEN_GLOW = new PeltierIcon("peltier_screen_glow"), SCREEN_ACTIVE = new PeltierIcon("peltier_screen_active"),
        SCREEN_ACTIVE_GLOW = new PeltierIcon("peltier_screen_active_glow");
    /** The Generator's hot side (left of the front) and cold side (right of the front), with their glows. */
    public static final PeltierIcon GENERATOR_HOT = new PeltierIcon("peltier_generator_side_hot"),
        GENERATOR_HOT_GLOW = new PeltierIcon("peltier_generator_side_hot_glow"),
        GENERATOR_COLD = new PeltierIcon("peltier_generator_side_cold"),
        GENERATOR_COLD_GLOW = new PeltierIcon("peltier_generator_side_cold_glow");

    private final String name;
    private IIcon icon;

    private PeltierIcon(String name) {
        this.name = name;
        GregTechAPI.sGTBlockIconload.add(this);
    }

    /** Loads the class, so the icons are on GT's list before textures are stitched. */
    public static void init() {}

    @Override
    public void run() {
        icon = GregTechAPI.sBlockIcons.registerIcon("gtnhnihilo:" + name);
    }

    @Override
    public IIcon getIcon() {
        return icon;
    }

    @Override
    public IIcon getOverlayIcon() {
        return null;
    }

    @Override
    public ResourceLocation getTextureFile() {
        return TextureMap.locationBlocksTexture;
    }
}
