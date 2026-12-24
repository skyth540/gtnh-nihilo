package com.skyth.gtnhnihilo.content;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.recipe.SkyRecipeMaps;
import com.skyth.gtnhnihilo.voidmine.ItemFreezingChip;
import com.skyth.gtnhnihilo.voidmine.MTEAtmosphericPlant;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBackend;
import gregtech.api.recipe.RecipeMapBuilder;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.recipe.Scanning;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import toxiceverglades.dimension.DimensionEverglades;

/**
 * Every dimension with an atmosphere has its own air. GT's Air Intake Hatch already takes in Nether Air in the Nether
 * and Toxic Air in the Everglades; here also the End, the Twilight Forest and the bodies whose own mods give them an
 * atmosphere (MixinMTEHatchAirIntake_DimensionAir). Bodies without one, the belts and the space stations have a trace
 * of gas, which comes in {@link #THIN} times slower. Each air is worked like GT's: centrifuged, frozen to a liquid at
 * 2:1, and the liquid centrifuged or, 100,000 kL at a time, distilled.
 */
public final class DimensionAirs {

    /** One dimension's air. */
    public static final class Air {

        public final String key, where;
        private final String provider;
        private final int colour;
        /** Fluid name -> parts per million. */
        public final Map<String, Integer> parts = new LinkedHashMap<>();
        public Fluid gas, liquid;
        private boolean thin;

        private Air(String key, String where, String provider, int colour) {
            this.key = key;
            this.where = where;
            this.provider = provider;
            this.colour = colour;
        }

        private Air thin() {
            thin = true;
            return this;
        }

        private Air of(String fluid, int ppm) {
            parts.put(fluid, ppm);
            return this;
        }

        boolean thinned() {
            return thin;
        }

        /** What {@code total} litres hold, rounded down to {@code step}; what comes to nothing is left out. */
        private FluidStack[] split(long total, int step, int most) {
            List<FluidStack> l = new ArrayList<>();
            for (Map.Entry<String, Integer> p : parts.entrySet()) {
                Fluid f = FluidRegistry.getFluid(p.getKey());
                int n = (int) (total * p.getValue() / 1_000_000 / step * step);
                if (f != null && n > 0 && l.size() < most) l.add(new FluidStack(f, n));
            }
            return l.toArray(new FluidStack[0]);
        }
    }

