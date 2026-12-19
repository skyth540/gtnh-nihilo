package com.skyth.gtnhnihilo.content;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFalling;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.skyth.gtnhnihilo.recipe.Stacks;
import com.skyth.gtnhnihilo.world.PlanetStones;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Crushed stone blocks, the Nether's, the End's and every planet's gravel: the stone in a Forge Hammer (or mined with
 * GT's hammer), and a planet stone in the Macerator too. Macerated, one gives one dust. The sluice washes crushed
 * netherrack; GT's Sifter sifts all of them for their dimension's veins (SifterVeins).
 * <p>
 * Each one is drawn from its own stone's texture with gravel's grain on it, made when the block atlas is stitched
 * ({@code client.CrushedSprite}), so a resource pack's stones carry over.
 * <p>
 * Meta order is save data: only ever append.
 */
public class BlockCrushed extends BlockFalling {

    public static final class Entry {

        public final int meta;
        public final String name;
        /** Its stone's dust (item spec, see {@link Stacks}); empty if it has none. */
        public final String dust;
        /** Planet body (PlanetStones name) or null. */
        public final String body;
        /** galacticgreg DimensionDef enum name of the body, or null. */
        public final String dimDef;

        Entry(int meta, String name, String dust, String body, String dimDef) {
            this.meta = meta;
            this.name = name;
            this.dust = dust;
            this.body = body;
            this.dimDef = dimDef;
        }

        public ItemStack stack(int n) {
            return SkyContent.crushed == null ? null : new ItemStack(SkyContent.crushed, n, meta);
        }

        /** Its stone's dust, or null (Horus and Anubis have none). */
        public ItemStack dustStack(int n) {
            return dust.isEmpty() || !Stacks.exists(dust) ? null : Stacks.resolve(dust, n);
        }

        /** The stone it is crushed from (texture source), or null if its mod is missing. */
        public ItemStack stone() {
            if (meta == NETHERRACK) return new ItemStack(Blocks.netherrack);
            if (meta == END_STONE) return new ItemStack(Blocks.end_stone);
            PlanetStones.Body b = PlanetStones.byName(body);
            return b == null ? null : b.stack(1);
        }
    }

    public static final int NETHERRACK = 0, END_STONE = 1;

    // spotless:off
    public static final Entry[] ENTRIES = {
        new Entry(0, "netherrack", "ore:dustNetherrack", null, null),
        new Entry(1, "end_stone", "ore:dustEndstone", null, null),
        // the planet stones whose crushed stone a mesh reaches (rocket tier 4 at most, Tungstensteel)
        new Entry(2, "moon", "dreamcraft:MoonStoneDust", "moon", "Moon"),
        new Entry(3, "mars", "dreamcraft:MarsStoneDust", "mars", "Mars"),
        new Entry(4, "phobos", "dreamcraft:PhobosStoneDust", "phobos", "Phobos"),
        new Entry(5, "deimos", "dreamcraft:DeimosStoneDust", "deimos", "Deimos"),
        new Entry(6, "asteroids", "dreamcraft:AsteroidsStoneDust", "asteroids", "Asteroids"),
        new Entry(7, "ceres", "dreamcraft:CeresStoneDust", "ceres", "Ceres"),
        new Entry(8, "europa", "dreamcraft:EuropaStoneDust", "europa", "Europa"),
        new Entry(9, "ganymede", "dreamcraft:GanymedeStoneDust", "ganymed", "Ganymede"),
        new Entry(10, "callisto", "dreamcraft:CallistoStoneDust", "callisto", "Callisto"),
        new Entry(11, "io", "dreamcraft:IoStoneDust", "iojupiter", "Io"),
        new Entry(12, "venus", "dreamcraft:VenusStoneDust", "venus", "Venus"),
        new Entry(13, "mercury", "dreamcraft:MercuryStoneDust", "mercury", "Mercury"),
        // every other planet stone (the Sifter reaches them all)
        new Entry(14, "enceladus", "dreamcraft:EnceladusStoneDust", "enceladus", null),
        new Entry(15, "titan", "dreamcraft:TitanStoneDust", "titan", null),
        new Entry(16, "miranda", "dreamcraft:MirandaStoneDust", "miranda", null),
        new Entry(17, "oberon", "dreamcraft:OberonStoneDust", "oberon", null),
        new Entry(18, "proteus", "dreamcraft:ProteusStoneDust", "proteus", null),
        new Entry(19, "triton", "dreamcraft:TritonStoneDust", "triton", null),
        new Entry(20, "pluto", "dreamcraft:PlutoStoneDust", "pluto", null),
        new Entry(21, "haumea", "dreamcraft:HaumeaStoneDust", "haumea", null),
        new Entry(22, "makemake", "dreamcraft:MakeMakeStoneDust", "makemake", null),
        new Entry(23, "centauribb", "dreamcraft:CentauriAStoneDust", "centauribb", null),
        new Entry(24, "tcetie", "dreamcraft:TCetiEStoneDust", "tcetie", null),
        new Entry(25, "vega1", "dreamcraft:VegaBStoneDust", "vega1", null),
        new Entry(26, "barnarda4", "dreamcraft:BarnardaEStoneDust", "barnarda4", null),
        new Entry(27, "barnarda5", "dreamcraft:BarnardaFStoneDust", "barnarda5", null),
        new Entry(28, "horus", "", "horus", null),
        new Entry(29, "anubis", "", "anubis", null) }; // Anubis and Maahes share a stone
    // spotless:on

    /**
     * The ore pools' scale: a crushed block sifts to 4 dusts' worth of ore (one stone hammered, the yield of the old
     * 2x2 block kept). It macerates to 1 dust.
     */
    public static final int DUST_PER_BLOCK = 4;

    /** The crushed block of a stone (planet stone, netherrack, end stone), or null. */
    public static Entry forStone(ItemStack stone) {
        if (stone == null) return null;
        for (Entry e : ENTRIES) {
            ItemStack s = e.stone();
            if (s != null && s.getItem() == stone.getItem() && s.getItemDamage() == stone.getItemDamage()) return e;
        }
        return null;
    }

    public static Entry entry(int meta) {
        return ENTRIES[Math.max(0, Math.min(ENTRIES.length - 1, meta))];
    }

    /** The crushed block of a planet body's galacticgreg DimensionDef name, or null. */
    public static Entry forDimDef(String dimDef) {
        for (Entry e : ENTRIES) if (dimDef.equals(e.dimDef)) return e;
        return null;
    }

    public BlockCrushed() {
        super();
        setHardness(0.6f);
        setStepSound(soundTypeGravel);
        setBlockName("gtnhnihilo.crushed");
        setHarvestLevel("shovel", 0);
        setCreativeTab(SkyContent.TAB);
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        for (Entry e : ENTRIES) list.add(new ItemStack(item, 1, e.meta));
    }

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(net.minecraft.client.renderer.texture.IIconRegister reg) {
        icons = new IIcon[ENTRIES.length];
        for (Entry e : ENTRIES) icons[e.meta] = com.skyth.gtnhnihilo.client.CrushedSprite.register(reg, e);
        blockIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return icons[Math.max(0, Math.min(icons.length - 1, meta))];
    }

    /** tile.gtnhnihilo.crushed.netherrack.name etc. */
    public static class ItemBlockCrushed extends ItemBlock {

        public ItemBlockCrushed(Block block) {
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
            return super.getUnlocalizedName() + "." + entry(stack.getItemDamage()).name;
        }
    }
}
