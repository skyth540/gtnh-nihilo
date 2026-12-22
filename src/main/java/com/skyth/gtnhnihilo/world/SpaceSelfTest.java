package com.skyth.gtnhnihilo.world;

import java.util.Arrays;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.gtnewhorizon.gtnhlib.util.data.ImmutableBlockMeta;
import com.mojang.authlib.GameProfile;
import com.skyth.gtnhnihilo.Check;
import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.content.LiquefiedGases;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.content.TileBarrel;
import com.skyth.gtnhnihilo.recipe.StoneGenTable;
import com.skyth.gtnhnihilo.voidmine.VoidTables;

import gregtech.api.objects.GTUOFluid;

/**
 * Self-test of the space features: landing platform, lander steering, arrival/rescue on a planet, planet
 * stone from the Stone Barrel, Void Pump voltages and supplements, landing platform listeners, grave merging, void
 * deaths. Runs in the real Moon/Mars worlds of the test server; called from {@code SelfTest}.
 */
public final class SpaceSelfTest {

    private SpaceSelfTest() {}

    /** A platform record from 1.0.7, with a listener's flag beside the position, keeps the flag. */
    private static void oldRecord(Check c) {
        NBTTagCompound old = new NBTTagCompound(), saved = new NBTTagCompound();
        old.setBoolean("built", true);
        old.setInteger("y", 64);
        old.setBoolean("listener_flag", true);
        LandingPlatforms.Data d = new LandingPlatforms.Data("test"), again = new LandingPlatforms.Data("test");
        d.readFromNBT(old);
        d.writeToNBT(saved);
        again.readFromNBT(saved);
        c.check(
            "platform records from 1.0.7 keep the listeners' flags",
            again.built && again.y == 64 && again.extra.getBoolean("listener_flag"),
            saved.toString());
    }

    public static void run(Check c) {
        voltages(c);
        sludge(c);
        graveMerge(c);
        VoidDeathSelfTest.run(c);
        oldRecord(c);
        WorldServer moon = world("moon");
        if (moon == null) {
            c.check("Moon dimension found (space tests need Galacticraft)", false, "");
            return;
        }
        c.check("Moon is a void space dimension", LandingPlatforms.isSpace(moon), "dim " + moon.provider.dimensionId);
        ImmutableBlockMeta moonStone = PlanetStones.stone(moon);
        Block moonBlock = Block.getBlockFromName("GalacticraftCore:tile.moonBlock");
        c.check(
            "Moon stone = GT's StoneType.Moon (GalacticraftCore:tile.moonBlock:4)",
            moonStone != null && moonStone.getBlock() == moonBlock && moonStone.getBlockMeta() == 4,
            moonStone == null ? "none" : moonStone.getBlock() + ":" + moonStone.getBlockMeta());
        int stones = 0;
        StringBuilder missing = new StringBuilder();
        for (PlanetStones.Body b : PlanetStones.BODIES) {
            if (b.block() != null) stones++;
            else missing.append(b.dimName)
                .append(' ');
        }
        c.check(
            "every body in the table has a stone block",
            missing.length() == 0,
            stones + "/" + PlanetStones.BODIES.length + " missing: " + missing);
        if (Config.landingPlatform) platform(moon, moonStone, c);
        if (Config.planetStoneBarrel && SkyContent.barrel != null) barrel(moon, moonStone, c);
    }

    private static WorldServer world(String body) {
        Integer id = PlanetStones.dimensionId(body);
        return id == null ? null
            : MinecraftServer.getServer()
                .worldServerForDimension(id);
    }

    private static void voltages(Check c) {
        int[] want = { 1, 3, 4, 5, 5, 6, 7, 8, 9, 10 };
        StringBuilder got = new StringBuilder();
        boolean ok = true;
        for (int t = 0; t < want.length; t++) {
            int v = VoidTables.arrivalVoltage(t);
            got.append(v)
                .append(' ');
            if (v != want[t]) ok = false;
        }
        c.check("arrival voltage T0..T9 = LV HV EV IV IV LuV ZPM UV UHV UEV", ok, got.toString());
        c.check("ore machines stop at rocket tier 5 (LuV)", VoidTables.MAX_ORE_ROCKET_TIER == 5, "");
    }

