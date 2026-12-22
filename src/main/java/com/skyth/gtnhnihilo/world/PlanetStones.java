package com.skyth.gtnhnihilo.world;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.common.DimensionManager;

import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;
import com.skyth.gtnhnihilo.recipe.Stacks;

import galacticgreg.api.enums.DimensionDef;
import gregtech.api.enums.StoneType;

/**
 * Which stone a space body is made of. Not our own table: every body uses the main stone of GT's own {@link StoneType}
 * for it (the stone GT puts its ores in there), looked up by GalacticGreg's dimension name
 * ({@link DimensionDef#getDimensionName(World)}). Bodies GT has no stone type for (Ross128b/ba, Barnarda C, Kuiper
 * Belt, Mehen Belt, Neper, Seth) have none; their landing platforms are all cobblestone.
 */
public final class PlanetStones {

    /** One space body with its own GT stone. */
    public static final class Body {

        /** GalacticGreg dimension name ("moon", "iojupiter"). */
        public final String dimName;
        public final String display;
        public final StoneType stone;
        /** GTNH rocket tier (the tier of the quest chapter that goes there). */
        public final int tier;

        Body(String dimName, String display, StoneType stone, int tier) {
            this.dimName = dimName;
            this.display = display;
            this.stone = stone;
            this.tier = tier;
        }

        /** Blocks lying over the stone, top one first (item specs); empty if the stone is the surface. */
        public List<String> layers() {
            for (String[] r : LAYERS) if (r[0].equals(dimName)) return Arrays.asList(r)
                .subList(1, r.length);
            return Collections.emptyList();
        }

        /** The surface block: what cobblestone is to stone. Null if it has none. */
        public ItemStack surface() {
            return layers().isEmpty() ? null : Stacks.resolve(layers().get(0), 1);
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

    /** Body name, then the blocks over its stone from the top down ({@link Body#layers}). */
    private static final String[][] LAYERS = {
        { "moon", "GalacticraftCore:tile.moonBlock@5", "GalacticraftCore:tile.moonBlock@3" },
        { "mars", "GalacticraftMars:tile.mars@5", "GalacticraftMars:tile.mars@6" },
        { "phobos", "GalaxySpace:phobosblocks@0", "GalaxySpace:phobosblocks@1" },
        { "deimos", "GalaxySpace:deimosblocks@0" },
        { "asteroids", "GalacticraftMars:tile.asteroidsBlock@0", "GalacticraftMars:tile.asteroidsBlock@2" },
        { "ceres", "GalaxySpace:ceresblocks@0" },
        { "europa", "GalaxySpace:europagrunt@0" },
        { "ganymed", "GalaxySpace:ganymedeblocks@0" },
        { "callisto", "GalaxySpace:callistoblocks@0" },
        { "iojupiter", "GalaxySpace:ioblocks@1", "GalaxySpace:ioblocks@0" },
        { "venus", "GalaxySpace:venusblocks@0" },
        { "mercury", "GalaxySpace:mercuryblocks@0", "GalaxySpace:mercuryblocks@1" },
        { "enceladus", "GalaxySpace:enceladusblocks@0", "GalaxySpace:enceladusblocks@3" },
        { "titan", "GalaxySpace:titanblocks@0", "GalaxySpace:titanblocks@1" },
        { "miranda", "GalaxySpace:mirandablocks@0", "GalaxySpace:mirandablocks@1" },
        { "oberon", "GalaxySpace:oberonblocks@0", "GalaxySpace:oberonblocks@1" },
        { "proteus", "GalaxySpace:proteusblocks@0", "GalaxySpace:proteusblocks@1" },
        { "triton", "GalaxySpace:tritonblocks@0", "GalaxySpace:tritonblocks@1" },
        { "pluto", "GalaxySpace:plutoblocks@0", "GalaxySpace:plutoblocks@4" },
        { "makemake", "GalaxySpace:makemakegrunt@0" },
        { "centauribb", "GalaxySpace:acentauribbgrunt@0" },
        { "tcetie", "GalaxySpace:tcetieblocks@0", "GalaxySpace:tcetieblocks@1" },
        { "vega1", "GalaxySpace:vegabgrunt@0" },
        { "barnarda4", "GalaxySpace:barnardaEgrunt@0" },
        { "barnarda5", "GalaxySpace:barnardaFgrunt@0" },
        { "horus", "GalacticraftAmunRa:tile.baseFalling@0" },
        { "anubis", "GalacticraftAmunRa:tile.baseBlockGround@1" },
    };
    // spotless:on

    public static final Body[] BODIES;
    private static final Map<String, Body> BY_NAME = new HashMap<>();

    static {
        BODIES = new Body[TABLE.length];
        for (int i = 0; i < TABLE.length; i++) {
            Object[] r = TABLE[i];
            BODIES[i] = new Body((String) r[0], (String) r[1], (StoneType) r[2], (Integer) r[3]);
            BY_NAME.put(BODIES[i].dimName, BODIES[i]);
        }
    }

    /**
     * Dimension id -> body (empty = not a body with a stone). Dimension ids don't change while running. Concurrent: the
     * client's liquids ask too.
     */
    private static final Map<Integer, Optional<Body>> BY_DIM = new ConcurrentHashMap<>();
    /** Galacticraft body name -> dimension id; null until first asked. */
    private static Map<String, Integer> dimOf;

    private PlanetStones() {}

    public static Body byName(String dimName) {
        return BY_NAME.get(dimName);
    }

    /** The body a world is, or null (Overworld, Nether, bodies without a GT stone). Cached per dimension id. */
    public static Body body(World w) {
        Optional<Body> known = BY_DIM.get(w.provider.dimensionId);
        if (known == null) {
            known = Optional.ofNullable(BY_NAME.get(dimName(w)));
            BY_DIM.put(w.provider.dimensionId, known);
        }
        return known.orElse(null);
    }

    private static String dimName(World w) {
        try {
            return DimensionDef.getDimensionName(w);
        } catch (RuntimeException e) {
            return null; // a Galacticraft dimension without a celestial body
        }
    }

    /** The main stone of the world's body, or null. */
    public static ImmutableBlockMeta stone(World w) {
        Body b = body(w);
        return b == null ? null : b.block();
    }

    /**
     * Dimension id of a body by its GalacticGreg name, or null if it isn't registered. Scans the registered
     * dimensions once (providers are created, not worlds loaded).
     */
    public static Integer dimensionId(String dimName) {
        if (dimOf == null) {
            Map<String, Integer> found = new HashMap<>();
            for (Integer id : DimensionManager.getStaticDimensionIDs()) {
                String n = celestialName(id);
                if (n != null) found.putIfAbsent(n, id);
            }
            dimOf = found;
        }
        return dimOf.get(dimName);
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
}
