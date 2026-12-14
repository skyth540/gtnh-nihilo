package com.skyth.gtnhnihilo.content;

import java.util.ArrayList;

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
 * Sluice (FTB Sluice, backported and gregified), two blocks long like a bed: the <b>head</b> is a box that holds the
 * fluid with the mesh at its bottom; the <b>foot</b> is the stepped chute in front, where the washings run out.
 * <p>
 * Seven tiers ({@link SluiceTier}), Wooden to Tungstensteel. A block id holds at most two (meta bit 0): the first id
 * keeps Wooden (0) and Bronze (1) as they always were; each metal tier after that has its own id. Metal tiers are
 * drawn with GT's own block texture of the material (frame) and that material's machine casing (floor).
 * <p>
 * Meta: bit 0 variant, bits 1-2 facing (the way the chute points), bit 3 = foot.
 */
public class BlockSluice extends BlockShaped {

    public static final int FOOT = 8;
    private static final int[][] DIRS = { { 0, 1 }, { -1, 0 }, { 0, -1 }, { 1, 0 } };

    /** Tier of variant 0. */
    public final int firstTier;
    private final int variants, meshIcon;

    /** Wooden + Bronze: the original block (id and metas unchanged). */
    public BlockSluice() {
        this(Material.wood, SluiceTier.WOOD, 2);
        setStepSound(soundTypeWood);
        setHardness(1.5f);
        setHarvestLevel("axe", 0, 0);
        setHarvestLevel("pickaxe", 0, 1);
    }

    /** One metal tier per block id. */
    public BlockSluice(int tier) {
        this(Material.iron, tier, 1);
        setStepSound(soundTypeMetal);
        setHardness(4f);
        setResistance(10f);
        setHarvestLevel("pickaxe", 1);
    }

    private BlockSluice(Material m, int firstTier, int variants) {
        super(m, names(firstTier, variants), icons(firstTier, variants));
        this.firstTier = firstTier;
        this.variants = variants;
        this.meshIcon = variants;
        setBlockName("gtnhnihilo.sluice");
    }

    private static String[] names(int first, int n) {
        String[] r = new String[n];
        for (int i = 0; i < n; i++) r[i] = SluiceTier.get(first + i).name;
        return r;
    }

    /** Icons: frame per variant, then the mesh, then floor per variant. */
    private static String[] icons(int first, int n) {
        String[] r = new String[2 * n + 1];
        for (int i = 0; i < n; i++) {
            r[i] = SluiceTier.get(first + i).frameIcon;
            r[n + 1 + i] = SluiceTier.get(first + i).floorIcon;
        }
        r[n] = "gtnhnihilo:sieve_mesh";
        return r;
    }

    @Override
    public int variantOf(int meta) {
        return variants > 1 ? meta & 1 : 0;
    }

