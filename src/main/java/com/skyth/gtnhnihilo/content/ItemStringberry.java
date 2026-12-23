package com.skyth.gtnhnihilo.content;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.skyth.gtnhnihilo.recipe.Stacks;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTUtility;

/**
 * The Stringberry Bush's berry. It is food like Natura's berries: a quick bite that can be eaten when not hungry. It
 * makes string in the same recipes as cotton: three in the grid, or one in the Wiremill or the Assembler.
 */
public class ItemStringberry extends ItemFood {

    public static final String ORE = "cropStringberry";

    public ItemStringberry() {
        super(1, 0.4f, false);
        setAlwaysEdible();
        setUnlocalizedName("gtnhnihilo.stringberry");
        setTextureName("gtnhnihilo:stringberry");
        setCreativeTab(SkyContent.TAB);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (p.canEat(true) && p.getFoodStats()
            .getSaturationLevel() < 18) p.setItemInUse(s, getMaxItemUseDuration(s));
        return s;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack s) {
        return 16;
    }

    /** The names every berry has, so it goes into juice, fruit salad and the like; and cotton's, for woven cotton. */
    static void registerOres(ItemStringberry berry) {
        for (String ore : new String[] { "cropCotton", "listAllberry", "listAllfruit" })
            OreDictionary.registerOre(ore, berry);
    }

    static void recipes(ItemStringberry berry) {
        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(berry))
            .itemOutputs(new ItemStack(Items.string))
            .duration(10 * 20)
            .eut(7)
            .addTo(RecipeMaps.wiremillRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(berry), GTUtility.getIntegratedCircuit(1))
            .itemOutputs(new ItemStack(Items.string))
            .duration(10 * 20)
            .eut(24)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    /**
     * What has to wait for other mods: GTNH clears the grid's string recipes and adds its own, and Avaritia's Ultimate
     * Stew takes its ingredients from all the crop names there are, so one more would change it.
     */
    public static void loadComplete() {
        ItemStringberry berry = SkyContent.stringberry;
        if (berry == null) return;
        OreDictionary.registerOre(ORE, berry);
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(Items.string), berry, berry, berry));
        // the Assembler's woven cotton takes any cropCotton, the one in the grid names its cotton
        ItemStack woven = Stacks.resolve("harvestcraft:wovencottonItem@0", 1);
        if (woven != null) GameRegistry
            .addRecipe(new ShapedOreRecipe(woven, "SBS", "BSB", "SBS", 'S', new ItemStack(Items.string), 'B', berry));
    }
}
