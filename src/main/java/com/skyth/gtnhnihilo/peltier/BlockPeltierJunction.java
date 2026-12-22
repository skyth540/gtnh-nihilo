package com.skyth.gtnhnihilo.peltier;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Thermoelectric Interface: the Bismuth Telluride layer of a Dimensional Peltier Array's slices. While the array runs,
 * it glows blue at the cold end and red at the hot end. Metadata: 0 idle; 1-6 cold, 7-12 hot, with the air-side face
 * being {@code (meta - 1) % 6}.
 */
public class BlockPeltierJunction extends BlockPeltierCasing {

    public static final int COLD = 1, HOT = 7;

    /** [idle, cold, hot][joined edges]. */
    @SideOnly(Side.CLIENT)
    private IIcon[][] icons;

    public BlockPeltierJunction() {
        super("peltier_junction");
    }

    /** The metadata for an idle junction (0), or one at the cold or hot end with its air gap on {@code side}. */
    public static int meta(int state, int side) {
        return state == 0 ? 0 : state + side;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        icons = new IIcon[][] { connected(r, "peltier_junction/base_"), connected(r, "peltier_junction/cold_"),
            connected(r, "peltier_junction/hot_") };
        blockIcon = icons[0][0];
    }

    /** 0 idle, 1 cold, 2 hot: every face that shows glows, not only the one toward the air gap. */
    private static int kind(int meta) {
        if (meta >= HOT && meta < HOT + 6) return 2;
        if (meta >= COLD && meta < COLD + 6) return 1;
        return 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess w, int x, int y, int z, int side) {
        return icons[kind(w.getBlockMetadata(x, y, z))][joins(w, x, y, z, side)];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return icons[kind(meta)][0];
    }
}
