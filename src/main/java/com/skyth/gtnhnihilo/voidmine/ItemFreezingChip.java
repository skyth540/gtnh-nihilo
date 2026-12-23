package com.skyth.gtnhnihilo.voidmine;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import com.skyth.gtnhnihilo.content.SkyContent;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Used on an Atmospheric Processing Plant's controller, like GT's Maceration Upgrade Chip: see
 * {@link MTEAtmosphericPlant}.
 */
public class ItemFreezingChip extends Item {

    public ItemFreezingChip() {
        setUnlocalizedName("gtnhnihilo.freezing_chip");
        setTextureName("gtnhnihilo:freezing_chip");
        setCreativeTab(SkyContent.TAB);
    }

    @Override
    public EnumRarity getRarity(ItemStack s) {
        return EnumRarity.rare;
    }

    /** So that a sneaking click reaches the controller instead of ending at the item. */
    @Override
    public boolean doesSneakBypassUse(net.minecraft.world.World w, int x, int y, int z, EntityPlayer p) {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings("unchecked")
    public void addInformation(ItemStack s, EntityPlayer p, @SuppressWarnings("rawtypes") List list, boolean adv) {
        for (int i = 1; i <= 2; i++)
            list.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("gtnhnihilo.freezing_chip.tt." + i));
    }
}