    // spotless:off
    /** The gases the planets' mods list for them, those in the ground's fluids and those in its stone dust. */
    public static final Air[] AIRS = {
        new Air("ender", "The End", "", 0xB9A3D6).of("helium", 400000).of("nitrogen", 389500).of("oxygen", 190000).of("ender", 5000).of("krypton", 1000).of("endergoo", 1000).of("helium-3", 500),
        new Air("twilight", "Twilight Forest", "WorldProviderTwilightForest", 0x8FB8A0).of("nitrogen", 750000).of("oxygen", 230000).of("argon", 9000).of("carbondioxide", 4000).of("methane", 1000),
        new Air("mars", "Mars", "WorldProviderMars", 0xD9A07A).of("carbondioxide", 953000).of("nitrogen", 27000).of("argon", 16000).of("oxygen", 1300).of("carbonmonoxide", 700),
        new Air("venus", "Venus", "WorldProviderVenus", 0xE0C070).of("carbondioxide", 965000).of("nitrogen", 34500).of("sulfurdioxide", 150).of("argon", 70).of("carbonmonoxide", 17).of("helium", 12).of("neon", 7),
        new Air("titan", "Titan", "WorldProviderTitan", 0xD8A040).of("nitrogen", 940000).of("methane", 56500).of("ethane", 2500).of("hydrogen", 1000),
        new Air("barnardac", "Barnarda C", "WorldProviderBarnardaC", 0x90B8E0).of("oxygen", 790000).of("argon", 200000).of("unknowwater", 10000),
        new Air("barnardae", "Barnarda E", "WorldProviderBarnardaE", 0xA8A8B8).of("carbondioxide", 790000).of("nitrogen", 150000).of("oxygen", 50000).of("argon", 10000),
        new Air("tcetie", "T Ceti E", "WorldProviderTCetiE", 0x80C0B8).of("carbondioxide", 580000).of("oxygen", 250000).of("helium", 100000).of("argon", 50000).of("hydrogen", 12000).of("unknowwater", 5000).of("krypton", 3000),
        new Air("neper", "Neper", "NeperWorldProvider", 0xA0C8D8).of("nitrogen", 770000).of("oxygen", 210000).of("argon", 14000).of("helium", 5000).of("krypton", 1000),
        new Air("maahes", "Maahes", "MaahesWorldProvider", 0xB0A890).of("carbondioxide", 850000).of("methane", 50000).of("hydrogen", 50000).of("argon", 49500).of("xenon", 500),
        // no atmosphere: the traces of gas around them, or what the star blows past
        new Air("station", "Space Station", "WorldProviderOrbit|MothershipWorldProvider", 0xF0E0A0).thin().of("hydrogen", 950000).of("helium", 49000).of("neon", 900).of("helium-3", 100),
        new Air("moon", "Moon", "WorldProviderMoon", 0xC8C8D0).thin().of("argon", 400000).of("helium", 300000).of("neon", 250000).of("hydrogen", 49900).of("helium-3", 100),
        new Air("phobos", "Phobos", "WorldProviderPhobos", 0xB09080).thin().of("hydrogen", 700000).of("oxygen", 150000).of("helium", 140000).of("carbondioxide", 10000),
        new Air("deimos", "Deimos", "WorldProviderDeimos", 0xC0A890).thin().of("hydrogen", 800000).of("helium", 150000).of("oxygen", 50000),
        new Air("asteroids", "Asteroids", "WorldProviderAsteroids", 0xA8A098).thin().of("hydrogen", 850000).of("helium", 100000).of("water", 40000).of("neon", 10000),
        new Air("ceres", "Ceres", "WorldProviderCeres", 0xB8C8D0).thin().of("water", 900000).of("hydrogen", 60000).of("oxygen", 40000),
        new Air("europa", "Europa", "WorldProviderEuropa", 0xD0E0F0).thin().of("oxygen", 800000).of("hydrogen", 100000).of("nitrogen", 50000).of("water", 50000),
        new Air("ganymede", "Ganymede", "WorldProviderGanymede", 0xB0B8C0).thin().of("oxygen", 700000).of("hydrogen", 250000).of("water", 50000),
        new Air("callisto", "Callisto", "WorldProviderCallisto", 0x989088).thin().of("oxygen", 680000).of("carbondioxide", 300000).of("hydrogen", 20000),
        new Air("mercury", "Mercury", "WorldProviderMercury", 0xE0B880).thin().of("oxygen", 415000).of("liquid_sodium", 285000).of("hydrogen", 210000).of("helium", 70000).of("helium-3", 20000),
        new Air("io", "Io", "WorldProviderIo", 0xE8D860).thin().of("sulfurdioxide", 850000).of("oxygen", 60000).of("gas_sulfuricgas", 50000).of("liquid_sodium", 40000),
        new Air("enceladus", "Enceladus", "WorldProviderEnceladus", 0xE0F0F8).thin().of("water", 890000).of("nitrogen", 40000).of("carbondioxide", 32000).of("oxygen", 20000).of("methane", 18000),
        new Air("miranda", "Miranda", "WorldProviderMiranda", 0xB8C8C8).thin().of("hydrogen", 710000).of("helium", 180000).of("argon", 50000).of("methane", 40000).of("liquid_hydricsulfur", 20000),
        new Air("oberon", "Oberon", "WorldProviderOberon", 0xC0A8A0).thin().of("carbondioxide", 650000).of("hydrogen", 200000).of("argon", 50000).of("carbonmonoxide", 50000).of("helium", 50000),
        new Air("ross128ba", "Ross128ba", "WorldProviderRoss128ba", 0xD0B0A0).thin().of("argon", 495000).of("helium", 345000).of("neon", 130000).of("xenon", 20000).of("helium-3", 10000),
        new Air("proteus", "Proteus", "WorldProviderProteus", 0x90A0B8).thin().of("hydrogen", 805000).of("helium", 150000).of("methane", 30000).of("deuterium", 10000).of("radon", 5000),
        new Air("triton", "Triton", "WorldProviderTriton", 0xE0C8D0).thin().of("nitrogen", 980000).of("carbonmonoxide", 10000).of("ethylene", 5000).of("methane", 5000),
        new Air("pluto", "Pluto", "WorldProviderPluto", 0xD8C8B0).thin().of("nitrogen", 970000).of("methane", 10000).of("oxygen", 10000).of("carbonmonoxide", 5000).of("fluorine", 5000),
        new Air("haumea", "Haumea", "WorldProviderHaumea", 0xE0E0E8).thin().of("nitrogen", 600000).of("water", 300000).of("ammonia", 100000),
        new Air("makemake", "Makemake", "WorldProviderMakemake", 0xD8A088).thin().of("methane", 580000).of("nitrogen", 300000).of("ethane", 100000).of("hydrofluoricacid_gt5u", 20000),
        new Air("kuiper", "Kuiper Belt", "WorldProviderKuiper", 0x98A8C0).thin().of("hydrogen", 880000).of("helium", 90000).of("methane", 20000).of("neon", 10000),
        new Air("centauri", "Alpha Centauri Bb", "WorldProviderACentauri", 0xF0A060).thin().of("oxygen", 500000).of("liquid_sodium", 380000).of("helium", 60000).of("mercury", 60000),
        new Air("vegab", "Vega B", "WorldProviderVegaB", 0xA0C0F0).thin().of("hydrogen", 700000).of("helium", 280000).of("neon", 20000),
        new Air("barnardaf", "Barnarda F", "WorldProviderBarnardaF", 0xA8B0C8).thin().of("nitrogen", 550000).of("methane", 400000).of("carbonmonoxide", 50000),
        new Air("anubis", "Anubis", "AnubisWorldProvider", 0xD0C0A0).thin().of("carbondioxide", 600000).of("argon", 290000).of("helium", 100000).of("xenon", 10000),
        new Air("horus", "Horus", "HorusWorldProvider", 0xE09060).thin().of("oxygen", 500000).of("liquid_sodium", 300000).of("sulfurdioxide", 190000).of("radon", 10000),
        new Air("seth", "Seth", "SethWorldProvider", 0xC0E0F0).thin().of("water", 800000).of("oxygen", 120000).of("hydrogen", 80000),
        new Air("mehen", "Mehen Belt", "MehenWorldProvider", 0xB0A0C0).thin().of("hydrogen", 800000).of("helium", 150000).of("neon", 40000).of("krypton", 10000),
    };
    // spotless:on

