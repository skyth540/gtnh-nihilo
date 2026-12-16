package com.skyth.gtnhnihilo.content;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Sieve meshes. The mesh sets the sieve tier: better meshes find rarer ores and find everything a little more often.
 * String, Flint and Bronze are made by hand, each around the one before. From LV on GT's Sifter takes over
 * (SifterVeins).
 * One framed icon per material. Retired, with no recipe and not listed: the Iron Mesh (one already made works as Flint)
 * and the metal meshes from Steel up (they work as Bronze).
 */
public class ItemMesh extends Item {

    public static final String[] NAMES = { "string", "flint", "iron", "bronze", "steel", "aluminium", "stainless",
        "titanium", "tungstensteel" };
    /** Tint of the mesh drawn in a sluice (on a light grey base texture); GT material colours for the metals. */
    public static final int[] COLORS = { 0xe8e0d0, 0x55555c, 0xc8c8c8, 0xffa028, 0x96969b, 0x96d2f5, 0xd7d7e6, 0xdca0f0,
        0x6464a0 };
    public static final int STRING = 0, FLINT = 1, IRON = 2, BRONZE = 3, STEEL = 4, ALUMINIUM = 5, STAINLESS = 6,
        TITANIUM = 7, TUNGSTENSTEEL = 8;
    public static final int MAX_TIER = NAMES.length - 1;

    public ItemMesh() {
        setUnlocalizedName("gtnhnihilo.mesh");

        setHasSubtypes(true);
        setMaxDamage(0);
        setCreativeTab(SkyContent.TAB);
    }

    /** Washing speed of a mesh tier, like an upgraded hammer: 25% faster per step above the String Mesh. */
    public static float speed(int tier) {
        return 1f + 0.25f * Math.max(0, tier);
    }

    /** A batch's ticks with a mesh of this tier. */
    public static int ticks(int baseTicks, int tier) {
        return Math.max(1, Math.round(baseTicks / speed(tier)));
    }

    public static int tier(ItemStack s) {
        if (s == null) return -1;
        int t = Math.max(0, Math.min(MAX_TIER, s.getItemDamage()));
        return t == IRON ? FLINT : Math.min(t, BRONZE);
    }

    /**
     * A mesh that is no longer made: the Iron Mesh (works as Flint), and Steel and up (work as Bronze: from LV on the
     * ores come from GT's Sifter).
     */
    public static boolean retired(int meta) {
        return meta == IRON || meta > BRONZE;
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "item.gtnhnihilo.mesh." + NAMES[Math.max(0, Math.min(MAX_TIER, s.getItemDamage()))];
    }

    @SideOnly(Side.CLIENT)
    private net.minecraft.util.IIcon[] icons;

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(net.minecraft.client.renderer.texture.IIconRegister reg) {
        icons = new net.minecraft.util.IIcon[NAMES.length];
        for (int i = 0; i < NAMES.length; i++) icons[i] = reg.registerIcon("gtnhnihilo:mesh_" + NAMES[i]);
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public net.minecraft.util.IIcon getIconFromDamage(int meta) {
        return icons[Math.max(0, Math.min(MAX_TIER, meta))];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tab, List<ItemStack> list) {
        for (int i = 0; i < NAMES.length; i++) if (!retired(i)) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer player, List list, boolean adv) {
        String g = EnumChatFormatting.GRAY.toString();
        SluiceTier st = SluiceTier.get(SluiceTier.forMesh(tier(s)));
        list.add(g + StatCollector.translateToLocalFormatted("gtnhnihilo.tt.stage", st.stage() + g));
        list.add(g + StatCollector.translateToLocalFormatted("gtnhnihilo.tooltip.mesh_fits", st.coloredName() + g));
        list.add(EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocal("gtnhnihilo.tooltip.mesh2"));
        if (retired(s.getItemDamage())) list.add(
            EnumChatFormatting.RED + StatCollector.translateToLocalFormatted(
                "gtnhnihilo.tooltip.mesh_retired",
                new ItemStack(SkyContent.mesh, 1, tier(s)).getDisplayName()));
    }
}
