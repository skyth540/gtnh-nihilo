package com.skyth.gtnhnihilo.world;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.mojang.authlib.GameProfile;
import com.skyth.gtnhnihilo.Check;
import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.content.FluidNature;
import com.skyth.gtnhnihilo.content.ItemReclamationBoneMeal;
import com.skyth.gtnhnihilo.content.LiquefiedGases;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.content.SkyFluids;
import com.skyth.gtnhnihilo.content.TileBarrel;
import com.skyth.gtnhnihilo.recipe.RockBreakerStones;
import com.skyth.gtnhnihilo.recipe.SkyRecipeMaps;
import com.skyth.gtnhnihilo.recipe.Stacks;
import com.skyth.gtnhnihilo.recipe.StoneGenTable;
import com.skyth.gtnhnihilo.steam.SkySteam;
import com.skyth.gtnhnihilo.voidmine.VoidTables;

import gregtech.api.objects.GTUODimension;
import gregtech.api.objects.GTUOFluid;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/**
 * Self-test of stone generation by dimension: in-world generators per dimension, use-up of valuable
 * signature fluids, Stone Barrel rows, chorus juice and its first flower, fluid blocks and buckets. Called from
 * {@code SelfTest}.
 */
public final class StoneGenSelfTest {

    private StoneGenSelfTest() {}

