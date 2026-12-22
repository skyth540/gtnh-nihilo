package com.skyth.gtnhnihilo.content;

import net.minecraft.block.material.Material;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/** Wooden Barrel (0) and Stone Barrel (1). */
public class BlockBarrel extends BlockShaped {

    private static final int[][] BOXES = { { 1, 0, 1, 15, 1, 15 }, { 1, 1, 1, 15, 16, 2 }, { 1, 1, 14, 15, 16, 15 },
        { 1, 1, 2, 2, 16, 14 }, { 14, 1, 2, 15, 16, 14 } };

    public BlockBarrel() {
        super(Material.wood, new String[] { "wood", "stone" }, new String[] { "planks_oak", "stone" });
        setHardness(2f);
        setStepSound(soundTypeWood);
        setBlockName("gtnhnihilo.barrel");
        setHarvestLevel("axe", 0, 0);
        setHarvestLevel("pickaxe", 0, 1);
    }

    @Override
    public float getBlockHardness(World world, int x, int y, int z) {
        return world.getBlockMetadata(x, y, z) == 1 ? 3f : 2f;
    }

    @Override
    public int[][] boxes(int meta) {
        return BOXES;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileBarrel();
    }
}
