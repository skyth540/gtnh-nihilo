package com.skyth.gtnhnihilo.content;

/**
 * The sluice line, Wooden to Tungstensteel. One row per tier; every feature is a step up on the tier
 * below and the sluice stays a passive, unpowered block. Each tier from Steel up washes out at most an eighth of the
 * raw ore of the Void Extractor of its voltage (1 ore / 10 s at LV, doubling each tier), with its best mesh and bonus
 * rolls. Ticks are for a String Mesh; a better mesh is faster ({@link ItemMesh#ticks}). At the same mesh the top tier
 * (6 blocks per 1050 ticks, 175 a block) is a little faster than one high-pressure Steam Sluice (8 per 1600 ticks, 200
 * a block), and the Steam Sluice only takes meshes up to Bronze (low pressure) or Steel (high pressure). All of them
 * stay far behind GT's electric machines.
 * <ul>
 * <li>{@link #maxMesh}: the best mesh that fits, so the mesh tier and the sluice tier go up together.</li>
 * <li>{@link #ticks} per batch of {@link #parallel} blocks.</li>
 * <li>{@link #slots}: input stacks it holds; {@link #tank}: litres of washing fluid.</li>
 * <li>{@link #lava}: takes lava (wood burns). {@link #automated}: hoppers, pipes, conveyors may insert.</li>
 * <li>{@link #pulls}: draws blocks from inventories and fluid from any tank beside or above it.</li>
 * <li>{@link #buffer}: puts results straight into an inventory at the end of the chute (below this they drop off the
 * end, for a hopper to catch), and keeps what it can't put away in a {@value #BUFFER_SLOTS}-slot buffer that pipes can
 * pull from. It never stops: once the buffer is full the rest drop off the end of the chute.</li>
 * <li>{@link #bonus}: chance per block of a second roll of the pool.</li>
 * <li>{@link #filter}: a ghost filter slot sorts matching results down the chute and the rest under the box.</li>
 * </ul>
 */
public final class SluiceTier {

    public static final int WOOD = 0, BRONZE = 1, STEEL = 2, ALUMINIUM = 3, STAINLESS = 4, TITANIUM = 5,
        TUNGSTENSTEEL = 6;

    public final int tier;
    public final String name;
    public final int maxMesh, ticks, parallel, slots, tank;
    public final boolean lava, automated, pulls, buffer, filter;
    public final float bonus;
    /** Box frame and floor icons: GT's own block texture of the material and that material's machine casing. */
    public final String frameIcon, floorIcon;
    /** GT material colour (tooltips, NEI). */
    public final int color;

    private SluiceTier(int tier, String name, int maxMesh, int ticks, int parallel, int slots, int tank, boolean lava,
        boolean automated, boolean pulls, boolean buffer, float bonus, boolean filter, String frameIcon,
        String floorIcon, int color) {
        this.tier = tier;
        this.name = name;
        this.maxMesh = maxMesh;
        this.ticks = ticks;
        this.parallel = parallel;
        this.slots = slots;
        this.tank = tank;
        this.lava = lava;
        this.automated = automated;
        this.pulls = pulls;
        this.buffer = buffer;
        this.bonus = bonus;
        this.filter = filter;
        this.frameIcon = frameIcon;
        this.floorIcon = floorIcon;
        this.color = color;
    }

    private static final String GT = "gregtech:iconsets/";

