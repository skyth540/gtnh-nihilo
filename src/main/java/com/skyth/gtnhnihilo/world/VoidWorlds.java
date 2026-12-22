package com.skyth.gtnhnihilo.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.GTNHNihilo;

import cpw.mods.fml.common.IWorldGenerator;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.ReflectionHelper;

/** Decides which dimensions are void and wraps their terrain generators. */
public final class VoidWorlds {

    private static final Class<?> ORBIT = find("micdoodle8.mods.galacticraft.api.world.IOrbitDimension");

    /**
     * Provider classes that keep their terrain: the config's, plus space stations and Amun-Ra motherships (their
     * generator only builds the starter base). Asked every tick for every player, so remembered per class.
     */
    private static final ClassValue<Boolean> KEEPS_TERRAIN = new ClassValue<Boolean>() {

        @Override
        protected Boolean computeValue(Class<?> c) {
            String name = c.getName();
            if (ORBIT != null && ORBIT.isAssignableFrom(c) || name.contains("amunra.mothership")) return true;
            for (String excluded : Config.voidExcludedProviderClasses)
                if (!excluded.isEmpty() && name.contains(excluded)) return true;
            return false;
        }
    };

    private static List<IWorldGenerator> allowed;

    private VoidWorlds() {}

    /** A class of a mod that may be missing: null then. */
    static Class<?> find(String name) {
        try {
            return Class.forName(name, false, VoidWorlds.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
    }

    public static boolean isVoid(World world) {
        return isVoid(world.provider);
    }

    public static boolean isVoid(WorldProvider provider) {
        if (!Config.voidEnabled) return false;
        // only worlds created as GTNH Nihilo (every dimension shares its world info)
        if (Config.voidOnlyWorldType && !NihiloWorldType.is(worldType(provider))) return false;
        for (int dim : Config.voidExcludedDimensions) if (dim == provider.dimensionId) return false;
        return !KEEPS_TERRAIN.get(provider.getClass());
    }

    /** A provider made outside a world (a dimension scan) only knows its own terrain type. */
    private static WorldType worldType(WorldProvider provider) {
        return provider.worldObj == null ? provider.terrainType
            : provider.worldObj.getWorldInfo()
                .getTerrainType();
    }

    /** The registered mod world generators that Config.voidAllowedGenerators lets run in void dimensions. */
    public static List<IWorldGenerator> allowedGenerators() {
        if (allowed == null) {
            allowed = new ArrayList<>();
            try {
                Set<IWorldGenerator> all = ReflectionHelper
                    .getPrivateValue(GameRegistry.class, null, "worldGenerators");
                for (IWorldGenerator g : all) if (isAllowed(
                    g.getClass()
                        .getName()))
                    allowed.add(g);
            } catch (RuntimeException e) {
                GTNHNihilo.LOG.warn("Can't read the mod world generators; none run in void dimensions", e);
            }
            GTNHNihilo.LOG.info("World generators kept in void dimensions: {}", allowed.size());
        }
        return allowed;
    }

    private static boolean isAllowed(String generator) {
        for (String a : Config.voidAllowedGenerators) if (!a.isEmpty() && generator.contains(a)) return true;
        return false;
    }

    /** GameRegistry.generateWorld for the allowed generators only, with FML's own per-chunk seed. */
    public static void runAllowedGenerators(int chunkX, int chunkZ, World world, IChunkProvider generator,
        IChunkProvider provider) {
        List<IWorldGenerator> gens = allowedGenerators();
        if (gens.isEmpty()) return;
        long worldSeed = world.getSeed();
        Random rand = new Random(worldSeed);
        long xSeed = rand.nextLong() >> 2 + 1L;
        long zSeed = rand.nextLong() >> 2 + 1L;
        long chunkSeed = (xSeed * chunkX + zSeed * chunkZ) ^ worldSeed;
        for (IWorldGenerator g : gens) {
            rand.setSeed(chunkSeed);
            try {
                g.generate(rand, chunkX, chunkZ, world, generator, provider);
            } catch (Throwable t) {
                GTNHNihilo.LOG.warn("World generator {} failed in a void dimension", g.getClass(), t);
            }
        }
    }

    /** Called once per server world when it creates its terrain generator. */
    public static IChunkProvider wrap(WorldServer world, WorldProvider provider, IChunkProvider original) {
        if (original == null || !isVoid(provider)) return original;
        GTNHNihilo.LOG.info(
            "Void terrain for dimension {} ({}), wrapping {}",
            provider.dimensionId,
            provider.getDimensionName(),
            original.getClass()
                .getName());
        boolean runOriginal = Config.voidRunOriginalGenerator && singleBiome(provider) == null;
        return new VoidChunkProvider(world, original, runOriginal);
    }

    /** The one biome a void dimension uses everywhere (the Overworld only), or null to keep its own biome map. */
    public static BiomeGenBase singleBiome(WorldProvider provider) {
        if (provider.dimensionId != 0 || !isVoid(provider)) return null;
        int id = isOceanOverworld(provider) ? Config.oceanBiomeId : Config.overworldBiomeId;
        BiomeGenBase[] list = BiomeGenBase.getBiomeGenArray();
        return id >= 0 && id < list.length ? list[id] : null;
    }

    /** What an ocean-type world fills a dimension with: a fluid block from bedrock (y 0) up to {@link #top}. */
    public static final class Sea {

        public final Block block;
        public final int top;

        Sea(Block block, int top) {
            this.block = block;
            this.top = top;
        }
    }

    /**
     * The sea of a dimension in an ocean-type world (water for the Overworld, lava for the Nether, Ender Goo for the
     * End...), or null: other world types, planets and space stay void.
     */
    public static Sea sea(World w) {
        if (!NihiloWorldType.isOcean(worldType(w.provider)) || !isVoid(w)) return null;
        int dim = w.provider.dimensionId;
        if (dim == 0) return new Sea(Blocks.water, Config.oceanWaterTop);
        if (LandingPlatforms.isSpace(w)) return null;
        String spec = null, other = null;
        for (String line : Config.oceanSeas) {
            int eq = line.indexOf('=');
            if (eq < 0) continue;
            String key = line.substring(0, eq)
                .trim();
            if (key.equals(String.valueOf(dim))) spec = line.substring(eq + 1);
            else if (key.equalsIgnoreCase("other")) other = line.substring(eq + 1);
        }
        return parseSea(spec != null ? spec : other);
    }

    /** "fluid:top level", or null if it isn't one. */
    private static Sea parseSea(String spec) {
        int colon = spec == null ? -1 : spec.lastIndexOf(':');
        if (colon < 0) return null;
        Fluid f = FluidRegistry.getFluid(
            spec.substring(0, colon)
                .trim()
                .toLowerCase(Locale.ENGLISH)); // Forge keeps fluid names in lower case
        try {
            int top = Integer.parseInt(
                spec.substring(colon + 1)
                    .trim());
            return f == null || f.getBlock() == null || top < 1 ? null : new Sea(f.getBlock(), top);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** The Overworld of a world made with the ocean type: water down to bedrock instead of void. */
    public static boolean isOceanOverworld(WorldProvider provider) {
        return provider.dimensionId == 0 && NihiloWorldType.isOcean(worldType(provider));
    }
}
