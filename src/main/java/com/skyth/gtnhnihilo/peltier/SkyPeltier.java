package com.skyth.gtnhnihilo.peltier;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTUtility;

/**
 * Dimensional Peltier: free power from the heat difference between two places. The Dimensional Peltier Generators
 * (MV, HV and EV single blocks made with Thaumcraft's Magic Mirror) and the Dimensional Peltier Array (EV
 * multiblock). Heat: {@link PeltierHeat}; pairing by name: {@link PeltierLink}.
 * <p>
 * GT MetaTileEntity IDs 17450 (HV generator), 17451 (array), 17452 (MV generator) and 17453 (EV generator): free in
 * GT 5.09.54.277 and the rest of the GTNH 2.9.2 pack.
 */
public final class SkyPeltier {

    public static final int ID_GENERATOR = 17450;
    public static final int ID_ARRAY = 17451;
    /** The MV and EV generators (the HV one keeps 17450). */
    public static final int ID_GENERATOR_MV = 17452, ID_GENERATOR_EV = 17453;

    public static ItemStack generator, generatorMV, generatorEV;
    public static ItemStack array;
    /** Thermoelectric Interface: the Bismuth Telluride layer of the array's slices. */
    public static Block junction;
    /** Peltier Housing: the array's casing. */
    public static Block housing;
    /** NEI-only icons of the Overworld biomes, for the Array calculator. */
    public static Block biomeDisplay;
    /**
     * GT casing texture id of the Peltier Housing (hatches on it take its look): page 94, index 7. No other mod in the
     * pack uses page 94; the self-test checks the slot still holds ours.
     */
    public static final int HOUSING_TEXTURE = 94 * 128 + 7;

    private SkyPeltier() {}

