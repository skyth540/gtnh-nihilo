package com.skyth.gtnhnihilo.endgame;

import java.lang.reflect.Method;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.skyth.gtnhnihilo.Check;
import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.world.PlanetStones;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.ReflectionHelper;
import gregtech.api.enums.GTValues;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/**
 * Headless checks for the dungeon beacons, called from SelfTest: recipes, every body's blocks, tiles and
 * boss, and in each body's own world a room built, refused a second time, its spawner making the right boss. On the
 * Moon the boss is also killed (its death animation run by hand) to see it fill the chest and drop its key, and the
 * spawner woken again.
 */
public final class DungeonSelfTest {

    private DungeonSelfTest() {}

    public static void run(Check c) {
        if (!Config.dungeonBeacons) return;
        if (DungeonBeacons.item == null) {
            c.check("dungeon: beacon registered (Galacticraft loaded)", false, "");
            return;
        }
        StringBuilder missing = new StringBuilder();
        for (DungeonBeacons.Spec s : DungeonBeacons.SPECS) if (!s.available()) missing.append(s.body)
            .append(' ');
        c.check(
            "dungeon: all 7 bodies resolve their bricks, spawner, chest and boss",
            missing.length() == 0,
            "missing: " + missing);
        recipes(c);
        tiles(c);
        wrongWorld(c);
        for (DungeonBeacons.Spec s : DungeonBeacons.available()) {
            Integer dim = PlanetStones.dimensionId(s.body);
            WorldServer w = dim == null ? null
                : MinecraftServer.getServer()
                    .worldServerForDimension(dim);
            if (w == null) {
                c.check("dungeon: " + s.body + " world loads", false, "dim " + dim);
                continue;
            }
            inWorld(s, w, c);
        }
    }

