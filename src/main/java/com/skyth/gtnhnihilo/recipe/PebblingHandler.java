package com.skyth.gtnhnihilo.recipe;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Pebbling: sneak + right-click grass or dirt with an empty hand to dig out GT Stone Dust and the odd flint. 3 Stone
 * Dust + 1 Flint craft a cobblestone (SkyCrafting). Holding the button repeats, like digging. No new items.
 */
public class PebblingHandler {

    public static DropTable GRASS;
    public static DropTable DIRT;
    private static final String JUMP_MARK = "gtnhnihilo:jumpPebbled";

    public static void init() {
        GRASS = new DropTable("pebbling_grass", new ItemStack(Blocks.grass)).add("ore:dustStone", 0.05f)
            .add("minecraft:flint", 0.012f); // seeds come from hoeing grass, as in GTNH
        DIRT = new DropTable("pebbling_dirt", new ItemStack(Blocks.dirt)).add("ore:dustStone", 0.035f)
            .add("minecraft:flint", 0.01f);
    }

    @SubscribeEvent
    public void onInteract(PlayerInteractEvent event) {
        if (event.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) return;
        EntityPlayer player = event.entityPlayer;
        if (!player.isSneaking() || player.getHeldItem() != null) return;
        World world = event.world;
        Block block = world.getBlock(event.x, event.y, event.z);
        DropTable table = block == Blocks.grass ? GRASS
            : block == Blocks.dirt && world.getBlockMetadata(event.x, event.y, event.z) != 2 ? DIRT : null;
        if (table == null) return;
        // a sapling, flower or tall grass on top is fine (the starting dirt keeps its tree); a solid block is not
        Block above = world.getBlock(event.x, event.y + 1, event.z);
        if (!world.isAirBlock(event.x, event.y + 1, event.z) && above.getMaterial()
            .isSolid()) return;
        player.swingItem();
        if (world.isRemote) return;
        world.playSoundEffect(
            event.x + 0.5,
            event.y + 1,
            event.z + 0.5,
            block.stepSound.getBreakSound(),
            0.5f,
            0.8f + world.rand.nextFloat() * 0.4f);
        player.addExhaustion(com.skyth.gtnhnihilo.Config.pebblingExhaustion); // hard work by hand
        // jumping while pebbling loosens the ground: twice the odds
        float bonus = !player.onGround || player.motionY > 0.01 ? 2f : 1f;
        // the landing after a jump-pebble thuds, so the player knows the jump bonus worked
        if (bonus > 1f) player.getEntityData()
            .setLong(JUMP_MARK, world.getTotalWorldTime());
        List<ItemStack> drops = table.roll(world.rand, bonus);
        for (ItemStack s : drops) {
            double x = event.x + 0.5, y = event.y + 1.1, z = event.z + 0.5;
            EntityItem e = new EntityItem(world, x, y, z, s);
            toss(e, x, y, z, player);
            world.spawnEntityInWorld(e);
        }
        event.setCanceled(true);
    }

    /** A quiet far-fall thud where the player lands, only after pebbling in the air. */
    @SubscribeEvent
    public void onFall(LivingFallEvent event) {
        if (!(event.entityLiving instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.entityLiving;
        if (player.worldObj.isRemote) return;
        NBTTagCompound data = player.getEntityData();
        if (!data.hasKey(JUMP_MARK)) return;
        long since = player.worldObj.getTotalWorldTime() - data.getLong(JUMP_MARK);
        data.removeTag(JUMP_MARK);
        if (since < 0 || since > 40) return; // a jump lasts about 12 ticks
        java.util.Random r = player.worldObj.rand;
        player.worldObj.playSoundEffect(
            player.posX,
            player.boundingBox.minY,
            player.posZ,
            "game.player.hurt.fall.big",
            0.15f + r.nextFloat() * 0.2f, // 0.15 to 0.35
            0.75f + r.nextFloat() * 0.5f); // 0.75 to 1.25
    }

    /**
     * Throws the item in an arc that comes down on the player's body, so it's picked up on arrival. Solved for an
     * item's own flight (each tick: gravity 0.04, move, then air drag 0.98), aimed a little ahead of where a moving
     * player is going.
     */
    public static void toss(EntityItem e, double x, double y, double z, EntityPlayer player) {
        double tx = player.posX - x, tz = player.posZ - z;
        double ty = player.boundingBox.minY + 0.8 - y;
        int t = Math.min(16, 8 + (int) (Math.sqrt(tx * tx + tz * tz) * 2));
        tx += player.motionX * t;
        tz += player.motionZ * t;
        // travel after t ticks = v0 * reach - fall
        double reach = 0, fall = 0, v = 0;
        for (int k = 0; k < t; k++) {
            reach += Math.pow(0.98, k);
            v = (v - 0.04);
            fall -= v;
            v *= 0.98;
        }
        e.motionX = tx / reach;
        e.motionY = (ty + fall) / reach;
        e.motionZ = tz / reach;
        e.delayBeforeCanPickup = 0;
    }
}
