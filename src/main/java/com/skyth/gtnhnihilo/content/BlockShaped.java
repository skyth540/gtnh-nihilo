package com.skyth.gtnhnihilo.content;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Base for the small Stone Age machines: a few variants per block id, drawn as a set of boxes by
 * {@code client.ShapedBlockRenderer}, textured with other blocks' icons so resource packs cover them.
 */
public abstract class BlockShaped extends BlockContainer implements ItemBlockVariants.Named {

    private final String[] names;
    private final String[] iconNames;
    @SideOnly(Side.CLIENT)
    protected IIcon[] icons;

    protected BlockShaped(Material material, String[] names, String[] iconNames) {
        super(material);
        this.names = names;
        this.iconNames = iconNames;
        setCreativeTab(SkyContent.TAB);
    }

    /**
     * Boxes in 1/16ths: {x0,y0,z0,x1,y1,z1[,iconIndex]}. Without an icon index the box uses the meta's icon. The arrays
     * are shared: don't change them.
     */
    public abstract int[][] boxes(int meta);

    /**
     * Boxes drawn for the item (in hand, in slots); the block's own by default. They may reach past one block (a
     * two-block machine shown whole): the item view then scales them down to fit.
     */
    public int[][] itemBoxes(int meta) {
        return boxes(meta);
    }

    @SideOnly(Side.CLIENT)
    public IIcon boxIcon(int meta, int[] box) {
        return box.length > 6 ? icons[box[6]] : getIcon(0, meta);
    }

    /** Tint for one box in the world; -1 hides the box (e.g. no mesh fitted). */
    public int boxColor(IBlockAccess world, int x, int y, int z, int[] box) {
        return 0xFFFFFF;
    }

    /** Variant (item damage) for a world meta; blocks that keep a facing in the meta override this. */
    public int variantOf(int meta) {
        return meta;
    }

    @Override
    public String variantName(int meta) {
        return names[Math.max(0, Math.min(meta, names.length - 1))];
    }

    @Override
    public int getRenderType() {
        return SkyContent.shapedRenderId;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int damageDropped(int meta) {
        return variantOf(meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        for (int i = 0; i < names.length; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        icons = new IIcon[iconNames.length];
        for (int i = 0; i < iconNames.length; i++) icons[i] = reg.registerIcon(iconNames[i]);
        blockIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return icons[Math.max(0, Math.min(variantOf(meta), icons.length - 1))];
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        setBounds(world.getBlockMetadata(x, y, z));
    }

    @Override
    public void setBlockBoundsForItemRender() {
        setBlockBounds(0, 0, 0, 1, 1, 1);
    }

    /**
     * Collision from the real boxes. Without this, Minecraft collides with the block's shared bounds, which change with
     * whatever piece was last looked at (sluice box vs chute, any facing), so the floor under you jumps up and down.
     */
    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addCollisionBoxesToList(World world, int x, int y, int z, AxisAlignedBB mask, List list,
        Entity entity) {
        if (world.getClass()
            .getName()
            .startsWith("com.hfstudio.guidenh.")) {
            // GuideNH outlines the single collision box under the cursor: give its scenes one box, like the
            // in-game selection outline, instead of one wall
            AxisAlignedBB all = getCollisionBoundingBoxFromPool(world, x, y, z);
            if (all != null && mask.intersectsWith(all)) list.add(all);
            return;
        }
        for (int[] b : boxes(world.getBlockMetadata(x, y, z))) {
            AxisAlignedBB bb = AxisAlignedBB.getBoundingBox(
                x + b[0] / 16.0,
                y + b[1] / 16.0,
                z + b[2] / 16.0,
                x + b[3] / 16.0,
                y + b[4] / 16.0,
                z + b[5] / 16.0);
            if (mask.intersectsWith(bb)) list.add(bb);
        }
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBounds(world.getBlockMetadata(x, y, z));
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
        setBounds(world.getBlockMetadata(x, y, z));
        return super.getSelectedBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    public MovingObjectPosition collisionRayTrace(World world, int x, int y, int z, Vec3 from, Vec3 to) {
        setBounds(world.getBlockMetadata(x, y, z));
        return super.collisionRayTrace(world, x, y, z, from, to);
    }

    protected void setBounds(int meta) {
        int[][] b = boxes(meta);
        float x0 = 16, y0 = 16, z0 = 16, x1 = 0, y1 = 0, z1 = 0;
        for (int[] box : b) {
            x0 = Math.min(x0, box[0]);
            y0 = Math.min(y0, box[1]);
            z0 = Math.min(z0, box[2]);
            x1 = Math.max(x1, box[3]);
            y1 = Math.max(y1, box[4]);
            z1 = Math.max(z1, box[5]);
        }
        setBlockBounds(x0 / 16f, y0 / 16f, z0 / 16f, x1 / 16f, y1 / 16f, z1 / 16f);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof IInventory inv) {
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlotOnClosing(i);
                if (s != null) InvUtil.spawn(world, x + 0.5, y + 0.5, z + 0.5, s);
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    /** Right-click handling lives in the tile entity. */
    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hx, float hy,
        float hz) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof IActivatable a) return a.onActivated(player, side);
        return false;
    }

    public interface IActivatable {

        boolean onActivated(EntityPlayer player, int side);
    }
}
