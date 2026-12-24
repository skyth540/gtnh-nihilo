package com.skyth.gtnhnihilo.content;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.recipe.ReclamationPool;
import com.skyth.gtnhnihilo.recipe.Stacks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Reclamation Bone Meal: use on grass and one or two things that would grow wild in the Overworld pop up (coconut
 * sapling, tall grass and ferns, flowers, berry bushes...). Like bone meal they're placed on the grass around it, even
 * the ones that wouldn't grow there (cactus, cane, lily pads...). Other soils, the Nether, the Twilight Forest and some
 * planets have their own plants ({@link ReclamationPool}).
 * On end stone in the End it gives a chorus flower, or one time in four grows an Enderlotus: the void End has no
 * islands, and chorus juice is the End's stone fluid.
 */
public class ItemReclamationBoneMeal extends Item {

    public ItemReclamationBoneMeal() {
        setUnlocalizedName("gtnhnihilo.reclamation_bone_meal");
        setTextureName("gtnhnihilo:reclamation_bone_meal");
        setCreativeTab(SkyContent.TAB);
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        Block b = world.getBlock(x, y, z);
        int dim = world.provider.dimensionId;
        if (!world.isAirBlock(x, y + 1, z)) return false;
        if (b == Blocks.end_stone && dim == 1) {
            ItemStack flower = Config.stoneGeneration ? chorusFlower() : null, lotus = enderlotus();
            if (flower == null && lotus == null) return false;
            if (world.isRemote) return true;
            if (lotus != null && (flower == null || world.rand.nextInt(4) == 0))
                world.setBlock(x, y + 1, z, Block.getBlockFromItem(lotus.getItem()), lotus.getItemDamage(), 3);
            else InvUtil.spawn(world, x + 0.5, y + 1.1, z + 0.5, flower);
            return used(stack, player, world, x, y, z);
        }
        // sand, stone...: the plant that only grows on that block, put on it (Overworld only)
        ReclamationPool.SoilPool soil = dim == 0 ? ReclamationPool.soilPool(b) : null;
        if (soil != null) {
            if (world.isRemote) return true;
            ItemStack s = soil.roll(world.rand);
            Plant p = Plant.of(world, s);
            if (p == null) InvUtil.spawn(world, x + 0.5, y + 1.1, z + 0.5, s);
            else {
                p.set(world, x, y + 1, z);
                update(world, x, y, z);
            }
            return used(stack, player, world, x, y, z);
        }
        // in the Nether, on netherrack or soul sand: the Nether's own plants
        boolean nether = dim == -1 && netherSoil(b)
            && !ReclamationPool.netherEntries()
                .isEmpty();
        // Overworld plants only in the Overworld, on grass-like blocks; the Twilight Forest's and a planet's own pools
        // in those worlds (a planet's grass, or any dirt brought from home); nothing anywhere else
        boolean planet = ReclamationPool.planetPool(world) != null;
        boolean home = dim == 0 || ReclamationPool.isTwilight(world);
        if (!nether && !((home || planet) && soil(b, planet))) return false;
        if (world.isRemote) return true;
        boolean first = true;
        for (ItemStack s : roll(world, nether)) {
            // a plant the ground here can't hold (Nether bushes need soul sand...) is swapped for another roll
            for (int tries = 0; tries < 8 && !plant(world, player, x, y, z, s, first, nether, planet); tries++) {
                List<ItemStack> again = roll(world, nether);
                if (again.isEmpty()) break;
                s = again.get(0);
            }
            first = false;
        }
        return used(stack, player, world, x, y, z);
    }

    private static List<ItemStack> roll(World world, boolean nether) {
        return nether ? ReclamationPool.rollNether(world.rand) : ReclamationPool.roll(world, world.rand);
    }

    private static boolean netherSoil(Block b) {
        return b == Blocks.netherrack || b == Blocks.soul_sand;
    }

    /** Grass-like blocks, and on a planet any earth. */
    private static boolean soil(Block b, boolean planet) {
        return b == Blocks.grass || b.getMaterial() == Material.grass || planet && b.getMaterial() == Material.ground;
    }

    private static boolean used(ItemStack stack, EntityPlayer player, World world, int x, int y, int z) {
        world.playAuxSFX(2005, x, y, z, 0); // bone meal particles
        if (!player.capabilities.isCreativeMode) stack.stackSize--;
        return true;
    }

