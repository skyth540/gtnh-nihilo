package com.skyth.gtnhnihilo.content;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLeavesBase;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.EnumPlantType;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;

import com.skyth.gtnhnihilo.GTNHNihilo;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Stringberry Bush: a berry bush that grows stringberries. It grows up, stacks up to three high, is picked and
 * takes bone meal like Natura's berry bushes, but a full-grown one ripens faster, about every 6 minutes. Meta 0 small,
 * 4 medium, 8 full, 12 ripe, as Natura numbers them, so what other mods do to a berry bush fits this one too.
 */
public class BlockStringberryBush extends BlockLeavesBase implements IPlantable, IGrowable {

    public static final int STEP = 4, FULL = 8, RIPE = 12;
    private static final int MAX_HEIGHT = 3;

    @SideOnly(Side.CLIENT)
    private IIcon fancy, fast, ripeFancy, ripeFast;

    public BlockStringberryBush() {
        super(Material.leaves, false);
        setTickRandomly(true);
        setHardness(0.3f);
        setStepSound(soundTypeGrass);
        setBlockName("gtnhnihilo.stringberry_bush");
        setCreativeTab(SkyContent.TAB);
    }

    /** Gives this bush the bone meal rule Hunger Overhaul has for Natura's berry bushes, if it has one. */
    public static void copyBerryRules() {
        if (!Loader.isModLoaded("HungerOverhaul") || !Loader.isModLoaded("Natura")) return;
        copyRule("ModuleBonemeal", "BonemealModification", "BonemealModifier");
    }

    private static void copyRule(String module, String rule, String register) {
        try {
            Class<?> m = Class.forName("iguanaman.hungeroverhaul.module." + module);
            Object berry = m.getMethod("get" + rule, Class.class)
                .invoke(null, Class.forName("mods.natura.blocks.crops.BerryBush"));
            if (berry != null)
                m.getMethod("register" + register, Class.class, Class.forName("iguanaman.hungeroverhaul.util." + rule))
                    .invoke(null, BlockStringberryBush.class, berry);
        } catch (ReflectiveOperationException e) {
            GTNHNihilo.LOG
                .warn("Hunger Overhaul's berry bush rules not copied to the Stringberry Bush ({})", module, e);
        }
    }

    // ---- growing ----

    @Override
    public void updateTick(World w, int x, int y, int z, Random rand) {
        if (w.isRemote || w.getBlockLightValue(x, y, z) < 8) return;
        int meta = w.getBlockMetadata(x, y, z);
        // a random tick comes about every 68 seconds
        if (meta < RIPE && rand.nextInt(meta < FULL ? 20 : 5) == 0) w.setBlock(x, y, z, this, meta + STEP, 3);
        if (meta >= FULL && rand.nextInt(60) == 0 && height(w, x, y, z) < MAX_HEIGHT && w.isAirBlock(x, y + 1, z))
            w.setBlock(x, y + 1, z, this, 0, 3);
    }