    /** Litres of liquid the big distillation takes, as GT's does for Liquid Air. */
    public static final int DISTILLED = 100_000_000;
    /** GT's Air Intake Hatch, and what it takes in each second. */
    private static final int HATCH = 861;
    /** GT's Endothermic Fridge, the Mega Vacuum Freezer of before. */
    private static final int ENDOTHERMIC_FRIDGE = 15518;
    /** How much slower a trace of gas comes in: 1 L/s in the basic hatch. */
    private static final int THIN = 5000;

    /** The Atmospheric Processing Plant's MetaTileEntity ID: free in the pack, after the Void Excavator's. */
    public static final int ID_PLANT = 17426;
    public static ItemStack plant;
    public static ItemFreezingChip chip;

    /** NEI: which air an Air Intake Hatch takes in where. */
    public static RecipeMap<RecipeMapBackend> INTAKE;

    private static final Map<Class<?>, Air> BY_PROVIDER = new ConcurrentHashMap<>();
    private static final Air NONE = new Air("", "", "", 0);

    private DimensionAirs() {}

    /** preInit: the fluids and the NEI page. */
    public static void preInit() {
        for (Air a : AIRS) {
            a.gas = fluid(a, "air_" + a.key).setGaseous(true)
                .setDensity(-10)
                .setViscosity(200);
            a.liquid = fluid(a, "liquid_air_" + a.key).setTemperature(79);
            FluidRegistry.registerFluid(a.gas);
            FluidRegistry.registerFluid(a.liquid);
            LiquefiedGases.wear(a.gas, () -> FluidRegistry.getFluid("air"));
            LiquefiedGases.wear(a.liquid, () -> FluidRegistry.getFluid("liquidair"));
        }
        INTAKE = RecipeMapBuilder.of("gtnhnihilo.recipe.airintake")
            // the dust of an airless place is one output more than the map has, so the other pages show no box for it
            .maxIO(1, 0, 0, 1)
            .minInputs(0, 0)
            .neiHandlerInfo(b -> b.setDisplayStack(new ItemStack(GregTechAPI.sBlockMachines, 1, HATCH)))
            .frontend(SkyRecipeMaps.AirFrontend::new)
            .neiRecipeComparator(SkyRecipeMaps.BY_ORDER)
            .build();
        plant = new MTEAtmosphericPlant(
            ID_PLANT,
            "multimachine.gtnhnihilo.atmosphericplant",
            "Atmospheric Processing Plant").getStackForm(1L);
        ItemTinyDust.register();
        chip = new ItemFreezingChip();
        GameRegistry.registerItem(chip, "freezing_chip");
    }

