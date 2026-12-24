package com.skyth.gtnhnihilo.content;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.material.MaterialLiquid;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StatCollector;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.client.BucketLiquidSprite;
import com.skyth.gtnhnihilo.recipe.Stacks;
import com.skyth.gtnhnihilo.recipe.StoneGenTable;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;

/**
 * Fluids for stone generation. Chorus Juice is new (no mod in the pack has a chorus fluid): the End's
 * signature fluid, from chorus fruit in GT's Fluid Extractor at LV. Every hot or signature fluid of an in-world row
 * that has no world block yet (GT's helium-3, molten lead...) gets a plain {@link BlockSkyFluid}, and every one
 * without a bucket gets a {@link ItemSkyBucket} container, so a source block can be placed like water.
 */
public final class SkyFluids {

    /** Chorus fruit -> chorus juice, Fluid Extractor (LV). 20 fruit per bucket, a bucket = ~12 end stone. */
    public static final int JUICE_PER_FRUIT = 50;

    public static Fluid chorusJuice;
    public static Item bucket;
    /** Bucket meta = index in this list, which follows the stone table's row order. */
    private static final List<String> BUCKET_FLUIDS = new ArrayList<>();
    /** The metas of {@link #BUCKET_FLUIDS} that have our bucket. */
    private static final BitSet HAS_BUCKET = new BitSet();
    /** Our world blocks for fluids (hidden in NEI: NEI lists the fluids themselves). */
    public static final List<Block> FLUID_BLOCKS = new ArrayList<>();

    /** Our own fluid blocks: a non-water liquid, so vanilla lava doesn't turn them to cobblestone anywhere. */
    public static final Material MATERIAL = new MaterialLiquid(MapColor.waterColor);

    private SkyFluids() {}

    public static void preInit() {
        chorusJuice = FluidRegistry.getFluid("chorusjuice");
        if (chorusJuice == null) {
            chorusJuice = new Fluid("chorusjuice") {

                @Override
                public int getColor() {
                    return 0x9A6EA8;
                }
            }.setUnlocalizedName("gtnhnihilo.chorusjuice");
            FluidRegistry.registerFluid(chorusJuice);
        }
        LiquefiedGases.preInit(); // gases become liquids first: those get the blocks and buckets
        BUCKET_FLUIDS.addAll(StoneGenTable.worldFluids());
        for (String name : BUCKET_FLUIDS) {
            Fluid f = FluidRegistry.getFluid(name);
            if (f == null) {
                GTNHNihilo.LOG.info("Stone generation: no fluid '{}' in this pack, its row is off", name);
                continue;
            }
            if (f.getBlock() != null) continue;
            Block b = new BlockSkyFluid(f);
            GameRegistry.registerBlock(b, ItemFluidBlock.class, "fluid_" + name.replaceAll("[^a-zA-Z0-9_]", "_"));
            FLUID_BLOCKS.add(b);
            f.setBlock(b);
        }
        bucket = new ItemSkyBucket();
        GameRegistry.registerItem(bucket, "fluid_bucket");
        if (FMLCommonHandler.instance()
            .getSide()
            .isClient()) {
            MinecraftForge.EVENT_BUS.register(new Icons());
        }
    }

    /** postInit: buckets for the fluids that still have none, and the chorus juice recipe. */
    public static void postInit() {
        LiquefiedGases.postInit();
        for (int i = 0; i < BUCKET_FLUIDS.size(); i++) {
            Fluid f = FluidRegistry.getFluid(BUCKET_FLUIDS.get(i));
            if (f == null || f.getBlock() == null || f.isGaseous()) continue; // a gas can't sit in a bucket
            if (FluidContainerRegistry.fillFluidContainer(new FluidStack(f, 1000), new ItemStack(Items.bucket)) != null)
                continue; // the fluid's own mod has a bucket
            if (FluidContainerRegistry.registerFluidContainer(
                new FluidStack(f, 1000),
                new ItemStack(bucket, 1, i),
                new ItemStack(Items.bucket))) HAS_BUCKET.set(i);
        }
        ItemStack fruit = Stacks.resolve("etfuturum:chorus_fruit", 1);
        if (fruit != null) GTValues.RA.stdBuilder()
            .itemInputs(fruit)
            .fluidOutputs(new FluidStack(chorusJuice, JUICE_PER_FRUIT))
            .duration(32)
            .eut(TierEU.RECIPE_LV)
            .addTo(RecipeMaps.fluidExtractionRecipes);
        else GTNHNihilo.LOG.warn("No Et Futurum chorus fruit: chorus juice has no recipe");
    }