    private static void recipes(Check c) {
        StringBuilder bad = new StringBuilder();
        for (DungeonBeacons.Spec s : DungeonBeacons.available()) {
            boolean found = false;
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes())
                if (r.mOutputs != null && r.mOutputs.length > 0
                    && GTUtility.areStacksEqual(r.mOutputs[0], s.stack(1))
                    && r.mEUt == GTValues.VP[s.voltage()]) found = true;
            if (!found) bad.append(s.body)
                .append(' ');
        }
        c.check(
            "dungeon: Assembler makes every beacon at its body's voltage (Moon HV .. Pluto UV)",
            bad.length() == 0 && !DungeonBeacons.available()
                .isEmpty(),
            "missing: " + bad);
    }

    /** Each body's spawner and chest tiles are made, the chest is locked and of the key's tier. */
    private static void tiles(Check c) {
        StringBuilder got = new StringBuilder();
        boolean ok = true;
        for (DungeonBeacons.Spec s : DungeonBeacons.available()) {
            try {
                TileEntity sp = s.newSpawner();
                TileEntity ch = s.newChest();
                int tier = DungeonBeacons.tier(ch);
                boolean locked = ch.getClass()
                    .getField("locked")
                    .getBoolean(ch);
                Object bossClass = sp.getClass()
                    .getField("bossClass")
                    .get(sp);
                got.append(s.body)
                    .append(":T")
                    .append(tier)
                    .append(' ');
                if (tier != s.keyTier || !locked || bossClass != s.bossClass) ok = false;
            } catch (Throwable t) {
                ok = false;
                got.append(s.body)
                    .append(":")
                    .append(t)
                    .append(' ');
            }
        }
        c.check("dungeon: spawner boss and chest tier per body (T1 T2 T4..T8, locked)", ok, got.toString());
    }

    private static void wrongWorld(Check c) {
        WorldServer over = DimensionManager.getWorld(0);
        DungeonBeacons.Spec moon = DungeonBeacons.spec(0);
        if (over == null || !moon.available()) return;
        EntityPlayer p = FakePlayerFactory.get(over, new GameProfile(null, "[SkyDungeonTest]"));
        c.check(
            "dungeon: Moon beacon refused in the Overworld",
            DungeonBeacons.useQuiet(moon, p, over, 0, 64, 0, 5) == DungeonBeacons.Result.WRONG_WORLD,
            "");
    }

    /** Builds a room beside a test block far from the platform, checks it, refuses again, wakes the boss; cleans up. */
    private static void inWorld(DungeonBeacons.Spec s, WorldServer w, Check c) {
        String n = "dungeon: " + s.body + ": ";
        ChunkCoordinates spawn = w.getSpawnPoint();
        int bx = spawn.posX + 400, y = 80, bz = spawn.posZ + 400;
        clear(w, bx, y, bz);
        w.setBlock(bx, y, bz, Blocks.cobblestone);
        EntityPlayer p = FakePlayerFactory.get(w, new GameProfile(null, "[SkyDungeonTest]"));
        p.setPosition(bx - 2.5, y + 1, bz + 0.5);
        ItemStack beacon = s.stack(1);
        try {
            beacon.getItem()
                .onItemUse(beacon, p, w, bx, y, bz, 5, 1, 0.5f, 0.5f);
            DungeonBeacons.Room room = new DungeonBeacons.Room(bx + 1, y, bz, 1, 0);
            int sx = room.spawnerX(), sz = room.spawnerZ(), cx = room.chestX(), cz = room.chestZ();
            TileEntity sp = w.getTileEntity(sx, y, sz);
            TileEntity ch = w.getTileEntity(cx, y + 1, cz);
            int far = DungeonBeacons.OUTER - 1, half = DungeonBeacons.OUTER / 2, top = DungeonBeacons.OUTER_H - 1;
            boolean walls = w.getBlock(bx + 1, y, bz) == s.wall && w.getBlockMetadata(bx + 1, y, bz) == s.wallMeta
                && w.getBlock(room.x(far, half), y + top, room.z(far, half)) == s.wall
                && w.getBlock(room.x(0, -half), y + 5, room.z(0, -half)) == s.wall
                && w.getBlock(room.x(4, 4), y + top, room.z(4, 4)) == Blocks.glowstone
                && w.isAirBlock(bx + 1, y + 1, bz)
                && w.isAirBlock(bx + 1, y + 2, bz)
                && w.getBlock(bx + 1, y + 3, bz) == s.wall
                && w.isAirBlock(room.x(8, 3), y + 5, room.z(8, 3));
            c.check(
                n + "beacon builds a closed room of dungeon brick with a doorway, and is used up",
                beacon.stackSize == 0 && walls,
                "stack " + beacon.stackSize
                    + " brick "
                    + w.getBlock(bx + 1, y, bz)
                    + ":"
                    + w.getBlockMetadata(bx + 1, y, bz));
            c.check(
                n + "spawner in the floor with its room set, treasure chest of tier " + s.keyTier + " facing the door",
                sp != null && sp.getClass() == s.spawnerClass
                    && w.getBlock(sx, y, sz) == s.spawner
                    && DungeonBeacons.hasRoom(sp)
                    && s.chestClass.isInstance(ch)
                    && w.getBlock(cx, y + 1, cz) == s.chest
                    && w.getBlockMetadata(cx, y + 1, cz) == 4
                    && DungeonBeacons.tier(ch) == s.keyTier,
                "spawner " + sp + " chest " + ch);

            ItemStack again = s.stack(1);
            again.getItem()
                .onItemUse(again, p, w, bx, y, bz, 5, 1, 0.5f, 0.5f);
            c.check(
                n + "a second beacon on the same spot is refused and kept",
                again.stackSize == 1
                    && DungeonBeacons.useQuiet(s, p, w, bx, y, bz, 5) == DungeonBeacons.Result.NO_SPACE,
                "");
            w.setBlock(bx, y, bz + 40, Blocks.cobblestone);
            c.check(
                n + "a room within 100 blocks of a treasure chest is refused",
                DungeonBeacons.useQuiet(s, p, w, bx, y, bz + 40, 5) == DungeonBeacons.Result.CHEST_NEAR
                    && w.isAirBlock(bx + 1, y, bz + 40),
                "");
            w.setBlockToAir(bx, y, bz + 40);
            c.check(
                n + "a beacon on an unbeaten spawner does nothing",
                DungeonBeacons.useQuiet(s, p, w, sx, y, sz, 1) == DungeonBeacons.Result.NOT_BEATEN,
                "");

            // the spawner's own tick makes the boss (it enters the world when a player walks in)
            sp.updateEntity();
            Object boss = sp.getClass()
                .getField("boss")
                .get(sp);
            c.check(
                n + "spawner makes the " + s.bossClass.getSimpleName(),
                s.bossClass.isInstance(boss),
                String.valueOf(boss));
            if (s.meta == 0 && boss instanceof EntityLivingBase e) killBoss(s, w, sp, e, ch, n, c);

            if (boss instanceof EntityLivingBase e) reloaded(s, w, sp, n, c);

            DungeonBeacons.setDefeated(sp);
            IInventory inv = (IInventory) ch;
            if (s.meta != 0) inv.setInventorySlotContents(5, new ItemStack(Blocks.cobblestone));
            c.check(
                n + "waking the boss is refused while its chest has something in it",
                DungeonBeacons.useQuiet(s, p, w, sx, y, sz, 1) == DungeonBeacons.Result.CHEST_FULL
                    && DungeonBeacons.defeated(sp),
                "");
            for (int i = 0; i < inv.getSizeInventory(); i++) inv.setInventorySlotContents(i, null);
            ItemStack wake = s.stack(1);
            wake.getItem()
                .onItemUse(wake, p, w, sx, y, sz, 1, 0.5f, 1, 0.5f);
            c.check(
                n + "a beacon on a beaten boss's spawner wakes it again, and is used up",
                wake.stackSize == 0 && !DungeonBeacons.defeated(sp),
                "");
        } catch (Throwable t) {
            c.check(n + "room test ran", false, String.valueOf(t));
        } finally {
            clear(w, bx, y, bz);
        }
    }

    /** Spawns the Moon boss in its room and runs its death animation: chest filled with the schematic, key dropped. */
    private static void killBoss(DungeonBeacons.Spec s, WorldServer w, TileEntity sp, EntityLivingBase boss,
        TileEntity chest, String n, Check c) throws Exception {
        boss.setPosition(sp.xCoord + 0.5, sp.yCoord + 1, sp.zCoord + 0.5);
        w.spawnEntityInWorld(boss);
        Class<?> iboss = Class.forName("micdoodle8.mods.galacticraft.core.entities.IBoss");
        iboss
            .getMethod(
                "onBossSpawned",
                Class.forName("micdoodle8.mods.galacticraft.core.tile.TileEntityDungeonSpawner"))
            .invoke(boss, sp);
        Method death = ReflectionHelper
            .findMethod(EntityLivingBase.class, boss, new String[] { "onDeathUpdate", "func_70609_aI" });
        boss.setHealth(0);
        for (int i = 0; i < 260 && !boss.isDead; i++) death.invoke(boss);
        IInventory inv = (IInventory) chest;
        StringBuilder items = new StringBuilder();
        boolean schematic = false;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack st = inv.getStackInSlot(i);
            if (st == null) continue;
            String id = String.valueOf(GameRegistry.findUniqueIdentifierFor(st.getItem()));
            items.append(id)
                .append('@')
                .append(st.getItemDamage())
                .append(' ');
            if (id.toLowerCase()
                .contains("schematic")) schematic = true;
        }
        AxisAlignedBB around = AxisAlignedBB.getBoundingBox(
            sp.xCoord - 10,
            sp.yCoord - 2,
            sp.zCoord - 10,
            sp.xCoord + 11,
            sp.yCoord + 12,
            sp.zCoord + 11);
        boolean key = false;
        for (Object o : w.getEntitiesWithinAABB(EntityItem.class, around)) {
            ItemStack st = ((EntityItem) o).getEntityItem();
            if (String.valueOf(GameRegistry.findUniqueIdentifierFor(st.getItem()))
                .toLowerCase()
                .contains("key")) key = true;
        }
        c.check(
            n + "the boss dies, drops its key and fills the chest with a rocket schematic",
            boss.isDead && key && schematic && DungeonBeacons.defeated(sp),
            "dead " + boss.isDead + " key " + key + " chest: " + items);
    }

    /**
     * A boss loaded from a save doesn't know its spawner: it has to be told, or leaving the room loses it for good. And
     * a room it was lost from before that can still be woken.
     */
    private static void reloaded(DungeonBeacons.Spec s, WorldServer w, TileEntity sp, String n, Check c)
        throws Exception {
        java.lang.reflect.Field spawned = sp.getClass()
            .getField("spawned"),
            field = sp.getClass()
                .getField("boss");
        EntityLivingBase loaded = (EntityLivingBase) s.bossClass.getConstructor(net.minecraft.world.World.class)
            .newInstance(w);
        loaded.setPosition(sp.xCoord + 0.5, sp.yCoord + 1, sp.zCoord + 0.5);
        w.spawnEntityInWorld(loaded);
        field.set(sp, loaded);
        spawned.setBoolean(sp, true);
        boolean refused = DungeonBeacons.wake(s, sp) == DungeonBeacons.Result.NOT_BEATEN;
        loaded.ticksExisted = 1;
        net.minecraftforge.common.ForgeHooks.onLivingUpdate(loaded);
        loaded.setDead(); // what it does when the players leave
        c.check(
            n + "a boss loaded from a save comes back after the players leave the room",
            refused && !spawned.getBoolean(sp) && field.get(sp) == null,
            "refused " + refused + " spawned " + spawned.getBoolean(sp));
        w.removeEntity(loaded);
        w.loadedEntityList.remove(loaded);
        // lost before: out, but nowhere
        spawned.setBoolean(sp, true);
        field.set(sp, loaded);
        IInventory chest = null;
        for (Object o : w.loadedTileEntityList)
            if (s.chestKind.isInstance(o) && ((TileEntity) o).getDistanceFrom(sp.xCoord, sp.yCoord, sp.zCoord) < 400)
                chest = (IInventory) o;
        ItemStack[] kept = new ItemStack[chest.getSizeInventory()];
        for (int i = 0; i < kept.length; i++) {
            kept[i] = chest.getStackInSlot(i);
            chest.setInventorySlotContents(i, null);
        }
        c.check(
            n + "a spawner whose boss is gone for good can be woken",
            DungeonBeacons.wake(s, sp) == DungeonBeacons.Result.WOKEN && !spawned.getBoolean(sp),
            "");
        for (int i = 0; i < kept.length; i++) chest.setInventorySlotContents(i, kept[i]);
    }

    /** Clears a room's box beside the test block (tiles and drops included). */
    private static void clear(WorldServer w, int bx, int y, int bz) {
        int half = DungeonBeacons.OUTER / 2;
        for (int x = bx; x <= bx + DungeonBeacons.OUTER; x++)
            for (int z = bz - half; z <= bz + half; z++) for (int h = 0; h < DungeonBeacons.OUTER_H; h++)
                if (!w.isAirBlock(x, y + h, z)) w.setBlockToAir(x, y + h, z);
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
            bx - 2,
            y - 2,
            bz - half - 2,
            bx + DungeonBeacons.OUTER + 2,
            y + DungeonBeacons.OUTER_H + 2,
            bz + half + 2);
        List<?> left = w.getEntitiesWithinAABB(Entity.class, box);
        for (Object o : left) if (o instanceof EntityItem || o instanceof EntityXPOrb
            || o instanceof EntityLivingBase && !(o instanceof EntityPlayer)) ((Entity) o).setDead();
    }
}
