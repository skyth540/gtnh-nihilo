package com.skyth.gtnhnihilo;

import static com.skyth.gtnhnihilo.SelfTest.*;

import java.util.List;
import java.util.function.IntSupplier;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.voidmine.MTEVoidExcavator;
import com.skyth.gtnhnihilo.voidmine.MTEVoidExtractor;
import com.skyth.gtnhnihilo.voidmine.MTEVoidPump;
import com.skyth.gtnhnihilo.voidmine.SkyVoid;
import com.skyth.gtnhnihilo.voidmine.VoidTables;

import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.VoidingMode;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchOutput;
import gregtech.api.metatileentity.implementations.MTEMultiBlockBase;
import gregtech.api.objects.GTUOFluid;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/** Void Extractor, Pump and Excavator: registered, recipes, GT tables read, short powered runs in the Overworld. */
final class VoidMachineSelfTest {

    private VoidMachineSelfTest() {}

    static void testVoidMachines(WorldServer w, EntityPlayer p, int x, int y, int z) {
        IMetaTileEntity[] mtes = GregTechAPI.METATILEENTITIES;
        int id0 = SkyVoid.ID_EXTRACTOR_LV;
        check(
            "void machine IDs registered to GTNHNihilo",
            mtes[id0] instanceof MTEVoidExtractor && mtes[id0 + 3] instanceof MTEVoidExtractor
                && mtes[SkyVoid.ID_PUMP] instanceof MTEVoidPump
                && mtes[SkyVoid.ID_EXCAVATOR] instanceof MTEVoidExcavator,
            "");
        boolean extractorRecipes = true;
        for (int t = 1; t <= 4; t++) extractorRecipes &= hasCraftingRecipe(SkyVoid.extractors[t]);
        check("crafting recipes for LV-EV Void Extractors", extractorRecipes, "");
        Item machines = SkyVoid.pump.getItem();
        int pumpRecipes = 0, excavatorRecipes = 0;
        for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes())
            for (ItemStack o : r.mOutputs) if (o != null && o.getItem() == machines) {
                if (o.getItemDamage() == SkyVoid.ID_PUMP) pumpRecipes++;
                if (o.getItemDamage() == SkyVoid.ID_EXCAVATOR) excavatorRecipes++;
            }
        check(
            "Assembler recipes for Void Pump + Void Excavator controllers",
            pumpRecipes == 1 && excavatorRecipes == 1,
            "pump=" + pumpRecipes + " excavator=" + excavatorRecipes);

        VoidTables.OreTable ores = VoidTables.oreTable(w);
        int raw = 0;
        if (ores != null) for (ItemStack s : ores.stacks) if (GTOreDictUnificator.getAssociation(s) != null
            && GTOreDictUnificator.getAssociation(s).mPrefix == OrePrefixes.rawOre) raw++;
        check(
            "Overworld ore table = GT Void Miner table, as Raw Ore",
            ores != null && ores.rocketTier == 0 && raw > 10 && raw * 2 > ores.stacks.size(),
            ores == null ? "no table for " + VoidTables.dimName(w)
                : raw + " raw of " + ores.stacks.size() + " entries");
        List<GTUOFluid> fluids = VoidTables.pumpFluids(VoidTables.uoDimension(w));
        check("Overworld has GT underground fluids for the Void Pump", fluids.size() >= 3, fluids.size() + " fluids");
        check(
            "NEI void pages filled",
            SkyVoid.VOID_ORES.getAllRecipes()
                .size() >= 5
                && SkyVoid.VOID_FLUIDS.getAllRecipes()
                    .size() >= 10,
            "ores=" + SkyVoid.VOID_ORES.getAllRecipes()
                .size()
                + " fluids="
                + SkyVoid.VOID_FLUIDS.getAllRecipes()
                    .size());

        for (int dx = -2; dx <= 12; dx++)
            for (int dy = -2; dy <= 2; dy++) for (int dz = -2; dz <= 3; dz++) w.setBlockToAir(x + dx, y + dy, z + dz);

        // LV Void Extractor, powered by hand: one Raw Ore every 10 s
        IGregTechTileEntity ex = placeMachine(w, p, SkyVoid.extractors[1], x, y, z);
        int got = 0;
        for (int t = 0; t < 1300 && got == 0; t++) {
            ex.increaseStoredEnergyUnits(32, true);
            tickAll(1, ex);
            for (int i = 0; i < ex.getSizeInventory(); i++) {
                ItemStack s = ex.getStackInSlot(i);
                if (s != null && ores != null)
                    for (ItemStack o : ores.stacks) if (GTUtility.areStacksEqual(s, o)) got += s.stackSize;
            }
        }
        check("LV Void Extractor makes Raw Ore in the Overworld", got > 0, got + " ores");

