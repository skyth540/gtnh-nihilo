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
 * Thermoelectric Interface: the Bismuth Telluride layer of a Dimensional Peltier Array's slices. While the array runs,
 * it glows blue at the cold end and red at the hot end. Metadata: 0 idle; 1-6 cold, 7-12 hot, with the air-side face
 * being {@code (meta - 1) % 6}.
 */
public class BlockPeltierJunction extends Block {

    public static final int COLD = 1, HOT = 7;

    /** Connected textures, as Peltier Housing: [idle, cold, hot][edges joined to more junctions]. */
    @SideOnly(Side.CLIENT)
    private IIcon[][] icons;

    public BlockPeltierJunction() {
        super(Material.iron);
        setHardness(5f);
        setResistance(10f);
        setStepSound(soundTypeMetal);
        setBlockName("gtnhnihilo.peltier_junction");
        setBlockTextureName("gtnhnihilo:peltier_junction");
        setCreativeTab(SkyContent.TAB);
        setHarvestLevel("wrench", 2);
    }

    /** The metadata for an idle junction (0), or one at the cold or hot end with its air gap on {@code side}. */
    public static int meta(int state, int side) {
        return state == 0 ? 0 : state + side;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        String[] kinds = { "base", "cold", "hot" };
        icons = new IIcon[3][16];
        for (int k = 0; k < 3; k++) for (int m = 0; m < 16; m++)
            icons[k][m] = r.registerIcon("gtnhnihilo:peltier_junction/" + kinds[k] + "_" + m);
        blockIcon = icons[0][0];
    }

    /** 0 idle, 1 cold, 2 hot: every face that shows glows, not only the one toward the air gap. */
    private static int kind(int side, int meta) {
        if (meta >= HOT && meta < HOT + 6) return 2;
        if (meta >= COLD && meta < COLD + 6) return 1;
        return 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess w, int x, int y, int z, int side) {
        return icons[kind(side, w.getBlockMetadata(x, y, z))][BlockPeltierHousing.joins(w, x, y, z, side, this)];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return icons[kind(side, meta)][0];
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @Override
    public int getDamageValue(net.minecraft.world.World w, int x, int y, int z) {
        return 0;
    }
}