    private static Fluid bucketFluid(int meta) {
        return meta >= 0 && HAS_BUCKET.get(meta) ? FluidRegistry.getFluid(BUCKET_FLUIDS.get(meta)) : null;
    }

    /** A filled bucket of {@code f} (ours or its mod's), or null. For the self-test and quests. */
    public static ItemStack filledBucket(Fluid f) {
        return f == null ? null
            : FluidContainerRegistry.fillFluidContainer(new FluidStack(f, 1000), new ItemStack(Items.bucket));
    }

    /**
     * A fluid of the stone table can stand as a block only where one of its rows forms stone in the world (chorus juice
     * everywhere, helium-3 on the Moon and Mercury...); anywhere else it boils off like water in the Nether.
     */
    public static boolean belongsIn(Fluid f, World w) {
        if (FluidNature.staysLiquid(f, w)) return true;
        boolean used = false;
        for (StoneGenTable.Row r : StoneGenTable.allRows()) {
            if (!r.inWorld || r.hotFluid() != f && !r.isCatalyst(f)) continue;
            used = true;
            if (r.worksIn(w)) return true;
        }
        return !used;
    }

    /** Smoke the players around see (on the server it goes out as a particle packet). */
    public static void smoke(World w, double x, double y, double z, int count) {
        if (w instanceof WorldServer ws)
            ws.func_147487_a("largesmoke", x + 0.5, y + 0.5, z + 0.5, count, 0.3, 0.3, 0.3, 0.0);
        else for (int i = 0; i < count; i++)
            w.spawnParticle("largesmoke", x + Math.random(), y + Math.random(), z + Math.random(), 0, 0, 0);
    }

    /** Vanilla's Nether-water hiss and smoke. */
    public static void boilOff(World w, int x, int y, int z) {
        w.playSoundEffect(
            x + 0.5,
            y + 0.5,
            z + 0.5,
            "random.fizz",
            0.5f,
            2.6f + (w.rand.nextFloat() - w.rand.nextFloat()) * 0.8f);
        smoke(w, x, y, z, 8);
    }

    /** An empty bucket picks up a source of our fluid blocks; vanilla's only takes water and lava. */
    public static final class Scoop {

        @SubscribeEvent
        public void onFill(FillBucketEvent e) {
            if (e.world.isRemote || e.getResult() != Event.Result.DEFAULT
                || e.current == null
                || e.current.getItem() != Items.bucket
                || e.target == null
                || e.target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
            int x = e.target.blockX, y = e.target.blockY, z = e.target.blockZ;
            if (!(e.world.getBlock(x, y, z) instanceof BlockSkyFluid b) || e.world.getBlockMetadata(x, y, z) != 0
                || !e.world.canMineBlock(e.entityPlayer, x, y, z)
                || !e.entityPlayer.canPlayerEdit(x, y, z, e.target.sideHit, e.current)) return;
            ItemStack full = filledBucket(b.getFluid());
            if (full == null) return;
            e.world.setBlockToAir(x, y, z);
            e.result = full;
            e.setResult(Event.Result.ALLOW);
        }
    }

    // ---- the world block ----

    public static class BlockSkyFluid extends BlockFluidClassic {

        public BlockSkyFluid(Fluid fluid) {
            super(fluid, MATERIAL);
            setBlockName("gtnhnihilo.fluid." + fluid.getName());
            setHardness(100f);
            setLightOpacity(3);
            if (fluid.getLuminosity() > 0) setLightLevel(fluid.getLuminosity() / 15f);
            else if (fluid.getTemperature() > 1000) setLightLevel(1f); // molten metal glows like lava
        }

        /** Outside the places its stone forms it boils away on contact, like water in the Nether. */
        @Override
        public void onBlockAdded(World world, int x, int y, int z) {
            if (!world.isRemote && !belongsIn(getFluid(), world)) {
                world.setBlockToAir(x, y, z);
                boilOff(world, x, y, z);
                return;
            }
            super.onBlockAdded(world, x, y, z);
        }

