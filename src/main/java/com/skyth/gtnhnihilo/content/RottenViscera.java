package com.skyth.gtnhnihilo.content;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.SpawnerAnimals;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.event.ForgeEventFactory;

import com.cricketcraft.chisel.api.carving.CarvingUtils;
import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.recipe.VisceraBoneMeal;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Chisel's Viscera lying on the ground as an item rots into its own variant, the Block of Rotten Flesh. Placed Viscera
 * never rots. Chisel lets no mobs spawn on its blocks; they do spawn on this variant, and besides the game's own
 * spawning each block now and then spawns one of the biome's monsters on top of itself, by the same rules (room,
 * the monster's own, mods that forbid spawns) but in any light and at any distance from players.
 * MixinBlockCarvable_RottenViscera calls this.
 */
public final class RottenViscera {

    /** Viscera's variants: fresh, and the Block of Rotten Flesh. */
    public static final int FRESH = 0, ROTTEN = 1;
    /** Dropped items last 5 minutes. */
    public static final int ROT_TICKS = 3 * 60 * 20;
    /** No more once this many monsters are around, as with a mob spawner. */
    private static final int MAX_NEARBY = 6, NEARBY = 8;

    /** The monster being spawned right now; MixinEntityMob_RottenViscera lets it spawn in the light. */
    public static volatile EntityLiving spawning;

    private RottenViscera() {}

    public static boolean isRotten(Block b, int meta) {
        return meta == ROTTEN && b == VisceraBoneMeal.viscera();
    }

    /**
     * Chisels no longer turn Viscera into the rotten variant; it only rots. MixinCarving_RottenViscera does the rest.
     */
    public static void removeFromChisels() {
        CarvingUtils.getChiselRegistry()
            .removeVariation(VisceraBoneMeal.viscera(), ROTTEN);
    }

    /** A block gets a random tick about every 68 seconds; half of them try to spawn something. */
    public static void randomTick(World w, int x, int y, int z, Random rand) {
        if (!(w instanceof WorldServer ws) || rand.nextBoolean()) return;
        spawn(ws, x, y + 1, z);
    }

    /** Tries to spawn one monster standing at x, y, z. */
    static boolean spawn(WorldServer w, int x, int y, int z) {
        if (w.difficultySetting == EnumDifficulty.PEACEFUL || !w.getGameRules()
            .getGameRuleBooleanValue("doMobSpawning")
            || !SpawnerAnimals.canCreatureTypeSpawnAtLocation(EnumCreatureType.monster, w, x, y, z)) return false;
        AxisAlignedBB near = AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1)
            .expand(NEARBY, NEARBY, NEARBY);
        if (w.getEntitiesWithinAABB(IMob.class, near)
            .size() >= MAX_NEARBY) return false;
        BiomeGenBase.SpawnListEntry entry = w.spawnRandomCreature(EnumCreatureType.monster, x, y, z);
        if (entry == null) return false;
        EntityLiving mob;
        try {
            mob = (EntityLiving) entry.entityClass.getConstructor(World.class)
                .newInstance(w);
        } catch (ReflectiveOperationException e) {
            GTNHNihilo.LOG.warn("Rotten Viscera could not spawn {}", entry.entityClass.getName(), e);
            return false;
        }
        float fx = x + 0.5f, fz = z + 0.5f;
        mob.setLocationAndAngles(fx, y, fz, w.rand.nextFloat() * 360, 0);
        Event.Result can = ForgeEventFactory.canEntitySpawn(mob, w, fx, y, fz);
        if (can == Event.Result.DENY || can == Event.Result.DEFAULT && !canSpawnInLight(mob)) return false;
        w.spawnEntityInWorld(mob);
        if (!ForgeEventFactory.doSpecialSpawn(mob, w, fx, y, fz)) mob.onSpawnWithEgg(null);
        return true;
    }

    private static boolean canSpawnInLight(EntityLiving mob) {
        spawning = mob;
        try {
            return mob.getCanSpawnHere();
        } finally {
            spawning = null;
        }
    }

    /** Rots a dropped Viscera item that has been lying long enough. */
    static void rot(EntityItem it) {
        if (it.isDead || it.age < ROT_TICKS) return;
        ItemStack s = it.getEntityItem();
        if (s == null || s.getItemDamage() != FRESH || Block.getBlockFromItem(s.getItem()) != VisceraBoneMeal.viscera())
            return;
        it.setEntityItemStack(new ItemStack(VisceraBoneMeal.viscera(), s.stackSize, ROTTEN));
        it.age = 0; // its own full time on the ground
    }

    /** Looks at the dropped items once a second. */
    public static class Rotting {

        @SubscribeEvent
        public void onTick(TickEvent.WorldTickEvent e) {
            if (VisceraBoneMeal.viscera() == null || e.phase != TickEvent.Phase.END
                || e.world.isRemote
                || e.world.getTotalWorldTime() % 20 != 0) return;
            for (Object o : e.world.loadedEntityList) if (o instanceof EntityItem it) rot(it);
        }
    }
}
