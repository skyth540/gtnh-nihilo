package com.skyth.gtnhnihilo.voidmine;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.recipe.SkyRecipeMaps;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.objects.GTUODimension;
import gregtech.api.objects.GTUOFluid;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBackend;
import gregtech.api.recipe.RecipeMapBuilder;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTUtility;

/**
 * Void machines: Void Extractor (LV-EV), Void Pump (MV multiblock), Void Excavator (IV multiblock). All pools are GT's
 * own (see {@link VoidTables}); the NEI pages are GT recipe maps filled from them.
 * <p>
 * GT MetaTileEntity IDs {@link #ID_EXTRACTOR_LV}..{@link #ID_EXCAVATOR} (17420-17425): free in GT 5.09.54.277 and the
 * rest of the GTNH 2.9.2 pack; 17401/17402 are the Bricked Blast Furnace's, 17403-17419 left for other GTNHNihilo
 * machines.
 */
public final class SkyVoid {

    public static final int ID_EXTRACTOR_LV = 17420; // LV, MV, HV, EV = 17420..17423
    public static final int ID_PUMP = 17424;
    public static final int ID_EXCAVATOR = 17425;
    public static final String[] TIER_NAMES = { "", "LV", "MV", "HV", "EV" };

    /** extractors[1..4] = LV..EV */
    public static final ItemStack[] extractors = new ItemStack[5];
    public static ItemStack pump;
    public static ItemStack excavator;

    /** Ores per dimension: one page per dimension (the dimension's NEI icon in, its Raw Ores out). */
    public static RecipeMap<RecipeMapBackend> VOID_ORES;
    /** Fluids per dimension: one page per fluid (circuit in, litres per second out). */
    public static RecipeMap<RecipeMapBackend> VOID_FLUIDS;

    private SkyVoid() {}

    private static ItemStack machine(int id) {
        return new ItemStack(GregTechAPI.sBlockMachines, 1, id);
    }

    /** NEI order of the Void Ores pages: by rocket tier, so they follow progression. */
    private static final Map<GTRecipe, Integer> ORE_ORDER = new IdentityHashMap<>();

    /** preInit: GT MetaTileEntities and the NEI maps (built here so their owner mod is GTNHNihilo). */
    public static void register() {
        VOID_ORES = RecipeMapBuilder.of("gtnhnihilo.recipe.voidores")
            .maxIO(1, 256, 0, 0)
            .minInputs(0, 0)
            .frontend(SkyRecipeMaps.SieveFrontend::new)
            .neiRecipeComparator(Comparator.comparingInt(r -> ORE_ORDER.getOrDefault(r, Integer.MAX_VALUE)))
            .neiHandlerInfo(b -> b.setDisplayStack(machine(ID_EXTRACTOR_LV)))
            .build();
        VOID_FLUIDS = RecipeMapBuilder.of("gtnhnihilo.recipe.voidfluids")
            .maxIO(1, 0, 0, 1)
            .minInputs(1, 0)
            .neiHandlerInfo(b -> b.setDisplayStack(machine(ID_PUMP)))
            .frontend(SkyRecipeMaps.NoLogoFrontend::new) // a normal page: EU, usage, time
            .build();

        for (int t = 1; t <= 4; t++) extractors[t] = new MTEVoidExtractor(
            ID_EXTRACTOR_LV + t - 1,
            "basicmachine.gtnhnihilo.voidextractor.tier." + t,
            TIER_NAMES[t] + " Void Extractor",
            t).getStackForm(1L);
        pump = new MTEVoidPump(ID_PUMP, "multimachine.gtnhnihilo.voidpump", "Void Pump").getStackForm(1L);
        excavator = new MTEVoidExcavator(ID_EXCAVATOR, "multimachine.gtnhnihilo.voidexcavator", "Void Excavator")
            .getStackForm(1L);
    }

    /**
     * postInit: GTNH-style recipes. Extractor in the grid around a machine hull; multiblock controllers in the
     * Assembler.
     */
    public static void recipes() {
        ItemList[] hull = { null, ItemList.Hull_LV, ItemList.Hull_MV, ItemList.Hull_HV, ItemList.Hull_EV };
        ItemList[] pumps = { null, ItemList.Electric_Pump_LV, ItemList.Electric_Pump_MV, ItemList.Electric_Pump_HV,
            ItemList.Electric_Pump_EV };
        ItemList[] motors = { null, ItemList.Electric_Motor_LV, ItemList.Electric_Motor_MV, ItemList.Electric_Motor_HV,
            ItemList.Electric_Motor_EV };
        Materials[] circuits = { null, Materials.LV, Materials.MV, Materials.HV, Materials.EV };
        Materials[] cables = { null, Materials.Tin, Materials.Copper, Materials.Gold, Materials.Aluminium };
        for (int t = 1; t <= 4; t++) {
            // GT basic-machine pattern (like the Miner): pump + Item Filter on top, circuits beside the hull, motors +
            // cable
            GTModHandler.addCraftingRecipe(
                extractors[t].copy(),
                GTModHandler.RecipeBits.BITSD,
                new Object[] { "PXP", "CHC", "MWM", 'P', pumps[t].get(1L), 'X', ItemList.Component_Filter.get(1L), 'C',
                    OrePrefixes.circuit.get(circuits[t]), 'H', hull[t].get(1L), 'M', motors[t].get(1L), 'W',
                    OrePrefixes.cableGt01.get(cables[t]) });
        }

        // Void Pump controller: MV Assembler, like GT's own multiblock controllers
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_MV.get(1L),
                ItemList.Electric_Pump_MV.get(4L),
                new Object[] { OrePrefixes.circuit.get(Materials.MV), 4 },
                new Object[] { OrePrefixes.pipeLarge.get(Materials.Steel), 2 },
                ItemList.Component_Filter.get(2L),
                GTUtility.getIntegratedCircuit(4))
            .itemOutputs(pump.copy())
            .duration(30 * 20)
            .eut(TierEU.RECIPE_MV)
            .addTo(RecipeMaps.assemblerRecipes);

