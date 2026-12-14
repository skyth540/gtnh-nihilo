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
 * Twig, String and Iron are made by hand (Iron is the Stone Age's iron pickaxe: it finds the iron ores); every
 * later metal mesh is Assembler-only (fine wire + rods), so each one follows the GT voltage tier of its metal. One
 * framed icon per material.
 */
public class ItemMesh extends Item {

    public static final String[] NAMES = { "twig", "string", "iron", "bronze", "steel", "aluminium", "stainless",
        "titanium", "tungstensteel" };
    /** Tint of the mesh drawn in a sluice (on a light grey base texture); GT material colours for the metals. */
    public static final int[] COLORS = { 0x7a5a32, 0xe8e0d0, 0xc8c8c8, 0xffa028, 0x96969b, 0x96d2f5, 0xd7d7e6, 0xdca0f0,
        0x6464a0 };
    public static final int TWIG = 0, STRING = 1, IRON = 2, BRONZE = 3, STEEL = 4, ALUMINIUM = 5, STAINLESS = 6,
        TITANIUM = 7, TUNGSTENSTEEL = 8;
    public static final int MAX_TIER = NAMES.length - 1;

    public ItemMesh() {
        setUnlocalizedName("gtnhnihilo.mesh");

        setHasSubtypes(true);
        setMaxDamage(0);
        setCreativeTab(SkyContent.TAB);
    }

    /** Washing speed of a mesh tier, like an upgraded hammer: 25% faster per step above the Twig Mesh. */
    public static float speed(int tier) {
        return 1f + 0.25f * Math.max(0, tier);
    }

    /** A batch's ticks with a mesh of this tier. */
    public static int ticks(int baseTicks, int tier) {
        return Math.max(1, Math.round(baseTicks / speed(tier)));
    }

    public static int tier(ItemStack s) {
        return s == null ? -1 : Math.max(0, Math.min(MAX_TIER, s.getItemDamage()));
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "item.gtnhnihilo.mesh." + NAMES[tier(s)];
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
        for (int i = 0; i < NAMES.length; i++) list.add(new ItemStack(item, 1, i));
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
    }
}
