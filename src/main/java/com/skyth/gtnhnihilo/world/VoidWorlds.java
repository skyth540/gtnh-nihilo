package com.skyth.gtnhnihilo.world;

import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.GTNHNihilo;

/** Decides which dimensions are void and wraps their terrain generators. */
public final class VoidWorlds {

    private VoidWorlds() {}

    public static boolean isVoid(World world) {
        return world != null && isVoid(world.provider);
    }

    public static boolean isVoid(WorldProvider provider) {
        if (!Config.voidEnabled || provider == null) {
            return false;
        }
        if (Config.voidOnlyWorldType) { // only worlds created as GTNH Nihilo (every dimension shares its world info)
            net.minecraft.world.WorldType type = provider.worldObj != null ? provider.worldObj.getWorldInfo()
                .getTerrainType() : provider.terrainType;
            if (!NihiloWorldType.is(type)) return false;
        }
        for (int dim : Config.voidExcludedDimensions) {
            if (dim == provider.dimensionId) {
                return false;
            }
        }
        String cls = provider.getClass()
            .getName();
        // space stations and Amun-Ra motherships: their generator only builds the starter base, keep it
        if (isOrbit(provider) || cls.contains("amunra.mothership")) return false;
        for (String excluded : Config.voidExcludedProviderClasses) {
            if (!excluded.isEmpty() && cls.contains(excluded)) {
                return false;
            }
        }
        return true;
    }

    private static java.util.List<cpw.mods.fml.common.IWorldGenerator> allowed;

    /** The registered mod world generators that Config.voidAllowedGenerators lets run in void dimensions. */
    @SuppressWarnings("unchecked")
    public static java.util.List<cpw.mods.fml.common.IWorldGenerator> allowedGenerators() {
        if (allowed == null) {
            allowed = new java.util.ArrayList<>();
            try {
                java.lang.reflect.Field f = cpw.mods.fml.common.registry.GameRegistry.class
                    .getDeclaredField("worldGenerators");
                f.setAccessible(true);
                for (cpw.mods.fml.common.IWorldGenerator g : (java.util.Set<cpw.mods.fml.common.IWorldGenerator>) f
                    .get(null)) {
                    String n = g.getClass()
                        .getName();
                    for (String a : Config.voidAllowedGenerators) if (!a.isEmpty() && n.contains(a)) {
                        allowed.add(g);
                        break;
                    }
                }
            } catch (Throwable t) {
                GTNHNihilo.LOG.warn("Can't read the mod world generators; none run in void dimensions", t);
            }
            GTNHNihilo.LOG.info("World generators kept in void dimensions: {}", allowed.size());
        }
        return allowed;
    }

    /** GameRegistry.generateWorld for the allowed generators only, with FML's own per-chunk seed. */
    public static void runAllowedGenerators(int chunkX, int chunkZ, World world, IChunkProvider generator,
        IChunkProvider provider) {
        java.util.List<cpw.mods.fml.common.IWorldGenerator> gens = allowedGenerators();
        if (gens.isEmpty()) return;
        long worldSeed = world.getSeed();
        java.util.Random rand = new java.util.Random(worldSeed);
        long xSeed = rand.nextLong() >> 2 + 1L;
        long zSeed = rand.nextLong() >> 2 + 1L;
        long chunkSeed = (xSeed * chunkX + zSeed * chunkZ) ^ worldSeed;
        for (cpw.mods.fml.common.IWorldGenerator g : gens) {
            rand.setSeed(chunkSeed);
            try {
                g.generate(rand, chunkX, chunkZ, world, generator, provider);
            } catch (Throwable t) {
                GTNHNihilo.LOG.warn("World generator {} failed in a void dimension", g.getClass(), t);
            }
        }
    }

    private static Class<?> orbitClass;
    private static boolean orbitLooked;

    private static boolean isOrbit(WorldProvider provider) {
        if (!orbitLooked) {
            orbitLooked = true;
            try {
                orbitClass = Class.forName(
                    "micdoodle8.mods.galacticraft.api.world.IOrbitDimension",
                    false,
                    VoidWorlds.class.getClassLoader());
            } catch (Throwable t) {
                orbitClass = null;
            }
        }
        return orbitClass != null && orbitClass.isInstance(provider);
    }

    /** Called once per server world when it creates its terrain generator. */
    public static IChunkProvider wrap(WorldServer world, WorldProvider provider, IChunkProvider original) {
        if (original == null || original instanceof VoidChunkProvider || !isVoid(provider)) {
            return original;
        }
        GTNHNihilo.LOG.info(
            "Void terrain for dimension {} ({}), wrapping {}",
            provider.dimensionId,
            provider.getDimensionName(),
            original.getClass()
                .getName());
        boolean runOriginal = Config.voidRunOriginalGenerator && singleBiome(provider) == null;
        return new VoidChunkProvider(world, original, runOriginal);
    }

    /**
     * The one biome a void dimension uses everywhere, or null to keep its own biome map. Only the Overworld for now.
     */
    public static BiomeGenBase singleBiome(WorldProvider provider) {
        if (provider == null || provider.dimensionId != 0 || !isVoid(provider)) return null;
        int id = isOceanOverworld(provider) ? Config.oceanBiomeId : Config.overworldBiomeId;
        if (id < 0) return null;
        BiomeGenBase[] list = BiomeGenBase.getBiomeGenArray();
        return id < list.length ? list[id] : null;
    }

    /** What an ocean-type world fills a dimension with: a fluid block from bedrock (y 0) up to {@link #top}. */
    public static final class Sea {

        public final net.minecraft.block.Block block;
        public final int top;

        Sea(net.minecraft.block.Block block, int top) {
            this.block = block;
            this.top = top;
        }
    }

    /**
     * The sea of a dimension in an ocean-type world (water for the Overworld, lava for the Nether, Ender Goo for the
     * End...), or null: other world types, planets and space stay void.
     */
    public static Sea sea(World w) {
        if (w == null || w.provider == null || !isVoid(w)) return null;
        if (!NihiloWorldType.isOcean(
            w.getWorldInfo()
                .getTerrainType()))
            return null;
        int dim = w.provider.dimensionId;
        if (dim == 0) return new Sea(net.minecraft.init.Blocks.water, Config.oceanWaterTop);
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
        if (spec == null) spec = other;
        if (spec == null) return null;
        int colon = spec.lastIndexOf(':');
        if (colon < 0) return null;
        net.minecraftforge.fluids.Fluid f = net.minecraftforge.fluids.FluidRegistry.getFluid(
            spec.substring(0, colon)
                .trim()
                .toLowerCase(java.util.Locale.ENGLISH)); // Forge keeps fluid names in lower case
        int top;
        try {
            top = Integer.parseInt(
                spec.substring(colon + 1)
                    .trim());
        } catch (NumberFormatException e) {
            return null;
        }
        return f == null || f.getBlock() == null || top < 1 ? null : new Sea(f.getBlock(), top);
    }

    /** The Overworld of a world made with the ocean type: water down to bedrock instead of void. */
    public static boolean isOceanOverworld(WorldProvider provider) {
        if (provider == null || provider.dimensionId != 0) return false;
        net.minecraft.world.WorldType type = provider.worldObj != null ? provider.worldObj.getWorldInfo()
            .getTerrainType() : provider.terrainType;
        return NihiloWorldType.isOcean(type);
    }
}