        // Void Excavator controller: IV Assembler
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_IV.get(1L),
                ItemList.Electric_Motor_IV.get(4L),
                ItemList.Electric_Pump_IV.get(2L),
                new Object[] { OrePrefixes.circuit.get(Materials.IV), 4 },
                new Object[] { OrePrefixes.gearGt.get(Materials.TungstenSteel), 4 },
                ItemList.Component_Filter.get(4L),
                GTUtility.getIntegratedCircuit(4))
            .itemOutputs(excavator.copy())
            .duration(60 * 20)
            .eut(TierEU.RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    /** Ticks as seconds for NEI: "20", "2.5", "1.25". */
    static String seconds(int ticks) {
        return BigDecimal.valueOf(ticks)
            .divide(BigDecimal.valueOf(20))
            .stripTrailingZeros()
            .toPlainString();
    }

    /** loadComplete, after bartworks built GT's Void Miner tables: read them and fill the NEI pages. */
    public static void loadComplete() {
        VoidTables.init();
        int ores = 0, fluids = 0;
        List<VoidTables.OreTable> sorted = VoidTables.oreTables();
        sorted.sort(Comparator.comparingInt(t -> t.rocketTier)); // stable: same tier keeps its order
        for (VoidTables.OreTable t : sorted) {
            if (!VoidTables.ours(t)) continue;
            int n = t.stacks.size();
            ItemStack[] outs = t.stacks.toArray(new ItemStack[0]);
            int[] ch = new int[n];
            for (int i = 0; i < n; i++) ch[i] = Math.max(1, Math.min(10000, Math.round(t.chance(i) * 10000)));
            int v = VoidTables.arrivalVoltage(t.rocketTier);
            String who = v <= 4 ? "Void Extractor: " + GTValues.VN[v] + " or better" : "Void Extractor: no";
            List<ItemStack[]> po = SkyRecipeMaps.pages(outs);
            List<int[]> pc = SkyRecipeMaps.pages(ch);
            for (int pg = 0; pg < po.size(); pg++) {
                GTRecipeBuilder b = GTValues.RA.stdBuilder();
                // the world is the input's icon, so the text is only the two machines
                if (t.display != null) b.itemInputs(new ItemStack(t.display));
                Collection<GTRecipe> added = b.itemOutputs(po.get(pg))
                    .outputChances(pc.get(pg))
                    .duration(MTEVoidExtractor.BASE_TICKS)
                    .eut(0)
                    .setNEIDesc(
                        SkyRecipeMaps.nei(
                            who,
                            "Void Excavator: " + GTValues.VN[Math.max(MTEVoidExcavator.MIN_VOLTAGE, v)]
                                + ", "
                                + MTEVoidExcavator.ORES_PER_CYCLE
                                + " ores / "
                                + seconds(MTEVoidExcavator.overclock(Math.max(MTEVoidExcavator.MIN_VOLTAGE, v))[0])
                                + " s"))
                    .fake()
                    .ignoreCollision()
                    .addTo(VOID_ORES);
                added.forEach(r -> ORE_ORDER.put(r, ORE_ORDER.size()));
                SkyRecipeMaps.notes(
                    added,
                    "The Void Excavator doubles its ores per energy hatch tier above.",
                    Config.dimensionAirs ? "The dimension's air, piped in, makes it dig 2x as fast. Frozen, 4x." : null,
                    "Chance: each Raw Ore's share of what comes up.");
            }
            ores++;
        }
        for (Map.Entry<String, GTUODimension> e : VoidTables.uoDimensions()
            .entrySet()) {
            List<GTUOFluid> list = VoidTables.pumpFluids(e.getValue());
            int req = Math.max(
                MTEVoidPump.MIN_VOLTAGE,
                VoidTables.arrivalVoltage(VoidTables.rocketTierOfUO(e.getKey(), e.getValue())));
            String name = uoName(e.getKey());
            for (int i = 0; i < list.size(); i++) {
                GTUOFluid f = list.get(i);
                SkyRecipeMaps.notes(
                    GTValues.RA.stdBuilder()
                        .itemInputs(GTUtility.getIntegratedCircuit(i + 1))
                        .fluidOutputs(new FluidStack(f.getFluid(), VoidTables.pumpAmount(f)))
                        .duration(MTEVoidPump.CYCLE_TICKS)
                        .eut(GTValues.VP[req])
                        .setNEIDesc(SkyRecipeMaps.nei("Dimension: " + name))
                        .fake()
                        .ignoreCollision()
                        .addTo(VOID_FLUIDS),
                    "Never runs dry.",
                    "Each energy hatch tier above " + GTValues.VN[req] + " doubles the fluid.",
                    Config.dimensionAirs ? "The dimension's air, piped in, makes it 4x. Frozen, 16x." : null);
                fluids++;
            }
        }
        GTNHNihilo.LOG.info("Void machines: {} ore pages, {} fluid pages in NEI", ores, fluids);
    }

    /** A GregTech underground-fluid dimension key as a name: "0" is the Overworld, "-1" the Nether, "1" the End. */
    static String uoName(String key) {
        switch (key) {
            case "0":
                return "Overworld";
            case "-1":
                return "Nether";
            case "1":
                return "The End";
            default:
                return key.isEmpty() ? "?" : Character.toUpperCase(key.charAt(0)) + key.substring(1);
        }
    }
}
