package com.skyth.gtnhnihilo.world;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.skyth.gtnhnihilo.Config;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Void rescue and arrival platforms.
 * <ul>
 * <li>Every half second on solid ground, a player's spot is remembered per dimension. Falling below the world in a void
 * dimension puts them back there (or at their bed / the dimension's spawn) with everything they carry.</li>
 * <li>Arriving in a void dimension by portal over nothing builds a small cobblestone platform under their feet.</li>
 * </ul>
 */
public class VoidRescue {

    private static final String TAG = "GTNHNihiloSafe";
    /** Below this height a falling player is rescued (void damage starts at -64). */
    private static final double RESCUE_Y = -8;
    /** Hunger points a rescued player with an empty bar, or anyone after a death, comes back with (20 = full). */
    private static final int HALF_BAR = 10;

    /** Players who just changed dimension: ticks left before their footing is checked. */
    private final Map<UUID, Integer> arrivals = new HashMap<>();
    /** Players who died and came back this tick. */
    private final Set<UUID> respawned = new HashSet<>();

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof EntityPlayerMP p) || p.getHealth() <= 0) return;
        UUID id = p.getUniqueID();
        boolean justRespawned = respawned.remove(id); // cleared in any world, so it can't go stale
        if (!VoidWorlds.isVoid(p.worldObj)) return;
        if (justRespawned) respawnFood(p); // a tick after respawn, after Hunger Overhaul's own
        Integer wait = arrivals.remove(id);
        if (wait != null) {
            if (wait > 0) arrivals.put(id, wait - 1);
            else arrivalPlatform(p);
        }
        if (p.posY < RESCUE_Y && rescues(p.worldObj)) rescue(p);
        else if (p.ticksExisted % 10 == 0) remember(p);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        // leaving the End through its exit portal is a respawn too, but not a death: the connection still holds the old
        // body here
        if (e.player instanceof EntityPlayerMP p && !p.playerNetServerHandler.playerEntity.playerConqueredTheEnd)
            respawned.add(p.getUniqueID());
    }

    @SubscribeEvent
    public void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        arrivals.put(e.player.getUniqueID(), 2);
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        arrivals.remove(e.player.getUniqueID());
        respawned.remove(e.player.getUniqueID());
    }

    /**
     * After a death in a void world you come back with exactly half a hunger bar, whatever the difficulty, so dying is
     * never a free meal.
     */
    public static void respawnFood(EntityPlayer p) {
        p.getFoodStats()
            .addStats(
                HALF_BAR - p.getFoodStats()
                    .getFoodLevel(),
                0f);
    }

    /** Stores the block the player stands on if it is solid. */
    public static void remember(EntityPlayer p) {
        if (!p.onGround || p.isRiding()) return;
        int x = MathHelper.floor_double(p.posX), y = footing(p), z = MathHelper.floor_double(p.posZ);
        if (solid(p.worldObj, x, y, z)) setSafe(p, x, y + 1, z);
    }

    /** Puts a player who fell out of the world back on solid ground with their inventory. */
    public static void rescue(EntityPlayerMP p) {
        World w = p.worldObj;
        ChunkCoordinates to = safe(p);
        if (to == null && p.dimension == 0) {
            ChunkCoordinates bed = p.getBedLocation(0);
            if (bed != null) to = EntityPlayer.verifyRespawnCoordinates(w, bed, p.isSpawnForced(0));
        }
        if (to == null) {
            to = LandingPlatforms.ensure(w);
            to = standable(w, to == null ? w.getSpawnPoint() : to);
        }
        if (p.isRiding()) p.mountEntity(null);
        p.motionX = p.motionY = p.motionZ = 0;
        put(p, to);
        // starving: the fall shakes you back to half a bar (Peaceful refills hunger anyway; matters with rescue on
        // other difficulties)
        if (p.getFoodStats()
            .getFoodLevel() <= 0)
            p.getFoodStats()
                .addStats(HALF_BAR, 0.1f);
        p.addChatMessage(new ChatComponentTranslation("gtnhnihilo.void_rescue"));
    }

    /** Whether the void spits players back out in this world: on Peaceful only, unless configured otherwise. */
    public static boolean rescues(World w) {
        return !Config.voidRescuePeacefulOnly || w.difficultySetting == EnumDifficulty.PEACEFUL;
    }

    /**
     * A 5x5 cobblestone platform under a player standing over nothing. Not for players riding something (a rocket
     * lander: {@link LandingPlatforms} steers it) or above the build height. On a planet with a landing platform the
     * player is put on that instead.
     */
    public static void arrivalPlatform(EntityPlayerMP p) {
        World w = p.worldObj;
        int x = MathHelper.floor_double(p.posX), y = footing(p), z = MathHelper.floor_double(p.posZ);
        if (y < 1 || y >= w.getHeight() - 1 || p.isRiding()) return;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
            for (int dy = 0; dy >= -2; dy--) if (!open(w, x + dx, y + dy, z + dz)) return; // something to stand on
        ChunkCoordinates landing = LandingPlatforms.ensure(w);
        if (landing != null) {
            put(p, standable(w, landing));
            return;
        }
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++)
            if (open(w, x + dx, y, z + dz)) w.setBlock(x + dx, y, z + dz, Blocks.cobblestone);
        p.fallDistance = 0;
        setSafe(p, x, y + 1, z);
    }

    /** Height of the block under the player's feet. */
    private static int footing(EntityPlayer p) {
        return MathHelper.floor_double(p.boundingBox.minY + 0.01) - 1;
    }

    private static void put(EntityPlayerMP p, ChunkCoordinates to) {
        double x = to.posX + 0.5, y = to.posY, z = to.posZ + 0.5;
        p.fallDistance = 0;
        if (p.playerNetServerHandler != null)
            p.playerNetServerHandler.setPlayerLocation(x, y, z, p.rotationYaw, p.rotationPitch);
        else p.setPosition(x, y, z); // fake players
    }

    /** From this spot up to the first with two blocks of air, on cobblestone if there is nothing below to land on. */
    static ChunkCoordinates standable(World w, ChunkCoordinates from) {
        int x = from.posX, y = Math.max(from.posY, 1), z = from.posZ;
        while (y < w.getHeight() - 2 && !(w.isAirBlock(x, y, z) && w.isAirBlock(x, y + 1, z))) y++;
        if (!solid(w, x, y - 1, z) && !solid(w, x, y - 2, z)) w.setBlock(x, y - 1, z, Blocks.cobblestone);
        return new ChunkCoordinates(x, y, z);
    }

    /** Air or a liquid (a sea is nothing to stand on). */
    private static boolean open(World w, int x, int y, int z) {
        return w.isAirBlock(x, y, z) || w.getBlock(x, y, z)
            .getMaterial()
            .isLiquid();
    }

    private static boolean solid(World w, int x, int y, int z) {
        if (y < 0) return false;
        Block b = w.getBlock(x, y, z);
        return b.isSideSolid(w, x, y, z, ForgeDirection.UP) || b.getMaterial()
            .isSolid();
    }

    /** The remembered spot in the player's dimension, or null if it is gone or walled in since. */
    private static ChunkCoordinates safe(EntityPlayer p) {
        World w = p.worldObj;
        int[] s = safeTag(p).getIntArray("d" + p.dimension);
        if (s.length != 3 || !solid(w, s[0], s[1] - 1, s[2])
            || w.getBlock(s[0], s[1], s[2])
                .isNormalCube()
            || w.getBlock(s[0], s[1] + 1, s[2])
                .isNormalCube())
            return null;
        return new ChunkCoordinates(s[0], s[1], s[2]);
    }

    private static void setSafe(EntityPlayer p, int x, int y, int z) {
        safeTag(p).setIntArray("d" + p.dimension, new int[] { x, y, z });
    }

    /** Kept in the persisted part of the player's data, so it survives death and relogging. */
    private static NBTTagCompound safeTag(EntityPlayer p) {
        NBTTagCompound data = p.getEntityData();
        NBTTagCompound persisted = data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        data.setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
        NBTTagCompound tag = persisted.getCompoundTag(TAG);
        persisted.setTag(TAG, tag);
        return tag;
    }
}
