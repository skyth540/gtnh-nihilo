package com.skyth.gtnhnihilo.content;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Sluice items: the tier's features in the tooltip (NEI shows it on the catalyst too). */
public class ItemBlockSluice extends SkyContent.ItemBlockVariants {

    public ItemBlockSluice(Block block) {
        super(block);
    }

    public SluiceTier tier(ItemStack s) {
        return SluiceTier.get(((BlockSluice) field_150939_a).tierOf(s.getItemDamage()));
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer player, List list, boolean adv) {
        SluiceTier t = tier(s);
        String g = EnumChatFormatting.GRAY.toString();
        if (SluiceTier.retired(t.tier)) list.add(EnumChatFormatting.RED + tr("gtnhnihilo.sluice.tt.retired"));
        list.add(g + tr("gtnhnihilo.tt.stage", t.stage() + g));
        list.add(
            g + tr(
                "gtnhnihilo.sluice.tt.mesh",
                SluiceTier.get(SluiceTier.forMesh(t.bestMesh()))
                    .stageColor() + new ItemStack(SkyContent.mesh, 1, t.bestMesh()).getDisplayName()
                    + g));
        String first = new ItemStack(SkyContent.mesh, 1, ItemMesh.STRING).getDisplayName();
        list.add(
            g + tr(
                t.parallel == 1 ? "gtnhnihilo.sluice.tt.rate1" : "gtnhnihilo.sluice.tt.rate",
                EnumChatFormatting.GOLD + String.valueOf(t.parallel) + g,
                EnumChatFormatting.GREEN + seconds(t.ticks) + g,
                first));
        list.add(g + tr("gtnhnihilo.sluice.tt.mesh_speed", EnumChatFormatting.GREEN + "25%" + g));
        list.add(
            g + tr(
                t.lava ? "gtnhnihilo.sluice.tt.tank_lava" : "gtnhnihilo.sluice.tt.tank",
                EnumChatFormatting.AQUA + String.format("%,d", t.tank) + g,
                EnumChatFormatting.AQUA + String.valueOf(com.skyth.gtnhnihilo.recipe.SieveRegistry.FLUID_PER_BLOCK)
                    + g));
        if (t.bonus > 0) list.add(
            g + tr(
                "gtnhnihilo.sluice.tt.bonus",
                EnumChatFormatting.AQUA + String.valueOf(Math.round(t.bonus * 100)) + "%" + g));
        if (t.automated) list.add(g + tr("gtnhnihilo.sluice.tt.auto"));
        if (t.pulls) list.add(g + tr("gtnhnihilo.sluice.tt.pulls"));
        if (t.buffer) list.add(g + tr("gtnhnihilo.sluice.tt.buffer"));
        if (t.filter) list.add(g + tr("gtnhnihilo.sluice.tt.filter"));
    }

    /** Ticks as seconds: "180 s", "52.5 s". */
    private static String seconds(int ticks) {
        return java.math.BigDecimal.valueOf(ticks)
            .divide(java.math.BigDecimal.valueOf(20))
            .stripTrailingZeros()
            .toPlainString() + " s";
    }

    private static String tr(String key, Object... args) {
        return StatCollector.translateToLocalFormatted(key, args);
    }
}
