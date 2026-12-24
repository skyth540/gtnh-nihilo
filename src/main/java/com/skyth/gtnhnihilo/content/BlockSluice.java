package com.skyth.gtnhnihilo.content;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * Wooden and Bronze Sluice ({@link SluiceTier}), two blocks long like a bed: the <b>head</b> is a box that holds the
 * fluid with the mesh at its bottom; the <b>foot</b> is the stepped chute in front, where the washings run out.
 * <p>
 * Meta: bit 0 tier, bits 1-2 facing (the way the chute points), bit 3 = foot.
 */
public class BlockSluice extends BlockShaped {

    public static final int FOOT = 8;
    private static final int[][] DIRS = { { 0, 1 }, { -1, 0 }, { 0, -1 }, { 1, 0 } };
    /** Icon indexes: the frames are 0 and 1 (the tier), then the mesh, then the floors. */
    private static final int MESH = 2, FLOOR = 3;
    /** Boxes by meta, and of the item by tier. */
    private static final int[][][] BOXES = new int[16][][], ITEM_BOXES = { buildItem(0), buildItem(1) };
    static {
        for (int meta = 0; meta < BOXES.length; meta++) BOXES[meta] = build(meta);
    }

    public BlockSluice() {
        super(
            Material.wood,
            new String[] { SluiceTier.get(0).name, SluiceTier.get(1).name },
            new String[] { SluiceTier.get(0).frameIcon, SluiceTier.get(1).frameIcon, "gtnhnihilo:sieve_mesh",
                SluiceTier.get(0).floorIcon, SluiceTier.get(1).floorIcon });
        setBlockName("gtnhnihilo.sluice");
        setStepSound(soundTypeWood);
        setHardness(1.5f);
        setHarvestLevel("axe", 0, 0);
        setHarvestLevel("pickaxe", 0, 1);
    }

    /** Sluice tier of a world meta (head or foot) or item damage. */
    public static int tierOf(int meta) {
        return meta & 1;
    }

    @Override
    public int variantOf(int meta) {
        return tierOf(meta);
    }

    public static int facing(int meta) {
        return (meta >> 1) & 3;
    }

    public static boolean isFoot(int meta) {
        return (meta & FOOT) != 0;
    }

    /** Direction (dx, dz) the chute points for this meta. */
    public static int[] dir(int meta) {
        return DIRS[facing(meta)];
    }

    @Override
    public int[][] boxes(int meta) {
        return BOXES[meta];
    }

    /** Box list with the chute pointing +Z, rotated to the facing. */
    private static int[][] build(int meta) {
        int frame = tierOf(meta), floor = FLOOR + frame;
        int[][] boxes = isFoot(meta) ? new int[][] {
            // stepped chute floor, carrying on from the box floor (y 8) down to y 4
            { 1, 7, 0, 15, 8, 4, floor }, { 1, 6, 4, 15, 7, 8, floor }, { 1, 5, 8, 15, 6, 12, floor },
            { 1, 4, 12, 15, 5, 16, floor },
            // stepped side rails
            { 0, 6, 0, 1, 11, 8, frame }, { 15, 6, 0, 16, 11, 8, frame }, { 0, 4, 8, 1, 9, 16, frame },
            { 15, 4, 8, 16, 9, 16, frame },
            // short front legs
            { 1, 0, 12, 3, 4, 14, frame }, { 13, 0, 12, 15, 4, 14, frame } }
            : new int[][] {
                // legs
                { 1, 0, 1, 3, 8, 3, frame }, { 13, 0, 1, 15, 8, 3, frame }, { 1, 0, 13, 3, 8, 15, frame },
                { 13, 0, 13, 15, 8, 15, frame },
                // box: floor, back, sides, front lip with the outflow gap under it
                { 0, 8, 0, 16, 9, 16, floor }, { 0, 9, 0, 16, 16, 1, frame }, { 0, 9, 1, 1, 16, 16, frame },
                { 15, 9, 1, 16, 16, 16, frame }, { 1, 13, 15, 15, 16, 16, frame },
                // mesh on the box floor
                { 1, 9, 1, 15, 10, 15, MESH } };
        for (int[] b : boxes) for (int turn = facing(meta); turn > 0; turn--) rotate(b);
        return boxes;
    }

    /** A quarter turn, from one facing to the next. */
    private static void rotate(int[] b) {
        int x0 = b[0], x1 = b[3], z0 = b[2], z1 = b[5];
        b[0] = 16 - z1;
        b[3] = 16 - z0;
        b[2] = x0;
        b[5] = x1;
    }

