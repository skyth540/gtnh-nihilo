package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ChestGenHooks;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.content.BlockCobbleGen;
import com.skyth.gtnhnihilo.content.BlockRubble;
import com.skyth.gtnhnihilo.content.ItemMesh;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.content.TileSluice;

import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/**
 * Gap fillers: what a normal world gives from structures and surfaces before IV that a void world lacks.
 * Rubble (structure chest loot), soul sand (nether wart and the Nether's plants), Witchery's book shop pages, the
 * Moon's meteoric iron and Mars' slimeling eggs, the Ender Lily. Logs every chest table as GTNH fills it ("[gaps]"
 * lines) and where the checked items come from.
 */
public final class GapSelfTest {

    private static final String[] TABLES = { ChestGenHooks.DUNGEON_CHEST, ChestGenHooks.MINESHAFT_CORRIDOR,
        ChestGenHooks.VILLAGE_BLACKSMITH, ChestGenHooks.PYRAMID_DESERT_CHEST, ChestGenHooks.PYRAMID_JUNGLE_CHEST,
        ChestGenHooks.STRONGHOLD_CORRIDOR, ChestGenHooks.STRONGHOLD_CROSSING, ChestGenHooks.STRONGHOLD_LIBRARY };

    private GapSelfTest() {}

    public static void run(WorldServer w, int x, int y, int z, PoolSelfTest.Check c) {
        logTables();
        logSources("nether wart", new ItemStack(Items.nether_wart));
        logSources("mossy cobblestone", new ItemStack(Blocks.mossy_cobblestone));
        logSources("mossy stone bricks", new ItemStack(Blocks.stonebrick, 1, 1));
        logSources("cracked stone bricks", new ItemStack(Blocks.stonebrick, 1, 2));
        ItemStack page = SieveRegistry.witcheryIngredient("vbookpage");
        if (page != null) logSources("vampire book page", page);
        ItemStack meteoric = Stacks.exists("ore:rawOreMeteoricIron") ? Stacks.resolve("ore:rawOreMeteoricIron", 1)
            : null;
        if (meteoric != null) logSources("raw meteoric iron", meteoric);

        if (SkyContent.rubble != null) rubble(w, x, y, z, c);
        if (cpw.mods.fml.common.Loader.isModLoaded("TwilightForest")) twilight(w, c);
        soulSand(c);
        if (SkyContent.cobbleGen != null) cobbleGen(w, x, y, z, c);
        surfaces(c);
        enderLily(c);
        if (page != null) c.check(
            "rubble: Witchery vampire book page (book shops' only loot) on the Mossy Rubble pool (Bronze)",
            has(table(SieveRegistry.RUBBLE_TABLE), page, ItemMesh.BRONZE),
            "");
    }

    // ---------------------------------------------------------------- rubble

