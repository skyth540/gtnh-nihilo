package com.skyth.gtnhnihilo.content;

import net.minecraft.block.BlockGravel;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import com.skyth.gtnhnihilo.recipe.TwilightPool;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Twilight Gravel: gravel with Twilight Forest roots in it. A sluice washes it into the Twilight Forest's ores. Gravel
 * that drops as an item in the Twilight Forest (mined, hammered, thrown, anything) turns into Twilight Gravel, and
 * Twilight Gravel that drops anywhere else turns back into gravel.
 */
public class BlockTwilightGravel extends BlockGravel {

    public BlockTwilightGravel() {
        setHardness(0.6f);
        setStepSound(soundTypeGravel);
        setBlockName("gtnhnihilo.twilight_gravel");
        setBlockTextureName("gtnhnihilo:twilight_gravel");
        setCreativeTab(SkyContent.TAB);
        setHarvestLevel("shovel", 0);
    }

    /** Swaps gravel items by where they land. */
    public static class Swap {

        @SubscribeEvent
        public void onJoin(EntityJoinWorldEvent e) {
            if (e.world.isRemote || !(e.entity instanceof EntityItem) || SkyContent.twilightGravel == null) return;
            EntityItem it = (EntityItem) e.entity;
            ItemStack s = it.getEntityItem();
            if (s == null) return;
            ItemStack to = swapped(s, e.world.provider.dimensionId == TwilightPool.twilightDimension());
            if (to != s) it.setEntityItemStack(to);
        }
    }

    /** The stack as it should be in the TF (tf) or anywhere else; the same stack if nothing changes. */
    public static ItemStack swapped(ItemStack s, boolean tf) {
        Item gravel = Item.getItemFromBlock(Blocks.gravel), twilight = Item.getItemFromBlock(SkyContent.twilightGravel);
        if (tf && s.getItem() == gravel) return new ItemStack(twilight, s.stackSize);
        if (!tf && s.getItem() == twilight) return new ItemStack(gravel, s.stackSize);
        return s;
    }
}
