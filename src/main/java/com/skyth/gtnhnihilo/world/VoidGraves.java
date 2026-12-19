package com.skyth.gtnhnihilo.world;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;

import com.skyth.gtnhnihilo.Config;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Dying in the void of a void world leaves your things at spawn, not in the void: the death spot (which OpenBlocks
 * builds its grave at) and the dropped items move to the dimension's spawn before anyone else sees the drops. A
 * sapling,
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
    /**
     * Players whose void death moved them to spawn, with the world time of that death; only a drop event in the same
     * tick counts, so an entry left behind (keepInventory: no drop event) never moves a later death's drops.
     */
    private static final java.util.Map<java.util.UUID, Long> movedToSpawn = new java.util.HashMap<>();

    /**
     * Move the body to spawn before anything drops, so drops that other mods spawn straight into the world (GT++'s
     * Raw Human Meat) land there too, not in the void.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onDeath(LivingDeathEvent e) {
        if (!(e.entityLiving instanceof EntityPlayer)) return;
        EntityPlayer p = (EntityPlayer) e.entityLiving;
        if (!voidDeath(p)) return;
        ChunkCoordinates to = graveSpot(p.worldObj);
        p.setPosition(to.posX + 0.5, to.posY, to.posZ + 0.5);
        p.motionX = p.motionY = p.motionZ = 0;
        movedToSpawn.put(p.getUniqueID(), p.worldObj.getTotalWorldTime());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onDrops(PlayerDropsEvent e) {
        EntityPlayer p = e.entityPlayer;
        World w = p.worldObj;
        if (w.isRemote) return;
        Long diedAt = movedToSpawn.remove(p.getUniqueID());
        if (!VoidWorlds.isVoid(w)) return;
        boolean moved = diedAt != null && diedAt == w.getTotalWorldTime();
        if (!moved && !voidDeath(p)) return;
        ChunkCoordinates to = graveSpot(w);
        p.setPosition(to.posX + 0.5, to.posY, to.posZ + 0.5);
        // drops other mods already put in the world this tick (the meat): into the grave with the rest
        AxisAlignedBB box = AxisAlignedBB
            .getBoundingBox(to.posX - 2, to.posY - 2, to.posZ - 2, to.posX + 3, to.posY + 4, to.posZ + 3);
        for (Object o : w.getEntitiesWithinAABB(EntityItem.class, box)) {
            EntityItem loose = (EntityItem) o;
            if (loose.isDead || loose.age > 0 || e.drops.contains(loose) || loose.getEntityItem() == null) continue;
            loose.setDead();
            e.drops.add(
                new EntityItem(
                    w,
                    to.posX + 0.5,
                    to.posY + 0.5,
                    to.posZ + 0.5,
                    loose.getEntityItem()
                        .copy()));
        }
        for (EntityItem it : e.drops) {
            it.setPosition(to.posX + 0.5, to.posY + 0.5, to.posZ + 0.5);
            it.motionX = it.motionY = it.motionZ = 0;
        }
        // a grave of yours is already there: add to it, and OpenBlocks makes no new one for an empty drop list
        TileEntity grave = ownGrave(w, to, p.getCommandSenderName());
        if (grave == null || e.drops.isEmpty()) return;
        List<ItemStack> add = new ArrayList<>();
        for (EntityItem it : e.drops) if (it.getEntityItem() != null) add.add(it.getEntityItem());
        if (addToGrave(grave, add)) e.drops.clear();
    }

    /** Below the world only: /kill also uses the void's damage source. */
    private static boolean voidDeath(EntityPlayer p) {
        return !p.worldObj.isRemote && p.posY < 0 && VoidWorlds.isVoid(p.worldObj);
    }

    /** The nearest OpenBlocks grave of this player near the grave spot, or null. */
    public static TileEntity ownGrave(World w, ChunkCoordinates at, String player) {
        TileEntity best = null;
        double bestD = Double.MAX_VALUE;
        for (int cx = (at.posX - MERGE_RANGE) >> 4; cx <= (at.posX + MERGE_RANGE) >> 4; cx++)
            for (int cz = (at.posZ - MERGE_RANGE) >> 4; cz <= (at.posZ + MERGE_RANGE) >> 4; cz++) {
                if (!w.getChunkProvider()
                    .chunkExists(cx, cz)) continue;
                for (Object o : w.getChunkFromChunkCoords(cx, cz).chunkTileEntityMap.values()) {
                    TileEntity t = (TileEntity) o;
                    if (t.isInvalid() || !GRAVE.equals(
                        t.getClass()
                            .getName()))
                        continue;
                    double d = t.getDistanceFrom(at.posX + 0.5, at.posY + 0.5, at.posZ + 0.5);
                    if (d > MERGE_RANGE * MERGE_RANGE || d >= bestD) continue;
                    if (!player.equals(call(t, "getUsername"))) continue;
                    best = t;
                    bestD = d;
                }
            }
        return best;
    }

    /**
     * Adds the stacks to a grave: onto matching stacks first, the rest in new slots. The old slots keep their places,
     * so OpenBlocks still puts armour back on.
     */
    public static boolean addToGrave(TileEntity grave, List<ItemStack> add) {
        Object inv = call(grave, "getInventory");
        if (!(inv instanceof IInventory)) return false;
        IInventory old = (IInventory) inv;
        List<ItemStack> slots = new ArrayList<>();
        for (int i = 0; i < old.getSizeInventory(); i++) {
            ItemStack s = old.getStackInSlot(i);
            slots.add(s == null ? null : s.copy());
        }
        for (ItemStack in : add) {
            ItemStack left = in.copy();
            for (ItemStack s : slots) {
                if (left.stackSize <= 0) break;
                if (s == null || !s.isItemEqual(left)
                    || !ItemStack.areItemStackTagsEqual(s, left)
                    || s.stackSize >= s.getMaxStackSize()) continue;
                int move = Math.min(left.stackSize, s.getMaxStackSize() - s.stackSize);
                s.stackSize += move;
                left.stackSize -= move;
            }
            if (left.stackSize > 0) slots.add(left);
        }
        InventoryBasic merged = new InventoryBasic("grave", false, slots.size());
        for (int i = 0; i < slots.size(); i++) merged.setInventorySlotContents(i, slots.get(i));
        try {
            grave.getClass()
                .getMethod("setLoot", IInventory.class)
                .invoke(grave, merged);
        } catch (ReflectiveOperationException ex) {
            return false;
        }
        call(grave, "sync");
        grave.markDirty();
        return true;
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
        ChunkCoordinates s = null;
        if (w.provider.dimensionId != 0 && Config.landingPlatform) s = LandingPlatforms.ensure(w);
        if (s == null) s = w.getSpawnPoint();
        int x = s.posX, z = s.posZ, top = w.getHeight() - 2;
        int y = Math.max(1, Math.min(s.posY, top));
        // spawn point above the ground (or above the tree): down through air, plants and trunk onto the ground
        for (int i = 0; i < 16 && y > 1 && !ground(w, x, y - 1, z); i++) y--;
        if (!ground(w, x, y - 1, z)) y = Math.max(1, Math.min(s.posY, top)); // nothing under spawn: leave it
        // up through the ground, stopping at the tree: OpenBlocks finds a free spot beside its trunk
        while (y < top && !w.isAirBlock(x, y, z)
            && full(w, x, y, z)
            && !w.getBlock(x, y, z)
                .isWood(w, x, y, z))
            y++;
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
