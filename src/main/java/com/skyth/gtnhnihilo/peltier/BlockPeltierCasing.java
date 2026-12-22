package com.skyth.gtnhnihilo.peltier;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.skyth.gtnhnihilo.content.SkyContent;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;

/**
 * A casing block of the Dimensional Peltier Array with connected textures: each face draws its frame only on the edges
 * with none of the same block next to it. Placing or breaking one makes the Array check its structure again.
 */
abstract class BlockPeltierCasing extends Block {

    /**
     * Per side (0 down .. 5 east): the x, y, z step to the block beyond each edge, up, right, down, left, the way
     * Minecraft maps the texture onto that face.
     */
    private static final int[][][] EDGES = { { { 0, 0, -1 }, { 1, 0, 0 }, { 0, 0, 1 }, { -1, 0, 0 } }, // down
        { { 0, 0, -1 }, { 1, 0, 0 }, { 0, 0, 1 }, { -1, 0, 0 } }, // up
        { { 0, 1, 0 }, { -1, 0, 0 }, { 0, -1, 0 }, { 1, 0, 0 } }, // north
        { { 0, 1, 0 }, { 1, 0, 0 }, { 0, -1, 0 }, { -1, 0, 0 } }, // south
        { { 0, 1, 0 }, { 0, 0, 1 }, { 0, -1, 0 }, { 0, 0, -1 } }, // west
        { { 0, 1, 0 }, { 0, 0, -1 }, { 0, -1, 0 }, { 0, 0, 1 } } }; // east

    BlockPeltierCasing(String name) {
        super(Material.iron);
        setHardness(5f);
        setResistance(10f);
        setStepSound(soundTypeMetal);
        setBlockName("gtnhnihilo." + name);
        setBlockTextureName("gtnhnihilo:" + name);
        setCreativeTab(SkyContent.TAB);
        setHarvestLevel("wrench", 2);
        GregTechAPI.registerMachineBlock(this, -1);
    }

    @Override
    public void onBlockAdded(World w, int x, int y, int z) {
        GregTechAPI.causeMachineUpdate(w, x, y, z);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        GregTechAPI.causeMachineUpdate(w, x, y, z);
        super.breakBlock(w, x, y, z, block, meta);
    }

    /** The 16 icons of one texture, by the edges joined to the same block (up 1, right 2, down 4, left 8). */
    @SideOnly(Side.CLIENT)
    static IIcon[] connected(IIconRegister r, String prefix) {
        IIcon[] icons = new IIcon[16];
        for (int i = 0; i < 16; i++) icons[i] = r.registerIcon("gtnhnihilo:" + prefix + i);
        return icons;
    }

    /** Which of a face's edges join the same block: the index into {@link #connected}. */
    int joins(IBlockAccess w, int x, int y, int z, int side) {
        int mask = 0;
        for (int e = 0; e < 4; e++) {
            int[] d = EDGES[side][e];
            if (w.getBlock(x + d[0], y + d[1], z + d[2]) == this) mask |= 1 << e;
        }
        return mask;
    }
}