    private static Fluid fluid(Air a, String name) {
        return new Fluid("gtnhnihilo_" + name) {

            @Override
            public int getColor() {
                return a.colour;
            }
        }.setUnlocalizedName("gtnhnihilo." + name);
    }

    /** The air of this world, or null where GT's own choice stands. */
    public static Fluid at(World w) {
        return of(w.provider).gas;
    }

    /** Whether this world only has a trace of gas. */
    public static boolean isThin(World w) {
        return of(w.provider).thin;
    }

    /** The tiny pile of dust that comes in with a trace of gas, or null where there is none. */
    public static ItemStack dust(World w) {
        Air a = of(w.provider);
        return a.thin ? ItemTinyDust.of(a.key) : null;
    }

    /** What an Air Intake Hatch takes in here at a time, out of its usual amount. */
    public static int amount(World w, int usual) {
        return isThin(w) ? Math.max(1, usual / THIN) : usual;
    }

    /** One of the airs here, as a gas, if it's thick enough to burn fuel in. */
    public static boolean isAir(Fluid f) {
        for (Air a : AIRS) if (f != null && f == a.gas) return !a.thin;
        return false;
    }

    /** What there is to take in here, as GT's Air Intake Hatch picks it. */
    public static Fluid here(World w) {
        Fluid own = at(w);
        if (own != null) return own;
        int dim = w.provider.dimensionId;
        return FluidRegistry.getFluid(dim == -1 ? "netherair" : dim == DimensionEverglades.DIMID ? "toxicair" : "air");
    }

    // ---- freezing and separating, by the recipes in the Vacuum Freezer and the Distillation Tower ----

    private static final Map<Fluid, GTRecipe> FREEZING = new HashMap<>(), DISTILLING = new HashMap<>();

    /** The recipe in {@code map} that takes only this fluid and makes a fluid; null if there is none. */
    private static GTRecipe alone(RecipeMap<?> map, Map<Fluid, GTRecipe> known, Fluid in) {
        if (known.containsKey(in)) return known.get(in);
        GTRecipe found = null;
        for (GTRecipe r : map.getAllRecipes()) if (r.mFluidInputs.length == 1 && r.mFluidInputs[0].getFluid() == in
            && r.mInputs.length == 0
            && r.mFluidOutputs.length > 0) {
                found = r;
                break;
            }
        known.put(in, found);
        return found;
    }

    /** What this air freezes into, or null: the Everglades' Toxic Air doesn't freeze. */
    public static Fluid frozen(Fluid gas) {
        GTRecipe r = alone(RecipeMaps.vacuumFreezerRecipes, FREEZING, gas);
        return r == null ? null : r.mFluidOutputs[0].getFluid();
    }

    /** {@code litres} of this air frozen, and distilled too if {@code apart}; null if it doesn't freeze. */
    public static FluidStack[] freeze(Fluid gas, long litres, boolean apart, Random random) {
        GTRecipe f = alone(RecipeMaps.vacuumFreezerRecipes, FREEZING, gas);
        if (f == null) return null;
        double liquid = (double) litres * f.mFluidOutputs[0].amount / f.mFluidInputs[0].amount;
        if (!apart) return new FluidStack[] { new FluidStack(f.mFluidOutputs[0].getFluid(), clamp(liquid)) };
        GTRecipe d = alone(RecipeMaps.distillationTowerRecipes, DISTILLING, f.mFluidOutputs[0].getFluid());
        if (d == null) return null;
        List<FluidStack> out = new ArrayList<>();
        for (FluidStack part : d.mFluidOutputs) {
            // part of a litre comes out as a whole one now and then, so the rare gases of a thin place aren't lost
            int n = clamp(liquid * part.amount / d.mFluidInputs[0].amount + random.nextDouble());
            if (n > 0) out.add(new FluidStack(part.getFluid(), n));
        }
        return out.toArray(new FluidStack[0]);
    }

    private static int clamp(double litres) {
        return (int) Math.min(Integer.MAX_VALUE, litres);
    }

    static Air of(WorldProvider p) {
        if (p.dimensionId == 1) return AIRS[0];
        return BY_PROVIDER.computeIfAbsent(p.getClass(), c -> {
            // a planet's own space station extends the common one
            for (Class<?> k = c; k != null; k = k.getSuperclass())
                for (Air x : AIRS) if (Arrays.asList(x.provider.split("\\|"))
                    .contains(k.getSimpleName())) return x;
            return NONE;
        });
    }

