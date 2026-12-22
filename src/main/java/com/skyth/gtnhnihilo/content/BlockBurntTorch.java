package com.skyth.gtnhnihilo.content;

import java.util.ArrayList;
import java.util.Random;

import net.minecraft.block.BlockTorch;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * What a torch under a Fired Crucible turns into once it has melted its share of lava: a torch with no flame and no
 * light. Breaking it gives back the stick. Uses the unlit redstone torch's icon (a dark tip on a stick).
 */
public class BlockBurntTorch extends BlockTorch {

    public BlockBurntTorch() {
        setBlockName("gtnhnihilo.burnt_torch");
        setHardness(0f);
        setLightLevel(0f);
        setStepSound(soundTypeWood);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("redstone_torch_off");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, int x, int y, int z, Random rand) {} // no flame, no smoke

    @Override
    public Item getItemDropped(int meta, Random rand, int fortune) {
        return Items.stick;
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> l = new ArrayList<>();
        l.add(new ItemStack(Items.stick));
        return l;
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z) {
        return new ItemStack(Blocks.torch); // it has no item of its own
    }
}