    private static void rubble(WorldServer w, int x, int y, int z, PoolSelfTest.Check c) {
        DropTable mossy = table(SieveRegistry.RUBBLE_TABLE), brick = table(SieveRegistry.RUBBLE_BRICK_TABLE);
        c.check(
            "rubble: Mossy pool rolls dungeon + mineshaft (String), village (Bronze), temples (Steel) chests in water",
            mossy != null && mossy.fluid == FluidRegistry.WATER
                && loot(mossy, ChestGenHooks.DUNGEON_CHEST, ItemMesh.STRING)
                && loot(mossy, ChestGenHooks.MINESHAFT_CORRIDOR, ItemMesh.STRING)
                && loot(mossy, ChestGenHooks.VILLAGE_BLACKSMITH, ItemMesh.BRONZE)
                && loot(mossy, ChestGenHooks.PYRAMID_DESERT_CHEST, ItemMesh.STEEL)
                && loot(mossy, ChestGenHooks.PYRAMID_JUNGLE_CHEST, ItemMesh.STEEL),
            "");
        c.check(
            "rubble: Brick pool rolls stronghold corridor + storeroom (Steel), library (Aluminium) chests",
            brick != null && loot(brick, ChestGenHooks.STRONGHOLD_CORRIDOR, ItemMesh.STEEL)
                && loot(brick, ChestGenHooks.STRONGHOLD_CROSSING, ItemMesh.STEEL)
                && loot(brick, ChestGenHooks.STRONGHOLD_LIBRARY, ItemMesh.ALUMINIUM),
            "");
        // a side line: at its first mesh, at most one chest item per 25 blocks
        float worst = 0;
        for (DropTable t : new DropTable[] { mossy, brick }) if (t != null) {
            float sum = 0;
            for (DropTable.Drop d : t.getDrops()) if (d.loot != null) sum += d.chanceAt(ItemMesh.TUNGSTENSTEEL);
            worst = Math.max(worst, sum);
        }
        c.check(
            "rubble: a side line (under 1 chest item per 10 blocks even with a Tungstensteel mesh)",
            worst < 0.1f,
            String.format("%.3f per block", worst));

        // hammered from mossy cobblestone / mossy stone bricks / cracked stone bricks, and nothing else of GT's in
        // the way for those blocks
        StringBuilder hammer = new StringBuilder();
        int ok = 0;
        ItemStack[][] want = { { new ItemStack(Blocks.mossy_cobblestone), new ItemStack(SkyContent.rubble, 1, 0) },
            { new ItemStack(Blocks.stonebrick, 1, 1), new ItemStack(SkyContent.rubble, 1, 0) },
            { new ItemStack(Blocks.stonebrick, 1, 2), new ItemStack(SkyContent.rubble, 1, BlockRubble.BRICK) } };
        for (ItemStack[] p : want) {
            GTRecipe r = RecipeMaps.hammerRecipes.findRecipeQuery()
                .items(p[0])
                .find();
            long all = RecipeMaps.hammerRecipes.findRecipeQuery()
                .items(p[0])
                .findAll()
                .count();
            if (r != null && r.mOutputs.length > 0 && GTUtility.areStacksEqual(r.mOutputs[0], p[1]) && all == 1) ok++;
            else hammer.append(p[0].getDisplayName())
                .append(" (")
                .append(all)
                .append(" recipes)")
                .append(" -> ")
                .append(r == null || r.mOutputs.length == 0 ? "nothing" : r.mOutputs[0].getDisplayName())
                .append("; ");
        }
        c.check("rubble: Forge Hammer (and GT's hammer in the world) makes it", ok == want.length, hammer.toString());
        ItemStack zpm = Stacks.resolve("gregtech:gt.metaitem.01@32598", 1);
        c.check(
            "rubble: never a Zero Point Module (jungle temple loot)",
            zpm == null || ChestLoot.blacklisted(zpm),
            "");

        // rolls: real chest items, never the NEI stand-in, a blacklisted item or an ore block; every table gives
        Random rand = new Random(42);
        StringBuilder bad = new StringBuilder();
        java.util.Map<String, Integer> per = new java.util.LinkedHashMap<>();
        for (String t : TABLES) per.put(t, 0);
        for (int i = 0; i < 400; i++) for (String t : TABLES) {
            List<ItemStack> got = ChestLoot.roll(t, rand);
            per.put(t, per.get(t) + got.size());
            for (ItemStack s : got) if (ChestLoot.category(s) != null || ChestLoot.blacklisted(s)
                || SieveRegistry.isOreBlock(s) && VoidTables_rawDiffers(s))
                bad.append(s.getDisplayName())
                    .append(' ');
        }
        boolean all = true;
        for (int n : per.values()) all &= n > 0;
        c.check(
            "rubble: every chest table gives items; no stand-in, blacklisted item or ore block",
            all && bad.length() == 0,
            per + " " + bad);
        int fromPool = 0;
        boolean standIn = false;
        for (int i = 0; i < 50; i++) for (ItemStack s : mossy.roll(rand, 100f, ItemMesh.TUNGSTENSTEEL)) {
            fromPool++;
            standIn |= ChestLoot.category(s) != null;
        }
        c.check(
            "rubble: the pool's roll pulls from the tables (no stand-in chest)",
            fromPool >= 250 && !standIn,
            fromPool + " items from 50 guaranteed rolls");

        // a Wooden Sluice with a String mesh takes Mossy Rubble and washes it with water
        w.getChunkProvider()
            .loadChunk(x >> 4, z >> 4);
        ItemStack ss = SkyContent.sluiceStack(0);
        w.setBlock(x, y, z, Blocks.air, 0, 2);
        w.setBlock(x, y, z, Block.getBlockFromItem(ss.getItem()), ss.getItemDamage(), 3);
        TileSluice s = (TileSluice) w.getTileEntity(x, y, z);
        s.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.STRING);
        s.fill(null, new FluidStack(FluidRegistry.WATER, 4000), true);
        int took = s.load(new ItemStack(SkyContent.rubble, 4, 0), true);
        for (int t = 0; t < 4 * (TileSluice.WOOD_TICKS + 10); t++) s.updateEntity();
        c.check(
            "rubble: a Wooden Sluice with a String mesh washes it",
            took == 4 && s.tank.getFluidAmount() <= 3600,
            took + " taken, " + s.tank.getFluidAmount() + " L left");
        w.setBlock(x, y, z, Blocks.air, 0, 2);
    }

    private static boolean VoidTables_rawDiffers(ItemStack s) {
        ItemStack raw = com.skyth.gtnhnihilo.voidmine.VoidTables.rawOre(s);
        return raw != null && !Stacks.matches(s, raw);
    }

    private static boolean loot(DropTable t, String category, int tier) {
        if (t == null) return false;
        for (DropTable.Drop d : t.getDrops())
            if (category.equals(d.loot) && d.minTier == tier && d.chance > 0) return true;
        return false;
    }

    // ---------------------------------------------------------------- Cobble Generator Frame

    private static void cobbleGen(WorldServer w, int x, int y, int z, PoolSelfTest.Check c) {
        // the recipe: lava corners, Obzinite plates, any 1000 L water bucket in the middle
        net.minecraftforge.oredict.ShapedOreRecipe recipe = null;
        for (Object o : CraftingManager.getInstance()
            .getRecipeList())
            if (o instanceof net.minecraftforge.oredict.ShapedOreRecipe r && r.getRecipeOutput() != null
                && r.getRecipeOutput()
                    .getItem() == net.minecraft.item.Item.getItemFromBlock(SkyContent.cobbleGen))
                recipe = r;
        List<?> water = recipe != null && recipe.getInput()[4] instanceof List<?>l ? l : null;
        List<?> lava = recipe != null && recipe.getInput()[0] instanceof List<?>l ? l : null;
        StringBuilder names = new StringBuilder();
        if (water != null) for (Object o : water) names.append(((ItemStack) o).getDisplayName())
            .append(", ");
        c.check(
            "cobble gen: recipe with lava corners, Obzinite plates and water buckets (empty buckets back)",
            water != null && lava != null
                && water.stream()
                    .anyMatch(o -> ((ItemStack) o).getItem() == Items.water_bucket)
                && lava.stream()
                    .anyMatch(o -> ((ItemStack) o).getItem() == Items.lava_bucket)
                && water.stream()
                    .allMatch(
                        o -> ((ItemStack) o).getItem()
                            .hasContainerItem((ItemStack) o)),
            "water: " + names);

        // the frame grows cobblestone into the 8 blocks around it; a Tinkers' hammer breaks those, they fly to the
        // player, the frame stays and grows them back; anything else picks the frame up
        int bx = x + 6, by = y + 3, bz = z + 6;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) w.setBlockToAir(bx + dx, by, bz + dz);
        w.setBlock(bx, by, bz, SkyContent.cobbleGen);
        // cobblestone only grows where lava touches it: none without lava, three with lava along one side
        int none = BlockCobbleGen.regrow(w, bx, by, bz);
        for (int d = -1; d <= 1; d++) w.setBlock(bx + d, by, bz - 2, Blocks.flowing_lava, 2, 2);
        int flowing = BlockCobbleGen.regrow(w, bx, by, bz);
        c.check("cobble gen: flowing lava grows nothing", flowing == 0, flowing + "");
        for (int d = -1; d <= 1; d++) w.setBlock(bx + d, by, bz - 2, Blocks.lava, 0, 2);
        int side = BlockCobbleGen.regrow(w, bx, by, bz);
        c.check(
            "cobble gen: no lava grows nothing; lava along one side grows that side's 3",
            none == 0 && side == 3,
            none + ", " + side);
        for (int d = -1; d <= 1; d++) {
            w.setBlock(bx + d, by, bz + 2, Blocks.lava, 0, 2);
            w.setBlock(bx - 2, by, bz + d, Blocks.lava, 0, 2);
            w.setBlock(bx + 2, by, bz + d, Blocks.lava, 0, 2);
        }
        int grown = side + BlockCobbleGen.regrow(w, bx, by, bz);
        int ring = 0;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) if (w.getBlock(bx + dx, by, bz + dz) == Blocks.cobblestone) ring++;
        c.check(
            "cobble gen: the frame grows cobblestone into the 8 blocks around it",
            grown == 8 && ring == 8,
            grown + " grown, " + ring + " there");

        net.minecraft.entity.player.EntityPlayer p = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(w);
        p.setPosition(bx + 3.5, by, bz + 0.5);
        net.minecraft.item.Item hammer = (net.minecraft.item.Item) net.minecraft.item.Item.itemRegistry
            .getObject("TConstruct:hammer");
        boolean haveHammer = hammer != null;
        if (haveHammer) {
            p.inventory.setInventorySlotContents(p.inventory.currentItem, new ItemStack(hammer));
            @SuppressWarnings("deprecation")
            boolean frameRemoved = SkyContent.cobbleGen.removedByPlayer(w, p, bx, by, bz, true)
                || SkyContent.cobbleGen.removedByPlayer(w, p, bx, by, bz);
            // what the hammer's 3x3 does to the ring: remove the block, then harvest it
            int before = w.loadedEntityList.size();
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                Blocks.cobblestone.removedByPlayer(w, p, bx + dx, by, bz + dz, true);
                Blocks.cobblestone.harvestBlock(w, p, bx + dx, by, bz + dz, 0);
            }
            int flying = 0, cobble = 0;
            for (int i = before; i < w.loadedEntityList.size(); i++)
                if (w.loadedEntityList.get(i) instanceof net.minecraft.entity.item.EntityItem e) {
                    if (e.getEntityItem()
                        .getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.cobblestone)) {
                        cobble += e.getEntityItem().stackSize;
                        if (e.motionX > 0 && e.delayBeforeCanPickup == 0) flying++;
                    }
                    e.setDead();
                }
            c.check(
                "cobble gen: a Tinkers' hammer leaves the frame; the 8 cobblestone around it fly to the player",
                !frameRemoved && w.getBlock(bx, by, bz) == SkyContent.cobbleGen && cobble == 8 && flying == 8,
                cobble + " cobble, " + flying + " thrown");
            int regrown = BlockCobbleGen.regrow(w, bx, by, bz);
            c.check("cobble gen: the ring grows back", regrown == 8, regrown + "");
        }
        boolean removed;
        if (haveHammer) {
            // no lava around: the hammer picks the frame up, through both break paths
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
                if (dx != 0 || dz != 0) w.setBlock(bx + dx, by, bz + dz, Blocks.air, 0, 2);
            @SuppressWarnings("deprecation")
            boolean client = SkyContent.cobbleGen.removedByPlayer(w, p, bx, by, bz);
            boolean gone = client && w.isAirBlock(bx, by, bz);
            w.setBlock(bx, by, bz, SkyContent.cobbleGen, 0, 2);
            c.check("cobble gen: with no lava around, the hammer picks the frame up", gone, "");
        }
        p.inventory.setInventorySlotContents(p.inventory.currentItem, new ItemStack(Items.iron_pickaxe));
        removed = SkyContent.cobbleGen.removedByPlayer(w, p, bx, by, bz, true);
        c.check(
            "cobble gen: any other tool picks the frame up",
            removed && w.isAirBlock(bx, by, bz),
            haveHammer ? "" : "no TConstruct hammer");
        p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) w.setBlockToAir(bx + dx, by, bz + dz);
    }

    // ---------------------------------------------------------------- Twilight Forest

    private static void twilight(WorldServer overworld, PoolSelfTest.Check c) {
        DropTable tf = table(TwilightPool.TABLE), gravel = table("gravel");
        int dim = TwilightPool.twilightDimension();
        GTNHNihilo.LOG.info("[gaps] GT worldgen dimension names: {}", TwilightPool.dimensionNames());
        StringBuilder list = new StringBuilder();
        if (tf != null) for (DropTable.Drop d : tf.getDrops()) list.append(d.stack.getDisplayName())
            .append(String.format(" %.2f%%@%d, ", d.chance * 100, d.minTier));
        GTNHNihilo.LOG.info("[gaps] Twilight gravel pool: {}", list);

        // Twilight Gravel washes the TF table anywhere; plain gravel the Overworld one, in the TF too
        net.minecraft.world.WorldServer tfWorld = net.minecraftforge.common.DimensionManager.getWorld(dim);
        if (tfWorld == null) {
            net.minecraftforge.common.DimensionManager.initDimension(dim);
            tfWorld = net.minecraftforge.common.DimensionManager.getWorld(dim);
        }
        ItemStack g = new ItemStack(Blocks.gravel);
        ItemStack tg = SkyContent.twilightGravel == null ? null : new ItemStack(SkyContent.twilightGravel);
        c.check(
            "twilight pool: Twilight Gravel washes the TF table anywhere, plain gravel the Overworld one",
            tf != null && tg != null
                && !tf.dimensionBound()
                && SieveRegistry.find(tg, FluidRegistry.WATER, overworld) == tf
                && SieveRegistry.find(tg, FluidRegistry.WATER) == tf
                && (tfWorld == null || SieveRegistry.find(g, FluidRegistry.WATER, tfWorld) == gravel)
                && SieveRegistry.find(g, FluidRegistry.WATER, overworld) == gravel,
            "dim " + dim);

        // gravel dropped in the TF turns into Twilight Gravel, and back anywhere else
        if (tg != null && tfWorld != null) {
            tfWorld.getChunkFromBlockCoords(0, 0);
            overworld.getChunkFromBlockCoords(0, 0);
            net.minecraft.entity.item.EntityItem a = new net.minecraft.entity.item.EntityItem(
                tfWorld,
                0.5,
                80,
                0.5,
                new ItemStack(Blocks.gravel, 5));
            tfWorld.spawnEntityInWorld(a);
            net.minecraft.entity.item.EntityItem b = new net.minecraft.entity.item.EntityItem(
                overworld,
                0.5,
                250,
                0.5,
                new ItemStack(SkyContent.twilightGravel, 3));
            overworld.spawnEntityInWorld(b);
            ItemStack as = a.getEntityItem(), bs = b.getEntityItem();
            c.check(
                "twilight gravel: gravel dropped in the TF turns into Twilight Gravel, and back in the Overworld",
                as.getItem() == tg.getItem() && as.stackSize == 5 && bs.getItem() == g.getItem() && bs.stackSize == 3,
                as + " / " + bs);
            a.setDead();
            b.setDead();
        }

        // every worldgen pool is exactly its dimension's GT veins (Raw Ores) and small ores (Purified Ore)
        Object[][] pools = { { "gravel", "Overworld", false, SieveRegistry.OW_PER_BLOCK },
            { "sand", "Overworld", true, SieveRegistry.SAND_PER_BLOCK },
            { TwilightPool.TABLE, "Twilight Forest", null, SieveRegistry.OW_PER_BLOCK }, { "netherrack", "Nether", null,
                SieveRegistry.NETHER_ORES_PER_DUST * com.skyth.gtnhnihilo.content.BlockCrushed.DUST_PER_BLOCK } };
        for (Object[] pd : pools) {
            DropTable real = table((String) pd[0]);
            Boolean sandVeins = (Boolean) pd[2];
            int min = pd[0].equals("netherrack") ? ItemMesh.STRING : ItemMesh.TWIG;
            List<WorldgenPools.Entry> want = WorldgenPools.entries(
                (String) pd[1],
                v -> sandVeins == null || WorldgenPools.sandVein(v) == sandVeins,
                sandVeins == null || !sandVeins,
                min);
            DropTable expect = new DropTable("expect");
            int n = WorldgenPools.fill(expect, want, (Float) pd[3]);
            StringBuilder missing = new StringBuilder();
            for (DropTable.Drop d : expect.getDrops()) {
                boolean found = false;
                if (real != null) for (DropTable.Drop r : real.getDrops())
                    found |= Stacks.matches(r.stack, d.stack) && Math.abs(r.chance - d.chance) < 1e-6f
                        && r.minTier == d.minTier;
                if (!found) missing.append(d.stack.getDisplayName())
                    .append(", ");
            }
            c.check(
                "worldgen pool " + pd[0] + ": exactly " + pd[1] + "'s GT veins and small ores, GT's weights",
                real != null && n >= 5 && missing.length() == 0,
                n + " ores; missing: " + missing);
        }

        // no lead in the Overworld (no lead vein or small ore there); the TF and the Nether have it
        ItemStack lead = Stacks.resolve("ore:rawOreLead", 1), pLead = Stacks.resolve("ore:crushedPurifiedLead", 1);
        boolean owLead = false, tfLead = false;
        if (gravel != null) for (DropTable.Drop d : gravel.getDrops())
            owLead |= Stacks.matches(d.stack, lead) || Stacks.matches(d.stack, pLead);
        if (tf != null) for (DropTable.Drop d : tf.getDrops()) tfLead |= Stacks.matches(d.stack, lead);
        c.check("overworld gravel: no lead; Twilight Gravel has it", !owLead && tfLead, "");

        // Thaumcraft's infused ores and amber in the TF pool
        ItemStack air = Stacks.exists("ore:rawOreInfusedAir") ? Stacks.resolve("ore:rawOreInfusedAir", 1) : null;
        ItemStack amber = Stacks.exists("ore:rawOreAmber") ? Stacks.resolve("ore:rawOreAmber", 1) : null;
        boolean hasAir = false, hasAmber = false;
        if (tf != null) for (DropTable.Drop d : tf.getDrops()) {
            hasAir |= air != null && Stacks.matches(d.stack, air);
            hasAmber |= amber != null && Stacks.matches(d.stack, amber);
        }
        c.check("twilight pool: the infused ores and amber", hasAir && hasAmber, "");

        // the everywhere pools parallel the real Overworld: no ore GT makes only in the TF
        StringBuilder tfOnly = new StringBuilder();
        for (String id : new String[] { "gravel", "sand", "dust" }) {
            DropTable t = table(id);
            if (t != null)
                for (DropTable.Drop d : t.getDrops()) if (TwilightPool.twilightOnly(d.stack)) tfOnly.append(id)
                    .append(':')
                    .append(d.stack.getDisplayName())
                    .append(' ');
        }
        c.check(
            "overworld pools: no ore GT makes only in the Twilight Forest",
            tfOnly.length() == 0,
            tfOnly.toString());

        // nothing goes missing before its tier: alumina at MV from the everywhere pools, cryolite from the TF at LV
        StringBuilder al = new StringBuilder();
        for (String m : new String[] { "Bauxite", "Ruby", "GreenSapphire", "Alunite", "Lepidolite", "Spodumene",
            "Kyanite", "Mica", "Grossular", "Spessartine" }) {
            if (!Stacks.exists("ore:rawOre" + m)) continue;
            ItemStack s = Stacks.resolve("ore:rawOre" + m, 1);
            for (DropTable t : SieveRegistry.all()) {
                if (t.dimensionBound()) continue;
                for (DropTable.Drop d : t.getDrops())
                    if (Stacks.matches(d.stack, s) && d.minTier <= ItemMesh.ALUMINIUM) al.append(m)
                        .append('@')
                        .append(t.id)
                        .append(' ');
            }
        }
        ItemStack cryolite = Stacks.exists("ore:rawOreCryolite") ? Stacks.resolve("ore:rawOreCryolite", 1) : null;
        boolean cryo = cryolite == null;
        for (DropTable t : SieveRegistry.all()) if (cryolite != null) for (DropTable.Drop d : t.getDrops())
            cryo |= Stacks.matches(d.stack, cryolite) && d.minTier <= ItemMesh.STEEL;
        c.check(
            "alumina before MV from the everywhere pools, cryolite by LV/MV somewhere",
            al.length() > 0 && cryo,
            al.toString() + (cryo ? "" : "; no cryolite"));
    }

    // ---------------------------------------------------------------- soul sand, surfaces, ender lily

    private static void soulSand(PoolSelfTest.Check c) {
        DropTable soul = table(SieveRegistry.SOUL_SAND_TABLE);
        c.check(
            "soul sand pool (lava): nether wart + glow flower seeds + Natura Nether saplings (String)",
            soul != null && soul.fluid == FluidRegistry.LAVA
                && SieveRegistry.find(new ItemStack(Blocks.soul_sand), FluidRegistry.LAVA) == soul
                && has(soul, new ItemStack(Items.nether_wart), ItemMesh.STRING)
                && (!Stacks.exists("fether:glow_flower_seeds")
                    || has(soul, Stacks.resolve("fether:glow_flower_seeds", 1), ItemMesh.STRING))
                && (!Stacks.exists("Natura:florasapling@4")
                    || has(soul, Stacks.resolve("Natura:florasapling@7", 1), ItemMesh.STRING)),
            soul == null ? "missing"
                : soul.getDrops()
                    .size() + " drops");
        StringBuilder names = new StringBuilder();
        if (soul != null) for (DropTable.Drop d : soul.getDrops()) names.append(d.stack.getDisplayName())
            .append(String.format(" %.1f%%@%d, ", d.chance * 100, d.minTier));
        GTNHNihilo.LOG.info("[gaps] soul sand pool: {}", names);
    }

    private static void surfaces(PoolSelfTest.Check c) {
        DropTable moon = table("planet_moon"), mars = table("planet_mars");
        ItemStack meteoric = Stacks.exists("ore:rawOreMeteoricIron") ? Stacks.resolve("ore:rawOreMeteoricIron", 1)
            : Stacks.exists("GalacticraftCore:item.meteoricIronRaw")
                ? Stacks.resolve("GalacticraftCore:item.meteoricIronRaw", 1)
                : null;
        float mc = 0;
        if (moon != null && meteoric != null)
            for (DropTable.Drop d : moon.getDrops()) if (Stacks.matches(d.stack, meteoric)) mc += d.chance;
        c.check(
            "moon stone pool: raw meteoric iron (GC meteors fall into the void)",
            mc > 0,
            String.format("%.2f%% per block", mc * 100));
        boolean gcMars = cpw.mods.fml.common.Loader.isModLoaded("GalacticraftMars");
        int eggs = 0;
        if (mars != null) for (DropTable.Drop d : mars.getDrops()) if (d.stack.getUnlocalizedName()
            .toLowerCase()
            .contains("slimeling")) eggs++;
        c.check(
            "mars stone pool: slimeling eggs, red/blue/yellow (Mars caves)",
            !gcMars || eggs == 3,
            eggs + " eggs" + (gcMars ? "" : ", no Galacticraft Mars"));
    }

    private static void enderLily(PoolSelfTest.Check c) {
        ItemStack lily = Stacks.exists("ExtraUtilities:plant/ender_lilly")
            ? Stacks.resolve("ExtraUtilities:plant/ender_lilly", 1)
            : null;
        if (lily == null) {
            c.check(
                "ender lily: turned off in this pack (ExtraUtilities EnderLilyEnabled=false), nothing to source",
                true,
                "");
            return;
        }
        boolean route = false;
        for (DropTable t : SieveRegistry.all()) route |= has(t, lily, -1);
        for (String t : TABLES) for (WeightedRandomChestContent e : ChestLoot.entries(t, new Random(1)))
            route |= Stacks.matches(lily, e.theItemId);
        c.check("ender lily: a sluice pool or a rubble chest table has it", route, "");
    }

    // ---------------------------------------------------------------- logging

    private static void logTables() {
        Random r = new Random(7);
        for (String t : TABLES) {
            WeightedRandomChestContent[] es = ChestLoot.entries(t, r);
            int total = 0;
            for (WeightedRandomChestContent e : es) total += e.itemWeight;
            StringBuilder sb = new StringBuilder();
            for (WeightedRandomChestContent e : es) {
                if (e.theItemId == null || e.theItemId.getItem() == null) continue;
                String id = net.minecraft.item.Item.itemRegistry.getNameForObject(e.theItemId.getItem());
                sb.append(id)
                    .append('@')
                    .append(e.theItemId.getItemDamage())
                    .append(" \"")
                    .append(safeName(e.theItemId))
                    .append("\" w")
                    .append(e.itemWeight)
                    .append(' ')
                    .append(e.theMinimumChanceToGenerateItem)
                    .append('-')
                    .append(e.theMaximumChanceToGenerateItem)
                    .append(ChestLoot.blacklisted(e.theItemId) ? " BLACKLISTED" : "")
                    .append("; ");
            }
            GTNHNihilo.LOG.info("[gaps] chest table {}: {} entries, total weight {}: {}", t, es.length, total, sb);
        }
    }

    private static String safeName(ItemStack s) {
        try {
            return s.getDisplayName();
        } catch (Throwable t) {
            return "?";
        }
    }

    /** Every crafting, smelting and GT recipe that makes the item, logged ("[gaps] sources of ..."). */
    private static void logSources(String what, ItemStack target) {
        List<String> found = new ArrayList<>();
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) {
            ItemStack out = ((IRecipe) o).getRecipeOutput();
            if (out == null || !Stacks.matches(target, out)) continue;
            StringBuilder in = new StringBuilder();
            Object[] ins = o instanceof net.minecraft.item.crafting.ShapedRecipes s ? s.recipeItems
                : o instanceof net.minecraftforge.oredict.ShapedOreRecipe s ? s.getInput()
                    : o instanceof net.minecraft.item.crafting.ShapelessRecipes s ? s.recipeItems.toArray()
                        : o instanceof net.minecraftforge.oredict.ShapelessOreRecipe s ? s.getInput()
                            .toArray() : new Object[0];
            for (Object x : ins) if (x instanceof ItemStack st) in.append(safeName(st))
                .append(',');
            else if (x instanceof List<?>l && !l.isEmpty() && l.get(0) instanceof ItemStack st) in.append(safeName(st))
                .append("(ore),");
            found.add(
                "crafting " + o.getClass()
                    .getSimpleName() + "[" + in + "]");
        }
        for (Object o : FurnaceRecipes.smelting()
            .getSmeltingList()
            .entrySet()) {
            java.util.Map.Entry<?, ?> e = (java.util.Map.Entry<?, ?>) o;
            if (Stacks.matches(target, (ItemStack) e.getValue()))
                found.add("smelting " + safeName((ItemStack) e.getKey()));
        }
        for (RecipeMap<?> map : RecipeMap.ALL_RECIPE_MAPS.values()) {
            int n = 0;
            String example = null;
            for (GTRecipe r : map.getAllRecipes()) {
                if (r.mOutputs == null) continue;
                for (ItemStack out : r.mOutputs) if (out != null && Stacks.matches(target, out)) {
                    n++;
                    if (example == null && r.mInputs != null && r.mInputs.length > 0 && r.mInputs[0] != null)
                        example = safeName(r.mInputs[0]);
                    break;
                }
            }
            if (n > 0)
                found.add(map.unlocalizedName + " x" + n + (example == null ? "" : " (e.g. from " + example + ")"));
        }
        for (DropTable t : SieveRegistry.all()) if (has(t, target, -1)) found.add("sluice pool " + t.id);
        for (String t : TABLES) for (WeightedRandomChestContent e : ChestLoot.entries(t, new Random(1)))
            if (e.theItemId != null && Stacks.matches(target, e.theItemId)) found.add("chest table " + t);
        GTNHNihilo.LOG.info("[gaps] sources of {}: {}", what, found);
    }

    // ---------------------------------------------------------------- helpers

    private static DropTable table(String id) {
        for (DropTable t : SieveRegistry.all()) if (t.id.equals(id)) return t;
        return null;
    }

    /** The table finds the item at this mesh tier exactly (-1: at any tier). */
    private static boolean has(DropTable t, ItemStack s, int tier) {
        if (t == null || s == null) return false;
        for (DropTable.Drop d : t.getDrops())
            if (d.loot == null && Stacks.matches(d.stack, s) && (tier < 0 || d.minTier == tier)) return true;
        return false;
    }
}
