package com.skyth.gtnhnihilo.content;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

/** Item of a block with variants, one per meta, each with its own name: tile.gtnhnihilo.barrel.wood.name etc. */
public class ItemBlockVariants extends ItemBlock {

    /** A block that names its variants. */
    public interface Named {

        String variantName(int meta);
    }

    public ItemBlockVariants(Block block) {
        super(block);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public int getMetadata(int meta) {
        return meta;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return super.getUnlocalizedName() + "." + ((Named) field_150939_a).variantName(stack.getItemDamage());
    }
}