    /** What takes in air: the three Air Intake Hatches and the Atmospheric Processing Plant. */
    public static List<ItemStack> hatches() {
        List<ItemStack> l = new ArrayList<>();
        for (GregtechItemList i : new GregtechItemList[] { GregtechItemList.Hatch_Air_Intake,
            GregtechItemList.Hatch_Air_Intake_Extreme, GregtechItemList.Hatch_Air_Intake_Atmospheric })
            if (i.hasBeenSet()) l.add(i.get(1));
        if (plant != null) l.add(plant);
        return l;
    }

    /** postInit: the recipes, at GT's own numbers for air. */
    public static void recipes() {
        ItemTinyDust.recipes();
        page("Overworld", FluidRegistry.getFluid("air"), 1, null);
        page("Nether", FluidRegistry.getFluid("netherair"), 1, null);
        page("Everglades", FluidRegistry.getFluid("toxicair"), 1, null);
        for (Air a : AIRS) {
            page(a.where, a.gas, a.thin ? THIN : 1, a.thin ? ItemTinyDust.of(a.key) : null);
            single(a);
            GTValues.RA.stdBuilder()
                .fluidInputs(new FluidStack(a.gas, 2000))
                .fluidOutputs(new FluidStack(a.liquid, 1000))
                .duration(28)
                .eut(power(TierEU.RECIPE_HV, 28, burns(a.split(DISTILLED, 1, 11)) / (DISTILLED / 1000)))
                .addTo(RecipeMaps.vacuumFreezerRecipes);
            GTValues.RA.stdBuilder()
                .fluidInputs(new FluidStack(a.liquid, 53000))
                .fluidOutputs(a.split(53000, 10, 6))
                .duration(1484)
                .eut(5)
                .addTo(RecipeMaps.centrifugeNonCellRecipes);
            GTValues.RA.stdBuilder()
                .fluidInputs(new FluidStack(a.liquid, DISTILLED))
                .fluidOutputs(a.split(DISTILLED, 1, 11))
                .duration(7500)
                .eut(TierEU.RECIPE_EV)
                .addTo(RecipeMaps.distillationTowerRecipes);
        }
        // on the Assembly Line with ZPM parts, like GT's Hot Isostatic Pressurization Unit
        GTValues.RA.stdBuilder()
            .metadata(GTRecipeConstants.RESEARCH_ITEM, GregtechItemList.Hatch_Air_Intake_Extreme.get(1))
            .metadata(GTRecipeConstants.SCANNING, new Scanning(120 * 20, TierEU.RECIPE_LuV))
            .itemInputs(
                GregtechItemList.Hatch_Air_Intake_Extreme.get(1),
                new ItemStack(GregTechAPI.sSolenoidCoilCasings, 2, 5), // ZPM
                ItemList.Electric_Motor_ZPM.get(4),
                ItemList.Electric_Piston_ZPM.get(4),
                ItemList.Electric_Pump_ZPM.get(4),
                new Object[] { OrePrefixes.circuit.get(Materials.ZPM), 4 },
                GTOreDictUnificator.get(OrePrefixes.rotor, Materials.Osmiridium, 4))
            .fluidInputs(
                new FluidStack(FluidRegistry.getFluid("molten.indalloy140"), 2304),
                new FluidStack(FluidRegistry.getFluid("lubricant"), 16000))
            .itemOutputs(plant.copy())
            .duration(120 * 20)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(GTRecipeConstants.AssemblyLine);
        // GT's Maceration Upgrade Chip: four of the machine it stands in for, plates in the corners, a circuit between
        GTModHandler.addCraftingRecipe(
            new ItemStack(chip),
            GTModHandler.RecipeBits.BITSD,
            new Object[] { "PFP", "FCF", "PFP", 'P', OrePrefixes.plate.get(Materials.Infinity), 'F',
                new ItemStack(GregTechAPI.sBlockMachines, 1, ENDOTHERMIC_FRIDGE), 'C',
                OrePrefixes.circuit.get(Materials.UHV) });
        GTNHNihilo.LOG.info("Dimension airs: {}", AIRS.length);
    }

