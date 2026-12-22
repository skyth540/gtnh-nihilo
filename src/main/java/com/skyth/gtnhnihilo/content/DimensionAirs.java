package com.skyth.gtnhnihilo.content;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.recipe.SkyRecipeMaps;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBackend;
import gregtech.api.recipe.RecipeMapBuilder;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipeBuilder;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;

/**
 * Every dimension with an atmosphere has its own air. GT's Air Intake Hatch already takes in Nether Air in the Nether
 * and Toxic Air in the Everglades; here also the End, the Twilight Forest and the bodies whose own mods give them an
 * atmosphere (MixinMTEHatchAirIntake_DimensionAir). Bodies without one keep GT's plain air. Each air is worked like
 * GT's: centrifuged, frozen to a liquid at 2:1, and the liquid centrifuged or, 100,000 kL at a time, distilled.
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

        private Air(String key, String where, String provider, int colour) {
            this.key = key;
            this.where = where;
            this.provider = provider;
            this.colour = colour;
        }

        private Air of(String fluid, int ppm) {
            parts.put(fluid, ppm);
            return this;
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
    /** The planets' gases are the ones their mods list for them. */
    public static final Air[] AIRS = {
        new Air("ender", "The End", "", 0xB9A3D6).of("nitrogen", 730000).of("oxygen", 230000).of("helium", 20000).of("ender", 5000).of("krypton", 1000).of("endergoo", 1000),
        new Air("twilight", "Twilight Forest", "WorldProviderTwilightForest", 0x8FB8A0).of("nitrogen", 750000).of("oxygen", 230000).of("argon", 9000).of("carbondioxide", 4000).of("methane", 1000),
        new Air("mars", "Mars", "WorldProviderMars", 0xD9A07A).of("carbondioxide", 953000).of("nitrogen", 27000).of("argon", 16000).of("oxygen", 1300).of("carbonmonoxide", 700),
        new Air("venus", "Venus", "WorldProviderVenus", 0xE0C070).of("carbondioxide", 965000).of("nitrogen", 34500).of("sulfurdioxide", 150).of("argon", 70).of("carbonmonoxide", 17).of("helium", 12).of("neon", 7),
        new Air("titan", "Titan", "WorldProviderTitan", 0xD8A040).of("nitrogen", 942000).of("methane", 56500).of("hydrogen", 1000).of("ethane", 10),
        new Air("barnardac", "Barnarda C", "WorldProviderBarnardaC", 0x90B8E0).of("oxygen", 700000).of("water", 200000).of("argon", 100000),
        new Air("barnardae", "Barnarda E", "WorldProviderBarnardaE", 0xA8A8B8).of("carbondioxide", 850000).of("nitrogen", 150000),
        new Air("tcetie", "T Ceti E", "WorldProviderTCetiE", 0x80C0B8).of("carbondioxide", 600000).of("oxygen", 250000).of("helium", 100000).of("argon", 50000),
        new Air("neper", "Neper", "NeperWorldProvider", 0xA0C8D8).of("nitrogen", 770000).of("oxygen", 210000).of("argon", 15000).of("helium", 5000),
        new Air("maahes", "Maahes", "MaahesWorldProvider", 0xB0A890).of("carbondioxide", 700000).of("methane", 150000).of("hydrogen", 100000).of("argon", 50000),
    };
    // spotless:on

    /** Litres of liquid the big distillation takes, as GT's does for Liquid Air. */
    public static final int DISTILLED = 100_000_000;
    /** GT's Air Intake Hatch, and what it takes in each second. */
    private static final int HATCH = 861, HATCH_LITRES = 5000;

    /** NEI: which air an Air Intake Hatch takes in where. */
    public static RecipeMap<RecipeMapBackend> INTAKE;

    private static final Map<Class<?>, Air> BY_PROVIDER = new HashMap<>();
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
            .maxIO(0, 0, 0, 1)
            .minInputs(0, 0)
            .neiHandlerInfo(b -> b.setDisplayStack(new ItemStack(GregTechAPI.sBlockMachines, 1, HATCH)))
            .frontend(SkyRecipeMaps.NoLogoFrontend::new)
            .build();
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

    /** One of the airs here, as a gas. */
    public static boolean isAir(Fluid f) {
        for (Air a : AIRS) if (f != null && f == a.gas) return true;
        return false;
    }

    static Air of(WorldProvider p) {
        if (p.dimensionId == 1) return AIRS[0];
        return BY_PROVIDER.computeIfAbsent(p.getClass(), c -> {
            for (Air x : AIRS) if (x.provider.equals(c.getSimpleName())) return x;
            return NONE;
        });
    }

    /** The three Air Intake Hatches. */
    public static List<ItemStack> hatches() {
        List<ItemStack> l = new ArrayList<>();
        for (GregtechItemList i : new GregtechItemList[] { GregtechItemList.Hatch_Air_Intake,
            GregtechItemList.Hatch_Air_Intake_Extreme, GregtechItemList.Hatch_Air_Intake_Atmospheric })
            if (i.hasBeenSet()) l.add(i.get(1));
        return l;
    }

    /** postInit: the recipes, at GT's own numbers for air. */
    public static void recipes() {
        page("Overworld", FluidRegistry.getFluid("air"));
        page("Nether", FluidRegistry.getFluid("netherair"));
        page("Everglades", FluidRegistry.getFluid("toxicair"));
        for (Air a : AIRS) {
            page(a.where, a.gas);
            single(a);
            GTValues.RA.stdBuilder()
                .fluidInputs(new FluidStack(a.gas, 2000))
                .fluidOutputs(new FluidStack(a.liquid, 1000))
                .duration(28)
                .eut(TierEU.RECIPE_HV)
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
        GTNHNihilo.LOG.info("Dimension airs: {}", AIRS.length);
    }

    /**
     * The Centrifuge (GT copies it to the Industrial Centrifuge itself): the main gas as a fluid, the second one in
     * cells if there is a cell's worth. Half the gases are lost, as with GT's air.
     */
    private static void single(Air a) {
        FluidStack[] out = a.split(5000, 100, 2);
        GTRecipeBuilder b = GTValues.RA.stdBuilder()
            .fluidInputs(new FluidStack(a.gas, 10000))
            .fluidOutputs(out[0])
            .duration(1600)
            .eut(7);
        int cells = out.length < 2 ? 0 : Math.round(out[1].amount / 1000f);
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

    private static void page(String where, Fluid air) {
        if (air == null) return;
        Collection<?> added = GTValues.RA.stdBuilder()
            .fluidOutputs(new FluidStack(air, HATCH_LITRES))
            .duration(20)
            .eut(0)
            .setNEIDesc(SkyRecipeMaps.nei("Dimension: " + where))
            .fake()
            .ignoreCollision()
            .addTo(INTAKE);
        if (added.isEmpty()) GTNHNihilo.LOG.warn("No Air Intake Hatch page for {}", where);
    }
}
