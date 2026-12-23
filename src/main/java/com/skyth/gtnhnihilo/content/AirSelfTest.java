package com.skyth.gtnhnihilo.content;

import java.util.Random;
import java.util.function.Function;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.mojang.authlib.GameProfile;
import com.skyth.gtnhnihilo.Check;
import com.skyth.gtnhnihilo.voidmine.MTEAirCompressor;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.VoidingMode;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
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
        String free = freePower();
        c.check("burning an air's gases never pays for separating them", free.isEmpty(), free);
        c.check("GT's gas turbine fuels are known", burns(FluidRegistry.getFluidStack("methane", 1000)) == 104_000, "");
        compressor(x, y, z, c);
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

    /** The Large Air Compressor: built with IV solenoids, run in the Overworld and on the Moon. */
    private static void compressor(int x, int y, int z, Check c) {
        int recipes = 0;
        for (GTRecipe.RecipeAssemblyLine r : GTRecipe.RecipeAssemblyLine.sAssemblylineRecipes)
            if (GTUtility.areStacksEqual(r.mOutput, DimensionAirs.compressor)) recipes++;
        c.check("Assembly Line recipe for the Large Air Compressor", recipes == 1, recipes + "");
        Fluid moonGas = DimensionAirs.of(DimensionManager.createProviderFor(moon())).gas;
        Fluid air = FluidRegistry.getFluid("air");
        String ow = runCompressor(0, x, y, z, 7, ItemList.Hatch_Energy_ZPM, air, 1_000_000);
        String mo = runCompressor(moon(), x, y, z, 7, ItemList.Hatch_Energy_ZPM, moonGas, 10_000);
        String weak = runCompressor(0, x, y, z, 6, ItemList.Hatch_Energy_ZPM, null, 0);
        String low = runCompressor(0, x, y, z, 7, ItemList.Hatch_Energy_LuV, null, 0);
        c.check("Large Air Compressor with ZPM solenoids: 4,000,000 L/s of air in the Overworld", ow.isEmpty(), ow);
        c.check("Large Air Compressor with ZPM solenoids: 40,000 L/s of Moon Exosphere on the Moon", mo.isEmpty(), mo);
        c.check("Large Air Compressor: doesn't run on LuV solenoids", weak.isEmpty(), weak);
        c.check("Large Air Compressor: ZPM solenoids don't run on a LuV energy hatch", low.isEmpty(), low);
        upgraded(x, y, z, c);
        StringBuilder off = new StringBuilder();
        for (int t = 7; t <= 9; t++) for (boolean thin : new boolean[] { false, true }) {
            int b = MTEAirCompressor.batch(t, thin), n = 20 / MTEAirCompressor.ticks(t);
            if ((long) b * n != MTEAirCompressor.litres(t, thin) || b > 8000 << t) off.append(t)
                .append(thin ? "thin " : " ");
        }
        c.check(
            "Large Air Compressor: a batch fits an output hatch of its tier, ZPM to UHV",
            off.length() == 0,
            "" + off);
    }

    /** EU a gas turbine makes of these at 100%, by GT's finished fuel list. */
    private static long burns(FluidStack... fluids) {
        long eu = 0;
        for (FluidStack f : fluids) {
            GTRecipe fuel = RecipeMaps.gasTurbineFuels.getBackend()
                .findFuel(f.getFluid());
            if (fuel != null) eu += (long) fuel.mSpecialValue * f.amount;
        }
        return eu;
    }

    /** Burning what an air holds must not pay for taking it apart, whichever way. Empty if so. */
    private static String freePower() {
        StringBuilder bad = new StringBuilder();
        for (DimensionAirs.Air a : DimensionAirs.AIRS) {
            double frozen = 0;
            for (GTRecipe r : RecipeMaps.vacuumFreezerRecipes.getAllRecipes())
                if (takes(r, a.gas)) frozen = (double) r.mEUt * r.mDuration / r.mFluidOutputs[0].amount;
            // the compressor freezes 2 L of gas to 1 L; a full atmosphere is its cheapest
            double chip = GTValues.VP[7] * 8 * 20d / MTEAirCompressor.litres(7, a.thinned()) * 2;
            for (RecipeMap<?> map : new RecipeMap<?>[] { RecipeMaps.centrifugeRecipes,
                RecipeMaps.centrifugeNonCellRecipes, RecipeMaps.distillationTowerRecipes })
                for (GTRecipe r : map.getAllRecipes()) {
                    boolean gas = takes(r, a.gas);
                    if (!gas && !takes(r, a.liquid)) continue;
                    long burns = burns(r.mFluidOutputs);
                    for (ItemStack i : r.mOutputs) if (i != null) {
                        FluidStack f = GTUtility.getFluidForFilledItem(i, true);
                        if (f != null) burns += burns(f) * i.stackSize;
                    }
                    double eu = (double) r.mEUt * r.mDuration;
                    if (!gas) eu += Math.min(frozen, chip) * r.mFluidInputs[0].amount;
                    if (burns * 1.49 > eu) bad.append(a.key)
                        .append(gas ? " gas " : " liquid ")
                        .append(String.format("%.2f ", burns / eu));
                }
        }
        return bad.toString();
    }

    /** With the Freezing Upgrade Chip: what it makes, what it takes, and that the chip isn't lost. */
    private static void upgraded(int x, int y, int z, Check c) {
        Fluid end = DimensionAirs.AIRS[0].gas, liquid = DimensionAirs.AIRS[0].liquid;
        Fluid nether = FluidRegistry.getFluid("netherair"), toxic = FluidRegistry.getFluid("toxicair");
        c.check(
            "every air freezes but the Everglades'",
            DimensionAirs.frozen(FluidRegistry.getFluid("air")) == FluidRegistry.getFluid("liquidair")
                && DimensionAirs.frozen(end) == liquid
                && DimensionAirs.frozen(nether) == FluidRegistry.getFluid("nethersemifluid")
                && DimensionAirs.frozen(toxic) == null
                && DimensionAirs.freeze(toxic, 1000, true, new Random(1)) == null,
            "");
        FluidStack[] apart = DimensionAirs.freeze(end, 200_000_000L, true, new Random(1));
        long total = 0;
        for (FluidStack f : apart) total += f.amount;
        c.check(
            "200,000 kL of Ender Air, separated, are what 100,000 kL of its liquid distill into",
            apart.length == 6 && Math.abs(total - 98_700_000) <= 6,
            apart.length + " fluids, " + total + " L");
        int most = DimensionAirs.freeze(FluidRegistry.getFluid("air"), 2_000_000_000L, true, new Random(1)).length;
        for (DimensionAirs.Air a : DimensionAirs.AIRS) {
            FluidStack[] of = DimensionAirs.freeze(a.gas, 2_000_000_000L, true, new Random(1));
            if (of != null) most = Math.max(most, of.length);
        }
        c.check(
            "the Large Air Compressor has room for a hatch for every gas of an air",
            most >= 10 && most + 2 <= 125 - MTEAirCompressor.MIN_CASINGS,
            most + " gases");
        FluidStack[] drop = DimensionAirs
            .freeze(DimensionAirs.of(DimensionManager.createProviderFor(moon())).gas, 10, true, new Random(1));
        long rare = 0;
        Random r = new Random(1);
        for (int i = 0; i < 20_000; i++) for (FluidStack f : DimensionAirs
            .freeze(DimensionAirs.of(DimensionManager.createProviderFor(moon())).gas, 10_000, true, r))
            if (f.getFluid() == FluidRegistry.getFluid("helium-3")) rare += f.amount;
        c.check(
            "a thin place's rare gases aren't rounded away: 0.5 L of Helium-3 a batch on the Moon",
            drop != null && rare > 9_500 && rare < 10_500,
            rare + " L in 20,000 batches");
        for (int mode = 0; mode <= 2; mode++) {
            String got = runCompressor(
                1,
                x,
                y,
                z,
                7,
                mode == 2 ? ItemList.Hatch_Energy_UHV : ItemList.Hatch_Energy_UV,
                mode == 0 ? end : liquid,
                mode == 0 ? 1_000_000 : 500_000,
                mode);
            c.check("upgraded Large Air Compressor in the End, mode " + mode, got.isEmpty(), got);
        }
        String low = runCompressor(1, x, y, z, 7, ItemList.Hatch_Energy_ZPM, null, 0, 1);
        c.check("upgraded Large Air Compressor: a ZPM energy hatch can't freeze", low.isEmpty(), low);
        String two = runCompressor(1, x, y, z, 7, ItemList.Hatch_Energy_UV, null, 0, 2);
        c.check("upgraded Large Air Compressor: one UV energy hatch can't separate", two.isEmpty(), two);
    }

    /** Builds one, runs a cycle, takes it down. Empty if it made {@code litres} of {@code want}, else what happened. */
    private static String runCompressor(int dim, int x, int y, int z, int solenoids, ItemList energy, Fluid want,
        int litres) {
        return runCompressor(dim, x, y, z, solenoids, energy, want, litres, -1);
    }

    /** {@code mode}: -1 without the chip, else what the upgraded one is set to. */
    private static String runCompressor(int dim, int x, int y, int z, int solenoids, ItemList energy, Fluid want,
        int litres, int mode) {
        WorldServer w = MinecraftServer.getServer()
            .worldServerForDimension(dim);
        clear(w, x, y, z);
        try {
            IGregTechTileEntity te = place(w, DimensionAirs.compressor, x, y, z);
            MTEAirCompressor m = (MTEAirCompressor) te.getMetaTileEntity();
            if (mode >= 0) {
                EntityPlayer p = FakePlayerFactory.get(w, new GameProfile(null, "[SkyAirTest]"));
                p.setCurrentItemOrArmor(0, new ItemStack(DimensionAirs.chip, 2));
                m.onRightclick(te, p, ForgeDirection.NORTH, 0.5f, 0.5f, 0.5f);
                int left = p.getHeldItem() == null ? 0 : p.getHeldItem().stackSize;
                p.setCurrentItemOrArmor(0, null);
                NBTTagCompound item = new NBTTagCompound(), saved = new NBTTagCompound();
                m.setItemNBT(item);
                m.saveNBTData(saved);
                NBTTagCompound without = (NBTTagCompound) saved.copy();
                without.removeTag("freezingChip");
                m.loadNBTData(without);
                boolean plain = !m.supportsMachineModeSwitch();
                m.loadNBTData(saved);
                if (left != 1 || !item.getBoolean("freezingChip") || !plain || !m.supportsMachineModeSwitch())
                    return "chip: " + left + " left, in the item " + item + ", saved " + saved;
                m.machineMode = mode;
            }
            m.construct(DimensionAirs.compressor, false); // with the lowest solenoids that work
            if (solenoids != MTEAirCompressor.MIN_TIER)
                for (int dx = -3; dx <= 3; dx++) for (int dy = 3; dy <= 5; dy++) for (int dz = 1; dz <= 3; dz++)
                    if (w.getBlock(x + dx, y + dy, z + dz) == GregTechAPI.sSolenoidCoilCasings)
                        w.setBlockMetadataWithNotify(x + dx, y + dy, z + dz, solenoids - 2, 3);
            IGregTechTileEntity in = place(w, energy.get(1), x + 1, y, z);
            IGregTechTileEntity out = place(w, ItemList.Hatch_Output_ZPM.get(1), x - 1, y, z);
            IGregTechTileEntity fix = place(w, ItemList.Hatch_Maintenance.get(1), x, y + 1, z);
            m.mWrench = m.mScrewdriver = m.mSoftMallet = m.mHardHammer = m.mSolderingTool = m.mCrowbar = true;
            te.enableWorking();
            FluidStack got = null;
            for (int t = 0; t < 300 && got == null; t++) {
                in.increaseStoredEnergyUnits(4_194_304, true);
                for (IGregTechTileEntity e : new IGregTechTileEntity[] { te, in, out, fix })
                    ((TileEntity) e).updateEntity();
                got = ((MTEHatchOutput) out.getMetaTileEntity()).getFluid();
                // separated gases need a hatch each, so with one hatch it waits; ask it what it would make
                if (mode == 2 && want != null && m.mMachine && t > 200) {
                    if (m.checkProcessing()
                        .wasSuccessful()) return "six gases into one hatch";
                    w.setBlockToAir(x - 1, y, z);
                    place(w, ItemList.Hatch_Output_ME.get(1), x - 1, y, z);
                    m.checkStructure(true, te);
                    if (!m.mMachine || !m.checkProcessing()
                        .wasSuccessful()) return "not into an ME hatch";
                    m.setVoidingMode(VoidingMode.VOID_ALL);
                    long all = 0;
                    if (m.checkProcessing()
                        .wasSuccessful()) for (FluidStack f : m.mOutputFluids) all += f.amount;
                    return Math.abs(all - 493_500) <= 6 && m.mOutputFluids.length == 6 && m.lEUt == -1_966_080 ? ""
                        : "separated " + all + " L at " + m.lEUt;
                }
            }
            // the hatch has no room for another batch now
            if (got != null && got.amount > ((MTEHatchOutput) out.getMetaTileEntity()).getCapacity() / 2
                && m.checkProcessing()
                    .wasSuccessful())
                return "runs on with a full hatch";
            boolean ok = m.mMachine
                && (want == null ? got == null : got != null && got.getFluid() == want && got.amount == litres);
            return ok ? ""
                : "formed=" + m.mMachine
                    + " got="
                    + (got == null ? "nothing" : got.amount + " " + name(got.getFluid()))
                    + " "
                    + (m.getCheckRecipeResult() == null ? ""
                        : m.getCheckRecipeResult()
                            .getID());
        } finally {
            clear(w, x, y, z);
        }
    }

    private static void clear(WorldServer w, int x, int y, int z) {
        for (int dx = -7; dx <= 7; dx++)
            for (int dy = -3; dy <= 8; dy++) for (int dz = -7; dz <= 7; dz++) w.setBlockToAir(x + dx, y + dy, z + dz);
    }

    /** With an owner, which GT asks for when a multiblock is removed. */
    private static IGregTechTileEntity place(WorldServer w, ItemStack machine, int x, int y, int z) {
        ((ItemBlock) machine.getItem()).placeBlockAt(
            machine.copy(),
            FakePlayerFactory.get(w, new GameProfile(null, "[SkyAirTest]")),
            w,
            x,
            y,
            z,
            1,
            0.5f,
            0.5f,
            0.5f,
            0);
        IGregTechTileEntity te = (IGregTechTileEntity) w.getTileEntity(x, y, z);
        te.setFrontFacing(ForgeDirection.NORTH);
        return te;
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
