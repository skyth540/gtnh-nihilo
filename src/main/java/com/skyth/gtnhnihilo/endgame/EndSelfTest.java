package com.skyth.gtnhnihilo.endgame;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import net.minecraftforge.common.DimensionManager;

import com.skyth.gtnhnihilo.Check;
import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.world.PlanetStones;

import cpw.mods.fml.common.Loader;
import gregtech.api.interfaces.IRecipeMap;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/** Headless checks for the End and endgame recipes, called from SelfTest on a dedicated server with every dim. */
public final class EndSelfTest {

    private EndSelfTest() {}

    public static void run(Check c) {
        if (Config.endgame) recipes(c);
        WorldServer end = DimensionManager.getWorld(1);
        if (end == null) {
            DimensionManager.initDimension(1);
            end = DimensionManager.getWorld(1);
        }
        if (end == null) {
            c.check("end: End world loads", false, "");
            return;
        }
        arrivalPlatform(end, c);
        if (Config.voidBosses && Config.voidEnabled) {
            dragon(end, c);
            chaosIsland(end, c);
        }
    }

    private static void recipes(Check c) {
        c.check(
            "end: HV Assembler makes End Portal Frames",
            makes(RecipeMaps.assemblerRecipes, SkyEndgame.endPortalFrame),
            "");
        c.check(
            "end: HV Chemical Reactor makes end stone",
            makes(RecipeMaps.chemicalReactorRecipes, SkyEndgame.endStone)
                && makes(RecipeMaps.multiblockChemicalReactorRecipes, SkyEndgame.endStone),
            "");
        c.check(
            "end: EV Assembler makes the obelisk placer",
            SkyEndgame.obeliskPlacer != null && makes(RecipeMaps.assemblerRecipes, SkyEndgame.obeliskPlacer),
            "");
        c.check(
            "end: Mixer makes steeleaf dust",
            SkyEndgame.steeleafDust != null && makes(RecipeMaps.mixerRecipes, SkyEndgame.steeleafDust),
            "");
        c.check(
            "end: Assembler makes knightmetal",
            SkyEndgame.knightmetalIngot != null && makes(RecipeMaps.assemblerRecipes, SkyEndgame.knightmetalIngot),
            "");
        c.check(
            "twilight: Assembler makes every boss egg's proof (Nagastone, Lich Bone, Mazestone, smoking block, Underbrick)",
            SkyEndgame.twilightProofs == 5,
            SkyEndgame.twilightProofs + " recipes");
        int found = 0;
        for (ItemStack s : PlanetSurfaces.MADE.values())
            if (makes(RecipeMaps.compressorRecipes, s) || makes(RecipeMaps.chemicalBathRecipes, s)) found++;
        c.check(
            "planets: Compressor and Chemical Bath make every surface block (the Eye of Harmony's planet blocks need them)",
            found == PlanetSurfaces.expected(),
            found + " of " + PlanetSurfaces.expected() + ": " + PlanetSurfaces.MADE.keySet());
        PlanetStones.Body mars = PlanetStones.byName("mars");
        ItemStack smelted = mars.surface() == null ? null
            : FurnaceRecipes.smelting()
                .getSmeltingResult(mars.surface());
        c.check(
            "planets: the surface block smelts into the stone, like cobblestone",
            mars.block() == null || smelted != null && GTUtility.areStacksEqual(smelted, mars.stack(1)),
            String.valueOf(smelted));
    }

    private static boolean makes(IRecipeMap map, ItemStack out) {
        if (out == null || !(map instanceof RecipeMap<?>m)) return false;
        for (GTRecipe r : m.getAllRecipes()) if (r.mOutputs != null && r.mOutputs.length > 0
            && GTUtility.areStacksEqual(r.mOutputs[0], out)
            && r.mOutputs[0].stackSize == out.stackSize) return true;
        return false;
    }

    /** Arriving in the End: the End's teleporter builds the vanilla obsidian platform under the arrival spot. */
    private static void arrivalPlatform(WorldServer end, Check c) {
        int x = 300, y = 60, z = 300;
        end.theChunkProviderServer.loadChunk(x >> 4, z >> 4);
        Entity e = new EntityPig(end);
        e.setLocationAndAngles(x + 0.5, y, z + 0.5, 0, 0);
        end.getDefaultTeleporter()
            .placeInPortal(e, x + 0.5, y, z + 0.5, 0);
        int obsidian = 0;
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) if (end.getBlock(x + dx, y - 2, z + dz) == Blocks.obsidian) obsidian++;
        c.check("end: arrival platform (obsidian 5x5)", obsidian == 25, "obsidian=" + obsidian);
    }

    /** Loading the centre populates chunk (0,0), whose stock decorator spawns the dragon. */
    private static void dragon(WorldServer end, Check c) {
        boolean existed = end.theChunkProviderServer.chunkExists(0, 0) || onDisk(end, 0, 0);
        for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) end.theChunkProviderServer.loadChunk(cx, cz);
        Chunk centre = end.getChunkFromChunkCoords(0, 0);
        String found = null;
        for (Object o : end.loadedEntityList) {
            if (!(o instanceof IBossDisplayData) || !(o instanceof Entity e)) continue;
            String cls = e.getClass()
                .getName();
            if (cls.contains("Dragon")) found = cls;
        }
        if (existed && found == null) c.check(
            "end: dragon (End centre generated before this test; killed or older build)",
            centre.isTerrainPopulated,
            "no dragon loaded");
        else c.check(
            "end: dragon spawned at the End centre",
            centre.isTerrainPopulated && found != null,
            "populated=" + centre.isTerrainPopulated + " dragon=" + found + (existed ? " (existing End)" : ""));
    }

    /** A chunk next to the first chaos island gets Draconic Evolution's island blocks. */
    private static void chaosIsland(WorldServer end, Check c) {
        ChunkCoordinates centre = VoidBosses.chaosCentre(625, 0); // DE default grid: island at (10000, 0)
        if (centre == null) {
            c.check(
                "end: chaos island near x=10000",
                !Loader.isModLoaded("DraconicEvolution"),
                "no island centre (separation changed or islands off)");
            return;
        }
        // 30-55 blocks from the centre: island body, but not the chunk that holds the guardian and core
        int tx = (centre.posX - 40) >> 4, tz = (centre.posZ + 24) >> 4;
        for (int cx = tx - 1; cx <= tx + 1; cx++)
            for (int cz = tz - 1; cz <= tz + 1; cz++) end.theChunkProviderServer.loadChunk(cx, cz);
        Chunk ch = end.getChunkFromChunkCoords(tx, tz);
        int blocks = 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 64; y < 160; y++) {
            Block b = ch.getBlock(x, y, z);
            if (b == Blocks.end_stone || b == Blocks.obsidian) blocks++;
        }
        c.check(
            "end: chaos island generates in the void End",
            ch.isTerrainPopulated && blocks > 50,
            "centre=" + centre.posX + "," + centre.posZ + " chunk=" + tx + "," + tz + " blocks=" + blocks);
    }

    private static boolean onDisk(WorldServer w, int cx, int cz) {
        return w.theChunkProviderServer.currentChunkLoader instanceof AnvilChunkLoader a && a.chunkExists(w, cx, cz);
    }
}