        /** Never washes another liquid away (lava, water, a signature fluid): only air and plants. */
        @Override
        public boolean canDisplace(IBlockAccess world, int x, int y, int z) {
            if (world.getBlock(x, y, z)
                .getMaterial()
                .isLiquid()) return false;
            return super.canDisplace(world, x, y, z);
        }

        @Override
        public boolean displaceIfPossible(World world, int x, int y, int z) {
            if (world.getBlock(x, y, z)
                .getMaterial()
                .isLiquid()) return false;
            return super.displaceIfPossible(world, x, y, z);
        }

        @Override
        public String getLocalizedName() {
            return getFluid().getLocalizedName(new FluidStack(getFluid(), 1000));
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {}

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            IIcon i = side <= 1 ? getFluid().getStillIcon() : getFluid().getFlowingIcon();
            if (i == null) i = getFluid().getStillIcon();
            return i != null ? i : Blocks.water.getIcon(side, meta);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public int getRenderColor(int meta) {
            return getFluid().getColor() & 0xFFFFFF;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public int colorMultiplier(IBlockAccess world, int x, int y, int z) {
            return getFluid().getColor() & 0xFFFFFF;
        }
    }

    // ---- the bucket: one item, a meta per fluid ----

    public static class ItemSkyBucket extends Item {

        public ItemSkyBucket() {
            setHasSubtypes(true);
            setMaxStackSize(1);
            setContainerItem(Items.bucket);
            setUnlocalizedName("gtnhnihilo.fluid_bucket");
            setCreativeTab(SkyContent.TAB);
        }

        @Override
        public String getItemStackDisplayName(ItemStack s) {
            Fluid f = bucketFluid(s.getItemDamage());
            String name = f == null ? "?" : f.getLocalizedName(new FluidStack(f, 1000));
            return StatCollector.translateToLocalFormatted("item.gtnhnihilo.fluid_bucket.name", name);
        }

        @Override
        public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
            Fluid f = bucketFluid(stack.getItemDamage());
            if (f == null || f.getBlock() == null) return stack;
            MovingObjectPosition hit = getMovingObjectPositionFromPlayer(world, player, false);
            if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return stack;
            int x = hit.blockX, y = hit.blockY, z = hit.blockZ;
            if (!world.getBlock(x, y, z)
                .isReplaceable(world, x, y, z)) {
                ForgeDirection d = ForgeDirection.getOrientation(hit.sideHit);
                x += d.offsetX;
                y += d.offsetY;
                z += d.offsetZ;
            }
            if (!world.canMineBlock(player, x, y, z) || !player.canPlayerEdit(x, y, z, hit.sideHit, stack))
                return stack;
            Block there = world.getBlock(x, y, z);
            if (!there.isReplaceable(world, x, y, z) || there.getMaterial()
                .isLiquid() && world.getBlockMetadata(x, y, z) == 0) return stack;
            if (world.isRemote) return stack;
            if (belongsIn(f, world)) world.setBlock(x, y, z, f.getBlock(), 0, 3);
            else boilOff(world, x, y, z); // emptied, like a water bucket in the Nether
            return player.capabilities.isCreativeMode ? stack : new ItemStack(Items.bucket);
        }

        /** The liquid inside the bucket (white, shaded like vanilla water); the fluid colours it. */
        @SideOnly(Side.CLIENT)
        public IIcon liquid;

        @Override
        @SideOnly(Side.CLIENT)
        public void registerIcons(IIconRegister reg) {
            if (reg instanceof TextureMap map) {
                itemIcon = sprite(map, "gtnhnihilo:bucket_base", true);
                liquid = sprite(map, "gtnhnihilo:bucket_fluid_overlay", false);
            } else {
                itemIcon = reg.registerIcon("bucket_empty");
                liquid = reg.registerIcon("gtnhnihilo:bucket_fluid_overlay");
            }
            COLOURS.clear();
        }

        @SideOnly(Side.CLIENT)
        private static IIcon sprite(TextureMap map, String name, boolean base) {
            BucketLiquidSprite s = new BucketLiquidSprite(name, base);
            return map.setTextureEntry(name, s) ? s : map.getTextureExtry(name);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public boolean requiresMultipleRenderPasses() {
            return true;
        }

        @Override
        public int getRenderPasses(int meta) {
            return 2;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(ItemStack s, int pass) {
            return pass == 0 ? itemIcon : liquid;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIconFromDamageForRenderPass(int meta, int pass) {
            return pass == 0 ? itemIcon : liquid;
        }

        /** The bucket stays a bucket; only the liquid takes the fluid's colour. */
        @Override
        @SideOnly(Side.CLIENT)
        public int getColorFromItemStack(ItemStack s, int pass) {
            if (pass == 0) return 0xFFFFFF;
            Fluid f = bucketFluid(s.getItemDamage());
            return f == null ? 0xFFFFFF : COLOURS.computeIfAbsent(f, ItemSkyBucket::colourOf);
        }

        /** Fluid colour per fluid, the way the fluid looks in a tank (cleared when the textures reload). */
        private static final Map<Fluid, Integer> COLOURS = new HashMap<>();

        /**
         * What the fluid looks like: the average of its own still texture times its tint, brightened so the lightest
         * channel is full (the liquid's shading darkens it again). Plain tint when the texture has no pixel data.
         */
        @SideOnly(Side.CLIENT)
        private static int colourOf(Fluid f) {
            int tint = f.getColor() & 0xFFFFFF;
            long r = 0, g = 0, b = 0, n = 0;
            if (f.getStillIcon() instanceof TextureAtlasSprite t && t.getFrameCount() > 0) {
                int[][] frame = t.getFrameTextureData(0);
                if (frame != null && frame.length > 0 && frame[0] != null) for (int p : frame[0]) {
                    if (p >>> 24 < 128) continue;
                    r += p >> 16 & 255;
                    g += p >> 8 & 255;
                    b += p & 255;
                    n++;
                }
            }
            int cr = tint >> 16 & 255, cg = tint >> 8 & 255, cb = tint & 255;
            if (n > 0) {
                cr = (int) (r / n) * cr / 255;
                cg = (int) (g / n) * cg / 255;
                cb = (int) (b / n) * cb / 255;
            }
            int max = Math.max(1, Math.max(cr, Math.max(cg, cb)));
            if (max < 255) {
                cr = cr * 255 / max;
                cg = cg * 255 / max;
                cb = cb * 255 / max;
            }
            return cr << 16 | cg << 8 | cb;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void getSubItems(Item item, CreativeTabs tab, List<ItemStack> list) {
            for (int i = 0; i < BUCKET_FLUIDS.size(); i++)
                if (bucketFluid(i) != null) list.add(new ItemStack(item, 1, i));
        }
    }

    /** Item form of a fluid block: named after the fluid. */
    public static class ItemFluidBlock extends ItemBlock {

        public ItemFluidBlock(Block b) {
            super(b);
        }

        @Override
        public String getItemStackDisplayName(ItemStack s) {
            return field_150939_a instanceof BlockSkyFluid f ? f.getLocalizedName() : super.getItemStackDisplayName(s);
        }
    }

    /** Chorus Juice textures (grey, tinted by the fluid colour where it is drawn). */
    public static class Icons {

        @SubscribeEvent
        @SideOnly(Side.CLIENT)
        public void stitch(TextureStitchEvent.Pre e) {
            if (e.map.getTextureType() != 0 || chorusJuice == null || chorusJuice.getBlock() == null) return;
            if (!(chorusJuice.getBlock() instanceof BlockSkyFluid)) return;
            // Tinkers' glue is a pale, animated liquid: tinted with the juice's colour it flows like a real fluid.
            // Without Tinkers, our own still textures.
            if (Loader.isModLoaded("TConstruct")) chorusJuice
                .setIcons(e.map.registerIcon("tinker:liquid_glue"), e.map.registerIcon("tinker:liquid_glue_flow"));
            else chorusJuice.setIcons(
                e.map.registerIcon("gtnhnihilo:fluids/chorus_juice_still"),
                e.map.registerIcon("gtnhnihilo:fluids/chorus_juice_flow"));
        }
    }
}
