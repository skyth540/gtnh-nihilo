package com.skyth.gtnhnihilo.magic;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.skyth.gtnhnihilo.content.SkyContent;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.nodes.INode;
import thaumcraft.api.nodes.NodeModifier;
import thaumcraft.api.nodes.NodeType;
import thaumcraft.common.lib.world.ThaumcraftWorldGenerator;

/**
 * Node Seed: carries the aspects of the phials it was infused with. Used on a block face, it plants a
 * small, pale aura node of exactly those aspects in the air space there, through Thaumcraft's own
 * {@code ThaumcraftWorldGenerator.createNodeAt} (the call world generation and silverwood trees use).
 */
public class ItemNodeSeed extends Item {

    /** The node type and modifier a seed grows into: an ordinary node, pale (slow to recharge). */
    public static final NodeType TYPE = NodeType.NORMAL;
    public static final NodeModifier MODIFIER = NodeModifier.PALE;

    public ItemNodeSeed() {
        setUnlocalizedName("gtnhnihilo.node_seed");
        setTextureName("gtnhnihilo:node_seed");
        setMaxStackSize(16);
        setCreativeTab(SkyContent.TAB);
    }

    /** The aspects a seed will give its node (empty for a blank seed). */
    public static AspectList aspects(ItemStack s) {
        AspectList l = new AspectList();
        if (s != null && s.hasTagCompound()) l.readFromNBT(s.getTagCompound());
        return l;
    }

    /** Whether the seed has aspects. Asked every frame it is drawn, so it only looks at the tag. */
    private static boolean infused(ItemStack s) {
        return s.hasTagCompound() && s.getTagCompound()
            .getTagList("Aspects", 10)
            .tagCount() > 0;
    }

    public static ItemStack withAspects(ItemStack seed, AspectList aspects) {
        ItemStack s = seed.copy();
        s.stackSize = 1;
        NBTTagCompound tag = new NBTTagCompound();
        aspects.writeToNBT(tag);
        s.setTagCompound(tag);
        return s;
    }

    /**
     * Plants a node of {@code aspects} at x, y, z. Only into empty air with no tile entity, so a seed never rewrites
     * an existing node. True if a node stands there afterwards.
     */
    public static boolean plant(World w, int x, int y, int z, AspectList aspects) {
        if (aspects.size() == 0 || y <= 0 || y >= w.getHeight() - 1) return false;
        if (!w.isAirBlock(x, y, z) || w.getTileEntity(x, y, z) != null) return false;
        ThaumcraftWorldGenerator.createNodeAt(w, x, y, z, TYPE, MODIFIER, aspects.copy());
        return w.getTileEntity(x, y, z) instanceof INode;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World w, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        ForgeDirection d = ForgeDirection.getOrientation(side);
        int tx = x + d.offsetX, ty = y + d.offsetY, tz = z + d.offsetZ;
        AspectList aspects = aspects(stack);
        if (aspects.size() == 0) {
            if (!w.isRemote) player.addChatMessage(new ChatComponentTranslation("gtnhnihilo.node_seed.empty"));
            return false;
        }
        if (!player.canPlayerEdit(tx, ty, tz, side, stack)) return false;
        if (!w.isAirBlock(tx, ty, tz) || w.getTileEntity(tx, ty, tz) != null) return false;
        if (w.isRemote) return true;
        if (!plant(w, tx, ty, tz, aspects)) return false;
        w.playSoundEffect(tx + 0.5, ty + 0.5, tz + 0.5, "thaumcraft:craftstart", 0.6f, 1.2f);
        if (!player.capabilities.isCreativeMode) stack.stackSize--;
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack s, int pass) {
        return infused(s);
    }

    @Override
    public EnumRarity getRarity(ItemStack s) {
        return infused(s) ? EnumRarity.uncommon : EnumRarity.common;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item));
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer player, List list, boolean adv) {
        AspectList aspects = aspects(s);
        if (aspects.size() == 0) {
            list.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("gtnhnihilo.tooltip.node_seed_blank"));
            list.add(
                EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocalFormatted(
                    "gtnhnihilo.tooltip.node_seed_blank2",
                    NodeSeedInfusion.PER_PHIAL,
                    NodeSeedInfusion.MAX_PER_ASPECT));
            return;
        }
        list.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("gtnhnihilo.tooltip.node_seed"));
        for (Aspect a : aspects.getAspectsSorted()) list
            .add("  " + EnumChatFormatting.AQUA + a.getName() + EnumChatFormatting.GRAY + " " + aspects.getAmount(a));
        list.add(EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocal("gtnhnihilo.tooltip.node_seed2"));
    }
}