    public static void run(WorldServer ow, int x, int y, int z, Check c) {
        if (!Config.stoneGeneration) return;
        Fluid blood = FluidRegistry.getFluid("blood");
        Fluid juice = SkyFluids.chorusJuice;

        // ---- fluids: every in-world fluid has a world block and a bucket; gases have no bucket of ours ----
        StringBuilder noBlock = new StringBuilder(), noBucket = new StringBuilder(), gasBucket = new StringBuilder();
        for (String n : StoneGenTable.worldFluids()) {
            Fluid f = FluidRegistry.getFluid(n);
            if (f == null) continue; // its mod is absent: the row just doesn't work
            if (f.getBlock() == null) noBlock.append(n)
                .append(' ');
            ItemStack b = SkyFluids.filledBucket(f);
            if (f.isGaseous()) {
                if (b != null && b.getItem() == SkyFluids.bucket) gasBucket.append(n)
                    .append(' ');
            } else if (b == null) noBucket.append(n)
                .append(' ');
        }
        c.check(
            "every liquid stone-generation fluid has a world block and a bucket",
            noBlock.length() == 0 && noBucket.length() == 0,
            "no block: " + noBlock + " no bucket: " + noBucket);
        c.check("no gas gets a GTNH Nihilo bucket", gasBucket.length() == 0, gasBucket.toString());
        Fluid methane = FluidRegistry.getFluid("methane");
        StoneGenTable.Row titan = StoneGenTable.row("titan");
        List<Fluid> titanFluids = titan == null ? Collections.emptyList() : titan.catalystFluids();
        Fluid liquidMethane = titanFluids.isEmpty() ? null : titanFluids.get(0);
        c.check(
            "Titan's methane is liquefied: a bucketable liquid, in the world and the barrel, Vacuum Freezer recipe",
            methane == null || titan == null
                || methane.isGaseous() && liquidMethane != null
                    && !liquidMethane.isGaseous()
                    && liquidMethane.getBlock() != null
                    && SkyFluids.filledBucket(liquidMethane) != null
                    && titan.formsInWorld()
                    && titan.inBarrel()
                    && LiquefiedGases.hasFreezerRecipe(methane, liquidMethane),
            "liquid " + (liquidMethane == null ? "none" : liquidMethane.getName()));
        StringBuilder gasRows = new StringBuilder();
        for (StoneGenTable.Row r : StoneGenTable.allRows())
            for (Fluid f : r.catalystFluids()) if (f.isGaseous()) gasRows.append(r.where)
                .append(' ');
        c.check(
            "no stone-generation row asks for a gas (all liquefied) " + LiquefiedGases.all(),
            gasRows.length() == 0,
            gasRows.toString());
        StringBuilder wide = new StringBuilder();
        for (String l : SkyRecipeMaps.nei(
            "In the world, Alpha Centauri Bb only: flowing Molten Copper touching an Unknown Liquid source block. A bucket makes ~8.",
            "Void Pump on Barnarda C (UHV)."))
            if (SkyRecipeMaps.textWidth(l) > SkyRecipeMaps.NEI_WIDTH) wide.append(l)
                .append('|');
        c.check("NEI descriptions wrap to the panel", wide.length() == 0, wide.toString());
        // every planet stone from the Boldarnator (its planet's fluid pair, circuit 8), from the Rock Breaker where
        // both fluids have blocks, and only on its own planet
        StringBuilder noBreaker = new StringBuilder();
        int multiStones = 0, singleStones = 0;
        World overworld = MinecraftServer.getServer()
            .worldServerForDimension(0);
        for (PlanetStones.Body b : PlanetStones.BODIES)
            for (ItemStack stone : new ItemStack[] { b.stack(1), b.surface() }) {
                if (stone == null) continue;
                boolean multi = false, single = false, fluids = false;
                for (GTRecipe r : RecipeMaps.multiblockRockBreakerRecipes.getAllRecipes())
                    if (r.mOutputs.length > 0 && GTUtility.areStacksEqual(r.mOutputs[0], stone)) {
                        multi = true;
                        fluids = r.mFluidInputs.length == 2 && !RockBreakerStones.allowed(r, overworld);
                    }
                for (GTRecipe r : RecipeMaps.rockBreakerFakeRecipes.getAllRecipes())
                    if (r.mOutputs.length > 0 && GTUtility.areStacksEqual(r.mOutputs[0], stone)) single = true;
                if (multi && fluids) multiStones++;
                else noBreaker.append(b.display)
                    .append(!multi ? " (no Boldarnator)" : " (Boldarnator works off its planet)")
                    .append("; ");
                if (single) singleStones++;
                if (single && RockBreakerStones.allowed(stone, overworld)) noBreaker.append(b.display)
                    .append(" (Rock Breaker works off its planet); ");
            }
        c.check(
            "every planet stone and surface block from the Boldarnator and most from the Rock Breaker, only on its planet ("
                + multiStones
                + " / "
                + singleStones
                + ")",
            noBreaker.length() == 0 && multiStones > 45
                && singleStones > 25
                && RockBreakerStones.allowed(new ItemStack(Blocks.cobblestone), overworld),
            noBreaker.toString());
        // the surface blocks drop themselves when mined, or a generator would be no use (Anubis' breaks into dust,
        // which the Compressor presses back: PlanetSurfaces)
        StringBuilder noDrop = new StringBuilder();
        for (PlanetStones.Body b : PlanetStones.BODIES) {
            ItemStack surface = b.surface();
            if (surface == null || "anubis".equals(b.dimName)) continue;
            boolean self = false;
            for (ItemStack d : Block.getBlockFromItem(surface.getItem())
                .getDrops(overworld, x, y, z, surface.getItemDamage(), 0)) self |= Stacks.matches(surface, d);
            if (!self) noDrop.append(b.display)
                .append("; ");
        }
        c.check("every planet surface block drops itself", noDrop.length() == 0, noDrop.toString());
        // the planets' signature fluids come from Void Pumps (molten obsidian: the Amun-Ra worlds have none)
        Set<String> pumped = new HashSet<>();
        for (GTUODimension d : VoidTables.uoDimensions()
            .values())
            for (GTUOFluid f : d.getFluids()
                .values()) pumped.add(f.Registry);
        StringBuilder notPumped = new StringBuilder();
        for (StoneGenTable.Row r : StoneGenTable.allRows()) {
            if (r.body() == null) continue;
            for (String cat : r.catalysts)
                if (!pumped.contains(cat) && !"molten.obsidian".equals(cat)) notPumped.append(r.where)
                    .append(':')
                    .append(cat)
                    .append(' ');
            if (!"lava".equals(r.hot) && !pumped.contains(r.hot)) notPumped.append(r.where)
                .append(":hot ")
                .append(r.hot)
                .append(' ');
        }
        c.check("planet signature + hot fluids are Void Pump fluids", notPumped.length() == 0, notPumped.toString());

        // ---- Overworld: vanilla generator unchanged; blood is just water here ----
        ow.theChunkProviderServer.loadChunk(x >> 4, z >> 4);
        c.check(
            "Overworld: flowing lava + water source -> cobblestone",
            form(ow, x, y, z, Blocks.water) == Blocks.cobblestone,
            String.valueOf(ow.getBlock(x, y, z)));
        if (blood != null && blood.getBlock() != null) c.check(
            "Overworld: flowing lava + blood -> cobblestone, not netherrack",
            form(ow, x + 3, y, z, blood.getBlock()) == Blocks.cobblestone,
            String.valueOf(ow.getBlock(x + 3, y, z)));
        if (juice != null && juice.getBlock() != null) c.check(
            "Overworld: flowing lava + chorus juice -> cobblestone, like water",
            form(ow, x + 6, y, z, juice.getBlock()) == Blocks.cobblestone,
            String.valueOf(ow.getBlock(x + 6, y, z)));
        Fluid acidOw = FluidRegistry.getFluid("sulfuricacid");
        if (acidOw != null && acidOw.getBlock() instanceof SkyFluids.BlockSkyFluid) {
            // room-temperature liquids stand in the Overworld; next to flowing lava they make cobblestone and stay
            Block madeOw = form(ow, x + 9, y, z, acidOw.getBlock());
            boolean stands = ow.getBlock(x + 10, y, z) == acidOw.getBlock();
            c.check(
                "Overworld: Io's sulfuric acid stands, and flowing lava next to it makes cobblestone",
                stands && madeOw == Blocks.cobblestone,
                "acid " + ow.getBlock(x + 10, y, z) + " made " + madeOw);
            ow.setBlockToAir(x + 10, y, z);
            // a liquefied gas boils off here
            Fluid he3Ow = FluidRegistry.getFluid(LiquefiedGases.signature("helium-3"));
            if (he3Ow != null && he3Ow.getBlock() instanceof SkyFluids.BlockSkyFluid) {
                ow.setBlock(x + 9, y, z - 3, he3Ow.getBlock(), 0, 3);
                c.check(
                    "Overworld: the Moon's liquid helium-3 boils off instead of standing",
                    ow.isAirBlock(x + 9, y, z - 3),
                    String.valueOf(ow.getBlock(x + 9, y, z - 3)));
                ow.setBlockToAir(x + 9, y, z - 3);
            }
            // swimming in it: a pig in acid gets hurt and poisoned
            EntityPig pig = new EntityPig(ow);
            pig.setPosition(x + 9.5, y + 5, z + 0.5);
            float hp = pig.getHealth();
            FluidNature.apply(pig, FluidNature.kind(acidOw), acidOw);
            Fluid oil = FluidRegistry.getFluid("liquid_extra_heavy_oil"), salt = FluidRegistry.getFluid("saltwater");
            c.check(
                "swimming: sulfuric acid hurts and poisons, oil is an OIL, salt water a SALT, liquid helium-3 freezing",
                pig.getHealth() < hp && pig.isPotionActive(Potion.poison)
                    && pig.isPotionActive(Potion.blindness)
                    && (oil == null || FluidNature.kind(oil) == FluidNature.Kind.OIL)
                    && (salt == null || FluidNature.kind(salt) == FluidNature.Kind.SALT)
                    && FluidNature.kind(he3Ow) == FluidNature.Kind.CRYO,
                "hp " + hp + " -> " + pig.getHealth());
        }
        if (juice != null && juice.getBlock() != null) {
            ow.setBlock(x + 9, y, z + 3, juice.getBlock(), 0, 3);
            c.check(
                "Overworld: chorus juice stands (it makes cobblestone here)",
                ow.getBlock(x + 9, y, z + 3) == juice.getBlock(),
                String.valueOf(ow.getBlock(x + 9, y, z + 3)));
            ow.setBlockToAir(x + 9, y, z + 3);
        }
        for (int i = 0; i <= 9; i += 3) clear(ow, x + i, y, z);

        // ---- Nether: lava + blood -> netherrack in the world, blood kept ----
        WorldServer nether = MinecraftServer.getServer()
            .worldServerForDimension(-1);
        if (blood != null && blood.getBlock() != null && nether != null) {
            int nx = 3000, nz = 3000;
            nether.theChunkProviderServer.loadChunk(nx >> 4, nz >> 4);
            int kept = 0;
            boolean all = true;
            for (int i = 0; i < 10; i++) {
                all &= form(nether, nx, 100, nz, blood.getBlock()) == Blocks.netherrack;
                if (nether.getBlock(nx + 1, 100, nz) == blood.getBlock()) kept++;
            }
            c.check("Nether: flowing lava + blood -> netherrack, blood stays", all && kept == 10, "kept " + kept);
            c.check(
                "Nether: the Steam Stone Generator's blood recipe works here, not in the Overworld",
                bloodRecipeWorks(nether) && !bloodRecipeWorks(ow),
                "");
            clear(nether, nx, 100, nz);
        }

        // ---- End: chorus juice -> end stone, the source used up ~1 in 12 ----
        WorldServer end = MinecraftServer.getServer()
            .worldServerForDimension(1);
        if (juice != null && end != null) {
            int ex = 3000, ez = 3000;
            end.theChunkProviderServer.loadChunk(ex >> 4, ez >> 4);
            int made = 0, used = 0, tries = 240;
            for (int i = 0; i < tries; i++) {
                if (form(end, ex, 100, ez, juice.getBlock()) == Blocks.end_stone) made++;
                if (end.getBlock(ex + 1, 100, ez) != juice.getBlock()) used++;
            }
            int per = StoneGenTable.row(StoneGenTable.END).perBucket;
            c.check(
                "End: flowing lava + chorus juice -> end stone; source used ~1 in " + per,
                made == tries && used >= tries / per / 3 && used <= tries * 3 / per,
                "made " + made + "/" + tries + ", sources used " + used);
            // a flowing (non-source) juice block does nothing: valuable stones need the source
            clear(end, ex, 100, ez);
            end.setBlock(ex + 1, 100, ez, juice.getBlock(), 3, 2);
            end.setBlock(ex, 100, ez, Blocks.flowing_lava, 2, 3);
            c.check(
                "End: flowing chorus juice doesn't make end stone",
                end.getBlock(ex, 100, ez) != Blocks.end_stone,
                String.valueOf(end.getBlock(ex, 100, ez)));
            clear(end, ex, 100, ez);
            if (SkyContent.barrel != null) barrel(end, ex, 102, ez, juice, FluidRegistry.LAVA, "End", c);
            // the first chorus flower: Reclamation Bone Meal on end stone
            ItemStack flower = ItemReclamationBoneMeal.chorusFlower();
            if (flower != null && SkyContent.reclamationBoneMeal != null) {
                end.setBlock(ex, 110, ez, Blocks.end_stone);
                EntityPlayer p = FakePlayerFactory.get(end, new GameProfile(null, "[SkyStoneTest]"));
                ItemStack meal = new ItemStack(SkyContent.reclamationBoneMeal, 2);
                boolean used1 = meal.getItem()
                    .onItemUse(meal, p, end, ex, 110, ez, 1, 0.5f, 1f, 0.5f);
                ItemStack lotus = ItemReclamationBoneMeal.enderlotus();
                boolean grew = lotus != null && end.getBlock(ex, 111, ez) == Block.getBlockFromItem(lotus.getItem())
                    && end.getBlockMetadata(ex, 111, ez) == lotus.getItemDamage();
                c.check(
                    "Reclamation Bone Meal on end stone in the End drops a chorus flower or grows an Enderlotus",
                    used1 && meal.stackSize == 1 && (grew || dropped(end, ex, 111, ez, flower)),
                    "used=" + used1 + " left=" + meal.stackSize + " above=" + end.getBlock(ex, 111, ez));
                end.setBlockToAir(ex, 111, ez);
                end.setBlockToAir(ex, 110, ez);
            }
        }
        // chorus juice from the Fluid Extractor
        ItemStack fruit = Stacks.resolve("etfuturum:chorus_fruit", 1);
        boolean extract = false;
        if (fruit != null && juice != null) for (GTRecipe r : RecipeMaps.fluidExtractionRecipes.getAllRecipes()) {
            if (r.mInputs.length == 1 && r.mInputs[0] != null
                && r.mInputs[0].getItem() == fruit.getItem()
                && r.mFluidOutputs.length == 1
                && r.mFluidOutputs[0] != null
                && r.mFluidOutputs[0].getFluid() == juice) extract = true;
        }
        c.check("Fluid Extractor: chorus fruit -> chorus juice", extract, "");

        // ---- planets: the body's own fluid, the source used up ----
        WorldServer mars = world("mars");
        Fluid chloro = FluidRegistry.getFluid("chlorobenzene");
        if (mars != null && chloro != null && chloro.getBlock() != null) {
            int mx = 3000, mz = 3000;
            mars.theChunkProviderServer.loadChunk(mx >> 4, mz >> 4);
            ItemStack stone = PlanetStones.byName("mars")
                .surface();
            Block got = form(mars, mx, 100, mz, chloro.getBlock());
            c.check(
                "Mars: flowing lava beside chlorobenzene -> Mars surface rock",
                stone != null && got == Block.getBlockFromItem(stone.getItem())
                    && mars.getBlockMetadata(mx, 100, mz) == stone.getItemDamage(),
                got + ":" + mars.getBlockMetadata(mx, 100, mz));
            clear(mars, mx, 100, mz);
            mars.setBlock(mx, 99, mz, chloro.getBlock(), 0, 2);
            mars.setBlock(mx, 100, mz, Blocks.flowing_lava, 2, 3);
            stone = PlanetStones.byName("mars")
                .stack(1);
            c.check(
                "Mars: lava falling onto chlorobenzene -> Mars stone",
                mars.getBlock(mx, 100, mz) == Block.getBlockFromItem(stone.getItem())
                    && mars.getBlockMetadata(mx, 100, mz) == stone.getItemDamage(),
                mars.getBlock(mx, 100, mz) + ":" + mars.getBlockMetadata(mx, 100, mz));
            clear(mars, mx, 100, mz);
            c.check(
                "Mars: flowing lava + water is still plain cobblestone",
                form(mars, mx + 3, 100, mz, Blocks.water) == Blocks.cobblestone,
                String.valueOf(mars.getBlock(mx + 3, 100, mz)));
            clear(mars, mx, 100, mz);
            clear(mars, mx + 3, 100, mz);
            if (SkyContent.barrel != null && Config.planetStoneBarrel)
                barrel(mars, mx, 102, mz, chloro, FluidRegistry.LAVA, "Mars", c);
        }
        // Io: its own molten lead is the hot half (Forge fluid block hook)
        WorldServer io = world("iojupiter");
        Fluid lead = FluidRegistry.getFluid("molten.lead"), acid = FluidRegistry.getFluid("sulfuricacid");
        if (io != null && lead != null && acid != null && lead.getBlock() != null && acid.getBlock() != null) {
            int mx = 3000, mz = 3000;
            io.theChunkProviderServer.loadChunk(mx >> 4, mz >> 4);
            io.setBlock(mx + 1, 100, mz, acid.getBlock(), 0, 2);
            io.setBlock(mx, 100, mz, lead.getBlock(), 2, 3);
            ItemStack stone = PlanetStones.byName("iojupiter")
                .surface();
            c.check(
                "Io: flowing molten lead + sulfuric acid -> Io ash",
                stone != null && io.getBlock(mx, 100, mz) == Block.getBlockFromItem(stone.getItem()),
                String.valueOf(io.getBlock(mx, 100, mz)));
            clear(io, mx, 100, mz);
        }
        // Mercury: its own molten iron is the hot half, liquid helium-3 the signature fluid
        WorldServer mercury = world("mercury");
        Fluid iron = FluidRegistry.getFluid("molten.iron"),
            he3 = FluidRegistry.getFluid(LiquefiedGases.signature("helium-3"));
        if (mercury != null && iron != null && he3 != null && iron.getBlock() != null && he3.getBlock() != null) {
            int mx = 3000, mz = 3000;
            mercury.theChunkProviderServer.loadChunk(mx >> 4, mz >> 4);
            mercury.setBlock(mx + 1, 100, mz, he3.getBlock(), 0, 2);
            mercury.setBlock(mx, 100, mz, iron.getBlock(), 2, 3);
            ItemStack stone = PlanetStones.byName("mercury")
                .surface();
            c.check(
                "Mercury: flowing molten iron + liquid helium-3 -> Mercury surface block",
                stone != null && mercury.getBlock(mx, 100, mz) == Block.getBlockFromItem(stone.getItem()),
                he3.getName() + " " + mercury.getBlock(mx, 100, mz));
            clear(mercury, mx, 100, mz);
        }
    }

