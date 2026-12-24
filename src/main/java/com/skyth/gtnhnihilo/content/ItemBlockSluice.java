package com.skyth.gtnhnihilo.content;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.skyth.gtnhnihilo.recipe.SieveRegistry;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Sluice items: the tier's features in the tooltip. */
public class ItemBlockSluice extends ItemBlockVariants {

    public ItemBlockSluice(Block block) {
        super(block);
    }

    /**
     * No room for the chute: not placed at all, like a bed. Placing it and handing it back would give a second one when
     * a claim cancels the placing, which returns the item too.
     */
    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World world, int x, int y, int z, int side,
        float hx, float hy, float hz, int meta) {
        return BlockSluice.hasRoom(world, x, y, z, player)
            && super.placeBlockAt(stack, player, world, x, y, z, side, hx, hy, hz, meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer player, List list, boolean adv) {
        SluiceTier t = SluiceTier.get(BlockSluice.tierOf(s.getItemDamage()));
        String g = EnumChatFormatting.GRAY.toString();
        String best = new ItemStack(SkyContent.mesh, 1, t.maxMesh).getDisplayName();
        String first = new ItemStack(SkyContent.mesh, 1, ItemMesh.STRING).getDisplayName();
        list.add(g + tr("gtnhnihilo.tt.stage", t.stage() + g));
        list.add(g + tr("gtnhnihilo.sluice.tt.mesh", t.stageColor() + best + g));
        list.add(
            g + tr(
                "gtnhnihilo.sluice.tt.rate1",
                EnumChatFormatting.GOLD + "1" + g,
                EnumChatFormatting.GREEN + String.valueOf(t.ticks / 20) + " s" + g,
                first));
        list.add(g + tr("gtnhnihilo.sluice.tt.mesh_speed", EnumChatFormatting.GREEN + "25%" + g));
        list.add(
            g + tr(
                t.lava ? "gtnhnihilo.sluice.tt.tank_lava" : "gtnhnihilo.sluice.tt.tank",
                EnumChatFormatting.AQUA + String.format("%,d", t.tank) + g,
                EnumChatFormatting.AQUA + String.valueOf(SieveRegistry.FLUID_PER_BLOCK) + g));
        if (t.automated) list.add(g + tr("gtnhnihilo.sluice.tt.auto"));
    }

    private static String tr(String key, Object... args) {
        return StatCollector.translateToLocalFormatted(key, args);
    }
}
