package com.skyth.gtnhnihilo;

import static com.skyth.gtnhnihilo.SelfTest.*;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.WorldServer;

import com.skyth.gtnhnihilo.world.VoidGraves;
import com.skyth.gtnhnihilo.world.VoidRescue;

/** Void rescue, arrival platforms and void death graves. */
final class VoidWorldSelfTest {

    private VoidWorldSelfTest() {}

    static void testVoidRescue(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
        w.setBlock(x, y, z, Blocks.stone);
        p.setPosition(x + 0.5, y + 1, z + 0.5);
        p.onGround = true;
        VoidRescue.remember(p);
        p.setPosition(x + 0.5, -20, z + 0.5);
        p.fallDistance = 80;
        setFood(p, 0);
        VoidRescue.rescue(p);
        int food = p.getFoodStats()
            .getFoodLevel();
        check("void rescue at 0 hunger gives half a bar back", food == 10, food + " hunger");
        EnumDifficulty was = w.difficultySetting;
        w.difficultySetting = EnumDifficulty.HARD;
        boolean hard = VoidRescue.rescues(w);
        w.difficultySetting = EnumDifficulty.PEACEFUL;
        boolean peaceful = VoidRescue.rescues(w);
        w.difficultySetting = was;
        check("void rescue on Peaceful only (Hard: the void kills as usual)", !hard && peaceful, hard + " " + peaceful);
        setFood(p, 4);
        VoidRescue.respawnFood(p);
        int fed = p.getFoodStats()
            .getFoodLevel();
        setFood(p, 18);
        VoidRescue.respawnFood(p);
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
        VoidRescue.arrivalPlatform(p);
        check(
            "arrival platform under a player over the void",
            w.getBlock(x + 10, y + 19, z) == Blocks.cobblestone
                && w.getBlock(x + 12, y + 19, z + 2) == Blocks.cobblestone,
            String.valueOf(w.getBlock(x + 10, y + 19, z)));
        p.setPosition(x + 0.5, y + 1, z + 0.5);
        VoidRescue.arrivalPlatform(p);
        check("no platform where there is ground", w.isAirBlock(x + 2, y, z + 2), "");
        p.setPosition(5000, 102, 5000);
        testVoidGraves(w, x + 30, y, z);
    }

    /** FoodStats.setFoodLevel is client-only; addStats works on the server. */
    private static void setFood(EntityPlayer p, int food) {
        p.getFoodStats()
            .addStats(
                food - p.getFoodStats()
                    .getFoodLevel(),
                0f);
    }

    /** A void death's grave goes to spawn: on the spawn block, on top of a sapling there, beside a grown tree. */
    static void testVoidGraves(WorldServer w, int x, int y, int z) {
        ChunkCoordinates was = w.getSpawnPoint();
        w.setBlock(x, y, z, Blocks.dirt);
        w.setBlockToAir(x, y + 1, z);
        w.setSpawnLocation(x, y + 3, z);
        ChunkCoordinates bare = VoidGraves.graveSpot(w);
        w.setBlock(x, y + 1, z, Blocks.sapling);
        ChunkCoordinates sap = VoidGraves.graveSpot(w);
        boolean kept = w.getBlock(x, y + 1, z) == Blocks.sapling;
        w.setBlock(x, y + 1, z, Blocks.log);
        w.setBlock(x, y + 2, z, Blocks.log);
        ChunkCoordinates tree = VoidGraves.graveSpot(w);
        w.setSpawnLocation(was.posX, was.posY, was.posZ);
        for (int dy = 0; dy <= 2; dy++) w.setBlockToAir(x, y + dy, z);
        check(
            "void death grave: on the spawn block, on a sapling, beside a tree",
            bare.posY == y + 1 && sap.posY == y + 2 && kept && tree.posY == y + 1 && bare.posX == x && bare.posZ == z,
            bare.posY - y + " " + (sap.posY - y) + " " + kept + " " + (tree.posY - y));
        testGraveMerge(w, x + 4, y, z);
    }

    /** A second void death adds its head and meat to the grave already at spawn: one grave, stacks merged. */
    static void testGraveMerge(WorldServer w, int x, int y, int z) {
        Block grave = (Block) Block.blockRegistry.getObject("OpenBlocks:grave");
        if (grave == null || grave == Blocks.air) {
            check("void death grave merge (no OpenBlocks)", true, "");
            return;
        }
        w.setBlock(x, y, z, Blocks.dirt);
        w.setBlock(x, y + 1, z, grave);
        TileEntity t = w.getTileEntity(x, y + 1, z);
        String who = "SkyTester";
        boolean found = false, absent = false;
        int heads = -1, slots = -1;
        try {
            t.getClass()
                .getMethod("setUsername", String.class)
                .invoke(t, who);
            ItemStack head = new ItemStack(Items.skull, 1, 3);
            List<ItemStack> first = new ArrayList<>();
            first.add(head.copy());
            first.add(new ItemStack(Items.rotten_flesh, 3));
            VoidGraves.addToGrave(t, first);
            ChunkCoordinates at = new ChunkCoordinates(x + 2, y + 1, z);
            found = VoidGraves.ownGrave(w, at, who) == t;
            absent = VoidGraves.ownGrave(w, at, "Someone") == null;
            List<ItemStack> second = new ArrayList<>();
            second.add(head.copy());
            second.add(new ItemStack(Items.rotten_flesh, 2));
            VoidGraves.addToGrave(t, second);
            IInventory inv = (IInventory) t.getClass()
                .getMethod("getInventory")
                .invoke(t);
            slots = 0;
            heads = 0;
            int flesh = 0;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s == null) continue;
                slots++;
                if (s.getItem() == Items.skull) heads += s.stackSize;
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
}