        // Void Pump: solid steel cube, MV energy above, output hatch below, maintenance beside; circuit 1
        IGregTechTileEntity pc = placeMachine(w, p, SkyVoid.pump, x + 5, y, z);
        MTEVoidPump pump = (MTEVoidPump) pc.getMetaTileEntity();
        pump.construct(SkyVoid.pump, false);
        IGregTechTileEntity pe = placeMachine(w, p, ItemList.Hatch_Energy_MV.get(1L), x + 5, y + 1, z);
        IGregTechTileEntity po = placeMachine(w, p, ItemList.Hatch_Output_MV.get(1L), x + 5, y - 1, z);
        IGregTechTileEntity pm = placeMachine(w, p, ItemList.Hatch_Maintenance.get(1L), x + 6, y, z);
        pc.setInventorySlotContents(pump.getControllerSlotIndex(), GTUtility.getIntegratedCircuit(1));
        int pumped = 0;
        for (int t = 0; t < 400 && pumped == 0; t++) {
            pe.increaseStoredEnergyUnits(512, true);
            fixMaintenance(pump);
            tickAll(1, pc, pe, po, pm);
            FluidStack f = ((MTEHatchOutput) po.getMetaTileEntity()).getFluid();
            if (f != null) pumped = f.amount;
        }
        check(
            "Void Pump forms and pumps fluid #1 in the Overworld",
            pump.mMachine && pumped > 0,
            "formed=" + pump.mMachine
                + " "
                + mbState(pump)
                + " pumped="
                + pumped
                + "L ("
                + (fluids.isEmpty() ? "?" : fluids.get(0).Registry)
                + ")");

        MTEHatchOutput tank = (MTEHatchOutput) po.getMetaTileEntity();
        if (tank.mFluid != null) tank.mFluid.amount = tank.getCapacity();
        String idle = waits(pump);
        tank.mFluid = null;
        check("Void Pump waits while its output hatch is full", idle.isEmpty(), idle);

        IGregTechTileEntity ph = placeMachine(w, p, ItemList.Hatch_Input_IV.get(1L), x + 4, y, z);
        IntSupplier litres = () -> {
            int n = 0;
            for (FluidStack f : pump.mOutputFluids) n += f.amount;
            return n;
        };
        pump.checkStructure(true, pc);
        MTEHatchInput held = (MTEHatchInput) ph.getMetaTileEntity();
        held.mFluid = FluidRegistry.getFluidStack("liquidair", 50_000);
        boolean ran = pump.checkProcessing()
            .wasSuccessful();
        check(
            "Void Pump leaves air alone below IV",
            ran && litres.getAsInt() == 180 && held.mFluid != null && held.mFluid.amount == 50_000,
            ran + " " + litres.getAsInt() + " L, " + (held.mFluid == null ? 0 : held.mFluid.amount) + " L of air left");
        w.setBlockToAir(x + 5, y + 1, z);
        placeMachine(w, p, ItemList.Hatch_Energy_IV.get(1L), x + 5, y + 1, z);
        w.setBlockToAir(x + 5, y - 1, z);
        placeMachine(w, p, ItemList.Hatch_Output_IV.get(1L), x + 5, y - 1, z);
        String lifted = onAir(pump, pc, ph, 10_000, 10_000, litres, 4, 16);
        check("Void Pump brings up 4x on the dimension's air, 16x on it frozen", lifted.isEmpty(), lifted);

