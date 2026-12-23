package com.skyth.gtnhnihilo.voidmine;

import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.content.DimensionAirs;

import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;

/**
 * Air drives the Void Pump (gas lift) and the Void Excavator (air flush): fed the air of the dimension they stand in,
 * they bring up more, and more again if it's frozen. GT's Void Miner takes its noble gases the same way.
 */
final class AirDrive {

    /** How much more the pump brings up: GT's Void Miner has 4x for neon and 16x for xenon. */
    static final int PUMP_GAS = 4, PUMP_LIQUID = 16;
    /** How much faster the excavator digs, below what GT's Void Miner makes of a noble gas. */
    static final int DIG_GAS = 2, DIG_LIQUID = 4;
    /** The weakest energy hatch that can use air: IV, where GT's own biggest drilling rig starts. */
    static final int MIN_TIER = 5;
    /** Litres a second on an IV energy hatch. Each tier above works twice as fast and takes twice as much. */
    static final int LITRES = 10_000;

    private AirDrive() {}

    /** Litres the pump takes a second on an energy hatch of this tier, IV or above. */
    static int litres(int tier) {
        return LITRES << Math.min(tier - MIN_TIER, 10);
    }

    /** The air in the machine's input hatches it can run a cycle on, frozen before gas; null if there isn't enough. */
    static FluidStack find(MTEMultiBlockBase m, int frozen, int unfrozen) {
        if (!Config.dimensionAirs) return null;
        World w = m.getBaseMetaTileEntity()
            .getWorld();
        Fluid gas = DimensionAirs.here(w), liquid = DimensionAirs.frozen(gas);
        for (Fluid f : new Fluid[] { liquid, gas }) {
            if (f == null) continue;
            FluidStack s = new FluidStack(f, f == liquid ? frozen : unfrozen);
            if (m.depleteInput(s, true)) return s;
        }
        return null;
    }

    /** How many times as much comes up on this air: {@code gas} times, or {@code liquid} times if it's frozen. */
    static int times(MTEMultiBlockBase m, FluidStack air, int gas, int liquid) {
        if (air == null) return 1;
        return air.getFluid() == DimensionAirs.here(
            m.getBaseMetaTileEntity()
                .getWorld()) ? gas : liquid;
    }
}
