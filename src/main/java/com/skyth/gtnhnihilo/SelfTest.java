package com.skyth.gtnhnihilo;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fluids.FluidRegistry;

import com.mojang.authlib.GameProfile;
import com.skyth.gtnhnihilo.content.ItemMesh;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.content.TileBarrel;
import com.skyth.gtnhnihilo.content.TileCrucible;
import com.skyth.gtnhnihilo.content.TileSluice;
import com.skyth.gtnhnihilo.recipe.PebblingHandler;
import com.skyth.gtnhnihilo.recipe.SkyRecipeMaps;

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
            testQuestBook();
            GuideSelfTest.run(SelfTest::check);
            com.skyth.gtnhnihilo.recipe.NeiLayoutSelfTest.run(SelfTest::check);
            testPebbling(w, p, x, y, z);
            testSluice(w, p, x + 3, y, z);
            testBarrel(w, p, x + 6, y, z);
            testStoneBarrel(w, p, x + 9, y, z);
            testCrucibles(w, p, x + 12, y, z);
            testReclamation(w, p, x + 15, y, z + 30); // its own 5x5 of grass
            com.skyth.gtnhnihilo.recipe.PoolSelfTest.run(w, p, x + 18, y, z, SelfTest::check);
            com.skyth.gtnhnihilo.recipe.GapSelfTest.run(w, x + 300, y, z + 800, SelfTest::check); // rubble, soul sand
            testCrafting(w);
            testGridTools(w, p, x + 24, y, z);
            testVoidRescue(w, (net.minecraft.entity.player.EntityPlayerMP) p, x + 40, y, z + 200);
            testThousandSluices(w, x + 100, y, z);
            com.skyth.gtnhnihilo.content.SluiceSelfTest.run(w, p, x + 200, y, z + 600, SelfTest::check); // sluice line
            com.skyth.gtnhnihilo.endgame.EndSelfTest.run(SelfTest::check); // End access, dragon, chaos island
            com.skyth.gtnhnihilo.world.FortressFinder.selfTest(SelfTest::check); // nearest Nether fortress
            check(
                "void keeps TConstruct's slime island generator, and only it",
                !cpw.mods.fml.common.Loader.isModLoaded("TConstruct")
                    || com.skyth.gtnhnihilo.world.VoidWorlds.allowedGenerators()
                        .size() == 1,
                com.skyth.gtnhnihilo.world.VoidWorlds.allowedGenerators()
                    .toString());
            testVoidMachines(w, p, x + 30, y, z + 60); // Void Extractor / Pump / Excavator
            com.skyth.gtnhnihilo.world.SpaceSelfTest.run(SelfTest::check); // landing platform, planet stone, pump
            com.skyth.gtnhnihilo.voidmine.VoidSelfTest.run(SelfTest::check); // void machines on Io, Titan, Triton
            com.skyth.gtnhnihilo.endgame.DungeonSelfTest.run(SelfTest::check); // dungeon beacons' boss rooms
            com.skyth.gtnhnihilo.world.StoneGenSelfTest.run(w, x + 80, y, z + 400, SelfTest::check);
            if (Config.steamMachines)
                com.skyth.gtnhnihilo.steam.SteamSelfTest.run(w, p, x + 60, y, z + 60, SelfTest::check);
            if (Config.peltier)
                com.skyth.gtnhnihilo.peltier.PeltierSelfTest.run(w, x + 120, y, z + 60, SelfTest::check);
            com.skyth.gtnhnihilo.recipe.AE2SelfTest.run(SelfTest::check); // AE2 presses
            if (Config.nodeSeeds && com.skyth.gtnhnihilo.magic.SkyMagic.thaumcraft)
                com.skyth.gtnhnihilo.magic.NodeSeedSelfTest.run(w, p, x + 60, y, z + 320, SelfTest::check); // Node Seed
            com.skyth.gtnhnihilo.magic.MagicSelfTest.run(w, p, x + 60, y, z + 260, SelfTest::check); // magic
                                                                                                     // integration
            com.skyth.gtnhnihilo.living.SkyLiving.selfTest(w, p, x + 40, y, z + 120, SelfTest::check); // own chunk: it
                                                                                                       // repaints
                                                                                                       // biomes
            check(
                "world type GTNH Nihilo makes the world void (level-type=gtnhnihilo)",
                com.skyth.gtnhnihilo.world.NihiloWorldType.is(
                    w.getWorldInfo()
                        .getTerrainType())
                    && com.skyth.gtnhnihilo.world.VoidWorlds.isVoid(w)
                    && net.minecraft.world.WorldType.parseWorldType("gtnhnihilo") != null,
                String.valueOf(
                    w.getWorldInfo()
                        .getTerrainType()
                        .getWorldTypeName()));
            {
                // ocean world type: registered, counts as a Nihilo world, and its Overworld chunks are water on bedrock
                net.minecraft.world.WorldType ocean = net.minecraft.world.WorldType.parseWorldType("gtnhnihilo_ocean");
                net.minecraft.world.chunk.Chunk ch = new net.minecraft.world.chunk.Chunk(w, 9000, 9000);
                com.skyth.gtnhnihilo.world.VoidChunkProvider.fillOcean(ch, Blocks.water, Config.oceanWaterTop);
                int top = Config.oceanWaterTop;
                check(
                    "ocean world type (level-type=gtnhnihilo_ocean): a Nihilo world whose Overworld is water to bedrock",
                    ocean != null && com.skyth.gtnhnihilo.world.NihiloWorldType.isOcean(ocean)
                        && com.skyth.gtnhnihilo.world.NihiloWorldType.is(ocean)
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
            if (com.skyth.gtnhnihilo.world.VoidWorlds.isOceanOverworld(w.provider)) check(
                "ocean world: bedrock, water to y " + Config.oceanWaterTop
                    + ", ocean biome, the starting dirt level with the sea and its tree",
                w.getBlock(40, 0, 40) == Blocks.bedrock && w.getBlock(40, 30, 40) == Blocks.water
                    && w.getBlock(40, Config.oceanWaterTop, 40) == Blocks.water
                    && w.getBlock(40, Config.oceanWaterTop + 1, 40) == Blocks.air
                    && w.getBlock(0, Config.oceanWaterTop, 0) == Blocks.dirt
                    && w.getBlock(0, Config.oceanWaterTop + 1, 0) == Blocks.log
                    && w.getBiomeGenForCoords(40, 40) == net.minecraft.world.biome.BiomeGenBase.ocean,
                w.getBlock(40, 30, 40) + " "
                    + w.getBlock(0, Config.oceanWaterTop, 0)
                    + " "
                    + w.getBiomeGenForCoords(40, 40).biomeName);
            if (com.skyth.gtnhnihilo.world.VoidWorlds.isOceanOverworld(w.provider)) {
                boolean pig = false;
                for (Object o : w.getBiomeGenForCoords(40, 40)
                    .getSpawnableList(net.minecraft.entity.EnumCreatureType.creature))
                    if (((net.minecraft.world.biome.BiomeGenBase.SpawnListEntry) o).entityClass
                        == net.minecraft.entity.passive.EntityPig.class) pig = true;
                check("ocean world: farm animals spawn on grass laid over the sea", pig, "");
                // the other dimensions get their own seas: lava in the Nether, Ender Goo in the End, water in Twilight
                StringBuilder seas = new StringBuilder();
                boolean ok = true;
                for (int dim : new int[] { -1, 1, 7 }) {
                    net.minecraft.world.WorldServer d = net.minecraftforge.common.DimensionManager.getWorld(dim);
                    if (d == null) {
                        net.minecraftforge.common.DimensionManager.initDimension(dim);
                        d = net.minecraftforge.common.DimensionManager.getWorld(dim);
                    }
                    com.skyth.gtnhnihilo.world.VoidWorlds.Sea sea = com.skyth.gtnhnihilo.world.VoidWorlds.sea(d);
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
                net.minecraft.world.WorldServer moon = null;
                for (net.minecraft.world.WorldServer d : net.minecraftforge.common.DimensionManager.getWorlds())
                    if (com.skyth.gtnhnihilo.world.LandingPlatforms.isSpace(d)) moon = d;
                check(
                    "ocean world: lava sea in the Nether, Ender Goo in the End, water in the Twilight Forest; space stays void",
                    ok && (moon == null || com.skyth.gtnhnihilo.world.VoidWorlds.sea(moon) == null),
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
                            + com.skyth.gtnhnihilo.recipe.ReclamationPool.soilPools()
                                .size()
                            + (com.skyth.gtnhnihilo.recipe.ReclamationPool.netherEntries()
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
            for (gregtech.api.util.GTRecipe r : SkyRecipeMaps.CRUCIBLE_HEAT.getAllRecipes())
                fireIcon |= r.mInputs[0].getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.fire);
            check("Crucible Heat page shows Fire for the fire row", fireIcon, "");
        } catch (Throwable t) {
            fails++;
            results.add("FAIL exception: " + t);
            GTNHNihilo.LOG.error("Self-test exception", t);
        }
        for (String r : results) GTNHNihilo.LOG.info("[selftest] {}", r);
        GTNHNihilo.LOG.info("[selftest] DONE: {} checks, {} failed", results.size(), fails);
    }

    /** GT tools in a plain crafting grid and on mined blocks: hammer mining, mortar grinding, Dust blocks, Viscera. */
    private static void testGridTools(WorldServer w, EntityPlayer p, int x, int y, int z) {
        ItemStack hammer = gregtech.common.items.MetaGeneratedTool01.INSTANCE.getToolWithStats(
            gregtech.common.items.IDMetaTool01.HARDHAMMER.ID,
            1,
            gregtech.api.enums.Materials.Iron,
            gregtech.api.enums.Materials.Wood,
            null);
        ItemStack mortar = gregtech.common.items.MetaGeneratedTool01.INSTANCE.getToolWithStats(
            gregtech.common.items.IDMetaTool01.MORTAR.ID,
            1,
            gregtech.api.enums.Materials.Iron,
            gregtech.api.enums.Materials.Wood,
            null);
        ItemStack gritDust = com.skyth.gtnhnihilo.recipe.Stacks.resolve("ore:dustStone", 1);
        net.minecraft.item.Item dustItem = net.minecraft.item.Item
            .getItemFromBlock(com.skyth.gtnhnihilo.content.SkyContent.dust);
        {
            // GT's hammer applies Forge Hammer recipes to what it mines: cobble -> gravel -> sand -> Dust block
            p.inventory.setInventorySlotContents(p.inventory.currentItem, hammer.copy());
            net.minecraft.block.Block[] from = { Blocks.cobblestone, Blocks.gravel, Blocks.sand };
            net.minecraft.item.Item[] to = { net.minecraft.item.Item.getItemFromBlock(Blocks.gravel),
                net.minecraft.item.Item.getItemFromBlock(Blocks.sand), dustItem };
            StringBuilder bad = new StringBuilder();
            for (int k = 0; k < 3; k++) {
                java.util.ArrayList<ItemStack> drops = new java.util.ArrayList<>();
                drops.add(new ItemStack(from[k]));
                net.minecraftforge.event.ForgeEventFactory
                    .fireBlockHarvesting(drops, w, from[k], x + 2, y, z, 0, 0, 1f, false, p);
                boolean got = false;
                for (ItemStack d : drops) got |= d != null && d.getItem() == to[k];
                if (!got) bad.append(from[k].getUnlocalizedName())
                    .append(" -> ")
                    .append(drops)
                    .append("; ");
            }
            check("hammer mining: cobble -> gravel -> sand -> Dust block", bad.length() == 0, bad.toString());
            p.inventory.clearInventory(null, -1);
        }
        {
            ItemStack cob = new ItemStack(Blocks.cobblestone), grav = new ItemStack(Blocks.gravel);
            ItemStack hg = craft(w, 3, hammer, cob), mg = craft(w, 3, mortar, grav), mc = craft(w, 3, mortar, cob);
            check("no hammer in the grid: hammer + cobble crafts nothing", hg == null, String.valueOf(hg));
            check(
                "mortar + gravel -> sand",
                mg != null && mg.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.sand),
                String.valueOf(mg));
            check("mortar + cobble -> Stone Dust", mc != null && mc.isItemEqual(gritDust), String.valueOf(mc));
        }
        {
            ItemStack[] nine = new ItemStack[9];
            for (int i = 0; i < 9; i++) nine[i] = gritDust;
            ItemStack b = craft(w, 3, nine);
            check(
                "9 Stone Dust (mortared cobble) pack into a Dust block",
                b != null && b.getItem() == dustItem,
                String.valueOf(b));
        }
        {
            ItemStack meat = com.skyth.gtnhnihilo.recipe.Stacks.resolve("miscutils:item.BasicMetaFood@0", 1);
            ItemStack head = new ItemStack(net.minecraft.init.Items.skull, 1, 3);
            ItemStack v = meat == null ? null : craft(w, 3, meat, meat, meat, meat, head, meat, meat, meat, meat);
            check(
                "player head in 8 Raw Human Meat -> Viscera",
                v != null
                    && "chisel:visceraBlock".equals(net.minecraft.item.Item.itemRegistry.getNameForObject(v.getItem())),
                String.valueOf(v));
            float cv = com.skyth.gtnhnihilo.recipe.BarrelRegistry.compostValue(meat);
            float sum = 0, sum11 = 0;
            for (int i = 0; i < 12; i++) {
                sum = Math.min(1f, sum + cv);
                if (i == 10) sum11 = sum;
            }
            check(
                "12 Raw Human Meat (not 11) compost into a barrel of dirt, twice as slowly",
                meat != null && sum >= 1f
                    && sum11 < 1f
                    && com.skyth.gtnhnihilo.recipe.BarrelRegistry.compostSlow(meat)
                    && !com.skyth.gtnhnihilo.recipe.BarrelRegistry.compostSlow(new ItemStack(Items.rotten_flesh)),
                cv + " -> 11: " + sum11 + ", 12: " + sum);
        }
        {
            net.minecraft.block.Block vb = com.skyth.gtnhnihilo.recipe.VisceraBoneMeal.viscera();
            ItemStack mortarT = gregtech.common.items.MetaGeneratedTool01.INSTANCE.getToolWithStats(
                gregtech.common.items.IDMetaTool01.MORTAR.ID,
                1,
                gregtech.api.enums.Materials.Flint,
                gregtech.api.enums.Materials.Wood,
                null);
            ItemStack hammerT = gregtech.common.items.MetaGeneratedTool01.INSTANCE.getToolWithStats(
                gregtech.common.items.IDMetaTool01.HARDHAMMER.ID,
                1,
                gregtech.api.enums.Materials.Flint,
                gregtech.api.enums.Materials.Wood,
                null);
            ItemStack bm = vb == null ? null : craft(w, 3, mortarT, new ItemStack(vb));
            check(
                "mortar + Viscera -> 1 bone meal",
                bm != null && bm.getItem() == net.minecraft.init.Items.dye
                    && bm.getItemDamage() == 15
                    && bm.stackSize == 1,
                String.valueOf(bm));
            boolean isHammer = com.skyth.gtnhnihilo.recipe.VisceraBoneMeal.isHammer(hammerT),
                mortarNot = !com.skyth.gtnhnihilo.recipe.VisceraBoneMeal.isHammer(mortarT);
            int got = 0, other = 0;
            if (vb != null) for (int i = 0; i < 400; i++) {
                java.util.ArrayList<ItemStack> drops = new java.util.ArrayList<>();
                drops.add(new ItemStack(vb));
                hold(p, hammerT);
                net.minecraftforge.event.world.BlockEvent.HarvestDropsEvent ev = new net.minecraftforge.event.world.BlockEvent.HarvestDropsEvent(
                    0,
                    200,
                    0,
                    w,
                    vb,
                    0,
                    0,
                    1f,
                    drops,
                    p,
                    false);
                new com.skyth.gtnhnihilo.recipe.VisceraBoneMeal().onHarvest(ev);
                for (ItemStack d : drops) if (d.getItem() == net.minecraft.init.Items.dye) got++;
                else other++;
            }
            hold(p, null);
            check(
                "hammered Viscera: about half give bone meal, never the block",
                isHammer && mortarNot && got > 150 && got < 250 && other == 0,
                got + "/400 bone meal, " + other + " other, hammer " + isHammer);
        }
    }

    /** FoodStats.setFoodLevel is client-only; addStats works on the server. */
    private static void setFood(EntityPlayer p, int food) {
        p.getFoodStats()
            .addStats(
                food - p.getFoodStats()
                    .getFoodLevel(),
                0f);
    }

    private static void testVoidRescue(WorldServer w, net.minecraft.entity.player.EntityPlayerMP p, int x, int y,
        int z) {
        w.setBlock(x, y, z, Blocks.stone);
        p.setPosition(x + 0.5, y + 1, z + 0.5);
        p.onGround = true;
        com.skyth.gtnhnihilo.world.VoidRescue.remember(p);
        p.setPosition(x + 0.5, -20, z + 0.5);
        p.fallDistance = 80;
        setFood(p, 0);
        com.skyth.gtnhnihilo.world.VoidRescue.rescue(p);
        int food = p.getFoodStats()
            .getFoodLevel();
        check("void rescue at 0 hunger gives half a bar back", food == 10, food + " hunger");
        net.minecraft.world.EnumDifficulty was = w.difficultySetting;
        w.difficultySetting = net.minecraft.world.EnumDifficulty.HARD;
        boolean hard = com.skyth.gtnhnihilo.world.VoidRescue.rescues(w);
        w.difficultySetting = net.minecraft.world.EnumDifficulty.PEACEFUL;
        boolean peaceful = com.skyth.gtnhnihilo.world.VoidRescue.rescues(w);
        w.difficultySetting = was;
        check("void rescue on Peaceful only (Hard: the void kills as usual)", !hard && peaceful, hard + " " + peaceful);
        setFood(p, 4);
        com.skyth.gtnhnihilo.world.VoidRescue.respawnFood(p);
        int fed = p.getFoodStats()
            .getFoodLevel();
        setFood(p, 18);
        com.skyth.gtnhnihilo.world.VoidRescue.respawnFood(p);
        int capped = p.getFoodStats()
            .getFoodLevel();
        check(
            "respawn in a void world: exactly half a hunger bar",
            fed == 10 && capped == 10,
            fed + " / " + capped + " hunger");
        check(
            "void rescue returns to the last safe spot",
            (int) Math.floor(p.posX) == x && (int) Math.floor(p.posY) == y + 1 && p.fallDistance == 0,
            p.posX + "," + p.posY + "," + p.posZ);
        // arrival over nothing builds a platform; over ground it does nothing
        p.setPosition(x + 10.5, y + 20, z + 0.5);
        com.skyth.gtnhnihilo.world.VoidRescue.arrivalPlatform(p);
        check(
            "arrival platform under a player over the void",
            w.getBlock(x + 10, y + 19, z) == Blocks.cobblestone
                && w.getBlock(x + 12, y + 19, z + 2) == Blocks.cobblestone,
            String.valueOf(w.getBlock(x + 10, y + 19, z)));
        p.setPosition(x + 0.5, y + 1, z + 0.5);
        com.skyth.gtnhnihilo.world.VoidRescue.arrivalPlatform(p);
        check("no platform where there is ground", w.isAirBlock(x + 2, y, z + 2), "");
        p.setPosition(5000, 102, 5000);
        testVoidGraves(w, x + 30, y, z);
    }

    /** A void death's grave goes to spawn: on the spawn block, on top of a sapling there, beside a grown tree. */
    private static void testVoidGraves(WorldServer w, int x, int y, int z) {
        net.minecraft.util.ChunkCoordinates was = w.getSpawnPoint();
        w.setBlock(x, y, z, Blocks.dirt);
        w.setBlockToAir(x, y + 1, z);
        w.setSpawnLocation(x, y + 3, z);
        net.minecraft.util.ChunkCoordinates bare = com.skyth.gtnhnihilo.world.VoidGraves.graveSpot(w);
        w.setBlock(x, y + 1, z, Blocks.sapling);
        net.minecraft.util.ChunkCoordinates sap = com.skyth.gtnhnihilo.world.VoidGraves.graveSpot(w);
        boolean kept = w.getBlock(x, y + 1, z) == Blocks.sapling;
        w.setBlock(x, y + 1, z, Blocks.log);
        w.setBlock(x, y + 2, z, Blocks.log);
        net.minecraft.util.ChunkCoordinates tree = com.skyth.gtnhnihilo.world.VoidGraves.graveSpot(w);
        w.setSpawnLocation(was.posX, was.posY, was.posZ);
        for (int dy = 0; dy <= 2; dy++) w.setBlockToAir(x, y + dy, z);
        check(
            "void death grave: on the spawn block, on a sapling, beside a tree",
            bare.posY == y + 1 && sap.posY == y + 2 && kept && tree.posY == y + 1 && bare.posX == x && bare.posZ == z,
            bare.posY - y + " " + (sap.posY - y) + " " + kept + " " + (tree.posY - y));
        testGraveMerge(w, x + 4, y, z);
    }

    /** A second void death adds its head and meat to the grave already at spawn: one grave, stacks merged. */
    private static void testGraveMerge(WorldServer w, int x, int y, int z) {
        net.minecraft.block.Block grave = (net.minecraft.block.Block) net.minecraft.block.Block.blockRegistry
            .getObject("OpenBlocks:grave");
        if (grave == null || grave == Blocks.air) {
            check("void death grave merge (no OpenBlocks)", true, "");
            return;
        }
        w.setBlock(x, y, z, Blocks.dirt);
        w.setBlock(x, y + 1, z, grave);
        net.minecraft.tileentity.TileEntity t = w.getTileEntity(x, y + 1, z);
        String who = "SkyTester";
        boolean found = false, absent = false;
        int heads = -1, slots = -1;
        try {
            t.getClass()
                .getMethod("setUsername", String.class)
                .invoke(t, who);
            ItemStack head = new ItemStack(net.minecraft.init.Items.skull, 1, 3);
            List<ItemStack> first = new java.util.ArrayList<>();
            first.add(head.copy());
            first.add(new ItemStack(Items.rotten_flesh, 3));
            com.skyth.gtnhnihilo.world.VoidGraves.addToGrave(t, first);
            net.minecraft.util.ChunkCoordinates at = new net.minecraft.util.ChunkCoordinates(x + 2, y + 1, z);
            found = com.skyth.gtnhnihilo.world.VoidGraves.ownGrave(w, at, who) == t;
            absent = com.skyth.gtnhnihilo.world.VoidGraves.ownGrave(w, at, "Someone") == null;
            List<ItemStack> second = new java.util.ArrayList<>();
            second.add(head.copy());
            second.add(new ItemStack(Items.rotten_flesh, 2));
            com.skyth.gtnhnihilo.world.VoidGraves.addToGrave(t, second);
            net.minecraft.inventory.IInventory inv = (net.minecraft.inventory.IInventory) t.getClass()
                .getMethod("getInventory")
                .invoke(t);
            slots = 0;
            heads = 0;
            int flesh = 0;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s == null) continue;
                slots++;
                if (s.getItem() == net.minecraft.init.Items.skull) heads += s.stackSize;
                if (s.getItem() == Items.rotten_flesh) flesh += s.stackSize;
            }
            if (flesh != 5) heads = -flesh;
        } catch (ReflectiveOperationException ex) {
            heads = -100;
        }
        w.setBlockToAir(x, y + 1, z);
        w.setBlockToAir(x, y, z);
        check(
            "void death grave merge: found by owner, heads and meat stack",
            found && absent && heads == 2 && slots == 2,
            found + " " + absent + " heads=" + heads + " slots=" + slots);
    }

    /** 1000 working Bronze Sluices: their server tick must stay well under a millisecond each. */
    private static void testThousandSluices(WorldServer w, int x, int y, int z) {
        List<TileSluice> all = new java.util.ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            int sx = x + (i % 40) * 2, sz = z + (i / 40) * 3;
            w.getChunkProvider()
                .loadChunk(sx >> 4, sz >> 4);
            w.setBlock(sx, y, sz, SkyContent.sluice, 1, 2);
            TileSluice s = (TileSluice) w.getTileEntity(sx, y, sz);
            s.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.FLINT);
            s.fill(null, new net.minecraftforge.fluids.FluidStack(FluidRegistry.WATER, 16000), true);
            s.setInventorySlotContents(0, new ItemStack(Blocks.gravel, 64));
            all.add(s);
        }
        for (TileSluice s : all) s.updateEntity(); // warm up
        long t0 = System.nanoTime();
        int ticks = 200;
        for (int t = 0; t < ticks; t++) for (TileSluice s : all) s.updateEntity();
        double msPerTick = (System.nanoTime() - t0) / 1e6 / ticks;
        check("1000 working sluices cost under 5 ms a tick", msPerTick < 5, String.format("%.3f ms/tick", msPerTick));
        for (int i = 0; i < 1000; i++) w.setBlock(x + (i % 40) * 2, y, z + (i / 40) * 3, Blocks.air, 0, 2);
    }

    private static void check(String name, boolean ok, String detail) {
        if (!ok) fails++;
        results.add((ok ? "PASS " : "FAIL ") + name + (detail.isEmpty() ? "" : " (" + detail + ")"));
    }

    private static void hold(EntityPlayer p, ItemStack s) {
        p.inventory.setInventorySlotContents(p.inventory.currentItem, s);
    }

    private static List<ItemStack> collectDrops(WorldServer w, int x, int y, int z) {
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

    private static String names(List<ItemStack> l) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < Math.min(l.size(), 8); i++) b.append(
            l.get(i)
                .getDisplayName())
            .append(i < l.size() - 1 ? ", " : "");
        if (l.size() > 8) b.append("...");
        return b.toString();
    }

    private static void testPebbling(WorldServer w, EntityPlayer p, int x, int y, int z) {
        int[] still = pebble(w, p, x, y, z, true);
        // stingy: 5% stone dust, 1.2% flint a click (30 and 7 expected)
        check(
            "pebbling grass x600",
            still[0] >= 12 && still[0] <= 60 && still[1] >= 1,
            still[0] + " stone dust, " + still[1] + " flint");
        int[] jump = pebble(w, p, x, y, z, false);
        // jumping loosens the ground: twice the odds (60 expected)
        check("pebbling grass x600 jumping", jump[0] >= 38, jump[0] + " stone dust, " + jump[1] + " flint");
        // the toss comes down on the player: fly it the way an item flies (gravity, move, air drag)
        double px = p.posX, py = p.posY, pz = p.posZ;
        p.setPosition(x + 3.5, y + 1, z - 1.5);
        p.motionX = p.motionZ = 0;
        EntityItem it = new EntityItem(w, x + 0.5, y + 1.1, z + 0.5, new ItemStack(Items.flint));
        PebblingHandler.toss(it, x + 0.5, y + 1.1, z + 0.5, p);
        double ix = x + 0.5, iy = y + 1.1, iz = z + 0.5, best = 99;
        for (int t = 0; t < 30; t++) {
            it.motionY -= 0.04;
            ix += it.motionX;
            iy += it.motionY;
            iz += it.motionZ;
            it.motionX *= 0.98;
            it.motionY *= 0.98;
            it.motionZ *= 0.98;
            if (iy < p.boundingBox.minY - 0.5) break;
            double dx = ix - p.posX, dy = iy - (p.boundingBox.minY + 0.8), dz = iz - p.posZ;
            best = Math.min(best, Math.sqrt(dx * dx + dy * dy + dz * dz));
        }
        p.setPosition(px, py, pz);
        check("pebbling toss reaches the player", best < 0.3, String.format("closest %.2f blocks", best));
    }

    private static int[] pebble(WorldServer w, EntityPlayer p, int x, int y, int z, boolean onGround) {
        w.setBlock(x, y, z, Blocks.grass);
        hold(p, null);
        p.setSneaking(true);
        p.onGround = onGround;
        p.motionY = 0;
        PebblingHandler h = new PebblingHandler();
        for (int i = 0; i < 600; i++) {
            PlayerInteractEvent e = new PlayerInteractEvent(
                p,
                PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,
                x,
                y,
                z,
                1,
                w);
            h.onInteract(e);
        }
        p.setSneaking(false);
        List<ItemStack> d = collectDrops(w, x, y, z);
        int dust = 0, flint = 0;
        for (ItemStack s : d) {
            if (s.getItem() == Items.flint) flint++;
            else if (s.getDisplayName()
                .toLowerCase()
                .contains("stone dust")) dust++;
        }
        return new int[] { dust, flint };
    }

    private static void testSluice(WorldServer w, EntityPlayer p, int x, int y, int z) {
        w.setBlock(x, y, z, SkyContent.sluice, 0, 3); // wooden, low end +Z
        w.setBlock(x, y, z + 2, Blocks.chest); // past the chute
        TileSluice s = (TileSluice) w.getTileEntity(x, y, z);
        net.minecraft.tileentity.TileEntityChest chest = (net.minecraft.tileentity.TileEntityChest) w
            .getTileEntity(x, y, z + 2);
        // no mesh, no water: nothing happens
        hold(p, new ItemStack(Blocks.gravel, 64));
        s.onActivated(p, 1);
        for (int t = 0; t < TileSluice.WOOD_TICKS * 2; t++) s.updateEntity();
        check("sluice idle without mesh/water", s.input != null && s.input.stackSize == 64 && s.contents == null, "");
        check(
            "wooden sluice refuses lava",
            s.fill(null, new net.minecraftforge.fluids.FluidStack(FluidRegistry.LAVA, 1000), false) == 0,
            "");
        hold(p, new ItemStack(SkyContent.mesh, 1, 0));
        s.onActivated(p, 1);
        check("mesh fitted", s.mesh != null && p.getHeldItem() == null, "");
        hold(p, new ItemStack(Items.water_bucket));
        for (int i = 0; i < 4; i++) {
            hold(p, new ItemStack(Items.water_bucket));
            s.onActivated(p, 1);
        }
        check("4 water buckets in", s.tank.getFluidAmount() == 4000, s.tank.getFluidAmount() + " L");
        // raw ore a String Mesh should find in 40 gravel, from the table itself; a fixed seed makes the run repeatable
        float rawPerBlock = 0;
        com.skyth.gtnhnihilo.recipe.DropTable gravel = com.skyth.gtnhnihilo.recipe.SieveRegistry
            .find(new ItemStack(Blocks.gravel), FluidRegistry.WATER, w);
        if (gravel != null) for (com.skyth.gtnhnihilo.recipe.DropTable.Drop d : gravel.getDrops())
            if (d.stack != null && d.stack.getDisplayName()
                .startsWith("Raw ")) rawPerBlock += d.chanceAt(ItemMesh.STRING);
        w.rand.setSeed(540L);
        for (int t = 0; t < TileSluice.WOOD_TICKS * 41 + 10; t++) s.updateEntity();
        // a Wooden Sluice throws its results off the end (a hopper catches them), even with a chest there
        List<ItemStack> all = new ArrayList<>();
        int inChest = 0;
        for (int i = 0; i < chest.getSizeInventory(); i++) if (chest.getStackInSlot(i) != null) inChest++;
        for (Object o : w.getEntitiesWithinAABB(
            net.minecraft.entity.item.EntityItem.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 1, y - 2, z + 1, x + 2, y + 4, z + 4))) {
            ItemStack st = ((net.minecraft.entity.item.EntityItem) o).getEntityItem();
            for (int n = 0; n < st.stackSize; n++) all.add(st);
            ((net.minecraft.entity.item.EntityItem) o).setDead();
        }
        int raw = 0;
        for (ItemStack d : all) if (d.getDisplayName()
            .startsWith("Raw ")) raw++;
        check(
            "string mesh: 40 gravel washed, results thrown off the end, not into the chest",
            s.tank.getFluidAmount() == 0 && s.input.stackSize == 24
                && rawPerBlock * 40 >= 1
                && raw >= 1
                && inChest == 0,
            String.format("%.1f raw expected, ", rawPerBlock * 40) + all.size()
                + " items, "
                + raw
                + " raw ore, "
                + inChest
                + " in chest, "
                + s.tank.getFluidAmount()
                + " L left");
        boolean tierOk = true;
        for (ItemStack d : all) if (d.getDisplayName()
            .contains("Molybdenite")
            || d.getDisplayName()
                .contains("Tantalite"))
            tierOk = false;
        check("string mesh finds no high-tier ore", tierOk, "");
        // swap mesh, sneak-remove
        hold(p, new ItemStack(SkyContent.mesh, 1, 1));
        s.onActivated(p, 1);
        check("mesh swap returns old mesh", ItemMesh.tier(s.mesh) == 1 && p.inventory.hasItem(SkyContent.mesh), "");
        hold(p, null);
        p.setSneaking(true);
        s.onActivated(p, 1);
        p.setSneaking(false);
        check("sneak takes mesh out", s.mesh == null, "");

        // Bronze sluice: lava + crushed netherrack from a "hopper", string mesh
        w.setBlock(x, y + 3, z, SkyContent.sluice, 1, 3);
        TileSluice b = (TileSluice) w.getTileEntity(x, y + 3, z);
        b.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.FLINT);
        int lava = b.fill(null, new net.minecraftforge.fluids.FluidStack(FluidRegistry.LAVA, 4000), true);
        check("bronze sluice takes lava", lava == 4000, lava + " L");
        ItemStack crushedRack = new ItemStack(
            SkyContent.crushed,
            1,
            com.skyth.gtnhnihilo.content.BlockCrushed.NETHERRACK);
        check("bronze sluice takes hopper input", b.canInsertItem(0, crushedRack, 1), "");
        check(
            "plain netherrack is not sluiced (crushed only)",
            !b.canInsertItem(0, new ItemStack(Blocks.netherrack), 1),
            "");
        check("wooden sluice refuses hoppers", !s.canInsertItem(0, new ItemStack(Blocks.gravel), 1), "");
        // expected drops at the Flint Mesh; the check wants at least a third of that
        float perRack = 0;
        com.skyth.gtnhnihilo.recipe.DropTable rackPool = com.skyth.gtnhnihilo.recipe.SieveRegistry
            .find(crushedRack, FluidRegistry.LAVA);
        if (rackPool != null) for (com.skyth.gtnhnihilo.recipe.DropTable.Drop d : rackPool.getDrops())
            perRack += d.chanceAt(ItemMesh.FLINT);
        // 3 stacks: ~0.12 drops a block is too few to count on from one stack
        List<ItemStack> nether = new ArrayList<>();
        for (int batch = 0; batch < 3; batch++) {
            ItemStack in = crushedRack.copy();
            in.stackSize = 64;
            b.setInventorySlotContents(0, in);
            b.fill(null, new net.minecraftforge.fluids.FluidStack(FluidRegistry.LAVA, 8000), true);
            for (int t = 0; t < TileSluice.BRONZE_TICKS * 65; t++) b.updateEntity();
            nether.addAll(collectDrops(w, x, y + 3, z + 2));
        }
        check(
            "192 crushed netherrack washed with lava",
            b.input == null && rackPool != null && nether.size() >= Math.max(1, (int) (192 * perRack / 3)),
            nether.size() + " (expected ~" + String.format("%.1f", 192 * perRack) + "): " + names(nether));

        // A barrel beside a sluice feeds it (no bucket in the Stone Age)
        w.setBlock(x + 4, y + 6, z, SkyContent.sluice, 0, 3);
        w.setBlock(x + 5, y + 6, z, SkyContent.barrel, 0, 3);
        TileSluice fed = (TileSluice) w.getTileEntity(x + 4, y + 6, z);
        TileBarrel rain = (TileBarrel) w.getTileEntity(x + 5, y + 6, z);
        rain.fill(null, new net.minecraftforge.fluids.FluidStack(FluidRegistry.WATER, 1000), true);
        for (int t = 0; t < 25; t++) fed.updateEntity();
        check(
            "sluice draws water from a barrel beside it",
            fed.tank.getFluidAmount() == 1000 && rain.tank.getFluidAmount() == 0,
            fed.tank.getFluidAmount() + " L in sluice, " + rain.tank.getFluidAmount() + " L left in barrel");
    }

    private static void testBarrel(WorldServer w, EntityPlayer p, int x, int y, int z) {
        w.setBlock(x, y, z, SkyContent.barrel, 0, 3);
        TileBarrel b = (TileBarrel) w.getTileEntity(x, y, z);
        // compost
        hold(p, new ItemStack(Blocks.leaves, 8));
        for (int i = 0; i < 8; i++) b.onActivated(p, 1);
        check("barrel compost full after 8 leaves", b.compost >= 1f, "compost=" + b.compost);
        for (int t = 0; t < com.skyth.gtnhnihilo.recipe.BarrelRegistry.COMPOST_TICKS + 100; t++) b.updateEntity();
        check(
            "compost -> dirt",
            b.output != null && b.output.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.dirt),
            String.valueOf(b.output));
        hold(p, null);
        b.onActivated(p, 1);
        check(
            "take dirt by hand",
            b.output == null && p.inventory.hasItem(net.minecraft.item.Item.getItemFromBlock(Blocks.dirt)),
            "");
        // water + dust -> clay
        hold(p, new ItemStack(Items.water_bucket));
        b.onActivated(p, 1);
        check(
            "bucket pours water",
            b.tank.getFluidAmount() == 1000 && p.getHeldItem() != null
                && p.getHeldItem()
                    .getItem() == Items.bucket,
            b.tank.getFluidAmount() + " L, held " + p.getHeldItem());
        hold(p, new ItemStack(SkyContent.dust, 4));
        b.onActivated(p, 1);
        for (int t = 0; t < 210; t++) b.updateEntity();
        check(
            "dust + water -> clay",
            b.output != null && b.output.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.clay)
                && b.tank.getFluidAmount() == 750,
            b.output + ", " + b.tank.getFluidAmount() + " L left");
        b.decrStackSize(1, 1); // hopper pulls it
        hold(p, new ItemStack(Items.bucket));
        b.onActivated(p, 1);
        check("cannot fill bucket from 750 L", b.tank.getFluidAmount() == 750, "");
        check(
            "wooden barrel refuses lava",
            b.fill(null, new net.minecraftforge.fluids.FluidStack(FluidRegistry.LAVA, 1000), false) == 0,
            "");
    }

    private static void testStoneBarrel(WorldServer w, EntityPlayer p, int x, int y, int z) {
        w.setBlock(x, y, z, SkyContent.barrel, 1, 3);
        TileBarrel b = (TileBarrel) w.getTileEntity(x, y, z);
        b.fill(null, new net.minecraftforge.fluids.FluidStack(FluidRegistry.LAVA, 1000), true);
        hold(p, new ItemStack(Items.water_bucket));
        b.onActivated(p, 1);
        for (int t = 0; t < 30; t++) b.updateEntity();
        check(
            "no obsidian mix in the stone barrel (vanilla lava + water does it)",
            b.output == null,
            String.valueOf(b.output));
        hold(p, new ItemStack(Items.glowstone_dust, 3));
        b.onActivated(p, 1);
        for (int t = 0; t < 110; t++) b.updateEntity();
        check(
            "lava + glowstone -> 1 netherrack",
            b.output != null && b.output.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.netherrack)
                && b.output.stackSize == 1,
            String.valueOf(b.output));
    }

    private static void testCrucibles(WorldServer w, EntityPlayer p, int x, int y, int z) {
        w.setBlock(x, y, z, SkyContent.crucible, 0, 3);
        TileCrucible wood = (TileCrucible) w.getTileEntity(x, y, z);
        hold(p, new ItemStack(Blocks.leaves, 8));
        for (int i = 0; i < 8; i++) wood.onActivated(p, 1);
        for (int t = 0; t < 1100; t++) wood.updateEntity();
        check(
            "wooden crucible 8 leaves -> 2000 L water",
            wood.tank.getFluidAmount() == 2000,
            wood.tank.getFluidAmount() + " L");
        hold(p, new ItemStack(Items.bucket));
        wood.onActivated(p, 1);
        check(
            "bucket from crucible",
            p.getHeldItem() != null && p.getHeldItem()
                .getItem() == Items.water_bucket && wood.tank.getFluidAmount() == 1000,
            "held " + p.getHeldItem());

        // fired crucible over a torch
        w.setBlock(x + 1, y - 2, z, Blocks.stone);
        w.setBlock(x + 1, y - 1, z, Blocks.torch, 5, 3);
        w.setBlock(x + 1, y, z, SkyContent.crucible, 1, 3);
        TileCrucible fired = (TileCrucible) w.getTileEntity(x + 1, y, z);
        hold(p, new ItemStack(Blocks.cobblestone, 4));
        for (int i = 0; i < 4; i++) fired.onActivated(p, 1);
        for (int t = 0; t < 7210; t++) fired.updateEntity(); // a bucket in 6 minutes
        check(
            "fired crucible 4 cobble over a torch -> 1000 L lava in 6 minutes",
            fired.tank.getFluidAmount() == 1000 && fired.tank.getFluid()
                .getFluid() == FluidRegistry.LAVA,
            fired.tank.getFluidAmount() + " L");
        // the torch burns out after 4000 L in all and leaves a burnt-out torch that drops a stick
        hold(p, new ItemStack(Blocks.cobblestone, 12));
        for (int i = 0; i < 12; i++) fired.onActivated(p, 1);
        for (int t = 0; t < 3 * 7200 + 30; t++) fired.updateEntity();
        java.util.ArrayList<ItemStack> burntDrops = w.getBlock(x + 1, y - 1, z)
            .getDrops(w, x + 1, y - 1, z, 5, 0);
        check(
            "torch under a crucible burns out after 4000 L, breaks into a stick",
            fired.tank.getFluidAmount() == 4000 && w.getBlock(x + 1, y - 1, z) == SkyContent.burntTorch
                && burntDrops.size() == 1
                && burntDrops.get(0)
                    .getItem() == Items.stick,
            fired.tank.getFluidAmount() + " L, below: " + w.getBlock(x + 1, y - 1, z));
        // breaking and putting back the torch mid-melt doesn't restart its 4000 L
        w.setBlock(x + 1, y - 2, z + 5, Blocks.stone);
        w.setBlock(x + 1, y - 1, z + 5, Blocks.torch, 5, 3);
        w.setBlock(x + 1, y, z + 5, SkyContent.crucible, 1, 3);
        TileCrucible swapped = (TileCrucible) w.getTileEntity(x + 1, y, z + 5);
        hold(p, new ItemStack(Blocks.cobblestone, 8));
        for (int i = 0; i < 8; i++) swapped.onActivated(p, 1);
        for (int t = 0; t < 7210; t++) swapped.updateEntity();
        w.setBlockToAir(x + 1, y - 1, z + 5);
        for (int t = 0; t < 100; t++) swapped.updateEntity();
        w.setBlock(x + 1, y - 1, z + 5, Blocks.torch, 5, 3);
        hold(p, new ItemStack(Blocks.cobblestone, 8));
        for (int i = 0; i < 8; i++) swapped.onActivated(p, 1);
        for (int t = 0; t < 3 * 7200 + 30; t++) swapped.updateEntity();
        check(
            "a torch broken and put back under a crucible still burns out at 4000 L in all",
            swapped.tank.getFluidAmount() == 4000 && w.getBlock(x + 1, y - 1, z + 5) == SkyContent.burntTorch,
            swapped.tank.getFluidAmount() + " L, below: " + w.getBlock(x + 1, y - 1, z + 5));
        // fire: fast, goes out after one bucket; lava is no heat source
        w.setBlock(x + 3, y - 2, z, Blocks.netherrack);
        w.setBlock(x + 3, y - 1, z, Blocks.fire);
        w.setBlock(x + 3, y, z, SkyContent.crucible, 1, 3);
        TileCrucible fiery = (TileCrucible) w.getTileEntity(x + 3, y, z);
        hold(p, new ItemStack(Blocks.cobblestone, 8));
        for (int i = 0; i < 8; i++) fiery.onActivated(p, 1);
        int afterSecond = 0;
        for (int t = 0; t < 1300; t++) {
            fiery.updateEntity();
            if (t == 59) afterSecond = fiery.tank.getFluidAmount(); // 3 s
        }
        w.setBlock(x + 4, y - 1, z, Blocks.lava);
        int lavaHeat = com.skyth.gtnhnihilo.recipe.CrucibleRegistry.heat(w, x + 4, y - 1, z);
        w.setBlockToAir(x + 4, y - 1, z);
        check(
            "fire melts a bucket in a minute and goes out after it; lava gives no heat",
            afterSecond == 50 && fiery.tank.getFluidAmount() == 1000
                && w.getBlock(x + 3, y - 1, z) != Blocks.fire
                && lavaHeat == 0,
            afterSecond + " L after 3 s, "
                + fiery.tank.getFluidAmount()
                + " L, below: "
                + w.getBlock(x + 3, y - 1, z)
                + ", lava heat "
                + lavaHeat);
        w.setBlock(x + 2, y, z, SkyContent.crucible, 1, 3);
        TileCrucible cold = (TileCrucible) w.getTileEntity(x + 2, y, z);
        hold(p, new ItemStack(Blocks.cobblestone, 1));
        cold.onActivated(p, 1);
        for (int t = 0; t < 300; t++) cold.updateEntity();
        check("no heat -> no lava", cold.tank.getFluidAmount() == 0, "");
    }

    private static void testReclamation(WorldServer w, EntityPlayer p, int x, int y, int z) {
        // a 5x5 of grass: like bone meal every plant is placed in the world, and the grass stays grass
        String grass = reclamationField(w, p, x, y, z, Blocks.grass, 200);
        check(
            "reclamation bone meal x200 on grass: every plant placed on the grass, nothing dropped, no ground changed",
            grass.startsWith("ok"),
            grass);
        // sand, stone: the plant that grows only there is put on the block, and stays
        {
            List<String> bad = new java.util.ArrayList<>();
            int grown = 0;
            for (com.skyth.gtnhnihilo.recipe.ReclamationPool.SoilPool sp : com.skyth.gtnhnihilo.recipe.ReclamationPool
                .soilPools()) {
                for (int i = 0; i < 40; i++) {
                    w.setBlock(x, y, z, sp.soils.get(0), 0, 2);
                    w.setBlockToAir(x, y + 1, z);
                    w.setBlockToAir(x, y + 2, z);
                    ItemStack meal = new ItemStack(SkyContent.reclamationBoneMeal, 1);
                    meal.getItem()
                        .onItemUse(meal, p, w, x, y, z, 1, 0.5f, 1f, 0.5f);
                    net.minecraft.block.Block above = w.getBlock(x, y + 1, z);
                    w.notifyBlockOfNeighborChange(x, y + 1, z, Blocks.air);
                    if (above == Blocks.air || w.getBlock(x, y + 1, z) != above) bad.add(
                        sp.key + ":"
                            + above.getUnlocalizedName()
                            + "@"
                            + w.getBlockMetadata(x, y + 1, z)
                            + (w.getBlock(x, y + 1, z) != above ? " broke" : " cantstay"));
                    else grown++;
                    collectDrops(w, x, y, z).forEach(d -> bad.add(sp.key + " dropped " + d.getDisplayName()));
                }
            }
            w.setBlockToAir(x, y + 1, z);
            w.setBlockToAir(x, y + 2, z);
            w.setBlockToAir(x, y, z);
            check(
                "reclamation bone meal on sand and stone grows a plant that stays",
                bad.isEmpty() && grown > 0,
                grown + " grown; " + bad);
        }
        // on netherrack in the Nether: the Nether pool, placed the same way
        WorldServer nether = net.minecraft.server.MinecraftServer.getServer()
            .worldServerForDimension(-1);
        if (!com.skyth.gtnhnihilo.recipe.ReclamationPool.netherEntries()
            .isEmpty() && nether != null) {
            String n = reclamationField(nether, p, 0, 100, 0, Blocks.netherrack, 10);
            check(
                "reclamation bone meal x10 on netherrack in the Nether: Nether plants placed, the netherrack unchanged",
                n.startsWith("ok"),
                n);
            // grass in the Nether, netherrack in the Overworld: nothing
            nether.setBlock(0, 100, 5, Blocks.grass);
            nether.setBlockToAir(0, 101, 5);
            ItemStack rbm = new ItemStack(SkyContent.reclamationBoneMeal, 1);
            boolean usedNether = rbm.getItem()
                .onItemUse(rbm, p, nether, 0, 100, 5, 1, 0.5f, 1f, 0.5f);
            nether.setBlockToAir(0, 100, 5);
            w.setBlock(x, y, z + 6, Blocks.netherrack);
            w.setBlockToAir(x, y + 1, z + 6);
            boolean usedOver = rbm.getItem()
                .onItemUse(rbm, p, w, x, y, z + 6, 1, 0.5f, 1f, 0.5f);
            w.setBlockToAir(x, y, z + 6);
            check(
                "reclamation bone meal does nothing on grass in the Nether or on netherrack in the Overworld",
                !usedNether && !usedOver,
                "nether grass " + usedNether + ", overworld netherrack " + usedOver);
        }
    }

    /**
     * Uses Reclamation Bone Meal {@code uses} times on the middle of a 5x5 of {@code ground}; "ok ..." if all placed.
     */
    private static String reclamationField(WorldServer w, EntityPlayer p, int x, int y, int z,
        net.minecraft.block.Block ground, int uses) {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            w.setBlock(x + dx, y, z + dz, ground);
            for (int dy = 1; dy <= 3; dy++) w.setBlockToAir(x + dx, y + dy, z + dz);
        }
        List<ItemStack> all = new ArrayList<>();
        List<String> placed = new ArrayList<>();
        int changed = 0;
        net.minecraft.world.World old = p.worldObj;
        p.worldObj = w;
        for (int i = 0; i < uses; i++) {
            ItemStack rbm = new ItemStack(SkyContent.reclamationBoneMeal, 1);
            rbm.getItem()
                .onItemUse(rbm, p, w, x, y, z, 1, 0.5f, 1f, 0.5f);
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                if (w.getBlock(x + dx, y, z + dz) != ground) changed++;
                net.minecraft.block.Block b = w.getBlock(x + dx, y + 1, z + dz);
                if (b.getMaterial() == net.minecraft.block.material.Material.air) continue;
                placed.add(
                    b.getLocalizedName() + "@"
                        + w.getBlockMetadata(x + dx, y + 1, z + dz)
                        + (w.getBlock(x + dx, y + 2, z + dz) == b ? "+top" : "")
                        + "/"
                        + w.getBlock(x + dx, y, z + dz)
                            .getLocalizedName());
                for (int dy = 3; dy >= 1; dy--) w.setBlock(x + dx, y + dy, z + dz, Blocks.air, 0, 2);
                w.setBlock(x + dx, y, z + dz, ground, 0, 2);
            }
            all.addAll(collectDrops(w, x, y, z));
        }
        p.worldObj = old;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) w.setBlockToAir(x + dx, y, z + dz);
        boolean ok = all.isEmpty() && placed.size() >= uses && changed == 0;
        return (ok ? "ok " : "") + changed
            + " ground changed; "
            + placed.size()
            + " placed: "
            + placed
            + "; "
            + all.size()
            + " dropped: "
            + names(all);
    }

    private static String describe(net.minecraft.item.crafting.IRecipe r) {
        Object[] in = r instanceof net.minecraftforge.oredict.ShapedOreRecipe so ? so.getInput()
            : r instanceof net.minecraftforge.oredict.ShapelessOreRecipe sl ? sl.getInput()
                .toArray() : r instanceof net.minecraft.item.crafting.ShapedRecipes sr ? sr.recipeItems : new Object[0];
        StringBuilder b = new StringBuilder();
        for (Object o : in) {
            if (o instanceof ItemStack st) b.append(st.getDisplayName());
            else if (o instanceof List<?>l && !l.isEmpty() && l.get(0) instanceof ItemStack st) b.append("[")
                .append(st.getDisplayName())
                .append("..]");
            else b.append(o == null ? "_" : "?");
            b.append(", ");
        }
        return b.toString();
    }

    private static void testCrafting(WorldServer w) {
        ItemStack stoneDust = com.skyth.gtnhnihilo.recipe.Stacks.resolve("ore:dustStone", 1);
        ItemStack cobble = craft(w, 2, stoneDust, stoneDust, stoneDust, new ItemStack(Items.flint));
        check(
            "3 stone dust + flint -> cobble",
            cobble != null && cobble.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.cobblestone),
            String.valueOf(cobble));
        // Sources already in GTNH (so the Reclamation pool doesn't duplicate them)
        ItemStack rainforest = com.skyth.gtnhnihilo.recipe.Stacks.resolve("miscutils:blockRainforestOakSapling", 1);
        for (Object o : net.minecraft.item.crafting.CraftingManager.getInstance()
            .getRecipeList()) {
            net.minecraft.item.crafting.IRecipe r = (net.minecraft.item.crafting.IRecipe) o;
            ItemStack out = r.getRecipeOutput();
            if (rainforest != null && out != null && out.getItem() == rainforest.getItem()) GTNHNihilo.LOG.info(
                "[selftest] rainforest recipe {}: {}",
                r.getClass()
                    .getSimpleName(),
                describe(r));
        }
        // Stone Age blocker check: barrels, crucibles and sluices use wooden slabs
        for (Object o : net.minecraft.item.crafting.CraftingManager.getInstance()
            .getRecipeList()) {
            net.minecraft.item.crafting.IRecipe r = (net.minecraft.item.crafting.IRecipe) o;
            ItemStack out = r.getRecipeOutput();
            if (out != null && out.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.wooden_slab)
                && out.getItemDamage() == 0)
                GTNHNihilo.LOG.info(
                    "[selftest] slab recipe {}: {}",
                    r.getClass()
                        .getSimpleName(),
                    describe(r));
        }
        ItemStack[] nine = new ItemStack[9];
        for (int i = 0; i < 9; i++) nine[i] = stoneDust;
        {
            ItemStack r = craft(w, 3, nine);
            check(
                "9 stone dust pack into a Dust block by hand",
                r != null && r.getItem()
                    == net.minecraft.item.Item.getItemFromBlock(com.skyth.gtnhnihilo.content.SkyContent.dust),
                String.valueOf(r));
        }
        ItemStack f = new ItemStack(Items.flint), st = new ItemStack(Items.stick);
        ItemStack hammer = craft(w, 3, f, f, null, f, f, st, f, f, null);
        check(
            "flint hammer",
            hammer != null && hammer.getDisplayName()
                .toLowerCase()
                .contains("hammer"),
            hammer == null ? "null" : hammer.getDisplayName());
        ItemStack knife = craft(w, 2, f, null, st, null);
        check(
            "flint knife by hand (Stone Age wood recipes use it)",
            knife != null && knife.getDisplayName()
                .toLowerCase()
                .contains("knife"),
            knife == null ? "null" : knife.getDisplayName());
        ItemStack str = new ItemStack(Items.string);
        ItemStack first = craft(w, 3, str, st, str, st, null, st, str, st, str);
        check(
            "string mesh by hand: 4 string + 4 sticks, the first mesh",
            first != null && first.getItem() == SkyContent.mesh && ItemMesh.tier(first) == ItemMesh.STRING,
            String.valueOf(first));
        ItemStack flintMesh = craft(w, 3, f, st, f, st, first, st, f, st, f);
        check(
            "flint mesh by hand: flint and sticks around a String Mesh",
            flintMesh != null && flintMesh.getItem() == SkyContent.mesh && ItemMesh.tier(flintMesh) == ItemMesh.FLINT,
            String.valueOf(flintMesh));
        for (ItemStack want : new ItemStack[] { new ItemStack(SkyContent.sluice, 1, 0),
            new ItemStack(SkyContent.sluice, 1, 1), new ItemStack(SkyContent.barrel, 1, 0),
            new ItemStack(SkyContent.barrel, 1, 1), new ItemStack(SkyContent.crucible, 1, 0),
            new ItemStack(SkyContent.crucible, 1, 2), new ItemStack(SkyContent.mesh, 1, ItemMesh.FLINT),
            new ItemStack(SkyContent.mesh, 1, ItemMesh.BRONZE) })
            check("crafting recipe for " + want.getDisplayName(), hasCraftingRecipe(want), "");
        check(
            "no crafting recipe for Reclamation Bone Meal (made in water)",
            !hasCraftingRecipe(new ItemStack(SkyContent.reclamationBoneMeal)),
            "");
        check(
            "no crafting recipe for the retired Iron Mesh, no crafting recipe for Steel Mesh (assembler only)",
            !hasCraftingRecipe(new ItemStack(SkyContent.mesh, 1, ItemMesh.IRON))
                && !hasCraftingRecipe(new ItemStack(SkyContent.mesh, 1, ItemMesh.STEEL)),
            "");
        check(
            "Assembler makes only the Bronze Mesh (Steel and up retired; the Sifter takes over)",
            countOutputs(gregtech.api.recipe.RecipeMaps.assemblerRecipes, SkyContent.mesh) == 1,
            meshRecipes());
        check(
            "compressor stone dust -> Dust",
            countOutputs(
                gregtech.api.recipe.RecipeMaps.compressorRecipes,
                net.minecraft.item.Item.getItemFromBlock(SkyContent.dust)) >= 1,
            "");
        check(
            "no machine recipe for Reclamation Bone Meal (made in water only)",
            countOutputs(gregtech.api.recipe.RecipeMaps.mixerRecipes, SkyContent.reclamationBoneMeal) == 0,
            "");
        ItemStack fired = net.minecraft.item.crafting.FurnaceRecipes.smelting()
            .getSmeltingResult(new ItemStack(SkyContent.crucible, 1, 2));
        check("Unfired Crucible smelts to Fired", fired != null && fired.getItemDamage() == 1, String.valueOf(fired));
        String unfiredIn = "none";
        boolean unfiredOk = false;
        for (Object o : net.minecraft.item.crafting.CraftingManager.getInstance()
            .getRecipeList())
            if (o instanceof net.minecraftforge.oredict.ShapedOreRecipe r && r.getRecipeOutput() != null
                && r.getRecipeOutput()
                    .getItem() == net.minecraft.item.Item.getItemFromBlock(SkyContent.crucible)
                && r.getRecipeOutput()
                    .getItemDamage() == 2) {
                        Object[] in = r.getInput();
                        String dust = in[0] instanceof java.util.List<?>l && !l.isEmpty()
                            ? ((ItemStack) l.get(0)).getDisplayName()
                            : String.valueOf(in[0]);
                        String water = in[1] instanceof java.util.List<?>l && !l.isEmpty()
                            ? ((ItemStack) l.get(0)).getDisplayName()
                            : String.valueOf(in[1]);
                        String mid = in[4] instanceof ItemStack m ? m.getDisplayName() : String.valueOf(in[4]);
                        int dusts = 0;
                        for (Object x : in) if (x == in[0]) dusts++;
                        unfiredIn = dusts + "x " + dust + " + " + water + " + " + mid;
                        boolean bricks = true;
                        for (int k : new int[] { 3, 5, 7 })
                            bricks &= in[k] instanceof ItemStack bs && bs.getDisplayName()
                                .equals("Unfired Clay Brick");
                        unfiredIn += bricks ? " + 3 unfired clay bricks" : " (no bricks left, right and below)";
                        unfiredOk = dusts == 4 && bricks
                            && dust.contains("Fireclay")
                            && water.contains("Water")
                            && in[4] instanceof ItemStack m
                            && m.getItem() == net.minecraft.item.Item.getItemFromBlock(SkyContent.crucible)
                            && m.getItemDamage() == 0;
                    }
        check(
            "Unfired Crucible: Wooden Crucible, 3 unfired clay bricks, 4 Fireclay Dust, water bucket on top",
            unfiredOk,
            unfiredIn);
        // Fireclay Dust has to be craftable by hand this early
        String fireclayBy = "none";
        for (Object o : net.minecraft.item.crafting.CraftingManager.getInstance()
            .getRecipeList())
            if (o instanceof net.minecraft.item.crafting.IRecipe r && r.getRecipeOutput() != null
                && gregtech.api.util.GTOreDictUnificator.isItemStackInstanceOf(r.getRecipeOutput(), "dustFireclay")) {
                    StringBuilder sb = new StringBuilder(
                        o.getClass()
                            .getSimpleName() + ":");
                    java.util.List<?> ins = o instanceof net.minecraftforge.oredict.ShapelessOreRecipe so
                        ? so.getInput()
                        : o instanceof net.minecraft.item.crafting.ShapelessRecipes sr ? sr.recipeItems
                            : o instanceof net.minecraftforge.oredict.ShapedOreRecipe sh
                                ? java.util.Arrays.asList(sh.getInput())
                                : java.util.Collections.emptyList();
                    for (Object x : ins) sb.append(' ')
                        .append(
                            x instanceof ItemStack is ? is.getDisplayName()
                                : x instanceof java.util.List<?>l && !l.isEmpty()
                                    ? ((ItemStack) l.get(0)).getDisplayName()
                                    : String.valueOf(x));
                    fireclayBy = sb.toString();
                }
        check("Fireclay Dust has a crafting-table recipe", !"none".equals(fireclayBy), fireclayBy);
    }

    private static gregtech.api.interfaces.tileentity.IGregTechTileEntity placeMachine(WorldServer w, EntityPlayer p,
        ItemStack stack, int x, int y, int z) {
        ((net.minecraft.item.ItemBlock) stack.getItem())
            .placeBlockAt(stack.copy(), p, w, x, y, z, 1, 0.5f, 0.5f, 0.5f, 0);
        gregtech.api.interfaces.tileentity.IGregTechTileEntity te = (gregtech.api.interfaces.tileentity.IGregTechTileEntity) w
            .getTileEntity(x, y, z);
        te.setFrontFacing(net.minecraftforge.common.util.ForgeDirection.NORTH);
        return te;
    }

    private static void tickAll(int ticks, gregtech.api.interfaces.tileentity.IGregTechTileEntity... tes) {
        for (int t = 0; t < ticks; t++) for (gregtech.api.interfaces.tileentity.IGregTechTileEntity te : tes)
            ((net.minecraft.tileentity.TileEntity) te).updateEntity();
    }

    private static boolean hasCraftingRecipe(ItemStack want) {
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) {
            ItemStack out = ((net.minecraft.item.crafting.IRecipe) o).getRecipeOutput();
            if (out != null && out.getItem() == want.getItem() && out.getItemDamage() == want.getItemDamage())
                return true;
        }
        return false;
    }

    private static String meshRecipes() {
        StringBuilder b = new StringBuilder();
        for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.assemblerRecipes.getAllRecipes())
            for (ItemStack o : r.mOutputs) if (o != null && o.getItem() == SkyContent.mesh) {
                b.append(o.getDisplayName())
                    .append(" <-");
                for (ItemStack i : r.mInputs) if (i != null) b.append(' ')
                    .append(i.getDisplayName());
                b.append("; ");
            }
        return b.toString();
    }

    private static int countOutputs(gregtech.api.recipe.RecipeMap<?> map, net.minecraft.item.Item item) {
        int n = 0;
        for (gregtech.api.util.GTRecipe r : map.getAllRecipes())
            for (ItemStack o : r.mOutputs) if (o != null && o.getItem() == item) n++;
        return n;
    }

    private static ItemStack craft(WorldServer w, int size, ItemStack... grid) {
        InventoryCrafting inv = new InventoryCrafting(new net.minecraft.inventory.Container() {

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

    // ---- Void machines (voidmine/): registered, recipes, GT tables read, short powered runs in the Overworld ----

    private static void testVoidMachines(WorldServer w, EntityPlayer p, int x, int y, int z) {
        gregtech.api.interfaces.metatileentity.IMetaTileEntity[] mtes = gregtech.api.GregTechAPI.METATILEENTITIES;
        int id0 = com.skyth.gtnhnihilo.voidmine.SkyVoid.ID_EXTRACTOR_LV;
        check(
            "void machine IDs registered to GTNHNihilo",
            mtes[id0] instanceof com.skyth.gtnhnihilo.voidmine.MTEVoidExtractor
                && mtes[id0 + 3] instanceof com.skyth.gtnhnihilo.voidmine.MTEVoidExtractor
                && mtes[com.skyth.gtnhnihilo.voidmine.SkyVoid.ID_PUMP] instanceof com.skyth.gtnhnihilo.voidmine.MTEVoidPump
                && mtes[com.skyth.gtnhnihilo.voidmine.SkyVoid.ID_EXCAVATOR] instanceof com.skyth.gtnhnihilo.voidmine.MTEVoidExcavator,
            "");
        boolean extractorRecipes = true;
        for (int t = 1; t <= 4; t++)
            extractorRecipes &= hasCraftingRecipe(com.skyth.gtnhnihilo.voidmine.SkyVoid.extractors[t]);
        check("crafting recipes for LV-EV Void Extractors", extractorRecipes, "");
        net.minecraft.item.Item machines = com.skyth.gtnhnihilo.voidmine.SkyVoid.pump.getItem();
        int pumpRecipes = 0, excavatorRecipes = 0;
        for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.assemblerRecipes.getAllRecipes())
            for (ItemStack o : r.mOutputs) if (o != null && o.getItem() == machines) {
                if (o.getItemDamage() == com.skyth.gtnhnihilo.voidmine.SkyVoid.ID_PUMP) pumpRecipes++;
                if (o.getItemDamage() == com.skyth.gtnhnihilo.voidmine.SkyVoid.ID_EXCAVATOR) excavatorRecipes++;
            }
        check(
            "Assembler recipes for Void Pump + Void Excavator controllers",
            pumpRecipes == 1 && excavatorRecipes == 1,
            "pump=" + pumpRecipes + " excavator=" + excavatorRecipes);

        com.skyth.gtnhnihilo.voidmine.VoidTables.OreTable ores = com.skyth.gtnhnihilo.voidmine.VoidTables.oreTable(w);
        int raw = 0;
        if (ores != null)
            for (ItemStack s : ores.stacks) if (gregtech.api.util.GTOreDictUnificator.getAssociation(s) != null
                && gregtech.api.util.GTOreDictUnificator.getAssociation(s).mPrefix
                    == gregtech.api.enums.OrePrefixes.rawOre)
                raw++;
        check(
            "Overworld ore table = GT Void Miner table, as Raw Ore",
            ores != null && ores.rocketTier == 0 && raw > 10 && raw * 2 > ores.stacks.size(),
            ores == null ? "no table for " + com.skyth.gtnhnihilo.voidmine.VoidTables.dimName(w)
                : raw + " raw of " + ores.stacks.size() + " entries");
        java.util.List<gregtech.api.objects.GTUOFluid> fluids = com.skyth.gtnhnihilo.voidmine.VoidTables
            .pumpFluids(com.skyth.gtnhnihilo.voidmine.VoidTables.uoDimension(w));
        check("Overworld has GT underground fluids for the Void Pump", fluids.size() >= 3, fluids.size() + " fluids");
        check(
            "NEI void pages filled",
            com.skyth.gtnhnihilo.voidmine.SkyVoid.VOID_ORES.getAllRecipes()
                .size() >= 5
                && com.skyth.gtnhnihilo.voidmine.SkyVoid.VOID_FLUIDS.getAllRecipes()
                    .size() >= 10,
            "ores=" + com.skyth.gtnhnihilo.voidmine.SkyVoid.VOID_ORES.getAllRecipes()
                .size()
                + " fluids="
                + com.skyth.gtnhnihilo.voidmine.SkyVoid.VOID_FLUIDS.getAllRecipes()
                    .size());

        for (int dx = -2; dx <= 12; dx++)
            for (int dy = -2; dy <= 2; dy++) for (int dz = -2; dz <= 3; dz++) w.setBlockToAir(x + dx, y + dy, z + dz);

        // LV Void Extractor, powered by hand: one Raw Ore every 10 s
        gregtech.api.interfaces.tileentity.IGregTechTileEntity ex = placeMachine(
            w,
            p,
            com.skyth.gtnhnihilo.voidmine.SkyVoid.extractors[1],
            x,
            y,
            z);
        int got = 0;
        for (int t = 0; t < 1300 && got == 0; t++) {
            ex.increaseStoredEnergyUnits(32, true);
            tickAll(1, ex);
            for (int i = 0; i < ex.getSizeInventory(); i++) {
                ItemStack s = ex.getStackInSlot(i);
                if (s != null && ores != null) for (ItemStack o : ores.stacks)
                    if (gregtech.api.util.GTUtility.areStacksEqual(s, o)) got += s.stackSize;
            }
        }
        check("LV Void Extractor makes Raw Ore in the Overworld", got > 0, got + " ores");

        // Void Pump: solid steel cube, MV energy above, output hatch below, maintenance beside; circuit 1
        gregtech.api.interfaces.tileentity.IGregTechTileEntity pc = placeMachine(
            w,
            p,
            com.skyth.gtnhnihilo.voidmine.SkyVoid.pump,
            x + 5,
            y,
            z);
        com.skyth.gtnhnihilo.voidmine.MTEVoidPump pump = (com.skyth.gtnhnihilo.voidmine.MTEVoidPump) pc
            .getMetaTileEntity();
        pump.construct(com.skyth.gtnhnihilo.voidmine.SkyVoid.pump, false);
        gregtech.api.interfaces.tileentity.IGregTechTileEntity pe = placeMachine(
            w,
            p,
            gregtech.api.enums.ItemList.Hatch_Energy_MV.get(1L),
            x + 5,
            y + 1,
            z);
        gregtech.api.interfaces.tileentity.IGregTechTileEntity po = placeMachine(
            w,
            p,
            gregtech.api.enums.ItemList.Hatch_Output_MV.get(1L),
            x + 5,
            y - 1,
            z);
        gregtech.api.interfaces.tileentity.IGregTechTileEntity pm = placeMachine(
            w,
            p,
            gregtech.api.enums.ItemList.Hatch_Maintenance.get(1L),
            x + 6,
            y,
            z);
        pc.setInventorySlotContents(pump.getControllerSlotIndex(), gregtech.api.util.GTUtility.getIntegratedCircuit(1));
        int pumped = 0;
        for (int t = 0; t < 400 && pumped == 0; t++) {
            pe.increaseStoredEnergyUnits(512, true);
            fixMaintenance(pump);
            tickAll(1, pc, pe, po, pm);
            net.minecraftforge.fluids.FluidStack f = ((gregtech.api.metatileentity.implementations.MTEHatchOutput) po
                .getMetaTileEntity()).getFluid();
            if (f != null) pumped = f.amount;
        }
        check(
            "Void Pump forms and pumps fluid #1 in the Overworld",
            pump.mMachine && pumped > 0,
            "formed=" + pump.mMachine
                + " "
                + mbState(pump)
                + " pumped="
                + pumped
                + "L ("
                + (fluids.isEmpty() ? "?" : fluids.get(0).Registry)
                + ")");

        // Void Excavator: robust tungstensteel cube, IV energy above, output bus below, maintenance beside
        gregtech.api.interfaces.tileentity.IGregTechTileEntity xc = placeMachine(
            w,
            p,
            com.skyth.gtnhnihilo.voidmine.SkyVoid.excavator,
            x + 10,
            y,
            z);
        com.skyth.gtnhnihilo.voidmine.MTEVoidExcavator exc = (com.skyth.gtnhnihilo.voidmine.MTEVoidExcavator) xc
            .getMetaTileEntity();
        exc.construct(com.skyth.gtnhnihilo.voidmine.SkyVoid.excavator, false);
        gregtech.api.interfaces.tileentity.IGregTechTileEntity xe = placeMachine(
            w,
            p,
            gregtech.api.enums.ItemList.Hatch_Energy_IV.get(1L),
            x + 10,
            y + 1,
            z);
        gregtech.api.interfaces.tileentity.IGregTechTileEntity xo = placeMachine(
            w,
            p,
            gregtech.api.enums.ItemList.Hatch_Output_Bus_IV.get(1L),
            x + 10,
            y - 1,
            z);
        gregtech.api.interfaces.tileentity.IGregTechTileEntity xm = placeMachine(
            w,
            p,
            gregtech.api.enums.ItemList.Hatch_Maintenance.get(1L),
            x + 11,
            y,
            z);
        int dug = 0;
        for (int t = 0; t < 900 && dug == 0; t++) {
            xe.increaseStoredEnergyUnits(16384, true);
            fixMaintenance(exc);
            tickAll(1, xc, xe, xo, xm);
            for (int i = 0; i < xo.getSizeInventory(); i++) {
                ItemStack s = xo.getStackInSlot(i);
                if (s != null) dug += s.stackSize;
            }
        }
        check(
            "Void Excavator forms and digs " + com.skyth.gtnhnihilo.voidmine.MTEVoidExcavator.ORES_PER_CYCLE + " ores",
            exc.mMachine && dug == com.skyth.gtnhnihilo.voidmine.MTEVoidExcavator.ORES_PER_CYCLE,
            "formed=" + exc.mMachine + " dug=" + dug + " " + mbState(exc));
    }

    /** What a player does with their tools on a new multiblock: fix all six maintenance problems, switch it on. */
    private static void fixMaintenance(gregtech.api.metatileentity.implementations.MTEMultiBlockBase m) {
        m.mWrench = m.mScrewdriver = m.mSoftMallet = m.mHardHammer = m.mSolderingTool = m.mCrowbar = true;
        m.getBaseMetaTileEntity()
            .enableWorking();
    }

    /**
     * Quest book: installs over a stock DefaultQuests in a scratch folder, keeps the original, restores it when off.
     */
    private static void testQuestBook() {
        boolean was = Config.questBook;
        java.io.File dir = new java.io.File(System.getProperty("java.io.tmpdir"), "gtnhnihilo-qb-test");
        try {
            org.apache.commons.io.FileUtils.deleteDirectory(dir);
            java.io.File stock = new java.io.File(dir, "betterquesting/DefaultQuests/stock.txt");
            stock.getParentFile()
                .mkdirs();
            java.nio.file.Files.write(stock.toPath(), "stock".getBytes());
            Config.questBook = true;
            QuestBook.sync(dir);
            java.io.File dq = new java.io.File(dir, "betterquesting/DefaultQuests");
            check(
                "quest book installed",
                new java.io.File(dq, "QuestSettings.json").isFile() && new java.io.File(dq, "Quests").isDirectory()
                    && !new java.io.File(dq, "stock.txt").exists(),
                "");
            check(
                "quest book keeps the original",
                new java.io.File(dir, "betterquesting/DefaultQuests-original/stock.txt").isFile(),
                "");
            Config.questBook = false;
            QuestBook.sync(dir);
            check(
                "quest book off restores the original",
                stock.isFile() && !new java.io.File(dq, "QuestSettings.json").exists()
                    && !new java.io.File(dir, "betterquesting/DefaultQuests-original").exists(),
                "");
            org.apache.commons.io.FileUtils.deleteDirectory(dir);
        } catch (Exception e) {
            check("quest book", false, e.toString());
        } finally {
            Config.questBook = was;
        }
    }

    private static String mbState(gregtech.api.metatileentity.implementations.MTEMultiBlockBase m) {
        return "[check=" + (m.getCheckRecipeResult() == null ? "null"
            : m.getCheckRecipeResult()
                .getID())
            + " repair="
            + m.getRepairStatus()
            + "/"
            + m.getIdealStatus()
            + " progress="
            + m.mProgresstime
            + "/"
            + m.mMaxProgresstime
            + " eu="
            + m.getBaseMetaTileEntity()
                .getStoredEU()
            + " active="
            + m.getBaseMetaTileEntity()
                .isActive()
            + " allowed="
            + m.getBaseMetaTileEntity()
                .isAllowedToWork()
            + "]";
    }

    private static int planetPools() {
        int n = 0;
        for (com.skyth.gtnhnihilo.recipe.ReclamationPool.PlanetPool p : com.skyth.gtnhnihilo.recipe.ReclamationPool
            .planetPools())
            if (!p.entries()
                .isEmpty()) n++;
        return n;
    }
}