    /** Random Things ticks leaves when the block beside them changes, which would ripen a whole hedge at once. */
    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block neighbor) {}

    /** Bushes in the stack from the ground up to this one. */
    private int height(World w, int x, int y, int z) {
        int h = 1;
        while (w.getBlock(x, y - h, z) == this) h++;
        return h;
    }

    /** Can bone meal be used? */
    @Override
    public boolean func_149851_a(World w, int x, int y, int z, boolean client) {
        return w.getBlockMetadata(x, y, z) < FULL || w.isAirBlock(x, y + 1, z);
    }

    @Override
    public boolean func_149852_a(World w, Random rand, int x, int y, int z) {
        return true;
    }

    /** Bone meal grows it to full size, then sometimes puts a new bush on top. It never ripens it. */
    @Override
    public void func_149853_b(World w, Random rand, int x, int y, int z) {
        int meta = w.getBlockMetadata(x, y, z);
        if (meta < FULL) w.setBlockMetadataWithNotify(x, y, z, Math.min(FULL, meta + STEP * (1 + rand.nextInt(2))), 3);
        else if (w.isAirBlock(x, y + 1, z) && rand.nextInt(3) == 0) w.setBlock(x, y + 1, z, this, 0, 3);
    }

    // ---- picking ----

    private boolean pick(World w, int x, int y, int z, EntityPlayer p) {
        if (w.getBlockMetadata(x, y, z) != RIPE) return false;
        if (w.isRemote) return true;
        w.setBlock(x, y, z, this, FULL, 3);
        EntityItem it = new EntityItem(w, p.posX, p.posY - 1, p.posZ, new ItemStack(SkyContent.stringberry));
        w.spawnEntityInWorld(it);
        if (!(p instanceof FakePlayer)) it.onCollideWithPlayer(p);
        return true;
    }

    @Override
    public void onBlockClicked(World w, int x, int y, int z, EntityPlayer p) {
        pick(w, x, y, z, p);
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        return pick(w, x, y, z, p);
    }

    // ---- planting ----

    @Override
    public boolean canSustainPlant(IBlockAccess w, int x, int y, int z, ForgeDirection side, IPlantable plant) {
        if (plant == this) return w.getBlockMetadata(x, y, z) >= FULL;
        return super.canSustainPlant(w, x, y, z, side, plant);
    }

    @Override
    public EnumPlantType getPlantType(IBlockAccess w, int x, int y, int z) {
        return EnumPlantType.Plains;
    }

    @Override
    public Block getPlant(IBlockAccess w, int x, int y, int z) {
        return this;
    }

    @Override
    public int getPlantMetadata(IBlockAccess w, int x, int y, int z) {
        return 0;
    }

    @Override
    public int getFlammability(IBlockAccess w, int x, int y, int z, ForgeDirection face) {
        return 25;
    }

    @Override
    public int getFireSpreadSpeed(IBlockAccess w, int x, int y, int z, ForgeDirection face) {
        return 4;
    }

    // ---- shape and looks ----

    private static float inset(int meta) {
        return meta < STEP ? 0.25f : meta < FULL ? 0.125f : 0;
    }

    private static float top(int meta) {
        return meta < STEP ? 0.5f : meta < FULL ? 0.75f : 1;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess w, int x, int y, int z) {
        bounds(w.getBlockMetadata(x, y, z));
    }

    /** In the hand and in slots it is a small bush. */
    @Override
    public void setBlockBoundsForItemRender() {
        bounds(0);
    }

    private void bounds(int meta) {
        float in = inset(meta);
        setBlockBounds(in, 0, in, 1 - in, top(meta), 1 - in);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) {
        int meta = w.getBlockMetadata(x, y, z);
        float in = inset(meta);
        return AxisAlignedBB.getBoundingBox(x + in, y, z + in, x + 1 - in, y + top(meta), z + 1 - in);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World w, int x, int y, int z) {
        return getCollisionBoundingBoxFromPool(w, x, y, z);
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
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess w, int x, int y, int z, int side) {
        Block next = w.getBlock(x, y, z);
        if (next == this && w.getBlockMetadata(x, y, z) < FULL) return true;
        boolean hidden = next == this ? Blocks.leaves.isOpaqueCube() : next.isOpaqueCube();
        return !hidden || side != 0 && maxY < 1;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        fancy = r.registerIcon("gtnhnihilo:stringberry_bush_fancy");
        fast = r.registerIcon("gtnhnihilo:stringberry_bush_fast");
        ripeFancy = r.registerIcon("gtnhnihilo:stringberry_bush_ripe_fancy");
        ripeFast = r.registerIcon("gtnhnihilo:stringberry_bush_ripe_fast");
        blockIcon = fancy;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (Blocks.leaves.isOpaqueCube()) return meta == RIPE ? ripeFast : fast;
        return meta == RIPE ? ripeFancy : fancy;
    }

    /** Planted like a berry bush: on the top of soil, or of a full-grown Stringberry Bush. */
    public static class Item extends ItemBlock {

        public Item(Block block) {
            super(block);
        }

        @Override
        public boolean onItemUse(ItemStack s, EntityPlayer p, World w, int x, int y, int z, int side, float hx,
            float hy, float hz) {
            if (side != 1 || !p.canPlayerEdit(x, y, z, side, s) || !p.canPlayerEdit(x, y + 1, z, side, s)) return false;
            BlockStringberryBush bush = (BlockStringberryBush) field_150939_a;
            if (!w.getBlock(x, y, z)
                .canSustainPlant(w, x, y, z, ForgeDirection.UP, bush) || !w.isAirBlock(x, y + 1, z)) return false;
            w.setBlock(x, y + 1, z, bush, 0, 3);
            if (!p.capabilities.isCreativeMode) s.stackSize--;
            if (!w.isRemote) w.playAuxSFX(2001, x, y, z, Block.getIdFromBlock(bush));
            return true;
        }
    }
}