    /**
     * The Centrifuge (GT copies it to the Industrial Centrifuge itself): the main gas as a fluid, the second one in
     * cells if there is a cell's worth. Half the gases are lost, as with GT's air.
     */
    private static void single(Air a) {
        FluidStack[] out = a.split(5000, 100, 2);
        int cells = out.length < 2 ? 0 : Math.round(out[1].amount / 1000f);
        long burns = burns(out[0]) + (cells == 0 ? 0 : burns(new FluidStack(out[1].getFluid(), cells * 1000)));
        GTRecipeBuilder b = GTValues.RA.stdBuilder()
            .fluidInputs(new FluidStack(a.gas, 10000))
            .fluidOutputs(out[0])
            .duration(1600)
            .eut(power(7, 1600, burns));
        ItemStack full = cells == 0 ? null
            : FluidContainerRegistry
                .fillFluidContainer(new FluidStack(out[1].getFluid(), 1000), ItemList.Cell_Empty.get(1));
        if (full != null) {
            full.stackSize = cells;
            b.itemInputs(ItemList.Cell_Empty.get(cells))
                .itemOutputs(full);
        }
        b.addTo(RecipeMaps.centrifugeRecipes);
    }

    /** What a gas turbine makes of these at 100%, in EU. GT fills its fuel list later, from the same numbers. */
    private static long burns(FluidStack... fluids) {
        long eu = 0;
        for (FluidStack f : fluids) for (Materials m : Materials.values())
            if (m.mFuelPower > 0 && m.mFuelType == 1 && (m.mGas == f.getFluid() || m.mFluid == f.getFluid())) {
                eu += (long) m.mFuelPower * f.amount;
                break;
            }
        return eu;
    }

    /**
     * EU/t for a recipe whose gases burn for that much: GT's number for air, or more so that it takes 1.5 times what
     * they give back, as GT's Electrolyzer does with water. Hydrogen and methane out of the void aren't free power.
     */
    private static long power(long gt, int ticks, long burns) {
        return Math.max(gt, (burns * 3 / 2 + ticks - 1) / ticks);
    }

    /** The ore plugin's code of each place, for its block on the NEI pages. The Space Station has none. */
    private static final Map<String, String> WORLDS = new HashMap<>();
    static {
        String[] codes = { "Overworld", "Ow", "Nether", "Ne", "Everglades", "Eg", "The End", "ED", "Twilight Forest",
            "TF", "Mars", "Ma", "Venus", "Ve", "Titan", "Ti", "Barnarda C", "BC", "Barnarda E", "BE", "T Ceti E", "TE",
            "Neper", "Np", "Maahes", "Mh", "Moon", "Mo", "Phobos", "Ph", "Deimos", "De", "Asteroids", "As", "Ceres",
            "Ce", "Europa", "Eu", "Ganymede", "Ga", "Callisto", "Ca", "Mercury", "Me", "Io", "Io", "Enceladus", "En",
            "Miranda", "Mi", "Oberon", "Ob", "Ross128ba", "Ra", "Proteus", "Pr", "Triton", "Tr", "Pluto", "Pl",
            "Haumea", "Ha", "Makemake", "MM", "Kuiper Belt", "KB", "Alpha Centauri Bb", "CB", "Vega B", "VB",
            "Barnarda F", "BF", "Anubis", "An", "Horus", "Ho", "Seth", "Se", "Mehen Belt", "MB" };
        for (int i = 0; i < codes.length; i += 2) WORLDS.put(codes[i], codes[i + 1]);
    }

    private static void page(String where, Fluid air, int slower, ItemStack dust) {
        if (air == null) return;
        GTRecipeBuilder b = GTValues.RA.stdBuilder();
        ItemStack world = WORLDS.containsKey(where) ? SkyRecipeMaps.dimension(WORLDS.get(where)) : null;
        if (world != null) b.itemInputs(world);
        if (dust != null) b.itemOutputs(dust);
        Collection<GTRecipe> added = b.fluidOutputs(new FluidStack(air, 5000 / slower))
            .duration(20)
            .eut(0)
            .setNEIDesc(
                "Dimension: " + where,
                // the long line above the short one: NEI's buttons are beside the last
                String.format("Atmospheric: %,d L/s", 2_000_000_000 / slower),
                String.format("Extreme: %,d L/s", 40_000 / slower))
            .fake()
            .ignoreCollision()
            .addTo(INTAKE);
        if (dust != null) SkyRecipeMaps.notes(
            added,
            String.format(
                "Dust only in the Atmospheric Processing Plant: 1 for every %,d L",
                MTEAtmosphericPlant.DUST_LITRES));
        SkyRecipeMaps.ordered(added);
        if (added.isEmpty()) GTNHNihilo.LOG.warn("No Air Intake Hatch page for {}", where);
    }
}