    private static void sludge(Check c) {
        boolean listed = false;
        for (GTUOFluid f : VoidTables.supplements("Mars"))
            if ("bacterialsludge".equals(f.Registry) && f.getFluid() != null) listed = true;
        c.check("Bacterial Sludge is a registered fluid in the Mars supplement", listed, "");
        WorldServer mars = world("mars");
        if (mars == null || !Config.voidPumpExtraFluids) return;
        List<GTUOFluid> fluids = VoidTables.pumpFluids(VoidTables.uoDimension(mars));
        boolean last = !fluids.isEmpty() && "bacterialsludge".equals(fluids.get(fluids.size() - 1).Registry);
        StringBuilder names = new StringBuilder();
        for (GTUOFluid f : fluids) names.append(f.Registry)
            .append(' ');
        c.check("Void Pump on Mars finds Bacterial Sludge after GT's own fluids", last, names.toString());
    }

    /** Merging into a grave keeps every item: stacks above an inventory slot's limit are split, not cut. */
    private static void graveMerge(Check c) {
        InventoryBasic old = new InventoryBasic("grave", false, 3);
        old.setInventorySlotContents(0, new ItemStack(Items.iron_helmet));
        old.setInventorySlotContents(2, new ItemStack(Blocks.dirt, 60));
        IInventory merged = VoidGraves
            .merge(old, Arrays.asList(new ItemStack(Blocks.dirt, 200), new ItemStack(Items.iron_helmet)));
        int dirt = 0, helmets = 0;
        for (int i = 0; i < merged.getSizeInventory(); i++) {
            ItemStack s = merged.getStackInSlot(i);
            if (s == null) continue;
            if (s.getItem() == Items.iron_helmet) helmets += s.stackSize;
            else dirt += s.stackSize;
        }
        c.check(
            "void death grave merge loses nothing from an oversized stack, old slots keep their places",
            dirt == 260 && helmets == 2
                && merged.getStackInSlot(0)
                    .getItem() == Items.iron_helmet
                && merged.getStackInSlot(1) == null,
            "dirt " + dirt + " helmets " + helmets);
    }

