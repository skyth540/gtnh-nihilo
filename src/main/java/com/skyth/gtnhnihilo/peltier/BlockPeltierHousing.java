package com.skyth.gtnhnihilo.peltier;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import com.skyth.gtnhnihilo.content.SkyContent;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Peltier Housing: the Dimensional Peltier Array's casing, with connected textures. Each face draws its frame only on
 * the edges with no housing next to it, so a wall of housing reads as one plate.
 */
public class BlockPeltierHousing extends Block {

    /** Bits of the 16 icons: the edges joined to housing (up 1, right 2, down 4, left 8, as the face is drawn). */
    public static final int UP = 1, RIGHT = 2, DOWN = 4, LEFT = 8;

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

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public BlockPeltierHousing() {
        super(Material.iron);
        setHardness(5f);
        setResistance(10f);
        setStepSound(soundTypeMetal);
        setBlockName("gtnhnihilo.peltier_housing");
        setBlockTextureName("gtnhnihilo:peltier_housing");
        setCreativeTab(SkyContent.TAB);
        setHarvestLevel("wrench", 2);
    }

    /** The icon index for a face: which of its edges join more housing. */
    public static int joins(IBlockAccess w, int x, int y, int z, int side, Block self) {
        int mask = 0;
        for (int e = 0; e < 4; e++) {
            int[] d = EDGES[side][e];
            if (w.getBlock(x + d[0], y + d[1], z + d[2]) == self) mask |= 1 << e;
        }
        return mask;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        icons = new IIcon[16];
        for (int i = 0; i < 16; i++) icons[i] = r.registerIcon("gtnhnihilo:peltier_housing/" + i);
        blockIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess w, int x, int y, int z, int side) {
        return icons[joins(w, x, y, z, side, this)];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return icons[0];
    }
}
