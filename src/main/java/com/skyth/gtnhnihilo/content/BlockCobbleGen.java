package com.skyth.gtnhnihilo.content;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;

import com.skyth.gtnhnihilo.recipe.PebblingHandler;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Cobble Generator Frame: a block of cobblestone held in water by an Obzinite frame, with lava in the recipe. It grows
 * cobblestone into the 8 blocks around it (its own layer) like a cobblestone generator, a moment after they're mined.
 * Each of those 8 needs a lava source touching it from outside (the 12 blocks around the 3x3, corners left out), so
 * lava
 * on one side only makes that side's three. Flowing lava doesn't count.
 * Mined from the top with a Tinkers' Construct hammer, the hammer's 3x3 breaks those 8 and the frame stays; the
 * cobblestone flies to the player like pebbling. Any other tool, or a hammer with no lava around, picks the frame up.
 */
public class BlockCobbleGen extends Block {

    /** Ticks before mined cobblestone grows back (flowing lava's pace). */
    public static final int REGROW_TICKS = 10;
    private static final int[][] RING = { { -1, -1 }, { 0, -1 }, { 1, -1 }, { -1, 0 }, { 1, 0 }, { -1, 1 }, { 0, 1 },
        { 1, 1 } };
    /** How often a frame with an empty spot and no lava there looks again. */
    private static final int RECHECK_TICKS = 20;

    public BlockCobbleGen() {
        super(Material.rock);
        setHardness(2f);
        setResistance(10f);
        setStepSound(soundTypeStone);
        setBlockName("gtnhnihilo.cobble_gen");
        setBlockTextureName("gtnhnihilo:cobble_gen");
        setCreativeTab(SkyContent.TAB);
        setHarvestLevel("pickaxe", 0);
    }

    /** Tinkers' Construct's Hammer. */
    public static boolean isTinkersHammer(ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        return "TConstruct:hammer".equals(Item.itemRegistry.getNameForObject(s.getItem()));
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        if (keeps(world, player, x, y, z)) {
            // a hammer that mines instantly (InfiMiner) has the client drop the frame on its own: send it back
            if (!world.isRemote) world.markBlockForUpdate(x, y, z);
            return false;
        }
        return super.removedByPlayer(world, player, x, y, z, willHarvest);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z) {
        // the client's own guess at a break goes through this one; without it the frame vanishes for a moment
        if (keeps(world, player, x, y, z)) return false;
        return super.removedByPlayer(world, player, x, y, z);
    }

    /** The hammer works the cobblestone around a frame with lava; the frame stays. Without lava it comes off. */
    private static boolean keeps(World world, EntityPlayer player, int x, int y, int z) {
        return player != null && !player.capabilities.isCreativeMode
            && isTinkersHammer(player.getHeldItem())
            && fed(world, x, y, z);
    }

    /** Some spot of the ring has a lava source beside it. */
    public static boolean fed(World world, int x, int y, int z) {
        for (int[] o : RING) if (hot(world, x + o[0], y, z + o[1])) return true;
        return false;
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        if (!world.isRemote) world.scheduleBlockUpdate(x, y, z, this, REGROW_TICKS);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block changed) {
        if (!world.isRemote) world.scheduleBlockUpdate(x, y, z, this, REGROW_TICKS);
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random rand) {
        // lava two blocks out doesn't wake the frame, so while a spot waits for lava it keeps looking
        regrow(world, x, y, z);
        if (cold(world, x, y, z)) world.scheduleBlockUpdate(x, y, z, this, RECHECK_TICKS);
    }

    /** A lava source beside this ring spot; flowing lava doesn't count. The 3x3's own blocks are never lava. */
    public static boolean hot(World world, int x, int y, int z) {
        return source(world, x + 1, y, z) || source(world, x - 1, y, z)
            || source(world, x, y, z + 1)
            || source(world, x, y, z - 1);
    }

    private static boolean source(World world, int x, int y, int z) {
        return world.getBlock(x, y, z)
            .getMaterial() == Material.lava && world.getBlockMetadata(x, y, z) == 0;
    }

    /** A ring spot is empty with no lava beside it. */
    private static boolean cold(World world, int x, int y, int z) {
        for (int[] o : RING) {
            int bx = x + o[0], bz = z + o[1];
            Block b = world.getBlock(bx, y, bz);
            if (b != SkyContent.cobbleGen && b.isReplaceable(world, bx, y, bz)) return true;
        }
        return false;
    }

    /** Fills the empty spots of the ring that have lava beside them with cobblestone; returns how many. */
    public static int regrow(World world, int x, int y, int z) {
        int n = 0;
        for (int[] o : RING) {
            int bx = x + o[0], bz = z + o[1];
            Block b = world.getBlock(bx, y, bz);
            if (b == SkyContent.cobbleGen || !b.isReplaceable(world, bx, y, bz)) continue;
            if (!hot(world, bx, y, bz)) continue;
            world.setBlock(bx, y, bz, Blocks.cobblestone);
            world.playAuxSFX(2000, bx, y, bz, 4); // smoke
            n++;
        }
        if (n > 0) world.playSoundEffect(
            x + 0.5,
            y + 0.5,
            z + 0.5,
            "random.fizz",
            0.5f,
            2.6f + (world.rand.nextFloat() - world.rand.nextFloat()) * 0.8f);
        return n;
    }

    /** A frame in this block's layer next to it, or null. */
    public static int[] frameNextTo(World world, int x, int y, int z) {
        if (SkyContent.cobbleGen == null) return null;
        for (int[] o : RING) if (world.getBlock(x - o[0], y, z - o[1]) == SkyContent.cobbleGen)
            return new int[] { x - o[0], y, z - o[1] };
        return null;
    }

    /** Hammered cobblestone around a frame flies to the player. */
    public static class Pull {

        @SubscribeEvent
        public void onHarvest(BlockEvent.HarvestDropsEvent e) {
            if (e.world.isRemote || e.harvester == null || e.block != Blocks.cobblestone) return;
            if (!isTinkersHammer(e.harvester.getHeldItem()) || frameNextTo(e.world, e.x, e.y, e.z) == null) return;
            for (ItemStack s : e.drops) toss(e.world, e.x, e.y, e.z, s, e.harvester);
            e.drops.clear();
        }
    }

    /** Throws a stack from a block onto the player. */
    public static EntityItem toss(World world, int x, int y, int z, ItemStack s, EntityPlayer player) {
        double cx = x + 0.5, cy = y + 0.6, cz = z + 0.5;
        EntityItem e = new EntityItem(world, cx, cy, cz, s);
        PebblingHandler.toss(e, cx, cy, cz, player);
        world.spawnEntityInWorld(e);
        return e;
    }
}
