package com.skyth.gtnhnihilo.world;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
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
 */
public class VoidGraves {

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onDrops(PlayerDropsEvent e) {
        EntityPlayer p = e.entityPlayer;
        World w = p.worldObj;
        // below the world only: /kill also uses the void's damage source
        if (w.isRemote || p.posY >= 0 || !VoidWorlds.isVoid(w)) return;
        ChunkCoordinates to = graveSpot(w);
        p.setPosition(to.posX + 0.5, to.posY, to.posZ + 0.5);
        for (EntityItem it : e.drops) {
            it.setPosition(to.posX + 0.5, to.posY + 0.5, to.posZ + 0.5);
            it.motionX = it.motionY = it.motionZ = 0;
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