    /** Sluice tier of a world meta (head or foot) or item damage. */
    public int tierOf(int meta) {
        return firstTier + variantOf(meta);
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

    /** Box list with the chute pointing +Z, rotated to the facing. */
    @Override
    public int[][] boxes(int meta) {
        int frame = variantOf(meta), floor = variants + 1 + variantOf(meta), mesh = meshIcon;
        int[][] base = isFoot(meta) ? new int[][] {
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
                { 1, 9, 1, 15, 10, 15, mesh } };
        int f = facing(meta);
        int[][] out = new int[base.length][];
        for (int i = 0; i < base.length; i++) out[i] = rotate(base[i], f);
        return out;
    }

    /** The item shows the whole sluice, box and chute, as it stands once placed (no mesh fitted yet). */
    @Override
    public int[][] itemBoxes(int meta) {
        int v = variantOf(meta);
        java.util.List<int[]> l = new java.util.ArrayList<>();
        for (int[] b : boxes(v)) if (b.length <= 6 || b[6] != meshIcon) l.add(b);
        for (int[] b : boxes(v | FOOT)) {
            int[] c = b.clone();
            c[2] += 16;
            c[5] += 16;
            l.add(c);
        }
        return l.toArray(new int[0][]);
    }

    private static int[] rotate(int[] b, int turns) {
        int[] r = b.clone();
        for (int t = 0; t < turns; t++) {
            int x0 = r[0], x1 = r[3], z0 = r[2], z1 = r[5];
            r[0] = 16 - z1;
            r[3] = 16 - z0;
            r[2] = x0;
            r[5] = x1;
        }
        return r;
    }

    @Override
    public int boxColor(IBlockAccess world, int x, int y, int z, int[] box) {
        if (box.length > 6 && box[6] == meshIcon) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileSluice s && s.mesh != null) return ItemMesh.COLORS[ItemMesh.tier(s.mesh)];
            return -1;
        }
        return 0xFFFFFF;
    }

    @Override
    public boolean hasTileEntity(int meta) {
        return !isFoot(meta);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return isFoot(meta) ? null : new TileSluice();
    }

    /** The head block for either half (null if the other half is gone). */
    public static TileSluice head(World world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        if (isFoot(meta)) {
            int[] d = dir(meta);
            x -= d[0];
            z -= d[1];
        }
        TileEntity te = world.getTileEntity(x, y, z);
        return te instanceof TileSluice s ? s : null;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        // the chute points away from the player
        int f = MathHelper.floor_double(placer.rotationYaw * 4f / 360f + 0.5) & 3;
        int meta = variantOf(stack.getItemDamage()) | (f << 1);
        int[] d = DIRS[f];
        int fx = x + d[0], fz = z + d[1];
        if (!world.getBlock(fx, y, fz)
            .isReplaceable(world, fx, y, fz)) {
            // no room for the chute: give the sluice back
            world.setBlockToAir(x, y, z);
            if (!world.isRemote)
                InvUtil.spawn(world, x + 0.5, y + 0.5, z + 0.5, new ItemStack(this, 1, variantOf(meta)));
            return;
        }
        world.setBlockMetadataWithNotify(x, y, z, meta, 2);
        world.setBlock(fx, y, fz, this, meta | FOOT, 3);
    }

    /** Breaking the chute in creative takes the box with it, without dropping the sluice. */
    @Override
    public void onBlockHarvested(World world, int x, int y, int z, int meta,
        net.minecraft.entity.player.EntityPlayer player) {
        if (!world.isRemote && isFoot(meta) && player.capabilities.isCreativeMode) {
            int[] d = dir(meta);
            if (world.getBlock(x - d[0], y, z - d[1]) == this) world.setBlockToAir(x - d[0], y, z - d[1]);
        }
        super.onBlockHarvested(world, x, y, z, meta, player);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        int[] d = dir(meta);
        int ox = isFoot(meta) ? x - d[0] : x + d[0], oz = isFoot(meta) ? z - d[1] : z + d[1];
        super.breakBlock(world, x, y, z, block, meta);
        if (world.getBlock(ox, y, oz) == this) {
            int om = world.getBlockMetadata(ox, y, oz);
            if (isFoot(om) != isFoot(meta) && facing(om) == facing(meta)) {
                if (isFoot(meta)) world.func_147480_a(ox, y, oz, true); // broke the chute: the head drops the item
                else world.setBlockToAir(ox, y, oz);
            }
        }
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> l = new ArrayList<>();
        if (!isFoot(meta)) l.add(new ItemStack(this, 1, variantOf(meta)));
        return l;
    }

    @Override
    public Item getItemDropped(int meta, java.util.Random rand, int fortune) {
        return isFoot(meta) ? null : Item.getItemFromBlock(this);
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z) {
        return new ItemStack(this, 1, variantOf(world.getBlockMetadata(x, y, z)));
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hx, float hy,
        float hz) {
        TileSluice s = head(world, x, y, z);
        return s != null && s.onActivated(player, side);
    }

    /**
     * Sneak-right-click with an item sets a Tungstensteel sluice's filter. Minecraft skips the block when a player
     * sneaks with an item in hand (and would place or use the item instead), so this catches the click first.
     */
    public static class SneakUse {

        @cpw.mods.fml.common.eventhandler.SubscribeEvent
        public void use(net.minecraftforge.event.entity.player.PlayerInteractEvent e) {
            if (e.action != net.minecraftforge.event.entity.player.PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK) return;
            EntityPlayer p = e.entityPlayer;
            ItemStack h = p.getHeldItem();
            if (h == null || !p.isSneaking() || h.getItem() instanceof ItemMesh) return;
            if (!(e.world.getBlock(e.x, e.y, e.z) instanceof BlockSluice)) return;
            TileSluice t = head(e.world, e.x, e.y, e.z);
            if (t == null || !t.info().filter) return;
            e.setCanceled(true);
            if (!e.world.isRemote) t.setFilter(p, h);
        }
    }
}
