package com.skyth.gtnhnihilo.content;

import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

/** The two sluices, Wooden and Bronze. The tier is also the block's variant (item damage, meta bit 0). */
public final class SluiceTier {

    public static final int WOOD = 0, BRONZE = 1;

    public final int tier;
    /** Lang key part: tile.gtnhnihilo.sluice.(name).name */
    public final String name;
    /** Finest mesh that fits. */
    public final int maxMesh;
    /** Ticks to wash a block with a String Mesh; a finer mesh is faster ({@link ItemMesh#ticks}). */
    public final int ticks;
    /** Tank size in L. */
    public final int tank;
    /** Takes lava (wood burns). */
    public final boolean lava;
    /** Hoppers, pipes and conveyors can insert. */
    public final boolean automated;
    final String frameIcon, floorIcon;
    private final String stage;
    private final EnumChatFormatting color;

    private SluiceTier(int tier, String name, int maxMesh, int ticks, int tank, boolean lava, boolean automated,
        String frameIcon, String floorIcon, String stage, EnumChatFormatting color) {
        this.tier = tier;
        this.name = name;
        this.maxMesh = maxMesh;
        this.ticks = ticks;
        this.tank = tank;
        this.lava = lava;
        this.automated = automated;
        this.frameIcon = frameIcon;
        this.floorIcon = floorIcon;
        this.stage = stage;
        this.color = color;
    }

    private static final String BRONZE_ICON = "gregtech:iconsets/BLOCK_BRONZE";

    // spotless:off
    private static final SluiceTier[] TIERS = {
        new SluiceTier(WOOD,   "wood",   ItemMesh.FLINT,  3600, 4000,  false, false, "planks_oak", "planks_spruce",
            "Stone", EnumChatFormatting.DARK_GREEN),
        new SluiceTier(BRONZE, "bronze", ItemMesh.BRONZE, 2000, 16000, true,  true,  BRONZE_ICON, BRONZE_ICON,
            "Steam", EnumChatFormatting.GOLD) };
    // spotless:on

    public static final int COUNT = TIERS.length, MAX = COUNT - 1;

    public static SluiceTier get(int tier) {
        return TIERS[tier];
    }

    /** Lowest sluice tier a mesh fits in. */
    public static int forMesh(int mesh) {
        return mesh <= TIERS[WOOD].maxMesh ? WOOD : BRONZE;
    }

    /** The stage this tier belongs to, in its GTNH colour. */
    public String stage() {
        return color + stage;
    }

    /** Colour code of {@link #stage()}. */
    public String stageColor() {
        return color.toString();
    }

    /** The sluice's name in its stage colour. */
    public String coloredName() {
        return color + StatCollector.translateToLocal("tile.gtnhnihilo.sluice." + name + ".name");
    }
}
