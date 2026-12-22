package com.skyth.gtnhnihilo;

import static com.skyth.gtnhnihilo.SelfTest.*;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.content.BlockCrushed;
import com.skyth.gtnhnihilo.content.ItemMesh;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.content.TileBarrel;
import com.skyth.gtnhnihilo.content.TileCrucible;
import com.skyth.gtnhnihilo.content.TileSluice;
import com.skyth.gtnhnihilo.recipe.BarrelRegistry;
import com.skyth.gtnhnihilo.recipe.CrucibleRegistry;
import com.skyth.gtnhnihilo.recipe.DropTable;
import com.skyth.gtnhnihilo.recipe.PebblingHandler;
import com.skyth.gtnhnihilo.recipe.ReclamationPool;
import com.skyth.gtnhnihilo.recipe.SieveRegistry;

/** Pebbling, sluices, barrels, crucibles and Reclamation Bone Meal, used the way a player uses them. */
final class BlockSelfTest {

    private BlockSelfTest() {}

    static void testPebbling(WorldServer w, EntityPlayer p, int x, int y, int z) {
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

    static void testSluice(WorldServer w, EntityPlayer p, int x, int y, int z) {
        w.setBlock(x, y, z, SkyContent.sluice, 0, 3); // wooden, low end +Z
        w.setBlock(x, y, z + 2, Blocks.chest); // past the chute
        TileSluice s = (TileSluice) w.getTileEntity(x, y, z);
        TileEntityChest chest = (TileEntityChest) w.getTileEntity(x, y, z + 2);
        // no mesh, no water: nothing happens
        hold(p, new ItemStack(Blocks.gravel, 64));
        s.onActivated(p, 1);
        for (int t = 0; t < TileSluice.WOOD_TICKS * 2; t++) s.updateEntity();
        check("sluice idle without mesh/water", s.input != null && s.input.stackSize == 64 && s.contents == null, "");
        check("wooden sluice refuses lava", s.fill(null, new FluidStack(FluidRegistry.LAVA, 1000), false) == 0, "");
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
        DropTable gravel = SieveRegistry.find(new ItemStack(Blocks.gravel), FluidRegistry.WATER);
        if (gravel != null) for (DropTable.Drop d : gravel.getDrops()) if (d.stack != null && d.stack.getDisplayName()
            .startsWith("Raw ")) rawPerBlock += d.chanceAt(ItemMesh.STRING);
        w.rand.setSeed(540L);
        for (int t = 0; t < TileSluice.WOOD_TICKS * 41 + 10; t++) s.updateEntity();
        // a Wooden Sluice throws its results off the end (a hopper catches them), even with a chest there
        List<ItemStack> all = new ArrayList<>();
        int inChest = 0;
        for (int i = 0; i < chest.getSizeInventory(); i++) if (chest.getStackInSlot(i) != null) inChest++;
        for (Object o : w.getEntitiesWithinAABB(
            EntityItem.class,
            AxisAlignedBB.getBoundingBox(x - 1, y - 2, z + 1, x + 2, y + 4, z + 4))) {
            ItemStack st = ((EntityItem) o).getEntityItem();
            for (int n = 0; n < st.stackSize; n++) all.add(st);
            ((EntityItem) o).setDead();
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
        int lava = b.fill(null, new FluidStack(FluidRegistry.LAVA, 4000), true);
        check("bronze sluice takes lava", lava == 4000, lava + " L");
        ItemStack crushedRack = new ItemStack(SkyContent.crushed, 1, BlockCrushed.NETHERRACK);
        check("bronze sluice takes hopper input", b.canInsertItem(0, crushedRack, 1), "");
        check(
            "plain netherrack is not sluiced (crushed only)",
            !b.canInsertItem(0, new ItemStack(Blocks.netherrack), 1),
            "");
        check("wooden sluice refuses hoppers", !s.canInsertItem(0, new ItemStack(Blocks.gravel), 1), "");
        // expected drops at the Flint Mesh; the check wants at least a third of that
        float perRack = 0;
        DropTable rackPool = SieveRegistry.find(crushedRack, FluidRegistry.LAVA);
        if (rackPool != null) for (DropTable.Drop d : rackPool.getDrops()) perRack += d.chanceAt(ItemMesh.FLINT);
        // 3 stacks: ~0.12 drops a block is too few to count on from one stack
        List<ItemStack> nether = new ArrayList<>();
        for (int batch = 0; batch < 3; batch++) {
            ItemStack in = crushedRack.copy();
            in.stackSize = 64;
            b.setInventorySlotContents(0, in);
            b.fill(null, new FluidStack(FluidRegistry.LAVA, 8000), true);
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
        rain.fill(null, new FluidStack(FluidRegistry.WATER, 1000), true);
        for (int t = 0; t < 25; t++) fed.updateEntity();
        check(
            "sluice draws water from a barrel beside it",
            fed.tank.getFluidAmount() == 1000 && rain.tank.getFluidAmount() == 0,
            fed.tank.getFluidAmount() + " L in sluice, " + rain.tank.getFluidAmount() + " L left in barrel");
    }

    /** 1000 working Bronze Sluices: their server tick must stay well under a millisecond each. */
    static void testThousandSluices(WorldServer w, int x, int y, int z) {
        List<TileSluice> all = new ArrayList<>();
        for (int i = 0; i < 1000; i++) {
            int sx = x + (i % 40) * 2, sz = z + (i / 40) * 3;
            w.getChunkProvider()
                .loadChunk(sx >> 4, sz >> 4);
            w.setBlock(sx, y, sz, SkyContent.sluice, 1, 2);
            TileSluice s = (TileSluice) w.getTileEntity(sx, y, sz);
            s.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.FLINT);
            s.fill(null, new FluidStack(FluidRegistry.WATER, 16000), true);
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

    static void testBarrel(WorldServer w, EntityPlayer p, int x, int y, int z) {
        w.setBlock(x, y, z, SkyContent.barrel, 0, 3);
        TileBarrel b = (TileBarrel) w.getTileEntity(x, y, z);
        // compost
        hold(p, new ItemStack(Blocks.leaves, 8));
        for (int i = 0; i < 8; i++) b.onActivated(p, 1);
        check("barrel compost full after 8 leaves", b.compost >= 1f, "compost=" + b.compost);
        for (int t = 0; t < BarrelRegistry.COMPOST_TICKS + 100; t++) b.updateEntity();
        check(
            "compost -> dirt",
            b.output != null && b.output.getItem() == Item.getItemFromBlock(Blocks.dirt),
            String.valueOf(b.output));
        hold(p, null);
        b.onActivated(p, 1);
        check("take dirt by hand", b.output == null && p.inventory.hasItem(Item.getItemFromBlock(Blocks.dirt)), "");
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
            b.output != null && b.output.getItem() == Item.getItemFromBlock(Blocks.clay)
                && b.tank.getFluidAmount() == 750,
            b.output + ", " + b.tank.getFluidAmount() + " L left");
        b.decrStackSize(1, 1); // hopper pulls it
        hold(p, new ItemStack(Items.bucket));
        b.onActivated(p, 1);
        check("cannot fill bucket from 750 L", b.tank.getFluidAmount() == 750, "");
        check("wooden barrel refuses lava", b.fill(null, new FluidStack(FluidRegistry.LAVA, 1000), false) == 0, "");
    }

    static void testStoneBarrel(WorldServer w, EntityPlayer p, int x, int y, int z) {
        w.setBlock(x, y, z, SkyContent.barrel, 1, 3);
        TileBarrel b = (TileBarrel) w.getTileEntity(x, y, z);
        b.fill(null, new FluidStack(FluidRegistry.LAVA, 1000), true);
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
            b.output != null && b.output.getItem() == Item.getItemFromBlock(Blocks.netherrack)
                && b.output.stackSize == 1,
            String.valueOf(b.output));
    }

    static void testCrucibles(WorldServer w, EntityPlayer p, int x, int y, int z) {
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
        ArrayList<ItemStack> burntDrops = w.getBlock(x + 1, y - 1, z)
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
        int lavaHeat = CrucibleRegistry.heat(w, x + 4, y - 1, z);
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

    static void testReclamation(WorldServer w, EntityPlayer p, int x, int y, int z) {
        // a 5x5 of grass: like bone meal every plant is placed in the world, and the grass stays grass
        String grass = reclamationField(w, p, x, y, z, Blocks.grass, 200);
        check(
            "reclamation bone meal x200 on grass: every plant placed on the grass, nothing dropped, no ground changed",
            grass.startsWith("ok"),
            grass);
        // sand, stone: the plant that grows only there is put on the block, and stays
        {
            List<String> bad = new ArrayList<>();
            int grown = 0;
            for (ReclamationPool.SoilPool sp : ReclamationPool.soilPools()) {
                for (int i = 0; i < 40; i++) {
                    w.setBlock(x, y, z, sp.soils.get(0), 0, 2);
                    w.setBlockToAir(x, y + 1, z);
                    w.setBlockToAir(x, y + 2, z);
                    ItemStack meal = new ItemStack(SkyContent.reclamationBoneMeal, 1);
                    meal.getItem()
                        .onItemUse(meal, p, w, x, y, z, 1, 0.5f, 1f, 0.5f);
                    Block above = w.getBlock(x, y + 1, z);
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
        WorldServer nether = MinecraftServer.getServer()
            .worldServerForDimension(-1);
        if (!ReclamationPool.netherEntries()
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

    private static String reclamationField(WorldServer w, EntityPlayer p, int x, int y, int z, Block ground, int uses) {
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            w.setBlock(x + dx, y, z + dz, ground);
            for (int dy = 1; dy <= 3; dy++) w.setBlockToAir(x + dx, y + dy, z + dz);
        }
        List<ItemStack> all = new ArrayList<>();
        List<String> placed = new ArrayList<>();
        int changed = 0;
        World old = p.worldObj;
        p.worldObj = w;
        for (int i = 0; i < uses; i++) {
            ItemStack rbm = new ItemStack(SkyContent.reclamationBoneMeal, 1);
            rbm.getItem()
                .onItemUse(rbm, p, w, x, y, z, 1, 0.5f, 1f, 0.5f);
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                if (w.getBlock(x + dx, y, z + dz) != ground) changed++;
                Block b = w.getBlock(x + dx, y + 1, z + dz);
                if (b.getMaterial() == Material.air) continue;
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
}
