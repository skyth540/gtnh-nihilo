package com.skyth.gtnhnihilo;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.skyth.gtnhnihilo.content.AirSelfTest;
import com.skyth.gtnhnihilo.content.PlacementSelfTest;
import com.skyth.gtnhnihilo.content.PlantSelfTest;
import com.skyth.gtnhnihilo.content.SluiceSelfTest;
import com.skyth.gtnhnihilo.endgame.DungeonSelfTest;
import com.skyth.gtnhnihilo.endgame.EndSelfTest;
import com.skyth.gtnhnihilo.living.SkyLiving;
import com.skyth.gtnhnihilo.magic.MagicSelfTest;
import com.skyth.gtnhnihilo.magic.NodeSeedSelfTest;
import com.skyth.gtnhnihilo.magic.SkyMagic;
import com.skyth.gtnhnihilo.peltier.PeltierSelfTest;
import com.skyth.gtnhnihilo.recipe.AE2SelfTest;
import com.skyth.gtnhnihilo.recipe.GapSelfTest;
import com.skyth.gtnhnihilo.recipe.NeiLayoutSelfTest;
import com.skyth.gtnhnihilo.recipe.PoolSelfTest;
import com.skyth.gtnhnihilo.recipe.RecipeFitSelfTest;
import com.skyth.gtnhnihilo.recipe.ReclamationPool;
import com.skyth.gtnhnihilo.recipe.SkyRecipeMaps;
import com.skyth.gtnhnihilo.steam.SteamSelfTest;
import com.skyth.gtnhnihilo.voidmine.VoidSelfTest;
import com.skyth.gtnhnihilo.world.FortressFinder;
import com.skyth.gtnhnihilo.world.LandingPlatforms;
import com.skyth.gtnhnihilo.world.NihiloWorldType;
import com.skyth.gtnhnihilo.world.SpaceSelfTest;
import com.skyth.gtnhnihilo.world.StoneGenSelfTest;
import com.skyth.gtnhnihilo.world.VoidChunkProvider;
import com.skyth.gtnhnihilo.world.VoidWorlds;

import cpw.mods.fml.common.Loader;
import gregtech.api.util.GTRecipe;

/**
 * Headless check of the mod's blocks, machines and worlds, run on server start only with
 * -Dgtnhnihilo.selftest=true. Builds test rows far from spawn, drives every block like a player would (fake player,
 * manual ticks) and logs PASS/FAIL lines.
 */
public final class SelfTest {

    private static final List<String> results = new ArrayList<>();
    private static int fails;

    private SelfTest() {}

    public static boolean enabled() {
        return Boolean.getBoolean("gtnhnihilo.selftest");
    }

    public static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        if (w == null) return;
        int x = 5000, y = 100, z = 5000;
        w.getChunkProvider()
            .loadChunk(x >> 4, z >> 4);
        EntityPlayer p = FakePlayerFactory.get(w, new GameProfile(null, "[SkyTest]"));
        p.setPosition(x, y + 2, z);

