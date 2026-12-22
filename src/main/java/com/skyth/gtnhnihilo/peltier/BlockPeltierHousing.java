package com.skyth.gtnhnihilo.peltier;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Peltier Housing: the Dimensional Peltier Array's outer casing. */
public class BlockPeltierHousing extends BlockPeltierCasing {

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public BlockPeltierHousing() {
        super("peltier_housing");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        icons = connected(r, "peltier_housing/");
        blockIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess w, int x, int y, int z, int side) {
        return icons[joins(w, x, y, z, side)];
    }
}
