package com.skyth.gtnhnihilo.content;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Sluice meshes, made by hand, each around the one before. A finer mesh finds rarer ores, finds everything a little
 * more often and washes faster. From LV on, GT's Sifter takes over (SifterVeins).
 */
public class ItemMesh extends Item {

    /** Mesh tiers, which are also the item's damage values. 2 is unused. */
    public static final int STRING = 0, FLINT = 1, BRONZE = 3;
    /** Every mesh, coarsest first. */
    public static final int[] TIERS = { STRING, FLINT, BRONZE };
    public static final int MAX_TIER = BRONZE;

    public ItemMesh() {
        setUnlocalizedName("gtnhnihilo.mesh");
        setHasSubtypes(true);
        setMaxDamage(0);
        setCreativeTab(SkyContent.TAB);
    }

    private static int tier(int damage) {
        return damage >= BRONZE ? BRONZE : damage >= FLINT ? FLINT : STRING;
    }

    /** The mesh's tier, -1 for no mesh. */
    public static int tier(ItemStack s) {
        return s == null ? -1 : tier(s.getItemDamage());
    }

    private static String name(int tier) {
        return tier == STRING ? "string" : tier == FLINT ? "flint" : "bronze";
    }

    /** Tint of the mesh drawn in a sluice, on a light grey texture. */
    public static int color(ItemStack s) {
        int tier = tier(s.getItemDamage());
        return tier == STRING ? 0xe8e0d0 : tier == FLINT ? 0x55555c : 0xffa028;
    }

    /** A batch's ticks with a mesh of this tier: 25% faster per tier number above the String Mesh. */
    public static int ticks(int baseTicks, int tier) {
        return Math.max(1, Math.round(baseTicks / (1f + 0.25f * Math.max(0, tier))));
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "item.gtnhnihilo.mesh." + name(tier(s.getItemDamage()));
    }

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        icons = new IIcon[MAX_TIER + 1];
        for (int t : TIERS) icons[t] = reg.registerIcon("gtnhnihilo:mesh_" + name(t));
        itemIcon = icons[STRING];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return icons[tier(damage)];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tab, List<ItemStack> list) {
        for (int t : TIERS) list.add(new ItemStack(item, 1, t));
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
