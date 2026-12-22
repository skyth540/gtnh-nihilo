package com.skyth.gtnhnihilo.content;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.recipe.StoneGenTable;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/**
 * A gas can't sit in a bucket or lie in the world, so a planet whose signature fluid is a gas (the Moon's helium-3,
 * Titan's methane...) makes its stone from the liquefied gas instead: the Vacuum Freezer turns the pumped gas into a
 * liquid, which is bucketed and poured next to flowing lava like any other signature fluid. GT's own liquids are used
 * where it has them (Liquid Oxygen, Liquid Nitrogen); the others are registered here, looking like their gas.
 */
public final class LiquefiedGases {

    /** 1000 L of gas -> 1000 L of liquid, this many ticks. */
    public static final int FREEZE_TICKS = 100;

    /** Gas registry name -> liquid registry name. */
    private static final Map<String, String> LIQUID = new LinkedHashMap<>();
    /** Fluids with no texture of their own -> the fluid whose texture they wear. */
    private static final Map<Fluid, Supplier<Fluid>> WEAR = new LinkedHashMap<>();

    private LiquefiedGases() {}

    /** preInit, before the fluid blocks and buckets: a liquid for every gaseous signature fluid. */
    public static void preInit() {
        for (StoneGenTable.Row r : StoneGenTable.allRows()) for (String n : r.catalysts) {
            if (LIQUID.containsKey(n)) continue;
            Fluid gas = FluidRegistry.getFluid(n);
            if (gas == null || !gas.isGaseous()) continue;
            String plain = n.replaceAll("[^a-z0-9]", "");
            Fluid liquid = null;
            for (String cand : new String[] { "liquid" + plain, "liquid_" + plain }) {
                liquid = FluidRegistry.getFluid(cand);
                if (liquid != null && !liquid.isGaseous()) break;
                liquid = null;
            }
            if (liquid == null) {
                liquid = new Fluid("liquid_" + plain) {

                    @Override
                    public int getColor() {
                        return gas.getColor();
                    }

                    @Override
                    public String getLocalizedName(FluidStack stack) {
                        return StatCollector.translateToLocalFormatted(
                            "gtnhnihilo.fluid.liquefied",
                            gas.getLocalizedName(new FluidStack(gas, 1000)));
                    }
                }.setUnlocalizedName("gtnhnihilo.liquid_" + plain)
                    .setDensity(1000)
                    .setViscosity(1000)
                    .setTemperature(Math.min(gas.getTemperature(), 90));
                FluidRegistry.registerFluid(liquid);
                wear(liquid, () -> gas);
            }
            LIQUID.put(n, liquid.getName());
        }
        GTNHNihilo.LOG.info("Liquefied gases for stone generation: {}", LIQUID);
    }

    /** Gives a fluid registered by this mod another fluid's texture, in its own colour. */
    static void wear(Fluid ours, Supplier<Fluid> source) {
        WEAR.put(ours, source);
    }

    /** The fluid a signature name stands for in the world and the barrel: the liquid if it is a gas. */
    public static String signature(String name) {
        String l = LIQUID.get(name);
        return l != null ? l : name;
    }

    public static boolean liquefied(String name) {
        return LIQUID.containsKey(name);
    }

    public static Map<String, String> all() {
        return Collections.unmodifiableMap(LIQUID);
    }

    /** postInit: Vacuum Freezer recipes, gas -> liquid, unless GT has one already. */
    public static void postInit() {
        for (Map.Entry<String, String> e : LIQUID.entrySet()) {
            Fluid gas = FluidRegistry.getFluid(e.getKey()), liquid = FluidRegistry.getFluid(e.getValue());
            if (gas == null || liquid == null || hasFreezerRecipe(gas, liquid)) continue;
            GTValues.RA.stdBuilder()
                .fluidInputs(new FluidStack(gas, 1000))
                .fluidOutputs(new FluidStack(liquid, 1000))
                .duration(FREEZE_TICKS)
                .eut(TierEU.RECIPE_HV)
                .addTo(RecipeMaps.vacuumFreezerRecipes);
        }
    }

    public static boolean hasFreezerRecipe(Fluid gas, Fluid liquid) {
        for (GTRecipe r : RecipeMaps.vacuumFreezerRecipes.getAllRecipes()) {
            if (r.mFluidInputs == null || r.mFluidOutputs == null) continue;
            boolean in = false, out = false;
            for (FluidStack f : r.mFluidInputs) if (f != null && f.getFluid() == gas) in = true;
            for (FluidStack f : r.mFluidOutputs) if (f != null && f.getFluid() == liquid) out = true;
            if (in && out) return true;
        }
        return false;
    }

    /** Our liquids wear their gas's textures (tinted by the shared colour). */
    public static class Icons {

        @SubscribeEvent
        @SideOnly(Side.CLIENT)
        public void stitched(TextureStitchEvent.Post e) {
            if (e.map.getTextureType() != 0) return;
            for (Map.Entry<Fluid, Supplier<Fluid>> x : WEAR.entrySet()) {
                Fluid source = x.getValue()
                    .get();
                if (source == null) continue;
                IIcon still = source.getStillIcon(), flow = source.getFlowingIcon();
                if (still != null) x.getKey()
                    .setIcons(still, flow != null ? flow : still);
            }
        }
    }
}
