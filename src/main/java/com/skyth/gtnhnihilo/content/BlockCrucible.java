package com.skyth.gtnhnihilo.content;

import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Wooden Crucible (0, leaves to water), Fired Crucible (1, stone to lava over heat) and Unfired Crucible (2, fired in
 * a furnace; does nothing itself).
 */
public class BlockCrucible extends BlockShaped {

    public static final int UNFIRED = 2;
    private static final int[][] BOXES = { { 2, 0, 2, 14, 2, 14 }, { 1, 2, 1, 15, 15, 3 }, { 1, 2, 13, 15, 15, 15 },
        { 1, 2, 3, 3, 15, 13 }, { 13, 2, 3, 15, 15, 13 } };

    public BlockCrucible() {
        super(
            Material.rock,
            new String[] { "wood", "fired", "unfired" },
            new String[] { "log_oak", "gregtech:iconsets/MACHINE_CASING_DENSEBRICKS", "gtnhnihilo:crucible_unfired" });
        setHardness(2f);
        setStepSound(soundTypeStone);
        setBlockName("gtnhnihilo.crucible");
        setHarvestLevel("axe", 0, 0);
        setHarvestLevel("pickaxe", 0, 1);
    }

    /** The wooden and the unfired one come off by hand, like the Wooden Barrel. */
    @Override
    public boolean canHarvestBlock(EntityPlayer player, int meta) {
        return meta == 0 || meta == UNFIRED || super.canHarvestBlock(player, meta);
    }

    @Override
    public int[][] boxes(int meta) {
        return BOXES;
    }

    @Override
    public boolean hasTileEntity(int meta) {
        return meta != UNFIRED;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return meta == UNFIRED ? null : new TileCrucible();
    }
}
