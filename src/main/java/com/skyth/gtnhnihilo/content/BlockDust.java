package com.skyth.gtnhnihilo.content;

import net.minecraft.block.BlockFalling;

/** Dust: hammered sand, or 3x3 GT Stone Dust. Sieves into the dust pool; barrel + water turns it to clay. */
public class BlockDust extends BlockFalling {

    public BlockDust() {
        super();
        setHardness(0.4f);
        setStepSound(soundTypeSand);
        setBlockName("gtnhnihilo.dust");
        setBlockTextureName("gtnhnihilo:dust");
        setHarvestLevel("shovel", 0);
        setCreativeTab(SkyContent.TAB);
    }
}