    /** preInit: the casing block and the GT MetaTileEntities. */
    public static void register() {
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new PeltierNet.Ticker());
        junction = new BlockPeltierJunction();
        GameRegistry.registerBlock(junction, ItemBlock.class, "peltier_junction");
        PeltierIcon.init();
        housing = new BlockPeltierHousing();
        biomeDisplay = new BlockBiomeDisplay();
        GameRegistry.registerBlock(biomeDisplay, BlockBiomeDisplay.Item.class, "biome_display");
        GameRegistry.registerBlock(housing, ItemBlock.class, "peltier_housing");
        gregtech.api.interfaces.ITexture[][] pages = gregtech.api.enums.Textures.BlockIcons.casingTexturePages;
        int page = HOUSING_TEXTURE >> 7;
        if (pages[page] == null) pages[page] = new gregtech.api.interfaces.ITexture[128];
        gregtech.api.enums.Textures.BlockIcons
            .setCasingTextureForId(HOUSING_TEXTURE, gregtech.api.render.TextureFactory.of(housing, 0));
        generator = new MTEPeltierGenerator(
            ID_GENERATOR,
            "basicgenerator.gtnhnihilo.peltier",
            "Dimensional Peltier Generator",
            3).getStackForm(1L);
        generatorMV = new MTEPeltierGenerator(
            ID_GENERATOR_MV,
            "basicgenerator.gtnhnihilo.peltier.mv",
            "Basic Dimensional Peltier Generator",
            2).getStackForm(1L);
        generatorEV = new MTEPeltierGenerator(
            ID_GENERATOR_EV,
            "basicgenerator.gtnhnihilo.peltier.ev",
            "Advanced Dimensional Peltier Generator",
            4).getStackForm(1L);
        array = new MTEPeltierArray(ID_ARRAY, "multimachine.gtnhnihilo.peltierarray", "Dimensional Peltier Array")
            .getStackForm(1L);
    }

    /** Bismuth Telluride dust (BartWorks); Bismuth dust without BartWorks. */
    static Object bismuthTelluride(int n) {
        Item i = GameRegistry.findItem("bartworks", "gt.bwMetaGenerateddust");
        return i != null ? new ItemStack(i, n, 31) : new Object[] { OrePrefixes.dust.get(Materials.Bismuth), n };
    }

    /** postInit: the recipes. */
    public static void recipes() {
        // Thermoelectric Interface: HV Assembler (the HV generator needs one), Bismuth Telluride and Gallium Arsenide
        // between annealed copper
        // electrodes, its own EV circuit, PTFE insulation, on a Clean Stainless Steel casing
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Casing_CleanStainlessSteel.get(1L),
                new Object[] { OrePrefixes.circuit.get(Materials.EV), 1 },
                bismuthTelluride(4),
                new Object[] { OrePrefixes.dust.get(Materials.GalliumArsenide), 2 },
                new Object[] { OrePrefixes.foil.get(Materials.AnnealedCopper), 8 },
                new Object[] { OrePrefixes.plate.get(Materials.Polytetrafluoroethylene), 2 },
                GTUtility.getIntegratedCircuit(7))
            .fluidInputs(Materials.SolderingAlloy.getMolten(144))
            .itemOutputs(new ItemStack(junction, 1))
            .duration(20 * 20)
            .eut(TierEU.RECIPE_HV)
            .addTo(RecipeMaps.assemblerRecipes);

        // Peltier Housing: EV Assembler, 2 from titanium plates around a titanium frame, insulated with polyethylene
        GTValues.RA.stdBuilder()
            .itemInputs(
                new Object[] { OrePrefixes.plate.get(Materials.Titanium), 6 },
                new Object[] { OrePrefixes.frameGt.get(Materials.Titanium), 1 },
                new Object[] { OrePrefixes.plate.get(Materials.Polyethylene), 2 },
                GTUtility.getIntegratedCircuit(6))
            .itemOutputs(new ItemStack(housing, 2))
            .duration(5 * 20)
            .eut(TierEU.RECIPE_EV)
            .addTo(RecipeMaps.assemblerRecipes);

        // Dimensional Peltier Array controller: EV Assembler
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_EV.get(1L),
                new Object[] { OrePrefixes.circuit.get(Materials.EV), 4 },
                ItemList.Sensor_EV.get(2L),
                ItemList.Emitter_EV.get(2L),
                new ItemStack(junction, 4),
                new Object[] { OrePrefixes.cableGt04.get(Materials.Aluminium), 4 },
                GTUtility.getIntegratedCircuit(7))
            .itemOutputs(array.copy())
            .duration(60 * 20)
            .eut(TierEU.RECIPE_EV)
            .addTo(RecipeMaps.assemblerRecipes);

        // Dimensional Peltier Generator: the Magic Mirror on an HV hull, GT's machine pattern
        Block magicMirror = GameRegistry.findBlock("Thaumcraft", "blockMirror");
        Object eye = magicMirror != null ? new ItemStack(magicMirror, 1, 0) : ItemList.Emitter_HV.get(1L);
        GTModHandler.addCraftingRecipe(
            generator.copy(),
            GTModHandler.RecipeBits.BITSD,
            new Object[] { "SMS", "KHJ", "WCW", 'M', eye, 'S', ItemList.Sensor_HV.get(1L), 'K',
                ItemList.HV_Coil.get(1L), 'C', OrePrefixes.circuit.get(Materials.EV), 'H', ItemList.Hull_HV.get(1L),
                'W', OrePrefixes.cableGt01.get(Materials.Gold), 'J', new ItemStack(junction, 1) });
        // MV: a bismuth plate in place of the Thermoelectric Interface (an HV part)
        GTModHandler.addCraftingRecipe(
            generatorMV.copy(),
            GTModHandler.RecipeBits.BITSD,
            new Object[] { "SMS", "KHJ", "WCW", 'M', eye, 'S', ItemList.Sensor_MV.get(1L), 'K',
                ItemList.MV_Coil.get(1L), 'C', OrePrefixes.circuit.get(Materials.HV), 'H', ItemList.Hull_MV.get(1L),
                'W', OrePrefixes.cableGt01.get(Materials.Copper), 'J', OrePrefixes.plate.get(Materials.Bismuth) });
        GTModHandler.addCraftingRecipe(
            generatorEV.copy(),
            GTModHandler.RecipeBits.BITSD,
            new Object[] { "SMS", "KHJ", "WCW", 'M', eye, 'S', ItemList.Sensor_EV.get(1L), 'K',
                ItemList.EV_Coil.get(1L), 'C', OrePrefixes.circuit.get(Materials.IV), 'H', ItemList.Hull_EV.get(1L),
                'W', OrePrefixes.cableGt01.get(Materials.Aluminium), 'J', new ItemStack(junction, 1) });
    }
}