        try {
            QuestBookSelfTest.testQuestBook();
            MixinSelfTest
                .run(GTNHNihilo.MODID, "com/skyth/gtnhnihilo/mixins", "mixins.gtnhnihilo.refmap.json", SelfTest::check);
            GuideSelfTest.run(SelfTest::check);
            NeiLayoutSelfTest.run(SelfTest::check);
            BlockSelfTest.testPebbling(w, p, x, y, z);
            BlockSelfTest.testSluice(w, p, x + 3, y, z);
            BlockSelfTest.testBarrel(w, p, x + 6, y, z);
            BlockSelfTest.testStoneBarrel(w, p, x + 9, y, z);
            BlockSelfTest.testCrucibles(w, p, x + 12, y, z);
            BlockSelfTest.testReclamation(w, p, x + 15, y, z + 30); // its own 5x5 of grass
            PlantSelfTest.run(w, p, x + 180, y, z + 200, SelfTest::check);
            PlacementSelfTest.run(w, p, x + 400, y, z + 1200, SelfTest::check);
            PoolSelfTest.run(w, p, x + 18, y, z, SelfTest::check);
            GapSelfTest.run(w, x + 300, y, z + 800, SelfTest::check); // rubble, soul sand
            CraftingSelfTest.testCrafting(w);
            CraftingSelfTest.testGridTools(w, p, x + 24, y, z);
            VoidWorldSelfTest.testVoidRescue(w, (EntityPlayerMP) p, x + 40, y, z + 200);
            BlockSelfTest.testThousandSluices(w, x + 100, y, z);
            SluiceSelfTest.run(w, p, x + 200, y, z + 600, SelfTest::check);
            EndSelfTest.run(SelfTest::check); // End access, dragon, chaos island
            FortressFinder.selfTest(SelfTest::check);
            check(
                "void keeps TConstruct's slime island generator, and only it",
                !Loader.isModLoaded("TConstruct") || VoidWorlds.allowedGenerators()
                    .size() == 1,
                VoidWorlds.allowedGenerators()
                    .toString());
            VoidMachineSelfTest.testVoidMachines(w, p, x + 30, y, z + 60);
            SpaceSelfTest.run(SelfTest::check); // landing platform, planet stone, pump
            VoidSelfTest.run(SelfTest::check);
            DungeonSelfTest.run(SelfTest::check);
            StoneGenSelfTest.run(w, x + 80, y, z + 400, SelfTest::check);
            if (Config.steamMachines) SteamSelfTest.run(w, p, x + 60, y, z + 60, SelfTest::check);
            if (Config.dimensionAirs) AirSelfTest.run(x + 140, y, z + 60, SelfTest::check);
            if (Config.peltier) PeltierSelfTest.run(w, x + 120, y, z + 60, SelfTest::check);
            AE2SelfTest.run(SelfTest::check);
            RecipeFitSelfTest.run(SelfTest::check);
            if (Config.nodeSeeds && SkyMagic.thaumcraft)
                NodeSeedSelfTest.run(w, p, x + 60, y, z + 320, SelfTest::check);
            MagicSelfTest.run(w, p, x + 60, y, z + 260, SelfTest::check);
            // in a chunk of its own: it repaints biomes
            SkyLiving.selfTest(w, p, x + 40, y, z + 120, SelfTest::check);
            check(
                "world type GTNH Nihilo makes the world void (level-type=gtnhnihilo)",
                NihiloWorldType.is(
                    w.getWorldInfo()
                        .getTerrainType())
                    && VoidWorlds.isVoid(w)
                    && WorldType.parseWorldType("gtnhnihilo") != null,
                String.valueOf(
                    w.getWorldInfo()
                        .getTerrainType()
                        .getWorldTypeName()));
            {
                // ocean world type: registered, counts as a Nihilo world, and its Overworld chunks are water on bedrock
                WorldType ocean = WorldType.parseWorldType("gtnhnihilo_ocean");
                Chunk ch = new Chunk(w, 9000, 9000);
                VoidChunkProvider.fillOcean(ch, Blocks.water, Config.oceanWaterTop);
                int top = Config.oceanWaterTop;
                check(
                    "ocean world type (level-type=gtnhnihilo_ocean): a Nihilo world whose Overworld is water to bedrock",
                    ocean != null && NihiloWorldType.isOcean(ocean)
                        && NihiloWorldType.is(ocean)
                        && ch.getBlock(3, 0, 3) == Blocks.bedrock
                        && ch.getBlock(3, 1, 3) == Blocks.water
                        && ch.getBlock(15, top, 15) == Blocks.water
                        && ch.getBlock(3, top + 1, 3) == Blocks.air
                        && Config.oceanBiomeId == 0,
                    (ocean == null ? "no type" : ocean.getWorldTypeName()) + " top "
                        + top
                        + " island "
                        + Config.spawnIslandHeight);
            }
            if (VoidWorlds.isOceanOverworld(w.provider)) check(
                "ocean world: bedrock, water to y " + Config.oceanWaterTop
                    + ", ocean biome, the starting dirt level with the sea and its tree",
                w.getBlock(40, 0, 40) == Blocks.bedrock && w.getBlock(40, 30, 40) == Blocks.water
                    && w.getBlock(40, Config.oceanWaterTop, 40) == Blocks.water
                    && w.getBlock(40, Config.oceanWaterTop + 1, 40) == Blocks.air
                    && w.getBlock(0, Config.oceanWaterTop, 0) == Blocks.dirt
                    && w.getBlock(0, Config.oceanWaterTop + 1, 0) == Blocks.log
                    && w.getBiomeGenForCoords(40, 40) == BiomeGenBase.ocean,
                w.getBlock(40, 30, 40) + " "
                    + w.getBlock(0, Config.oceanWaterTop, 0)
                    + " "
                    + w.getBiomeGenForCoords(40, 40).biomeName);
            if (VoidWorlds.isOceanOverworld(w.provider)) {
                boolean pig = false;
                for (Object o : w.getBiomeGenForCoords(40, 40)
                    .getSpawnableList(EnumCreatureType.creature))
                    if (((BiomeGenBase.SpawnListEntry) o).entityClass == EntityPig.class) pig = true;
                check("ocean world: farm animals spawn on grass laid over the sea", pig, "");
                // the other dimensions get their own seas: lava in the Nether, Ender Goo in the End, water in Twilight
                StringBuilder seas = new StringBuilder();
                boolean ok = true;
                for (int dim : new int[] { -1, 1, 7 }) {
                    WorldServer d = DimensionManager.getWorld(dim);
                    if (d == null) {
                        DimensionManager.initDimension(dim);
                        d = DimensionManager.getWorld(dim);
                    }
                    VoidWorlds.Sea sea = VoidWorlds.sea(d);
                    boolean here = d != null && sea != null
                        && d.getBlock(4000, 0, 4000) == Blocks.bedrock
                        && d.getBlock(4000, sea.top, 4000) == sea.block
                        && d.isAirBlock(4000, sea.top + 1, 4000);
                    ok &= here;
                    seas.append(dim)
                        .append('=')
                        .append(sea == null ? "none" : sea.block.getUnlocalizedName() + ":" + sea.top)
                        .append(here ? " ok " : " BAD ");
                }
                WorldServer moon = null;
                for (WorldServer d : DimensionManager.getWorlds()) if (LandingPlatforms.isSpace(d)) moon = d;
                check(
                    "ocean world: lava sea in the Nether, Ender Goo in the End, water in the Twilight Forest; space stays void",
                    ok && (moon == null || VoidWorlds.sea(moon) == null),
                    seas + (moon == null ? "no space world loaded" : "space " + moon.provider.getDimensionName()));
            }
            check(
                "NEI maps filled",
                SkyRecipeMaps.SLUICE.getAllRecipes()
                    .size() >= 15
                    && SkyRecipeMaps.BARREL.getAllRecipes()
                        .size() >= 4
                    && SkyRecipeMaps.CRUCIBLE.getAllRecipes()
                        .size() >= 6
                    && SkyRecipeMaps.CRUCIBLE_FIRED.getAllRecipes()
                        .size() >= 5
                    && SkyRecipeMaps.CRUCIBLE_HEAT.getAllRecipes()
                        .size() == 2
                    && SkyRecipeMaps.RECLAMATION.getAllRecipes()
                        .size()
                        >= 3 + planetPools()
                            + ReclamationPool.soilPools()
                                .size()
                            + (ReclamationPool.netherEntries()
                                .isEmpty() ? 0 : 1) // Overworld (2 pages), Twilight Forest, End, Nether, planets
                    && SkyRecipeMaps.RECLAMATION.getAllRecipes()
                        .iterator()
                        .next().mInputs.length == 3 // bone meal, soils, the world's icon
                    && SkyRecipeMaps.PEBBLING.getAllRecipes()
                        .size() == 2,
                "sluice=" + SkyRecipeMaps.SLUICE.getAllRecipes()
                    .size()
                    + " barrel="
                    + SkyRecipeMaps.BARREL.getAllRecipes()
                        .size()
                    + " crucible="
                    + SkyRecipeMaps.CRUCIBLE.getAllRecipes()
                        .size()
                    + " heat="
                    + SkyRecipeMaps.CRUCIBLE_HEAT.getAllRecipes()
                        .size());
            boolean fireIcon = false;
            for (GTRecipe r : SkyRecipeMaps.CRUCIBLE_HEAT.getAllRecipes())
                fireIcon |= r.mInputs[0].getItem() == Item.getItemFromBlock(Blocks.fire);
            check("Crucible Heat page shows Fire for the fire row", fireIcon, "");
        } catch (Throwable t) {
            fails++;
            results.add("FAIL exception: " + t);
            GTNHNihilo.LOG.error("Self-test exception", t);
        }
        for (String r : results) GTNHNihilo.LOG.info("[selftest] {}", r);
        GTNHNihilo.LOG.info("[selftest] DONE: {} checks, {} failed", results.size(), fails);
    }

    static void check(String name, boolean ok, String detail) {
        if (!ok) fails++;
        results.add((ok ? "PASS " : "FAIL ") + name + (detail.isEmpty() ? "" : " (" + detail + ")"));
    }

    static void hold(EntityPlayer p, ItemStack s) {
        p.inventory.setInventorySlotContents(p.inventory.currentItem, s);
    }

    static List<ItemStack> collectDrops(WorldServer w, int x, int y, int z) {
        List<ItemStack> out = new ArrayList<>();
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x - 2, y - 2, z - 2, x + 3, y + 4, z + 3);
        for (Object o : w.getEntitiesWithinAABB(EntityItem.class, box)) {
            EntityItem e = (EntityItem) o;
            if (e.isDead) continue; // removed only on the next world tick
            out.add(e.getEntityItem());
            e.setDead();
        }
        return out;
    }

    static String names(List<ItemStack> l) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < Math.min(l.size(), 8); i++) b.append(
            l.get(i)
                .getDisplayName())
            .append(i < l.size() - 1 ? ", " : "");
        if (l.size() > 8) b.append("...");
        return b.toString();
    }

    static boolean hasCraftingRecipe(ItemStack want) {
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) {
            ItemStack out = ((IRecipe) o).getRecipeOutput();
            if (out != null && out.getItem() == want.getItem() && out.getItemDamage() == want.getItemDamage())
                return true;
        }
        return false;
    }

    static ItemStack craft(WorldServer w, int size, ItemStack... grid) {
        InventoryCrafting inv = new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(EntityPlayer p) {
                return true;
            }
        }, size, size);
        for (int i = 0; i < grid.length && i < size * size; i++)
            inv.setInventorySlotContents(i, grid[i] == null ? null : grid[i].copy());
        return CraftingManager.getInstance()
            .findMatchingRecipe(inv, w);
    }

    private static int planetPools() {
        int n = 0;
        for (ReclamationPool.PlanetPool p : ReclamationPool.planetPools()) if (!p.entries()
            .isEmpty()) n++;
        return n;
    }
}
