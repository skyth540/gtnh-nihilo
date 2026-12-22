package com.skyth.gtnhnihilo.world;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Dying in the void of a void world leaves your things at spawn, not in the void: the body (which OpenBlocks builds
 * its grave at) and the dropped items move to the dimension's spawn before anyone else sees the drops. A sapling,
 * flower or crop on the spawn block stays; the grave goes on top of it. Once the tree has grown, the grave goes in the
 * nearest free spot beside the trunk (OpenBlocks' own search, which never replaces blocks here).
 * <p>
 * Dying in the void again and again (to make Viscera) would leave a pile of graves holding a head and some meat each.
 * Instead, a void death with a grave of yours already near spawn puts its things into that grave.
 */
public class VoidGraves {

    private static final String GRAVE = "openblocks.common.tileentity.TileEntityGrave";
    /** How far from the grave spot an older grave of the same player still counts. */
    private static final int MERGE_RANGE = 8;
    private static final int SLOT_LIMIT = 64;

    /**
     * The last void death: who, when and where the things go. The drop events follow in the same tick; an entry left
     * behind (keepInventory: no drop event) is told apart by its time.
     */
    private UUID who;
    private long diedAt;
    private ChunkCoordinates spot;

    /**
     * Moves the body to spawn before anything drops, so drops that other mods spawn straight into the world (GT++'s
     * Raw Human Meat) land there too. LOWEST: by then nothing else can cancel the death.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDeath(LivingDeathEvent e) {
        if (!(e.entityLiving instanceof EntityPlayer p)) return;
        World w = p.worldObj;
        // below the world only: /kill also uses the void's damage source
        if (w.isRemote || p.posY >= 0 || !VoidWorlds.isVoid(w)) return;
        spot = graveSpot(w);
        who = p.getUniqueID();
        diedAt = w.getTotalWorldTime();
        // over nothing (spawn of a bare dimension): something for loose items to land on
        if (w.isAirBlock(spot.posX, spot.posY - 1, spot.posZ))
            w.setBlock(spot.posX, spot.posY - 1, spot.posZ, Blocks.cobblestone);
        p.setPosition(spot.posX + 0.5, spot.posY, spot.posZ + 0.5);
        p.motionX = p.motionY = p.motionZ = 0;
    }

    private boolean diedInVoid(EntityPlayer p) {
        return p.getUniqueID()
            .equals(who) && diedAt == p.worldObj.getTotalWorldTime();
    }

    /** Before other mods see the drops: all of them to the grave spot. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onDrops(PlayerDropsEvent e) {
        if (!diedInVoid(e.entityPlayer)) return;
        World w = e.entityPlayer.worldObj;
        double x = spot.posX + 0.5, y = spot.posY + 0.5, z = spot.posZ + 0.5;
        // drops other mods already put in the world this tick (the meat): into the grave with the rest
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x, y, z, x, y, z)
            .expand(2.5, 2.5, 2.5);
        for (Object o : w.getEntitiesWithinAABB(EntityItem.class, box)) {
            EntityItem loose = (EntityItem) o;
            if (loose.isDead || loose.age > 0 || e.drops.contains(loose)) continue;
            loose.setDead();
            e.drops.add(
                new EntityItem(
                    w,
                    x,
                    y,
                    z,
                    loose.getEntityItem()
                        .copy()));
        }
        for (EntityItem it : e.drops) {
            it.setPosition(x, y, z);
            it.motionX = it.motionY = it.motionZ = 0;
        }
    }

    /**
     * A grave of yours is already there: add to it. After soulbound items were taken out (Ender IO, HIGHEST) and
     * baubles added (NORMAL, registered earlier), before OpenBlocks (LOW), which makes no grave for an empty list.
     */
    @SubscribeEvent(priority = EventPriority.NORMAL)
    public void mergeDrops(PlayerDropsEvent e) {
        if (e.drops.isEmpty() || !diedInVoid(e.entityPlayer)) return;
        TileEntity grave = ownGrave(e.entityPlayer.worldObj, spot, e.entityPlayer.getCommandSenderName());
        if (grave == null) return;
        List<ItemStack> add = new ArrayList<>();
        for (EntityItem it : e.drops) add.add(it.getEntityItem());
        if (addToGrave(grave, add)) e.drops.clear();
    }

    /** The nearest OpenBlocks grave of this player near the grave spot, or null. */
    public static TileEntity ownGrave(World w, ChunkCoordinates at, String player) {
        TileEntity best = null;
        double bestD = MERGE_RANGE * MERGE_RANGE;
        for (int cx = (at.posX - MERGE_RANGE) >> 4; cx <= (at.posX + MERGE_RANGE) >> 4; cx++)
            for (int cz = (at.posZ - MERGE_RANGE) >> 4; cz <= (at.posZ + MERGE_RANGE) >> 4; cz++)
                for (Object o : w.getChunkFromChunkCoords(cx, cz).chunkTileEntityMap.values()) {
                    TileEntity t = (TileEntity) o;
                    if (t.isInvalid() || !GRAVE.equals(
                        t.getClass()
                            .getName()))
                        continue;
                    double d = t.getDistanceFrom(at.posX + 0.5, at.posY + 0.5, at.posZ + 0.5);
                    if (d > bestD || !player.equals(call(t, "getUsername"))) continue;
                    best = t;
                    bestD = d;
                }
        return best;
    }

    /** Adds the stacks to a grave. False if the grave could not take them (it is unchanged then). */
    public static boolean addToGrave(TileEntity grave, List<ItemStack> add) {
        if (!(call(grave, "getInventory") instanceof IInventory old)) return false;
        try {
            grave.getClass()
                .getMethod("setLoot", IInventory.class)
                .invoke(grave, merge(old, add));
        } catch (ReflectiveOperationException ex) {
            return false;
        }
        call(grave, "sync");
        grave.markDirty();
        return true;
    }

    /**
     * The old inventory with the stacks added: onto matching stacks first, the rest in new slots. The old slots keep
     * their places, so OpenBlocks still puts armour back on.
     */
    static IInventory merge(IInventory old, List<ItemStack> add) {
        List<ItemStack> slots = new ArrayList<>();
        for (int i = 0; i < old.getSizeInventory(); i++) slots.add(ItemStack.copyItemStack(old.getStackInSlot(i)));
        for (ItemStack in : add) {
            ItemStack left = in.copy();
            int max = Math.min(SLOT_LIMIT, left.getMaxStackSize());
            for (ItemStack s : slots) {
                if (s == null || s.stackSize >= max
                    || !s.isItemEqual(left)
                    || !ItemStack.areItemStackTagsEqual(s, left)) continue;
                int move = Math.min(left.stackSize, max - s.stackSize);
                s.stackSize += move;
                left.stackSize -= move;
            }
            // an inventory slot cuts a bigger stack down to its limit, so split it here
            while (left.stackSize > 0) slots.add(left.splitStack(Math.min(left.stackSize, SLOT_LIMIT)));
        }
        InventoryBasic merged = new InventoryBasic("grave", false, slots.size());
        for (int i = 0; i < slots.size(); i++) merged.setInventorySlotContents(i, slots.get(i));
        return merged;
    }

    private static Object call(Object o, String method) {
        try {
            return o.getClass()
                .getMethod(method)
                .invoke(o);
        } catch (ReflectiveOperationException ex) {
            return null;
        }
    }

    /**
     * Where a void death's grave goes: on the spawn block, above whatever small plant sits there. On a planet with a
     * landing platform, on the platform.
     */
    public static ChunkCoordinates graveSpot(World w) {
        ChunkCoordinates s = LandingPlatforms.ensure(w);
        if (s == null) s = w.getSpawnPoint();
        int x = s.posX, z = s.posZ, top = w.getHeight() - 2;
        int start = Math.max(1, Math.min(s.posY, top)), y = start;
        // spawn point above the ground (or above the tree): down through air, plants and trunk onto the ground
        for (int i = 0; i < 16 && y > 1 && !ground(w, x, y - 1, z); i++) y--;
        if (!ground(w, x, y - 1, z)) y = start; // nothing under spawn: leave it
        // up through the ground, stopping at the tree: OpenBlocks finds a free spot beside its trunk
        while (y < top && ground(w, x, y, z)) y++;
        // over a sapling, flower or crop: on top of it
        while (y < top && !w.isAirBlock(x, y, z)
            && !full(w, x, y, z)
            && !w.getBlock(x, y, z)
                .isReplaceable(w, x, y, z))
            y++;
        return new ChunkCoordinates(x, y, z);
    }

    private static boolean ground(World w, int x, int y, int z) {
        return full(w, x, y, z) && !w.getBlock(x, y, z)
            .isWood(w, x, y, z);
    }

    private static boolean full(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        return b.getMaterial()
            .isSolid() && b.isOpaqueCube();
    }
}
