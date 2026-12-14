package com.skyth.gtnhnihilo.endgame;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.skyth.gtnhnihilo.content.SkyContent;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.GTValues;

/**
 * Dungeon beacon, one meta per body ({@link DungeonBeacons#SPECS}). Uses the nether star's icon (a beacon's heart)
 * tinted in the body's colour, so no new texture.
 */
public class ItemDungeonBeacon extends Item {

    private static final int[] COLORS = { 0xd8d8d8, 0xe07a4f, 0xb8b0a0, 0xf0dc5a, 0xb8ecff, 0x9aa0c8, 0xe0c0a0 };

    public ItemDungeonBeacon() {
        setUnlocalizedName("gtnhnihilo.dungeon_beacon");
        setTextureName("nether_star");
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
        setCreativeTab(SkyContent.TAB);
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        DungeonBeacons.Spec spec = DungeonBeacons.spec(s.getItemDamage());
        return "item.gtnhnihilo.dungeon_beacon." + (spec == null ? "unknown" : spec.key());
    }

    @Override
    public boolean onItemUse(ItemStack s, EntityPlayer p, World w, int x, int y, int z, int side, float hx, float hy,
        float hz) {
        if (w.isRemote) return true;
        DungeonBeacons.Result r = DungeonBeacons.use(DungeonBeacons.spec(s.getItemDamage()), p, w, x, y, z, side);
        if ((r == DungeonBeacons.Result.BUILT || r == DungeonBeacons.Result.WOKEN) && !p.capabilities.isCreativeMode)
            s.stackSize--;
        return true;
    }

    @Override
    public EnumRarity getRarity(ItemStack s) {
        return EnumRarity.rare;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack s, int pass) {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        int m = s.getItemDamage();
        return m >= 0 && m < COLORS.length ? COLORS[m] : 0xffffff;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (DungeonBeacons.Spec s : DungeonBeacons.SPECS) if (s.available()) list.add(new ItemStack(item, 1, s.meta));
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List list, boolean adv) {
        DungeonBeacons.Spec s = DungeonBeacons.spec(stack.getItemDamage());
        if (s == null) return;
        String g = EnumChatFormatting.GRAY.toString(), a = EnumChatFormatting.AQUA.toString();
        String boss = tr("gtnhnihilo.dungeon_beacon.boss." + s.key());
        list.add(g + tr("gtnhnihilo.dungeon_beacon.tt.builds", a + s.display() + g, a + boss + g));
        list.add(g + tr("gtnhnihilo.dungeon_beacon.tt.loot", a + s.keyTier + g));
        list.add(g + tr("gtnhnihilo.dungeon_beacon.tt.use", a + s.display() + g));
        list.add(
            g + tr(
                "gtnhnihilo.dungeon_beacon.tt.space",
                a + DungeonBeacons.OUTER + "x" + DungeonBeacons.OUTER_H + "x" + DungeonBeacons.OUTER + g));
        list.add(g + tr("gtnhnihilo.dungeon_beacon.tt.again"));
        if (s.meta >= 2 && s.meta <= 4) list.add(g + tr("gtnhnihilo.dungeon_beacon.tt.fireballs"));
        int v = s.voltage();
        list.add(g + tr("gtnhnihilo.tt.stage", GTValues.TIER_COLORS[v] + GTValues.VN[v] + g));
        if (!s.available()) list.add(EnumChatFormatting.RED + tr("gtnhnihilo.dungeon_beacon.tt.missing"));
    }

    private static String tr(String key, Object... args) {
        return StatCollector.translateToLocalFormatted(key, args);
    }
}