    /** The item shows the whole sluice, box and chute, without a mesh. */
    @Override
    public int[][] itemBoxes(int meta) {
        return ITEM_BOXES[tierOf(meta)];
    }

    private static int[][] buildItem(int tier) {
        List<int[]> l = new ArrayList<>();
        for (int[] b : build(tier)) if (b[6] != MESH) l.add(b);
        for (int[] b : build(tier | FOOT)) {
            b[2] += 16;
            b[5] += 16;
            l.add(b);
        }
        return l.toArray(new int[0][]);
    }

    @Override
    public int boxColor(IBlockAccess world, int x, int y, int z, int[] box) {
        if (box[6] != MESH) return 0xFFFFFF;
        return world.getTileEntity(x, y, z) instanceof TileSluice s && s.mesh != null ? ItemMesh.color(s.mesh) : -1;
    }

    @Override
    public boolean hasTileEntity(int meta) {
        return !isFoot(meta);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return isFoot(meta) ? null : new TileSluice();
    }

    /** The sluice that the head or foot at x, y, z belongs to (null if its head is gone). */
    public static TileSluice head(World world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        if (isFoot(meta)) {
            int[] d = dir(meta);
            x -= d[0];
            z -= d[1];
        }
        return world.getTileEntity(x, y, z) instanceof TileSluice s ? s : null;
    }

    /** The chute points away from whoever places the sluice. */
    private static int facingFor(EntityLivingBase placer) {
        return MathHelper.floor_double(placer.rotationYaw * 4f / 360f + 0.5) & 3;
    }

    /** Whether a sluice this player sets down at x, y, z has room for its chute. */
    static boolean hasRoom(World world, int x, int y, int z, EntityLivingBase placer) {
        int[] d = DIRS[facingFor(placer)];
        int fx = x + d[0], fz = z + d[1];
        return world.getBlock(fx, y, fz)
            .isReplaceable(world, fx, y, fz);
    }

    /** Its two halves can't be pushed apart. */
    @Override
    public int getMobilityFlag() {
        return 2;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int meta = tierOf(stack.getItemDamage()) | (facingFor(placer) << 1);
        int[] d = dir(meta);
        int fx = x + d[0], fz = z + d[1];
        if (!hasRoom(world, x, y, z, placer)) {
            // set down by something other than its item, which checks first: give the sluice back
            world.setBlockToAir(x, y, z);
            InvUtil.spawn(world, x + 0.5, y + 0.5, z + 0.5, new ItemStack(this, 1, tierOf(meta)));
            return;
        }
        world.setBlockMetadataWithNotify(x, y, z, meta, 2);
        world.setBlock(fx, y, fz, this, meta | FOOT, 3);
    }

    /** Breaking the chute in creative takes the box with it, without dropping the sluice. */
    @Override
    public void onBlockHarvested(World world, int x, int y, int z, int meta, EntityPlayer player) {
        if (!world.isRemote && isFoot(meta) && player.capabilities.isCreativeMode) {
            int[] d = dir(meta);
            if (world.getBlock(x - d[0], y, z - d[1]) == this) world.setBlockToAir(x - d[0], y, z - d[1]);
        }
        super.onBlockHarvested(world, x, y, z, meta, player);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        if (world.getTileEntity(x, y, z) instanceof TileSluice s) s.dropMeshAndContents();
        super.breakBlock(world, x, y, z, block, meta);
        // the other half goes too
        int[] d = dir(meta);
        boolean foot = isFoot(meta);
        int ox = foot ? x - d[0] : x + d[0], oz = foot ? z - d[1] : z + d[1];
        if (world.getBlock(ox, y, oz) != this || world.getBlockMetadata(ox, y, oz) != (meta ^ FOOT)) return;
        if (foot) world.func_147480_a(ox, y, oz, true); // the head drops the item
        else world.setBlockToAir(ox, y, oz);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> l = new ArrayList<>();
        if (!isFoot(meta)) l.add(new ItemStack(this, 1, tierOf(meta)));
        return l;
    }

    @Override
    public Item getItemDropped(int meta, Random rand, int fortune) {
        return isFoot(meta) ? null : Item.getItemFromBlock(this);
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z) {
        return new ItemStack(this, 1, tierOf(world.getBlockMetadata(x, y, z)));
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hx, float hy,
        float hz) {
        TileSluice s = head(world, x, y, z);
        return s != null && s.onActivated(player, side);
    }
}
