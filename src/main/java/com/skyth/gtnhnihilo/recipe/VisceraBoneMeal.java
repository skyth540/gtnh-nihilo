package com.skyth.gtnhnihilo.recipe;

import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.oredict.OreDictionary;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.api.enums.ToolDictNames;
import gregtech.api.items.MetaGeneratedTool;
import gregtech.api.util.GTModHandler;
import gregtech.common.tools.ToolHardHammer;

/**
 * Chisel's Viscera as bone meal: broken with a hammer it falls apart, a 50% chance of one bone meal (the block is used
 * up either way); ground with a mortar in the grid it gives one for sure.
 */
public class VisceraBoneMeal {

    public static final float HAMMER_CHANCE = 0.5f;

    /** Null without Chisel. */
    private static Block viscera;

    public static Block viscera() {
        return viscera;
    }

    public static void init() {
        viscera = Block.getBlockFromName("chisel:visceraBlock");
        if (viscera == null) return;
        GTModHandler.addShapelessCraftingRecipe(
            new ItemStack(Items.dye, 1, 15),
            new Object[] { ToolDictNames.craftingToolMortar, new ItemStack(viscera, 1, OreDictionary.WILDCARD_VALUE) });
    }

    @SubscribeEvent
    public void onHarvest(BlockEvent.HarvestDropsEvent e) {
        if (e.world.isRemote || e.harvester == null || e.isSilkTouching || e.block != viscera) return;
        if (!isHammer(e.harvester.getHeldItem())) return;
        e.drops.clear();
        if (e.world.rand.nextFloat() < HAMMER_CHANCE) e.drops.add(new ItemStack(Items.dye, 1, 15));
    }

    /** GT's hammers, by their tool ore name. */
    public static boolean isHammer(ItemStack held) {
        if (held == null) return false;
        if (held.getItem() instanceof MetaGeneratedTool t && t.getToolStats(held) instanceof ToolHardHammer)
            return true;
        for (int id : OreDictionary.getOreIDs(held)) if (ToolDictNames.craftingToolHardHammer.name()
            .equals(OreDictionary.getOreName(id))) return true;
        return false;
    }
}