    /**
     * Places a rolled plant like bone meal does: on the clicked block (the first one) or on a block of the same kind
     * with air above within 2 blocks. The ground is never changed: a plant that wouldn't grow there (cactus, lily
     * pads...) is put there anyway. False only for something that isn't a block at all.
     */
    static boolean plant(World world, EntityPlayer player, int x, int y, int z, ItemStack s, boolean first,
        boolean nether, boolean planet) {
        Plant p = Plant.of(world, s);
        if (p == null) return false;
        for (int tries = 0; tries < 16; tries++) {
            int gx = x, gz = z, gy = y;
            if (!first || tries > 0) {
                gx = x + world.rand.nextInt(5) - 2;
                gz = z + world.rand.nextInt(5) - 2;
                gy = y + world.rand.nextInt(3) - 1;
            }
            Block ground = world.getBlock(gx, gy, gz);
            boolean same = nether ? netherSoil(ground) : soil(ground, planet);
            if (!same || !world.isAirBlock(gx, gy + 1, gz)) continue;
            if (p.block == Blocks.double_plant && !world.isAirBlock(gx, gy + 2, gz)) continue; // no room for its top
            // only where the ground holds it: a plant Forge says can't stand there pops off at the next block update
            if (p.block instanceof IPlantable pl && !ground.canSustainPlant(world, gx, gy, gz, ForgeDirection.UP, pl)) {
                // Forge says no; the plant's own rule may still allow it (BOP's flowers): try it and take it back
                p.set(world, gx, gy + 1, gz);
                boolean stays = p.block.canBlockStay(world, gx, gy + 1, gz);
                p.clear(world, gx, gy + 1, gz);
                if (!stays) continue;
            }
            // the way a player would place it (double plants get their top half)
            ItemStack one = s.copy();
            one.stackSize = 1;
            if (s.getItem() instanceof ItemBlock
                && one.tryPlaceItemIntoWorld(player, world, gx, gy, gz, 1, 0.5f, 1f, 0.5f)
                && !world.isAirBlock(gx, gy + 1, gz)) {
                if (world.getBlock(gx, gy + 1, gz)
                    .canBlockStay(world, gx, gy + 1, gz)) return done(world, gx, gy, gz);
                p.clear(world, gx, gy + 1, gz);
            }
            // the ground stays what it is: the plant is put there even if it would not grow there
            BlockSnapshot air = BlockSnapshot.getBlockSnapshot(world, gx, gy + 1, gz);
            p.set(world, gx, gy + 1, gz);
            if (ForgeEventFactory.onPlayerBlockPlace(player, air, ForgeDirection.UP)
                .isCanceled()) {
                p.clear(world, gx, gy + 1, gz); // someone else's claim
                continue;
            }
            return done(world, gx, gy, gz);
        }
        return false;
    }

    private static boolean done(World world, int gx, int gy, int gz) {
        update(world, gx, gy, gz);
        world.playAuxSFX(2005, gx, gy, gz, 0);
        return true;
    }

    /** Sends the ground and the plant on it to the players: it was placed without an update. */
    private static void update(World world, int x, int y, int z) {
        for (int dy = 0; dy <= 2; dy++) world.markBlockForUpdate(x, y + dy, z);
    }

    private static final class Plant {

        final Block block;
        final int meta;

        private Plant(Block block, int meta) {
            this.block = block;
            this.meta = meta;
        }

        /**
         * The block a rolled item is: its ItemBlock, the plant of a seed, or cocoa for cocoa beans; null for anything
         * else.
         */
        static Plant of(World world, ItemStack s) {
            Item it = s.getItem();
            if (it == Items.dye && s.getItemDamage() == 3) return new Plant(Blocks.cocoa, 0);
            if (it == Items.reeds) return new Plant(Blocks.reeds, 0);
            Plant p = it instanceof ItemBlock ? new Plant(Block.getBlockFromItem(it), it.getMetadata(s.getItemDamage()))
                : it instanceof IPlantable pl
                    ? new Plant(pl.getPlant(world, 0, 0, 0), pl.getPlantMetadata(world, 0, 0, 0))
                    : null;
            return p == null || p.block == null || p.block == Blocks.air ? null : p;
        }

        /** Takes it away again, with its top half if it has one. */
        void clear(World world, int x, int y, int z) {
            if (world.getBlock(x, y + 1, z) == block) world.setBlock(x, y + 1, z, Blocks.air, 0, 2);
            world.setBlock(x, y, z, Blocks.air, 0, 2);
        }

        /** Two-block plants (sunflowers, BOP's eyebulb) get their top half too. */
        void set(World world, int x, int y, int z) {
            if (block == Blocks.double_plant) {
                Blocks.double_plant.func_149889_c(world, x, y, z, meta, 2);
                return;
            }
            world.setBlock(x, y, z, block, meta, 2);
            if (meta == 13 && "BiomesOPlenty:flowers".equals(Block.blockRegistry.getNameForObject(block))
                && world.isAirBlock(x, y + 1, z)) world.setBlock(x, y + 1, z, block, 14, 2);
        }
    }

    /** Biomes O' Plenty's Enderlotus, which only stays on end stone, or null without the mod. */
    public static ItemStack enderlotus() {
        return Stacks.resolve("BiomesOPlenty:flowers@11", 1);
    }

    /** Et Futurum's chorus flower, or null if the mod (or its chorus) is off. */
    public static ItemStack chorusFlower() {
        return Stacks.resolve("etfuturum:chorus_flower", 1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("gtnhnihilo.tooltip.reclamation"));
        if (!ReclamationPool.netherEntries()
            .isEmpty())
            tooltip
                .add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("gtnhnihilo.tooltip.reclamation_nether"));
        // the same choice as onItemUse: chorus only with stone generation on
        boolean flower = Config.stoneGeneration && chorusFlower() != null;
        boolean lotus = enderlotus() != null;
        if (flower || lotus) tooltip.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocal(
                flower && lotus ? "gtnhnihilo.tooltip.reclamation_end"
                    : flower ? "gtnhnihilo.tooltip.reclamation_end_chorus"
                        : "gtnhnihilo.tooltip.reclamation_end_lotus"));
    }
}