    /** Signature source east of x, flowing lava placed at x; returns what is at x then. */
    private static Block form(World w, int x, int y, int z, Block catalyst) {
        w.setBlockToAir(x, y, z);
        w.setBlock(x + 1, y, z, catalyst, 0, 2);
        w.setBlock(x, y, z, Blocks.flowing_lava, 2, 3);
        return w.getBlock(x, y, z);
    }

    private static void clear(World w, int x, int y, int z) {
        for (int dx = -2; dx <= 3; dx++) for (int dy = -2; dy <= 2; dy++)
            for (int dz = -2; dz <= 2; dz++) w.setBlock(x + dx, y + dy, z + dz, Blocks.air, 0, 2);
    }

    private static boolean dropped(World w, int x, int y, int z, ItemStack want) {
        for (Object o : w.getEntitiesWithinAABB(
            EntityItem.class,
            AxisAlignedBB.getBoundingBox(x - 1, y - 1, z - 1, x + 2, y + 2, z + 2))) {
            EntityItem e = (EntityItem) o;
            ItemStack s = e.getEntityItem();
            boolean ok = s != null && s.getItem() == want.getItem();
            e.setDead();
            if (ok) return true;
        }
        return false;
    }

    private static boolean bloodRecipeWorks(World w) {
        if (!Config.steamMachines || SkySteam.STONE == null) return false;
        for (GTRecipe r : SkySteam.STONE.getAllRecipes())
            if (StoneGenTable.NETHER.equals(r.getMetadata(SkySteam.WHERE))) return SkySteam.worksIn(r, w);
        return false;
    }