    private static void platform(WorldServer moon, ImmutableBlockMeta stone, Check c) {
        ChunkCoordinates spawn = moon.getSpawnPoint();
        int sx = spawn.posX, sz = spawn.posZ;
        // a lander arriving over the Overworld launch pad's x/z, far from the platform
        Entity lander = null;
        try {
            lander = (Entity) Class.forName("micdoodle8.mods.galacticraft.core.entities.EntityLander")
                .getConstructor(World.class)
                .newInstance(moon);
        } catch (Throwable t) {
            c.check("Galacticraft lander can be made", false, String.valueOf(t));
        }
        if (lander != null) {
            double lx = sx + 200.5, lz = sz - 150.5;
            moon.theChunkProviderServer.loadChunk((int) Math.floor(lx) >> 4, (int) Math.floor(lz) >> 4);
            lander.setPosition(lx, 900, lz);
            lander.forceSpawn = true;
            moon.spawnEntityInWorld(lander);
            LandingPlatforms.flushPending();
            c.check(
                "lander arrival builds the platform at y 64, centre of Moon stone",
                stone != null && moon.getBlock(sx, LandingPlatforms.Y, sz) == stone.getBlock()
                    && moon.getBlockMetadata(sx, LandingPlatforms.Y, sz) == stone.getBlockMeta()
                    && moon.getBlock(sx + 1, LandingPlatforms.Y, sz - 1) == stone.getBlock()
                    && moon.getBlock(sx + 4, LandingPlatforms.Y, sz + 4) == Blocks.cobblestone
                    && moon.getBlock(sx - 4, LandingPlatforms.Y, sz) == Blocks.cobblestone
                    && moon.isAirBlock(sx + 5, LandingPlatforms.Y, sz),
                moon.getBlock(sx, LandingPlatforms.Y, sz) + ":" + moon.getBlockMetadata(sx, LandingPlatforms.Y, sz));
            c.check(
                "lander moved over the platform, height kept",
                Math.abs(lander.posX - (sx + 0.5)) < 0.01 && Math.abs(lander.posZ - (sz + 0.5)) < 0.01
                    && lander.posY > 800
                    && lander.chunkCoordX == sx >> 4
                    && lander.chunkCoordZ == sz >> 4,
                lander.posX + "," + lander.posY + "," + lander.posZ);
            lander.setDead();
        }
        int[] told = new int[4];
        LandingPlatforms.addListener((lw, lx, ly, lz, d) -> {
            if (lw != moon) return;
            told[0]++;
            told[1] = lx;
            told[2] = ly;
            told[3] = lz;
        });
        ChunkCoordinates top = LandingPlatforms.ensure(moon);
        c.check(
            "platform recorded as the Moon's safe spot",
            top != null && top.posX == sx && top.posY == LandingPlatforms.Y + 1 && top.posZ == sz,
            String.valueOf(top));
        c.check(
            "landing platform listeners are told the platform",
            told[0] == 1 && told[1] == sx && told[2] == LandingPlatforms.Y && told[3] == sz,
            told[0] + "x at " + told[1] + "," + told[2] + "," + told[3]);

        EntityPlayerMP p = FakePlayerFactory.get(moon, new GameProfile(null, "[SkySpaceTest]"));
        // above the build height (a lander's y 900): nothing built, nothing remembered
        p.setPosition(sx + 40.5, 900, sz + 0.5);
        VoidRescue.arrivalPlatform(p);
        c.check("no arrival platform above the build height", p.posY == 900, String.valueOf(p.posY));
        // over the void on a planet: put on the landing platform instead of a cobble patch
        p.setPosition(sx + 40.5, 150, sz + 0.5);
        VoidRescue.arrivalPlatform(p);
        c.check(
            "arrival over the void on a planet goes to the landing platform",
            Math.floor(p.posX) == sx && p.posY == LandingPlatforms.Y + 1 && moon.isAirBlock(sx + 40, 149, sz),
            p.posX + "," + p.posY + "," + p.posZ);
        // a platform taken away is built again before anything lands
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) moon.setBlockToAir(sx + dx, LandingPlatforms.Y, sz + dz);
        LandingPlatforms.ensure(moon);
        c.check(
            "a landing platform that was taken away is built again",
            stone != null && moon.getBlock(sx, LandingPlatforms.Y, sz) == stone.getBlock()
                && moon.getBlock(sx + 1, LandingPlatforms.Y, sz - 1) == stone.getBlock(),
            String.valueOf(moon.getBlock(sx, LandingPlatforms.Y, sz)));
        // a block built on the centre: stand on top of it, not inside
        moon.setBlock(sx, LandingPlatforms.Y + 1, sz, Blocks.stone);
        ChunkCoordinates clear = VoidRescue.standable(moon, new ChunkCoordinates(sx, LandingPlatforms.Y + 1, sz));
        moon.setBlockToAir(sx, LandingPlatforms.Y + 1, sz);
        c.check(
            "arrivals stand on top of a block built on the platform's centre",
            clear.posY == LandingPlatforms.Y + 2,
            String.valueOf(clear));
        // falling out of the Moon with no remembered spot: back on the platform
        p.setPosition(sx + 40.5, -20, sz + 0.5);
        VoidRescue.rescue(p);
        c.check(
            "void rescue on the Moon lands on the platform",
            Math.floor(p.posX) == sx && p.posY == LandingPlatforms.Y + 1,
            p.posX + "," + p.posY + "," + p.posZ);
    }

    private static void barrel(WorldServer moon, ImmutableBlockMeta stone, Check c) {
        ChunkCoordinates s = moon.getSpawnPoint();
        int x = s.posX + 20, y = 80, z = s.posZ + 20;
        moon.setBlock(x, y - 1, z, Blocks.cobblestone);
        moon.setBlock(x, y, z, SkyContent.barrel, 1, 3);
        TileBarrel b = (TileBarrel) moon.getTileEntity(x, y, z);
        b.fill(null, new FluidStack(FluidRegistry.LAVA, 1000), true);
        // water makes no planet stone; the Moon's own fluid (helium-3) does, and is used up
        int water = b.fill(null, new FluidStack(FluidRegistry.WATER, 1000), true);
        StoneGenTable.Row row = StoneGenTable.row("moon");
        Fluid he3 = FluidRegistry.getFluid(LiquefiedGases.signature("helium-3"));
        int took = he3 == null ? -1 : b.fill(null, new FluidStack(he3, 1000), true);
        for (int t = 0; t < row.barrelTicks() + 20; t++) b.updateEntity();
        ItemStack out = b.output;
        c.check(
            "Stone Barrel on the Moon: water refused; lava + liquid helium-3 -> Moon stone, both used",
            water == 0 && took == 1000
                && out != null
                && stone != null
                && Block.getBlockFromItem(out.getItem()) == stone.getBlock()
                && out.getItemDamage() == stone.getBlockMeta()
                && b.tank.getFluidAmount() == 1000 - StoneGenTable.HOT_PER_BLOCK
                && b.mix.getFluidAmount() == 1000 - row.barrelCatalyst(),
            "water took " + water
                + " he3 took "
                + took
                + " out="
                + out
                + " lava="
                + b.tank.getFluidAmount()
                + " he3="
                + b.mix.getFluidAmount());
        moon.setBlockToAir(x, y, z);
        moon.setBlockToAir(x, y - 1, z);
    }
}
