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

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.recipe.VisceraBoneMeal;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Chisel's Viscera lying on the ground as an item rots into its own variant, the Block of Rotten Flesh. Placed Viscera
 * never rots. Chisel lets no mobs spawn on its blocks; they do spawn on this variant, and besides the game's own
 * spawning each block now and then spawns one of the biome's monsters on top of itself, by the same rules (darkness,
 * distance to players, room, mods that forbid spawns). MixinBlockCarvable_RottenViscera calls this.
 */
public final class RottenViscera {

    /** Viscera's variants: fresh, and the Block of Rotten Flesh. */
    public static final int FRESH = 0, ROTTEN = 1;
    /** Dropped items last 5 minutes. */
    public static final int ROT_TICKS = 3 * 60 * 20;
    /** No more once this many monsters are around, as with a mob spawner. */
    private static final int MAX_NEARBY = 6, NEARBY = 8;
    private static final int MIN_PLAYER = 24, MAX_PLAYER = 128;

    private RottenViscera() {}

    public static boolean isRotten(Block b, int meta) {
        return meta == ROTTEN && b == VisceraBoneMeal.viscera();
    }

    /** A block gets a random tick about every 68 seconds; half of them try to spawn something. */
    public static void randomTick(World w, int x, int y, int z, Random rand) {
        if (!(w instanceof WorldServer ws) || rand.nextBoolean()) return;
        double px = x + 0.5, py = y + 1, pz = z + 0.5;
        if (w.getClosestPlayer(px, py, pz, MAX_PLAYER) == null || w.getClosestPlayer(px, py, pz, MIN_PLAYER) != null)
            return;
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
        if (can == Event.Result.DENY || can == Event.Result.DEFAULT && !mob.getCanSpawnHere()) return false;
        w.spawnEntityInWorld(mob);
        if (!ForgeEventFactory.doSpecialSpawn(mob, w, fx, y, fz)) mob.onSpawnWithEgg(null);
        return true;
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
