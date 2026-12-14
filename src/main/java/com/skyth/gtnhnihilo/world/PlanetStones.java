package com.skyth.gtnhnihilo.world;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.common.DimensionManager;

import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;
import com.skyth.gtnhnihilo.GTNHNihilo;

import galacticgreg.api.enums.DimensionDef;
import gregtech.api.enums.StoneType;

/**
 * Which stone a space body is made of. Not our own table: every body uses the main stone of GT's own {@link StoneType}
 * for it (the stone GT puts its ores in there), looked up by GalacticGreg's dimension name
 * ({@link DimensionDef#getDimensionName(World)}). Bodies GT has no stone type for (Ross128b/ba, Barnarda C, Kuiper
 * Belt, Mehen Belt, Neper, Seth) fall back to cobblestone where a block is needed and have no planet stone otherwise.
 */
public final class PlanetStones {

    /** One space body with its own GT stone. The index in {@link #BODIES} is stable: portal frame metas use it. */
    public static final class Body {

        public final int index;
        /** GalacticGreg dimension name ("moon", "iojupiter"). */
        public final String dimName;
        public final String display;
        public final StoneType stone;
        /** GTNH rocket tier (the tier of the quest chapter that goes there). */
        public final int tier;

        Body(int index, String dimName, String display, StoneType stone, int tier) {
            this.index = index;
            this.dimName = dimName;
            this.display = display;
            this.stone = stone;
            this.tier = tier;
        }

        /** The stone block, or null if its mod is missing. */
        public ImmutableBlockMeta block() {
            if (!stone.isEnabled()) return null;
            ImmutableBlockMeta b = stone.getStone();
            return b == null || b.getBlock() == null || b.getBlock() == Blocks.air ? null : b;
        }

        public ItemStack stack(int n) {
            ImmutableBlockMeta b = block();
            if (b == null) return null;
            Item item = Item.getItemFromBlock(b.getBlock());
            return item == null ? null : new ItemStack(item, n, b.getBlockMeta());
        }
    }

    // spotless:off
    // Order is save data (portal frame metas): only ever append.
    private static final Object[][] TABLE = {
        { "moon", "Moon", StoneType.Moon, 1 },
        { "mars", "Mars", StoneType.Mars, 2 },
        { "phobos", "Phobos", StoneType.Phobos, 2 },
        { "deimos", "Deimos", StoneType.Deimos, 2 },
        { "asteroids", "Asteroids", StoneType.Asteroid, 3 },
        { "ceres", "Ceres", StoneType.Ceres, 3 },
        { "europa", "Europa", StoneType.Europa, 3 },
        { "ganymed", "Ganymede", StoneType.Ganymede, 3 },
        { "callisto", "Callisto", StoneType.Callisto, 3 },
        { "iojupiter", "Io", StoneType.Io, 4 },
        { "venus", "Venus", StoneType.Venus, 4 },
        { "mercury", "Mercury", StoneType.Mercury, 4 },
        { "enceladus", "Enceladus", StoneType.Enceladus, 5 },
        { "titan", "Titan", StoneType.Titan, 5 },
        { "miranda", "Miranda", StoneType.Miranda, 5 },
        { "oberon", "Oberon", StoneType.Oberon, 5 },
        { "proteus", "Proteus", StoneType.Proteus, 6 },
        { "triton", "Triton", StoneType.Triton, 6 },
        { "pluto", "Pluto", StoneType.Pluto, 7 },
        { "haumea", "Haumea", StoneType.Haumea, 7 },
        { "makemake", "Makemake", StoneType.MakeMake, 7 },
        { "centauribb", "Alpha Centauri Bb", StoneType.AlphaCentauri, 8 },
        { "tcetie", "T Ceti E", StoneType.TCetiE, 8 },
        { "vega1", "Vega B", StoneType.VegaB, 8 },
        { "barnarda4", "Barnarda E", StoneType.BarnardaE, 8 },
        { "barnarda5", "Barnarda F", StoneType.BarnardaF, 8 },
        { "horus", "Horus", StoneType.Horus, 9 },
        { "anubis", "Anubis", StoneType.AnubisAndMaahes, 9 },
        { "maahes", "Maahes", StoneType.AnubisAndMaahes, 9 },
    };
    // spotless:on

    public static final Body[] BODIES;
    private static final Map<String, Body> BY_NAME = new LinkedHashMap<>();

    static {
        BODIES = new Body[TABLE.length];
        for (int i = 0; i < TABLE.length; i++) {
            Object[] r = TABLE[i];
            BODIES[i] = new Body(i, (String) r[0], (String) r[1], (StoneType) r[2], (Integer) r[3]);
            BY_NAME.put(BODIES[i].dimName, BODIES[i]);
        }
    }

    /** dimension id -> body (null value = not a body with a stone). Dimension ids don't change while running. */
    private static final Map<Integer, Body> BY_DIM = new HashMap<>();
    private static final Map<String, Integer> DIM_OF = new HashMap<>();

    private PlanetStones() {}

    public static Map<String, Body> bodies() {
        return Collections.unmodifiableMap(BY_NAME);
    }

    public static Body byName(String dimName) {
        return BY_NAME.get(dimName);
    }

    /** The body a world is, or null (Overworld, Nether, bodies without a GT stone). Cached per dimension id. */
    public static Body body(World w) {
        if (w == null || w.provider == null) return null;
        int id = w.provider.dimensionId;
        if (BY_DIM.containsKey(id)) return BY_DIM.get(id);
        Body b = null;
        try {
            b = BY_NAME.get(DimensionDef.getDimensionName(w));
        } catch (Throwable t) {
            GTNHNihilo.LOG.debug("No dimension name for {}", id, t);
        }
        BY_DIM.put(id, b);
        return b;
    }

    /** The main stone of the world's body, or null. */
    public static ImmutableBlockMeta stone(World w) {
        Body b = body(w);
        return b == null ? null : b.block();
    }

    /** Stone item for the Stone Barrel, or null if this world has no planet stone. */
    public static ItemStack stoneStack(World w) {
        Body b = body(w);
        return b == null ? null : b.stack(1);
    }

    /**
     * Dimension id of a body by its GalacticGreg name, or null if it isn't registered. Scans the registered
     * dimensions once (providers are created, not worlds loaded).
     */
    public static Integer dimensionId(String dimName) {
        if (DIM_OF.isEmpty()) {
            for (Integer id : DimensionManager.getStaticDimensionIDs()) {
                String n = celestialName(id);
                if (n != null) DIM_OF.putIfAbsent(n, id);
            }
            DIM_OF.put("", Integer.MIN_VALUE); // scanned marker
        }
        return DIM_OF.get(dimName);
    }

    /** Galacticraft celestial body name of a dimension (what GalacticGreg keys on), or null. */
    private static String celestialName(int id) {
        try {
            World loaded = DimensionManager.getWorld(id);
            WorldProvider p = loaded != null ? loaded.provider : DimensionManager.createProviderFor(id);
            if (p == null) return null;
            Object body = p.getClass()
                .getMethod("getCelestialBody")
                .invoke(p);
            if (body == null) return null;
            Object name = body.getClass()
                .getMethod("getName")
                .invoke(body);
            return name instanceof String s ? s : null;
        } catch (Throwable t) {
            return null;
        }
    }

    /** Cobblestone, or the body's stone: what a landing platform's centre is made of. */
    public static Block platformCentre(World w, int[] metaOut) {
        ImmutableBlockMeta s = stone(w);
        if (s == null) {
            metaOut[0] = 0;
            return Blocks.cobblestone;
        }
        metaOut[0] = s.getBlockMeta();
        return s.getBlock();
    }
}
