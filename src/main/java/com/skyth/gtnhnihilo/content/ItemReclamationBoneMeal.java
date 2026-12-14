package com.skyth.gtnhnihilo.content;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.skyth.gtnhnihilo.recipe.ReclamationPool;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Reclamation Bone Meal (Skyth's idea): use on grass and one or two things that would grow wild in the Overworld pop
 * up (fruit saplings incl. coconut, cactus, cane, flowers, rubber sapling...). Like bone meal they're placed on the
 * grass around it, even the ones that wouldn't grow there (cactus, cane, lily pads...). In the Twilight Forest it
 * grows that world's saplings and plants instead.
 * On end stone in the End it gives a chorus flower, or one time in four grows an Enderlotus: the void End
 * has no islands, and chorus juice is the
 * End's stone fluid. The first end stone comes from the HV Chemical Reactor; chorus grows on it anywhere after that.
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
        if (world.getBlock(x, y, z) == Blocks.end_stone && world.isAirBlock(x, y + 1, z)
            && world.provider.dimensionId == 1) {
            ItemStack flower = com.skyth.gtnhnihilo.Config.stoneGeneration ? chorusFlower() : null;
            ItemStack lotus = enderlotus();
            if (flower == null && lotus == null) return false;
            if (world.isRemote) return true;
            // one use in four (every use without chorus) an Enderlotus grows on the end stone
            if (lotus != null && (flower == null || world.rand.nextInt(4) == 0)) world.setBlock(
                x,
                y + 1,
                z,
                net.minecraft.block.Block.getBlockFromItem(lotus.getItem()),
                lotus.getItemDamage(),
                3);
            else InvUtil.spawn(world, x + 0.5, y + 1.1, z + 0.5, flower);
            world.playAuxSFX(2005, x, y, z, 0);
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
            return true;
        }
        net.minecraft.block.Block b = world.getBlock(x, y, z);
        net.minecraft.block.material.Material m = b.getMaterial();
        // sand, stone...: the plant that only grows on that block, put on it (Overworld only)
        ReclamationPool.SoilPool soil = world.provider.dimensionId == 0 ? ReclamationPool.soilPool(b) : null;
        if (soil != null && world.isAirBlock(x, y + 1, z)) {
            if (world.isRemote) return true;
            ItemStack s = soil.roll(world.rand);
            Block[] block = new Block[1];
            int[] meta = new int[1];
            if (asBlock(world, s, block, meta)) set(world, x, y + 1, z, block[0], meta[0]);
            else InvUtil.spawn(world, x + 0.5, y + 1.1, z + 0.5, s);
            done(world, x, y, z);
            world.playAuxSFX(2005, x, y, z, 0);
            if (!player.capabilities.isCreativeMode) stack.stackSize--;
            return true;
        }
        // in the Nether, on netherrack or soul sand: the Nether's own plants
        boolean nether = world.provider.dimensionId == -1 && (b == Blocks.netherrack || b == Blocks.soul_sand)
            && !ReclamationPool.netherEntries()
                .isEmpty();
        // Overworld plants only in the Overworld, on grass-like blocks; the Twilight Forest's and a planet's own pools
        // in those worlds (a planet's grass, or any dirt brought from home); nothing anywhere else
        boolean planet = ReclamationPool.planetPool(world) != null;
        boolean home = world.provider.dimensionId == 0 || ReclamationPool.isTwilight(world);
        boolean grass = home && (b == Blocks.grass || m == net.minecraft.block.material.Material.grass) || planet
            && (m == net.minecraft.block.material.Material.grass || m == net.minecraft.block.material.Material.ground);
        if (!nether && !grass || !world.isAirBlock(x, y + 1, z)) return false;
        if (world.isRemote) return true;
        java.util.List<ItemStack> rolled = nether ? ReclamationPool.rollNether(world.rand)
            : ReclamationPool.roll(world, world.rand);
        boolean first = true;
        for (ItemStack s : rolled) {
            // a plant the ground here can't hold (Nether bushes need soul sand...) is swapped for another roll
            for (int tries = 0; tries < 8 && s != null; tries++) {
                if (plant(world, player, x, y, z, s, first, nether, planet)) break;
                java.util.List<ItemStack> again = nether ? ReclamationPool.rollNether(world.rand)
                    : ReclamationPool.roll(world, world.rand);
                s = again.isEmpty() ? null : again.get(0);
            }
            first = false;
        }
        world.playAuxSFX(2005, x, y, z, 0); // bone meal particles
        if (!player.capabilities.isCreativeMode) stack.stackSize--;
        return true;
    }

    /**
     * Places a rolled plant like bone meal does: on the clicked block (the first one) or on a block of the same kind
     * with air above within 2 blocks. The ground is never changed: a plant that wouldn't grow there (cactus, lily
     * pads...) is put there anyway. False only for something that isn't a block at all.
     */
    private static boolean plant(World world, EntityPlayer player, int x, int y, int z, ItemStack s, boolean first,
        boolean nether, boolean planet) {
        Block[] block = new Block[1];
        int[] meta = new int[1];
        if (!asBlock(world, s, block, meta)) return false;
        for (int tries = 0; tries < 16; tries++) {
            int gx = x, gz = z, gy = y;
            if (!first || tries > 0) {
                gx = x + world.rand.nextInt(5) - 2;
                gz = z + world.rand.nextInt(5) - 2;
                gy = y + world.rand.nextInt(3) - 1;
            }
            Block ground = world.getBlock(gx, gy, gz);
            boolean same = nether ? ground == Blocks.netherrack || ground == Blocks.soul_sand
                : ground == Blocks.grass || ground.getMaterial() == net.minecraft.block.material.Material.grass
                    || planet && ground.getMaterial() == net.minecraft.block.material.Material.ground;
            if (!same || !world.isAirBlock(gx, gy + 1, gz)) continue;
            // only where the ground holds it: a plant Forge says can't stand there pops off at the next block update
            if (block[0] instanceof net.minecraftforge.common.IPlantable pl
                && !ground.canSustainPlant(world, gx, gy, gz, net.minecraftforge.common.util.ForgeDirection.UP, pl)) {
                // Forge says no; the plant's own rule may still allow it (BOP's flowers): try it and take it back
                set(world, gx, gy + 1, gz, block[0], meta[0]);
                boolean stays = block[0].canBlockStay(world, gx, gy + 1, gz);
                if (world.getBlock(gx, gy + 2, gz) == block[0]) world.setBlock(gx, gy + 2, gz, Blocks.air, 0, 2);
                world.setBlock(gx, gy + 1, gz, Blocks.air, 0, 2);
                if (!stays) continue;
            }
            // the way a player would place it (double plants get their top half)
            ItemStack one = s.copy();
            one.stackSize = 1;
            if (s.getItem() instanceof net.minecraft.item.ItemBlock
                && one.tryPlaceItemIntoWorld(player, world, gx, gy, gz, 1, 0.5f, 1f, 0.5f)
                && !world.isAirBlock(gx, gy + 1, gz)) {
                if (world.getBlock(gx, gy + 1, gz)
                    .canBlockStay(world, gx, gy + 1, gz)) return done(world, gx, gy, gz);
                world.setBlock(gx, gy + 2, gz, Blocks.air, 0, 2);
                world.setBlock(gx, gy + 1, gz, Blocks.air, 0, 2);
            }
            // the ground stays what it is: the plant is put there even if it would not grow there
            set(world, gx, gy + 1, gz, block[0], meta[0]);
            return done(world, gx, gy, gz);
        }
        return false;
    }

    /** Sets a plant; two-block plants (BOP's eyebulb) get their top half too. */
    private static void set(World world, int x, int y, int z, Block b, int meta) {
        world.setBlock(x, y, z, b, meta, 2);
        if (meta == 13 && "BiomesOPlenty:flowers".equals(Block.blockRegistry.getNameForObject(b))
            && world.isAirBlock(x, y + 1, z)) world.setBlock(x, y + 1, z, b, 14, 2);
    }

    private static boolean done(World world, int gx, int gy, int gz) {
        world.markBlockForUpdate(gx, gy + 2, gz);
        world.markBlockForUpdate(gx, gy, gz);
        world.markBlockForUpdate(gx, gy + 1, gz);
        world.playAuxSFX(2005, gx, gy, gz, 0);
        return true;
    }

    /** The block a rolled item is: its ItemBlock, the plant of a seed, or cocoa for cocoa beans. */
    private static boolean asBlock(World world, ItemStack s, Block[] block, int[] meta) {
        Item it = s.getItem();
        if (it instanceof net.minecraft.item.ItemBlock) {
            block[0] = Block.getBlockFromItem(it);
            meta[0] = it.getMetadata(s.getItemDamage());
        } else if (it == Items.dye && s.getItemDamage() == 3) {
            block[0] = Blocks.cocoa;
            meta[0] = 0;
        } else if (it == Items.reeds) {
            block[0] = Blocks.reeds;
            meta[0] = 0;
        } else if (it instanceof net.minecraftforge.common.IPlantable pl) {
            block[0] = pl.getPlant(world, 0, 0, 0);
            meta[0] = pl.getPlantMetadata(world, 0, 0, 0);
        } else return false;
        return block[0] != null && block[0] != Blocks.air;
    }

    /** Biomes O' Plenty's Enderlotus, which only stays on end stone, or null without the mod. */
    public static ItemStack enderlotus() {
        return com.skyth.gtnhnihilo.recipe.Stacks.resolve("BiomesOPlenty:flowers@11", 1);
    }

    /** Et Futurum's chorus flower, or null if the mod (or its chorus) is off. */
    public static ItemStack chorusFlower() {
        return com.skyth.gtnhnihilo.recipe.Stacks.resolve("etfuturum:chorus_flower", 1);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack stack, int pass) {
        return 0xffffff;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer player, List tooltip, boolean advanced) {
        tooltip.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("gtnhnihilo.tooltip.reclamation"));
        if (!com.skyth.gtnhnihilo.recipe.ReclamationPool.netherEntries()
            .isEmpty())
            tooltip
                .add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("gtnhnihilo.tooltip.reclamation_nether"));
        // the same choice as onItemUse: chorus only with stone generation on
        boolean flower = com.skyth.gtnhnihilo.Config.stoneGeneration && chorusFlower() != null;
        boolean lotus = enderlotus() != null;
        if (flower || lotus) tooltip.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocal(
                flower && lotus ? "gtnhnihilo.tooltip.reclamation_end"
                    : flower ? "gtnhnihilo.tooltip.reclamation_end_chorus"
                        : "gtnhnihilo.tooltip.reclamation_end_lotus"));
    }
}
