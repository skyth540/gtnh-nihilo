package com.skyth.gtnhnihilo.content;

import java.util.List;

import net.minecraft.block.BlockFalling;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.skyth.gtnhnihilo.client.CrushedSprite;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Rubble: the broken stone of old structures, hammered from the blocks they are built of. Washed in water it gives what
 * their chests hold ({@link com.skyth.gtnhnihilo.recipe.ChestLoot}). Mossy Rubble (mossy cobblestone or mossy stone
 * bricks: dungeons, mineshafts, villages, temples), Brick Rubble (cracked stone bricks: strongholds).
 * Looks like its block ground to grit ({@code client.CrushedSprite}).
 */
public class BlockRubble extends BlockFalling implements ItemBlockVariants.Named {

    public static final int MOSSY = 0, BRICK = 1;
    public static final String[] NAMES = { "mossy", "brick" };

    public BlockRubble() {
        setHardness(0.6f);
        setStepSound(soundTypeGravel);
        setBlockName("gtnhnihilo.rubble");
        setHarvestLevel("shovel", 0);
        setCreativeTab(SkyContent.TAB);
    }

    /** The block its texture is ground from. */
    public static ItemStack source(int meta) {
        return meta == BRICK ? new ItemStack(Blocks.stonebrick, 1, 2) : new ItemStack(Blocks.mossy_cobblestone);
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        for (int i = 0; i < NAMES.length; i++) list.add(new ItemStack(item, 1, i));
    }

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        icons = new IIcon[NAMES.length];
        for (int i = 0; i < NAMES.length; i++) {
            final int meta = i;
            icons[i] = CrushedSprite.register(reg, "rubble_" + NAMES[i], () -> source(meta));
        }
        blockIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return icons[Math.max(0, Math.min(icons.length - 1, meta))];
    }

    @Override
    public String variantName(int meta) {
        return NAMES[Math.max(0, Math.min(NAMES.length - 1, meta))];
    }
}