    /** Stone Barrel: water refused, the place's fluid taken and used per block with the hot fluid. */
    private static void barrel(World w, int x, int y, int z, Fluid cat, Fluid hot, String where, Check c) {
        w.setBlock(x, y - 1, z, Blocks.cobblestone);
        w.setBlock(x, y, z, SkyContent.barrel, 1, 3);
        TileBarrel b = (TileBarrel) w.getTileEntity(x, y, z);
        b.fill(null, new FluidStack(hot, 1000), true);
        int water = b.fill(null, new FluidStack(FluidRegistry.WATER, 1000), true);
        int took = b.fill(null, new FluidStack(cat, 1000), true);
        StoneGenTable.Row r = b.stoneRow();
        for (int t = 0; t < (r == null ? 0 : r.barrelTicks()) + 20; t++) b.updateEntity();
        ItemStack out = b.output, want = r == null ? null : r.output();
        c.check(
            "Stone Barrel in " + where + ": water refused, " + cat.getName() + " used per block",
            water == 0 && took == 1000
                && r != null
                && out != null
                && want != null
                && out.getItem() == want.getItem()
                && out.getItemDamage() == want.getItemDamage()
                && b.mix.getFluidAmount() == 1000 - r.barrelCatalyst()
                && b.tank.getFluidAmount() == 1000 - StoneGenTable.HOT_PER_BLOCK,
            "water " + water
                + " took "
                + took
                + " out "
                + out
                + " mix "
                + b.mix.getFluidAmount()
                + " hot "
                + b.tank.getFluidAmount());
        w.setBlockToAir(x, y, z);
        w.setBlockToAir(x, y - 1, z);
    }

    private static WorldServer world(String body) {
        Integer id = PlanetStones.dimensionId(body);
        return id == null ? null
            : MinecraftServer.getServer()
                .worldServerForDimension(id);
    }
}