        // Void Excavator: robust tungstensteel cube, IV energy above, output bus below, maintenance beside
        IGregTechTileEntity xc = placeMachine(w, p, SkyVoid.excavator, x + 10, y, z);
        MTEVoidExcavator exc = (MTEVoidExcavator) xc.getMetaTileEntity();
        exc.construct(SkyVoid.excavator, false);
        IGregTechTileEntity xe = placeMachine(w, p, ItemList.Hatch_Energy_IV.get(1L), x + 10, y + 1, z);
        IGregTechTileEntity xo = placeMachine(w, p, ItemList.Hatch_Output_Bus_IV.get(1L), x + 10, y - 1, z);
        IGregTechTileEntity xm = placeMachine(w, p, ItemList.Hatch_Maintenance.get(1L), x + 11, y, z);
        int dug = 0;
        for (int t = 0; t < 900 && dug == 0; t++) {
            xe.increaseStoredEnergyUnits(16384, true);
            fixMaintenance(exc);
            tickAll(1, xc, xe, xo, xm);
            for (int i = 0; i < xo.getSizeInventory(); i++) {
                ItemStack s = xo.getStackInSlot(i);
                if (s != null) dug += s.stackSize;
            }
        }
        check(
            "Void Excavator forms and digs " + MTEVoidExcavator.ORES_PER_CYCLE + " ores",
            exc.mMachine && dug == MTEVoidExcavator.ORES_PER_CYCLE,
            "formed=" + exc.mMachine + " dug=" + dug + " " + mbState(exc));
        IGregTechTileEntity xh = placeMachine(w, p, ItemList.Hatch_Input_IV.get(1L), x + 9, y, z);
        for (int i = 0; i < xo.getSizeInventory(); i++) xo.setInventorySlotContents(i, null);
        String flushed = onAir(exc, xc, xh, 100_000, 50_000, () -> {
            int n = 0;
            for (ItemStack i : exc.mOutputItems) n += i.stackSize;
            return n * 400 / exc.mMaxProgresstime;
        }, 2, 4);
        check("Void Excavator digs 2x on the dimension's air, 4x on it frozen", flushed.isEmpty(), flushed);
        for (int i = 0; i < xo.getSizeInventory(); i++)
            xo.setInventorySlotContents(i, new ItemStack(Blocks.bedrock, 64));
        idle = waits(exc);
        for (int i = 0; i < xo.getSizeInventory(); i++) xo.setInventorySlotContents(i, null);
        check("Void Excavator waits while its output bus is full", idle.isEmpty(), idle);
    }

    /**
     * The machine in the Overworld with just enough air for a cycle, a litre too little, the wrong air, none, and
     * frozen air: how much it makes and that it takes exactly its share. Empty if all is right.
     */
    private static String onAir(MTEMultiBlockBase m, IGregTechTileEntity c, IGregTechTileEntity hatch, int litres,
        int frozen, IntSupplier made, int gas, int liquid) {
        MTEHatchInput in = (MTEHatchInput) hatch.getMetaTileEntity();
        m.checkStructure(true, c);
        String[] fluids = { "air", "air", "netherair", null, "liquidair" };
        int[] held = { litres, litres - 1, litres, 0, frozen + 7 };
        int[] times = { gas, 1, 1, 1, liquid }, left = { 0, litres - 1, litres, 0, 7 };
        String bad = "";
        in.mFluid = null;
        if (!m.checkProcessing()
            .wasSuccessful()) return "doesn't run: " + mbState(m);
        int plain = made.getAsInt();
        in.disableFilter = false; // the hatch's "only what the recipes use" switch
        m.getStoredFluids();
        if (!in.isFluidInputAllowed(FluidRegistry.getFluidStack("air", 1))) bad += "a filtering hatch keeps air out; ";
        in.disableFilter = true;
        for (int i = 0; i < fluids.length; i++) {
            in.mFluid = fluids[i] == null ? null : FluidRegistry.getFluidStack(fluids[i], held[i]);
            boolean ran = m.checkProcessing()
                .wasSuccessful();
            int n = ran ? made.getAsInt() : -1, rest = in.mFluid == null ? 0 : in.mFluid.amount;
            if (n != plain * times[i] || rest != left[i])
                bad += held[i] + " L of " + fluids[i] + ": " + n + " of " + plain + ", " + rest + " L left; ";
        }
        in.mFluid = null;
        return bad;
    }

    /** With its output full: stops, runs when told to void, and one saved before 1.0.8 stops too. Empty if so. */
    private static String waits(MTEMultiBlockBase m) {
        if (m.checkProcessing()
            .wasSuccessful()) return "runs on";
        m.setVoidingMode(VoidingMode.VOID_ALL);
        if (!m.checkProcessing()
            .wasSuccessful()) return "can't be told to void";
        NBTTagCompound now = new NBTTagCompound();
        m.saveNBTData(now);
        m.loadNBTData(now);
        if (m.getVoidingMode() != VoidingMode.VOID_ALL) return "forgets the player's choice";
        now.removeTag("waitsWhenFull");
        m.loadNBTData(now);
        return m.getVoidingMode() == VoidingMode.VOID_NONE ? "" : "an old one still voids";
    }

    private static IGregTechTileEntity placeMachine(WorldServer w, EntityPlayer p, ItemStack stack, int x, int y,
        int z) {
        ((ItemBlock) stack.getItem()).placeBlockAt(stack.copy(), p, w, x, y, z, 1, 0.5f, 0.5f, 0.5f, 0);
        IGregTechTileEntity te = (IGregTechTileEntity) w.getTileEntity(x, y, z);
        te.setFrontFacing(ForgeDirection.NORTH);
        return te;
    }

    private static void tickAll(int ticks, IGregTechTileEntity... tes) {
        for (int t = 0; t < ticks; t++) for (IGregTechTileEntity te : tes) ((TileEntity) te).updateEntity();
    }

    /** What a player does with their tools on a new multiblock: fix all six maintenance problems, switch it on. */
    private static void fixMaintenance(MTEMultiBlockBase m) {
        m.mWrench = m.mScrewdriver = m.mSoftMallet = m.mHardHammer = m.mSolderingTool = m.mCrowbar = true;
        m.getBaseMetaTileEntity()
            .enableWorking();
    }

    private static String mbState(MTEMultiBlockBase m) {
        return "[check=" + (m.getCheckRecipeResult() == null ? "null"
            : m.getCheckRecipeResult()
                .getID())
            + " repair="
            + m.getRepairStatus()
            + "/"
            + m.getIdealStatus()
            + " progress="
            + m.mProgresstime
            + "/"
            + m.mMaxProgresstime
            + " eu="
            + m.getBaseMetaTileEntity()
                .getStoredEU()
            + " active="
            + m.getBaseMetaTileEntity()
                .isActive()
            + " allowed="
            + m.getBaseMetaTileEntity()
                .isAllowedToWork()
            + "]";
    }
}
