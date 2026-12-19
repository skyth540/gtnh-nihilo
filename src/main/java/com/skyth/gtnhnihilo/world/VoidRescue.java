package com.skyth.gtnhnihilo.world;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.MathHelper;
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
    public static final double RESCUE_Y = -8;

    /** Players who just changed dimension: ticks left before their footing is checked. */
    private final Map<UUID, Integer> arrivals = new HashMap<>();

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof EntityPlayerMP p) || p.worldObj.isRemote) return;
        boolean justRespawned = respawned.remove(p.getUniqueID()); // cleared in any world, so it can't go stale
        if (!VoidWorlds.isVoid(p.worldObj)) return;
        if (justRespawned) respawnFood(p); // a tick after respawn, after Hunger Overhaul's own
        Integer wait = arrivals.get(p.getUniqueID());
        if (wait != null) {
            if (wait <= 0) {
                arrivals.remove(p.getUniqueID());
                arrivalPlatform(p);
            } else arrivals.put(p.getUniqueID(), wait - 1);
        }
        if (p.posY < RESCUE_Y && rescues(p.worldObj)) rescue(p);
        else if (p.ticksExisted % 10 == 0) remember(p);
    }

    private final java.util.Set<UUID> respawned = new java.util.HashSet<>();

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.player instanceof EntityPlayerMP) respawned.add(e.player.getUniqueID());
    }

    /**
     * After a death in a void world you come back with exactly half a hunger bar, whatever the difficulty, so dying is
     * never a free meal.
     */
    public static void respawnFood(EntityPlayer p) {
        int food = p.getFoodStats()
            .getFoodLevel();
        if (food != STARVING_REFILL) p.getFoodStats()
            .addStats(STARVING_REFILL - food, 0f);
    }

    @SubscribeEvent
    public void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.player instanceof EntityPlayerMP) arrivals.put(e.player.getUniqueID(), 2);
    }

    /** Stores the block the player stands on if it is solid. */
    public static void remember(EntityPlayer p) {
        if (!p.onGround || p.isRiding()) return;
        int x = MathHelper.floor_double(p.posX), y = MathHelper.floor_double(p.boundingBox.minY + 0.01) - 1,
            z = MathHelper.floor_double(p.posZ);
        if (y < 0 || !solid(p.worldObj, x, y, z)) return;
        safeTag(p).setIntArray("d" + p.dimension, new int[] { x, y + 1, z });
    }

    /** Puts a player who fell out of the world back on solid ground with their inventory. */
    public static void rescue(EntityPlayerMP p) {
        World w = p.worldObj;
        ChunkCoordinates to = null;
        int[] safe = safeTag(p).getIntArray("d" + p.dimension);
        if (safe.length == 3 && solid(w, safe[0], safe[1] - 1, safe[2]))
            to = new ChunkCoordinates(safe[0], safe[1], safe[2]);
        if (to == null && p.dimension == 0) {
            ChunkCoordinates bed = p.getBedLocation(0);
            if (bed != null) to = EntityPlayer.verifyRespawnCoordinates(w, bed, p.isSpawnForced(0));
        }
        if (to == null && Config.landingPlatform) {
            to = LandingPlatforms.ensure(w); // a planet's landing platform (built now if it wasn't)
            if (to != null && !solid(w, to.posX, to.posY - 1, to.posZ))
                w.setBlock(to.posX, to.posY - 1, to.posZ, Blocks.cobblestone);
        }
        if (to == null) {
            to = w.getSpawnPoint();
            to.posY = Math.max(to.posY, 1);
            while (to.posY < w.getHeight() - 2 && !w.isAirBlock(to.posX, to.posY, to.posZ)) to.posY++;
            if (!solid(w, to.posX, to.posY - 1, to.posZ)) w.setBlock(to.posX, to.posY - 1, to.posZ, Blocks.cobblestone);
        }
        if (p.isRiding()) p.mountEntity(null);
        p.motionX = p.motionY = p.motionZ = 0;
        p.fallDistance = 0;
        if (p.playerNetServerHandler != null) p.playerNetServerHandler
            .setPlayerLocation(to.posX + 0.5, to.posY, to.posZ + 0.5, p.rotationYaw, p.rotationPitch);
        else p.setPosition(to.posX + 0.5, to.posY, to.posZ + 0.5); // fake players
        // starving: the fall shakes you back to half a bar (Peaceful refills hunger anyway; matters with rescue on
        // other difficulties)
        if (p.getFoodStats()
            .getFoodLevel() <= 0)
            p.getFoodStats()
                .addStats(STARVING_REFILL, 0.1f);
        p.addChatMessage(new ChatComponentTranslation("gtnhnihilo.void_rescue"));
    }

    /** Whether the void spits players back out in this world: on Peaceful only, unless configured otherwise. */
    public static boolean rescues(World w) {
        return !Config.voidRescuePeacefulOnly || w.difficultySetting == net.minecraft.world.EnumDifficulty.PEACEFUL;
    }

    /** Hunger points a void rescue gives back to a player with an empty hunger bar (20 = full). */
    public static final int STARVING_REFILL = 10;

    /**
     * A 5x5 cobblestone platform under a player standing over nothing. Not for players riding something (a rocket
     * lander: {@link LandingPlatforms} steers it) or above the build height. On a planet with a landing platform the
     * player is put on that instead.
     */
    public static void arrivalPlatform(EntityPlayerMP p) {
        World w = p.worldObj;
        int x = MathHelper.floor_double(p.posX), z = MathHelper.floor_double(p.posZ),
            y = MathHelper.floor_double(p.boundingBox.minY + 0.01) - 1;
        if (y < 1 || y >= w.getHeight() - 1 || p.isRiding()) return;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = 0; dy >= -2; dy--) {
            if (!w.isAirBlock(x + dx, y + dy, z + dz) && !w.getBlock(x + dx, y + dy, z + dz)
                .getMaterial()
                .isLiquid()) return; // something to stand on already (a sea is not)
        }
        ChunkCoordinates landing = Config.landingPlatform ? LandingPlatforms.ensure(w) : null;
        if (landing != null) {
            p.fallDistance = 0;
            if (p.playerNetServerHandler != null) p.playerNetServerHandler.setPlayerLocation(
                landing.posX + 0.5,
                landing.posY,
                landing.posZ + 0.5,
                p.rotationYaw,
                p.rotationPitch);
            else p.setPosition(landing.posX + 0.5, landing.posY, landing.posZ + 0.5);
            return;
        }
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            if (w.isAirBlock(x + dx, y, z + dz) || w.getBlock(x + dx, y, z + dz)
                .getMaterial()
                .isLiquid()) w.setBlock(x + dx, y, z + dz, Blocks.cobblestone);
        }
        p.fallDistance = 0;
        safeTag(p).setIntArray("d" + p.dimension, new int[] { x, y + 1, z });
    }

    private static boolean solid(World w, int x, int y, int z) {
        if (y < 0) return false;
        Block b = w.getBlock(x, y, z);
        return b.isSideSolid(w, x, y, z, ForgeDirection.UP) || b.getMaterial()
            .isSolid();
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
