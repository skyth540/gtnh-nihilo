package com.skyth.gtnhnihilo.content;

import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.Check;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Self-test of blocks in awkward spots: another team's claim, no room, the edge of the loaded chunks, a low ceiling;
 * and of picking our fluids and blocks up again.
 */
public final class PlacementSelfTest {

    private PlacementSelfTest() {}

    /**
     * A claim: nothing may be placed. Listens to both events itself: Forge doesn't pass the second on to a listener of
     * the first that is registered once one has been fired.
     */
    public static final class Claim {

        @SubscribeEvent
        public void onPlace(BlockEvent.PlaceEvent e) {
            e.setCanceled(true);
        }

        @SubscribeEvent
        public void onPlaceMany(BlockEvent.MultiPlaceEvent e) {
            e.setCanceled(true);
        }
    }

    public static void run(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        if (SkyContent.sluice == null) return;
        claim(w, p, x, y, z, c);
        plants(w, p, x + 32, y, z, c);
        chunkEdge(w, ((x >> 4) + 40) << 4, y, (z >> 4) << 4, c);
        frame(w, x + 64, y, z, c);
        p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
        c.check(
            "crucible: the wooden and the unfired one drop when broken by hand, the fired one needs a pickaxe",
            SkyContent.crucible.canHarvestBlock(p, 0) && SkyContent.crucible.canHarvestBlock(p, BlockCrucible.UNFIRED)
                && !SkyContent.crucible.canHarvestBlock(p, 1),
            "");
        // other mods look the player up by id
        EntityPlayer known = FakePlayerFactory.getMinecraft(w);
        if (SkyFluids.chorusJuice != null) scoop(w, known, x + 96, y, z, c);
    }

    private static void claim(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        Claim claim = new Claim();
        p.rotationYaw = 0; // chute +Z
        w.setBlock(x, y, z, Blocks.stone);
        StringBuilder got = new StringBuilder();
        boolean ok = true;
        for (int k = 0; k < 4; k++) {
            boolean claimed = (k & 1) != 0, blocked = (k & 2) != 0;
            w.setBlock(x, y + 1, z + 1, blocked ? Blocks.stone : Blocks.air);
            ItemStack s = new ItemStack(SkyContent.sluice, 1, SluiceTier.BRONZE);
            if (claimed) MinecraftForge.EVENT_BUS.register(claim);
            try {
                s.tryPlaceItemIntoWorld(p, w, x, y, z, 1, 0.5f, 1, 0.5f);
            } finally {
                if (claimed) MinecraftForge.EVENT_BUS.unregister(claim);
            }
            int inHand = s.stackSize, placed = w.getBlock(x, y + 1, z) == SkyContent.sluice ? 1 : 0;
            int dropped = drops(w, x, y, z);
            boolean chute = w.getBlock(x, y + 1, z + 1) == SkyContent.sluice;
            boolean free = !claimed && !blocked;
            ok &= inHand + placed + dropped == 1 && placed == (free ? 1 : 0) && chute == free;
            got.append(inHand)
                .append('/')
                .append(placed)
                .append('/')
                .append(dropped)
                .append(' ');
            w.setBlockToAir(x, y + 1, z);
            w.setBlockToAir(x, y + 1, z + 1);
            drops(w, x, y, z);
        }
        c.check(
            "sluice: one stays one when a claim or a block in the chute's place stops it being placed",
            ok,
            "hand/placed/dropped " + got);
        c.check("sluice: a piston can't push its chute away", SkyContent.sluice.getMobilityFlag() == 2, "");
    }

