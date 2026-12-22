package com.skyth.gtnhnihilo.content;

import java.util.function.Function;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.Check;

import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.MTEHatchAirIntake;

/** Each dimension's own air: what the Air Intake Hatch takes in there, and the recipes it goes through. */
public final class AirSelfTest {

    private AirSelfTest() {}

    public static void run(int x, int y, int z, Check c) {
        Function<Integer, Fluid> intake = dim -> intake(dim, x, y, z);
        Fluid ow = intake.apply(0), nether = intake.apply(-1), end = intake.apply(1);
        c.check(
            "Air Intake Hatch: plain air in the Overworld, Nether Air in the Nether, Ender Air in the End",
            ow == FluidRegistry.getFluid("air") && nether == FluidRegistry.getFluid("netherair")
                && end == DimensionAirs.AIRS[0].gas,
            name(ow) + " " + name(nether) + " " + name(end));

        StringBuilder noWorld = new StringBuilder(), noRecipe = new StringBuilder();
        for (DimensionAirs.Air a : DimensionAirs.AIRS) {
            boolean found = a.key.equals("station"); // made when a player builds one, see below
            for (int id : DimensionManager.getStaticDimensionIDs()) {
                try {
                    WorldProvider p = DimensionManager.createProviderFor(id);
                    p.dimensionId = id;
                    found |= DimensionAirs.of(p) == a;
                } catch (RuntimeException ignored) {} // a dimension that can't be made on its own
            }
            if (!found) noWorld.append(a.key)
                .append(' ');
            for (String f : a.parts.keySet()) if (FluidRegistry.getFluid(f) == null) noRecipe.append(f)
                .append("? ");
            int gas = count(RecipeMaps.centrifugeRecipes, a.gas) + count(RecipeMaps.centrifugeNonCellRecipes, a.gas)
                + count(RecipeMaps.vacuumFreezerRecipes, a.gas);
            int liquid = count(RecipeMaps.centrifugeNonCellRecipes, a.liquid)
                + count(RecipeMaps.distillationTowerRecipes, a.liquid);
            if (gas != 3 || liquid != 2) noRecipe.append(a.key)
                .append(' ')
                .append(gas)
                .append('/')
                .append(liquid)
                .append(' ');
        }
        c.check("every dimension with its own air exists", noWorld.length() == 0, noWorld.toString());
        c.check(
            "every air is centrifuged two ways and frozen, its liquid centrifuged and distilled",
            noRecipe.length() == 0,
            noRecipe.toString());
        c.check(
            "space stations and motherships have the solar wind",
            station("galaxyspace.SolarSystem.satellites.mars.dimension.WorldProviderMarsSS")
                && station("micdoodle8.mods.galacticraft.core.dimension.WorldProviderOrbit")
                && station("de.katzenpapst.amunra.mothership.MothershipWorldProvider"),
            "");
        c.check("a trace of gas comes in at 1, 8 and 400,000 L/s", thin(x, y, z), "");
        Fluid goo = FluidRegistry.getFluid("endergoo");
        long got = 0;
        for (GTRecipe r : RecipeMaps.distillationTowerRecipes.getAllRecipes())
            if (takes(r, DimensionAirs.AIRS[0].liquid))
                for (FluidStack f : r.mFluidOutputs) if (f.getFluid() == goo) got += f.amount;
        c.check("100,000 kL of Liquid Ender Air distill into 100 kL of Ender Goo", got == 100_000, got + " L");
    }

    private static Fluid intake(int dim, int x, int y, int z) {
        WorldServer w = MinecraftServer.getServer()
            .worldServerForDimension(dim);
        w.setBlock(x, y, z, GregTechAPI.sBlockMachines, GregTechAPI.METATILEENTITIES[861].getTileEntityBaseType(), 3);
        try {
            IGregTechTileEntity te = (IGregTechTileEntity) w.getTileEntity(x, y, z);
            te.setInitialValuesAsNBT(null, (short) 861);
            te.setFrontFacing(ForgeDirection.UP);
            return te.getMetaTileEntity() instanceof MTEHatchAirIntake h ? h.getFluidToGenerate() : null;
        } finally {
            w.setBlockToAir(x, y, z);
        }
    }

    /** On the Moon: each hatch's amount, plain air from a pipe, nothing else from one. */
    private static boolean thin(int x, int y, int z) {
        WorldServer w = MinecraftServer.getServer()
            .worldServerForDimension(moon());
        boolean amounts = DimensionAirs.amount(w, 5000) == 1 && DimensionAirs.amount(w, 40_000) == 8
            && DimensionAirs.amount(w, 2_000_000_000) == 400_000;
        w.setBlock(x, y, z, GregTechAPI.sBlockMachines, GregTechAPI.METATILEENTITIES[861].getTileEntityBaseType(), 3);
        try {
            IGregTechTileEntity te = (IGregTechTileEntity) w.getTileEntity(x, y, z);
            te.setInitialValuesAsNBT(null, (short) 861);
            te.setFrontFacing(ForgeDirection.UP);
            MTEHatchAirIntake h = (MTEHatchAirIntake) te.getMetaTileEntity();
            for (int i = 0; i < 40; i++) h.onPostTick(te, i);
            FluidStack held = h.getFillableStack();
            boolean slow = held != null && held.amount == 2 && held.getFluid() == h.getFluidToGenerate();
            Fluid air = FluidRegistry.getFluid("air");
            boolean full = h.fill(ForgeDirection.DOWN, new FluidStack(air, 500), true) == 0;
            h.setFillableStack(null);
            boolean piped = h.fill(ForgeDirection.DOWN, new FluidStack(air, 500), true) == 500
                && h.fill(ForgeDirection.DOWN, new FluidStack(air, 200_000), true) == h.getCapacity() - 500
                && h.fill(ForgeDirection.DOWN, new FluidStack(FluidRegistry.WATER, 500), true) == 0;
            return amounts && slow && full && piped;
        } finally {
            w.setBlockToAir(x, y, z);
        }
    }

    private static boolean station(String provider) {
        try {
            return DimensionAirs.of(
                (WorldProvider) Class.forName(provider)
                    .getDeclaredConstructor()
                    .newInstance()).key.equals("station");
        } catch (ReflectiveOperationException e) {
            return false;
        }
    }

    private static int moon() {
        for (int id : DimensionManager.getStaticDimensionIDs()) try {
            WorldProvider p = DimensionManager.createProviderFor(id);
            if (p.getClass()
                .getSimpleName()
                .equals("WorldProviderMoon")) return id;
        } catch (RuntimeException ignored) {} // a dimension that can't be made on its own
        throw new IllegalStateException("no Moon");
    }

    private static int count(RecipeMap<?> map, Fluid in) {
        int n = 0;
        for (GTRecipe r : map.getAllRecipes()) if (takes(r, in)) n++;
        return n;
    }

    private static boolean takes(GTRecipe r, Fluid in) {
        if (r.mFluidInputs != null)
            for (FluidStack f : r.mFluidInputs) if (f != null && f.getFluid() == in) return true;
        return false;
    }

    private static String name(Fluid f) {
        return f == null ? "none" : f.getName();
    }
}