    // spotless:off
    private static final SluiceTier[] TIERS = {
        //               tier            name             mesh                     ticks par slots tank    lava   auto   pulls  buffer bonus  filter
        new SluiceTier(WOOD,          "wood",          ItemMesh.FLINT,       3600, 1, 1,  4000,  false, false, false, false, 0f,    false,
            "planks_oak", "planks_spruce", 0x8f6a3a),
        new SluiceTier(BRONZE,        "bronze",        ItemMesh.BRONZE,       2000, 1, 1, 16000,  true,  true,  false, false, 0f,    false,
            GT + "BLOCK_BRONZE", GT + "BLOCK_BRONZE", 0xffb428),
        new SluiceTier(STEEL,         "steel",         ItemMesh.STEEL,        1400, 1, 2, 32000,  true,  true,  true,  false, 0f,    false,
            GT + "BLOCK_STEEL", GT + "MACHINE_CASING_SOLID_STEEL", 0x808080),
        new SluiceTier(ALUMINIUM,     "aluminium",     ItemMesh.ALUMINIUM,    1600, 2, 3, 48000,  true,  true,  true,  true,  0f,    false,
            GT + "BLOCK_ALUMINIUM", GT + "MACHINE_CASING_FROST_PROOF", 0x80c8f0),
        new SluiceTier(STAINLESS,     "stainless",     ItemMesh.STAINLESS,    1500, 3, 4, 64000,  true,  true,  true,  true,  0.05f, false,
            GT + "BLOCK_STAINLESSSTEEL", GT + "MACHINE_CASING_CLEAN_STAINLESSSTEEL", 0xc8c8dc),
        new SluiceTier(TITANIUM,      "titanium",      ItemMesh.TITANIUM,      1200, 4, 6, 96000,  true,  true,  true,  true,  0.10f, false,
            GT + "BLOCK_TITANIUM", GT + "MACHINE_CASING_STABLE_TITANIUM", 0xdca0f0),
        new SluiceTier(TUNGSTENSTEEL, "tungstensteel", ItemMesh.TUNGSTENSTEEL, 1050, 6, 8, 128000, true,  true,  true,  true,  0.15f, true,
            GT + "BLOCK_TUNGSTENSTEEL", GT + "MACHINE_CASING_ROBUST_TUNGSTENSTEEL", 0x6464a0) };
    // spotless:on

    public static final int COUNT = TIERS.length, MAX = COUNT - 1;
    /** The largest tank and input slot count of any tier (the tile entity sizes its arrays by these). */
    public static final int MAX_TANK = 128000, MAX_SLOTS = 8, BUFFER_SLOTS = 9;

    public static SluiceTier get(int tier) {
        return TIERS[Math.max(0, Math.min(MAX, tier))];
    }

    /** Steel and up are no longer made (no recipe, not listed); ones already placed still work. */
    public static boolean retired(int tier) {
        return tier >= STEEL;
    }

    /** The finest mesh still made that fits: a retired sluice's own metal mesh is retired too. */
    public int bestMesh() {
        return Math.min(maxMesh, ItemMesh.BRONZE);
    }

    /** Lowest sluice tier a mesh fits in. */
    public static int forMesh(int mesh) {
        for (SluiceTier t : TIERS) if (t.maxMesh >= mesh) return t.tier;
        return MAX;
    }

    /** The stage this tier belongs to, in GTNH's colours: Stone, Steam, then GT's LV..IV voltage colours. */
    public String stage() {
        return switch (tier) {
            case WOOD -> net.minecraft.util.EnumChatFormatting.DARK_GREEN + "Stone";
            case BRONZE -> net.minecraft.util.EnumChatFormatting.GOLD + "Steam";
            default -> gregtech.api.enums.GTValues.TIER_COLORS[tier - 1] + gregtech.api.enums.GTValues.VN[tier - 1];
        };
    }

    /** Colour code of {@link #stage()}. */
    public String stageColor() {
        return switch (tier) {
            case WOOD -> net.minecraft.util.EnumChatFormatting.DARK_GREEN.toString();
            case BRONZE -> net.minecraft.util.EnumChatFormatting.GOLD.toString();
            default -> gregtech.api.enums.GTValues.TIER_COLORS[tier - 1];
        };
    }

    /** The sluice's name in its stage colour. */
    public String coloredName() {
        return stageColor()
            + net.minecraft.util.StatCollector.translateToLocal("tile.gtnhnihilo.sluice." + name + ".name");
    }

    /** Average ticks per block (for NEI and the docs). */
    public float ticksPerBlock() {
        return ticks / (float) parallel;
    }
}