    /** Reclamation Bone Meal under a low ceiling and beside a claim. */
    private static void plants(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            w.setBlock(x + dx, y, z + dz, Blocks.grass);
            w.setBlock(x + dx, y + 2, z + dz, Blocks.stone);
        }
        ItemStack tall = new ItemStack(Blocks.double_plant), fern = new ItemStack(Blocks.tallgrass, 1, 1);
        boolean low = ItemReclamationBoneMeal.plant(w, p, x, y, z, tall, true, false, false) || count(w, x, y, z) > 0;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) w.setBlockToAir(x + dx, y + 2, z + dz);
        boolean high = ItemReclamationBoneMeal.plant(w, p, x, y, z, tall, true, false, false)
            && w.getBlock(x, y + 1, z) == Blocks.double_plant
            && w.getBlock(x, y + 2, z) == Blocks.double_plant;
        w.setBlock(x, y + 2, z, Blocks.air, 0, 2);
        w.setBlock(x, y + 1, z, Blocks.air, 0, 2);
        Claim claim = new Claim();
        MinecraftForge.EVENT_BUS.register(claim);
        try {
            ItemReclamationBoneMeal.plant(w, p, x, y, z, fern, true, false, false);
            ItemReclamationBoneMeal.plant(w, p, x, y, z, tall, false, false, false);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(claim);
        }
        int claimed = count(w, x, y, z);
        StringBuilder left = new StringBuilder();
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) if (!w.isAirBlock(x + dx, y + 1, z + dz)) left.append(" ")
                .append(
                    w.getBlock(x + dx, y + 1, z + dz)
                        .getUnlocalizedName())
                .append("@")
                .append(dx)
                .append(",")
                .append(dz);
        c.check(
            "Reclamation Bone Meal: no half sunflower under a low ceiling, a whole one with room, nothing in a claim",
            !low && high && claimed == 0,
            "low " + low + " high " + high + " claimed " + claimed + left);
        drops(w, x, y, z);
    }

    private static int count(WorldServer w, int x, int y, int z) {
        int n = 0;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (!w.isAirBlock(x + dx, y + 1, z + dz)) n++;
        return n;
    }

    /** A sluice and a Cobble Generator Frame on the last row of the loaded chunks, facing out. */
    private static void chunkEdge(WorldServer w, int x, int y, int z, Check c) {
        int cx = x >> 4, cz = z >> 4;
        w.theChunkProviderServer.loadChunk(cx, cz);
        x += 8;
        w.setBlock(x, y, z + 14, SkyContent.sluice, 0, 2);
        w.setBlock(x, y, z + 15, SkyContent.sluice, BlockSluice.FOOT, 2);
        TileSluice s = (TileSluice) w.getTileEntity(x, y, z + 14);
        s.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.STRING);
        s.fill(null, new FluidStack(FluidRegistry.WATER, TileSluice.WOOD_TANK), true);
        s.input = new ItemStack(Blocks.gravel, 2);
        if (SkyContent.cobbleGen != null) w.setBlock(x + 4, y, z + 15, SkyContent.cobbleGen, 0, 2);
        unload(w, cx, cz + 1);
        boolean away = !w.theChunkProviderServer.chunkExists(cx, cz + 1);
        for (int t = 0; t < 60; t++) s.updateEntity();
        if (SkyContent.cobbleGen != null) SkyContent.cobbleGen.updateTick(w, x + 4, y, z + 15, new Random(1));
        s.progress = 1;
        s.updateEntity();
        boolean waits = s.contents != null && !w.theChunkProviderServer.chunkExists(cx, cz + 1);
        w.theChunkProviderServer.loadChunk(cx, cz + 1);
        s.updateEntity();
        boolean done = s.contents == null;
        c.check(
            "chunk edge: a sluice and a Cobble Generator Frame don't load the next chunk, and nothing is washed into it",
            away && waits && done,
            "unloaded " + away + " waits " + waits + " done " + done);
        s.mesh = s.input = null;
        w.setBlockToAir(x, y, z + 14);
        w.setBlockToAir(x + 4, y, z + 15);
        drops(w, x, y, z + 14);
    }

    private static void unload(WorldServer w, int cx, int cz) {
        w.theChunkProviderServer.unloadChunksIfNotNearSpawn(cx, cz);
        w.theChunkProviderServer.unloadQueuedChunks();
    }

    /** Two frames three blocks apart share a row of lava; a corner mined on its own grows back. */
    private static void frame(WorldServer w, int x, int y, int z, Check c) {
        if (SkyContent.cobbleGen == null) return;
        for (int dx = -1; dx <= 4; dx++)
            for (int dz = -2; dz <= 2; dz++) w.setBlock(x + dx, y - 1, z + dz, Blocks.stone);
        for (int dz = -1; dz <= 1; dz++) w.setBlock(x + 2, y, z + dz, Blocks.lava, 0, 2);
        w.setBlock(x, y, z, SkyContent.cobbleGen, 0, 2);
        w.setBlock(x + 3, y, z, SkyContent.cobbleGen, 0, 2);
        BlockCobbleGen.regrow(w, x, y, z);
        BlockCobbleGen.regrow(w, x + 3, y, z);
        boolean lava = true, cobble = true;
        for (int dz = -1; dz <= 1; dz++) {
            lava &= w.getBlock(x + 2, y, z + dz)
                .getMaterial() == net.minecraft.block.material.Material.lava;
            cobble &= w.getBlock(x + 1, y, z + dz) == Blocks.cobblestone;
        }
        c.check("Cobble Generator Frame: leaves the next frame's lava alone", lava && cobble, lava + " " + cobble);
        w.setBlock(x + 1, y, z + 1, Blocks.air, 0, 2);
        Blocks.cobblestone.dropBlockAsItem(w, x + 1, y, z + 1, 0, 0);
        c.check(
            "Cobble Generator Frame: a corner mined on its own wakes it",
            w.isBlockTickScheduledThisTick(x, y, z, SkyContent.cobbleGen) || pending(w, x, y, z, SkyContent.cobbleGen),
            "");
        for (int dx = -1; dx <= 4; dx++) for (int dy = 0; dy >= -1; dy--)
            for (int dz = -2; dz <= 2; dz++) w.setBlock(x + dx, y + dy, z + dz, Blocks.air, 0, 2);
        drops(w, x, y, z);
    }

    private static boolean pending(WorldServer w, int x, int y, int z, Block b) {
        List<?> l = w.getPendingBlockUpdates(w.getChunkFromBlockCoords(x, z), false);
        if (l != null) for (Object o : l) if (o instanceof net.minecraft.world.NextTickListEntry e && e.xCoord == x
            && e.yCoord == y
            && e.zCoord == z
            && e.func_151351_a() == b) return true;
        return false;
    }

    private static void scoop(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        Block juice = SkyFluids.chorusJuice.getBlock();
        w.setBlock(x, y - 1, z, Blocks.stone);
        w.setBlock(x, y, z, juice, 0, 2);
        boolean there = w.getBlock(x, y, z) == juice;
        FillBucketEvent e = new FillBucketEvent(
            p,
            new ItemStack(Items.bucket),
            w,
            new MovingObjectPosition(x, y, z, 1, Vec3.createVectorHelper(x + 0.5, y + 1, z + 0.5)));
        MinecraftForge.EVENT_BUS.post(e);
        ItemStack want = SkyFluids.filledBucket(SkyFluids.chorusJuice);
        c.check(
            "an empty bucket picks a source of Chorus Juice up again",
            there && e.getResult() == Event.Result.ALLOW
                && e.result != null
                && e.result.isItemEqual(want)
                && w.isAirBlock(x, y, z),
            there + " " + e.getResult() + " " + e.result);
        w.setBlockToAir(x, y - 1, z);
    }

    private static int drops(WorldServer w, int x, int y, int z) {
        int n = 0;
        for (Object o : w.getEntitiesWithinAABB(
            EntityItem.class,
            AxisAlignedBB.getBoundingBox(x - 4, y - 4, z - 4, x + 6, y + 5, z + 6))) {
            EntityItem e = (EntityItem) o;
            if (e.isDead) continue;
            n += e.getEntityItem().stackSize;
            e.setDead();
        }
        return n;
    }
}
