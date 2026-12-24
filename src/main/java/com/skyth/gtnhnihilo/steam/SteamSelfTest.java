package com.skyth.gtnhnihilo.steam;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.Check;
import com.skyth.gtnhnihilo.content.ItemMesh;
import com.skyth.gtnhnihilo.content.SkyContent;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEHatchInput;
import gregtech.api.metatileentity.implementations.MTEHatchInputBus;
import gregtech.api.metatileentity.implementations.MTEHatchMultiInput;
import gregtech.api.util.GTUtility;
import gtPlusPlus.xmod.gregtech.api.enums.GregtechItemList;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.base.MTEHatchCustomFluidBase;
import gtPlusPlus.xmod.gregtech.api.metatileentity.implementations.base.MTESteamMultiBlockBase;

/**
 * Self-test for the steam multiblocks: builds each one like a player (structure, steam hatch, steam buses, input
 * hatches on the front face), feeds it and checks what comes out. Called from SelfTest.
 */
public final class SteamSelfTest {

    private SteamSelfTest() {}

    public static void run(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        for (int dx = -2; dx <= 20; dx++)
            for (int dy = -4; dy <= 4; dy++) for (int dz = -2; dz <= 9; dz++) w.setBlockToAir(x + dx, y + dy, z + dz);
        int recipes = 0;
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) {
            ItemStack out = ((IRecipe) o).getRecipeOutput();
            if (out != null && (GTUtility.areStacksEqual(out, SkySteam.stoneGenerator)
                || SkySteam.sluice != null && GTUtility.areStacksEqual(out, SkySteam.sluice))) recipes++;
        }
        c.check(
            "crafting recipes for the steam multiblock controllers",
            recipes == (SkySteam.sluice != null ? 2 : 1),
            recipes + " recipes");
        stoneGenerator(w, p, x, y, z, c);
        if (SkySteam.sluice != null) sluice(w, p, x + 8, y, z, c);
        highPressure(w, p, x + 16, y, z, c);
    }

    /**
     * A formed multiblock and its hatches: [0] controller, [1] steam hatch, [2] input bus, [3] output bus, [4..] input
     * hatches.
     */
    private static IGregTechTileEntity[] build(WorldServer w, EntityPlayer p, ItemStack controller, int pressure,
        int hatches, int x, int y, int z) {
        IGregTechTileEntity[] t = new IGregTechTileEntity[4 + hatches];
        t[0] = place(w, p, controller, x, y, z);
        ItemStack trigger = controller.copy();
        trigger.stackSize = pressure; // tier 1 = bronze, 2 = steel
        ((MTESteamMultiBlockBase<?>) t[0].getMetaTileEntity()).construct(trigger, false);
        t[1] = place(w, p, GregtechItemList.Hatch_Input_Steam.get(1L), x, y + 1, z);
        t[2] = place(w, p, GregtechItemList.Hatch_Input_Bus_Steam.get(1L), x - 1, y, z);
        t[3] = place(w, p, GregtechItemList.Hatch_Output_Bus_Steam.get(1L), x + 1, y, z);
        for (int i = 0; i < hatches; i++) t[4 + i] = place(w, p, ItemList.Hatch_Input_LV.get(1L), x - 1 + i, y - 1, z);
        t[0].enableWorking();
        return t;
    }

    private static IGregTechTileEntity place(WorldServer w, EntityPlayer p, ItemStack stack, int x, int y, int z) {
        ((ItemBlock) stack.getItem()).placeBlockAt(stack.copy(), p, w, x, y, z, 1, 0.5f, 0.5f, 0.5f, 0);
        IGregTechTileEntity te = (IGregTechTileEntity) w.getTileEntity(x, y, z);
        te.setFrontFacing(ForgeDirection.NORTH);
        return te;
    }

    private static void tick(IGregTechTileEntity[] tes) {
        MTEHatchCustomFluidBase steam = (MTEHatchCustomFluidBase) tes[1].getMetaTileEntity();
        steam.fill(Materials.Steam.getGas(1000), true);
        for (IGregTechTileEntity te : tes) ((TileEntity) te).updateEntity();
    }

    /** Empties an output bus; returns how many items it held. */
    private static int takeAll(IGregTechTileEntity inv) {
        int n = count(inv, null);
        for (int i = 0; i < inv.getSizeInventory(); i++) inv.setInventorySlotContents(i, null);
        return n;
    }

    private static MTEHatchInput hatch(IGregTechTileEntity te) {
        return (MTEHatchInput) te.getMetaTileEntity();
    }

    private static int amount(MTEHatchInput h) {
        FluidStack f = h.getFluid();
        return f == null ? 0 : f.amount;
    }

    private static int count(IGregTechTileEntity inv, Item item) {
        int n = 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && (item == null || s.getItem() == item)) n += s.stackSize;
        }
        return n;
    }

    private static void stoneGenerator(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        IGregTechTileEntity[] t = build(w, p, SkySteam.stoneGenerator, 1, 2, x, y, z);
        MTESteamStoneGenerator m = (MTESteamStoneGenerator) t[0].getMetaTileEntity();
        MTEHatchInput water = hatch(t[4]), lava = hatch(t[5]);
        // a little less than the 8,000 L the hatches must hold: nothing
        water.fill(new FluidStack(FluidRegistry.WATER, SkySteam.KEPT_FLUID), true);
        lava.fill(new FluidStack(FluidRegistry.LAVA, SkySteam.KEPT_FLUID - 1000), true);
        circuit(t[2], 1);
        Item cobble0 = Item.getItemFromBlock(Blocks.cobblestone);
        for (int i = 0; i < 120; i++) tick(t);
        c.check(
            "Steam Stone Generator: no cobble with 7,000 L of lava (needs 8,000 L in the hatches)",
            count(t[3], cobble0) == 0,
            "cobble=" + count(t[3], cobble0));
        lava.fill(new FluidStack(FluidRegistry.LAVA, 1000), true);
        Item cobble = Item.getItemFromBlock(Blocks.cobblestone);
        for (int i = 0; i < 400 && count(t[3], cobble) < 6; i++) tick(t);
        int made = count(t[3], cobble);
        int lavaUsed = SkySteam.KEPT_FLUID - amount(lava);
        c.check(
            "Steam Stone Generator (bronze) makes cobble from water + lava, 8 at a time, without using them up",
            m.mMachine && m.getTier() == 1 && made >= 6 && lavaUsed == 0 && amount(water) == SkySteam.KEPT_FLUID,
            "formed=" + m.mMachine
                + " tier="
                + m.getTier()
                + " cobble="
                + made
                + " lava used="
                + lavaUsed
                + "L"
                + state(m));

        // no lava in the hatch: no cobble, even though the recipe doesn't use it up
        lava.drain(SkySteam.KEPT_FLUID, true);
        for (int i = 0; i < 60; i++) tick(t);
        int before = count(t[3], cobble);
        for (int i = 0; i < 120; i++) tick(t);
        c.check(
            "Steam Stone Generator: no cobble without lava in the hatch",
            count(t[3], cobble) == before,
            "cobble " + before + " -> " + count(t[3], cobble));
        lava.fill(new FluidStack(FluidRegistry.LAVA, SkySteam.KEPT_FLUID), true);

        // circuit 3 + glowstone: netherrack, at the Stone Barrel's lava price
        circuit(t[2], 3);
        t[2].setInventorySlotContents(1, new ItemStack(Items.glowstone_dust, 1));
        Item netherrack = Item.getItemFromBlock(Blocks.netherrack);
        int lavaBefore = amount(lava);
        for (int i = 0; i < 300 && count(t[3], netherrack) == 0; i++) tick(t);
        int rack = count(t[3], netherrack);
        c.check(
            "Steam Stone Generator: glowstone + lava -> netherrack",
            rack == SkySteam.NETHERRACK_PER_DUST && lavaBefore - amount(lava) >= SkySteam.NETHERRACK_LAVA,
            "netherrack=" + rack + " lava used=" + (lavaBefore - amount(lava)) + "L");
    }

    private static void sluice(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        IGregTechTileEntity[] t = build(w, p, SkySteam.sluice, 1, 1, x, y, z);
        MTESteamSluice m = (MTESteamSluice) t[0].getMetaTileEntity();
        MTEHatchInput water = hatch(t[4]);
        // the troughs start empty and fill from the hatch, 1000 L a block (once the structure has formed)
        for (int i = 0; i < 400 && (!m.mMachine || m.troughCount() == 0 || m.mInputHatches.isEmpty()); i++) tick(t);
        boolean emptyAtFirst = m.troughFluid() == null;
        fillTroughs(m, water, FluidRegistry.WATER);
        c.check(
            "Steam Sluice fills its empty troughs with water from the input hatch",
            emptyAtFirst && m.troughsFullOf(FluidRegistry.WATER),
            "troughs=" + m.troughCount()
                + " hatches="
                + m.mInputHatches.size()
                + " hatch="
                + amount(water)
                + " empty at first="
                + emptyAtFirst
                + " now "
                + m.troughFluid());
        water.drain(Integer.MAX_VALUE, true);
        water.fill(new FluidStack(FluidRegistry.WATER, 4000), true);
        t[2].setInventorySlotContents(0, new ItemStack(Blocks.gravel, 16));
        for (int i = 0; i < 200; i++) tick(t);
        int left = count(t[2], Item.getItemFromBlock(Blocks.gravel));
        c.check(
            "Steam Sluice waits for a mesh",
            m.mMachine && left == 16 && amount(water) == 4000,
            "formed=" + m.mMachine + " gravel=" + left);

        t[2].setInventorySlotContents(1, new ItemStack(SkyContent.mesh, 1, ItemMesh.STRING));
        // the steam output bus holds 4 stacks: empty it each tick like a pipe would, or 4 different drops stall it
        // outputs are rolled when a batch starts: count what each batch rolled, then check all of it came out
        int out = 0, rolled = 0, batches = 0;
        ItemStack[] seen = null;
        for (int i = 0; i < 3 * MTESteamSluice.TICKS_LP && count(t[2], Item.getItemFromBlock(Blocks.gravel)) > 0; i++) {
            tick(t);
            out += takeAll(t[3]);
            if (m.mOutputItems != null && m.mOutputItems != seen) {
                seen = m.mOutputItems;
                batches++;
                for (ItemStack s : seen) if (s != null) rolled += s.stackSize;
            }
        }
        for (int i = 0; i < MTESteamSluice.TICKS_LP + 5; i++) { // let the last batch finish
            tick(t);
            out += takeAll(t[3]);
        }
        left = count(t[2], Item.getItemFromBlock(Blocks.gravel));
        int washed = 16 - left;
        c.check(
            "Steam Sluice (bronze) washes gravel 8 at a time with the sluice pool",
            washed == 16 && batches == 2
                && amount(water) == 4000 - 16 * 100
                && out == rolled
                && count(t[2], SkyContent.mesh) == 1,
            "washed=" + washed
                + " batches="
                + batches
                + " rolled="
                + rolled
                + " water left="
                + amount(water)
                + "L outputs="
                + out
                + " mesh kept="
                + count(t[2], SkyContent.mesh));

        // lava pumped in once the water is gone: the troughs boil dry and refill with lava, and back again
        water.drain(Integer.MAX_VALUE, true);
        fillTroughs(m, water, FluidRegistry.LAVA);
        boolean lava = m.troughsFullOf(FluidRegistry.LAVA);
        water.drain(Integer.MAX_VALUE, true);
        fillTroughs(m, water, FluidRegistry.WATER);
        c.check(
            "Steam Sluice switches its troughs between water and lava by what's in the hatch",
            lava && m.troughsFullOf(FluidRegistry.WATER),
            "lava full=" + lava + " then " + m.troughFluid());

        // a Quadruple Input Hatch with the water in its second slot, behind another fluid
        w.setBlockToAir(x - 1, y - 1, z);
        t[4] = place(w, p, ItemList.Hatch_Input_Multi_2x2_EV.get(1L), x - 1, y - 1, z);
        MTEHatchMultiInput quad = (MTEHatchMultiInput) t[4].getMetaTileEntity();
        m.checkStructure(true, t[0]);
        quad.setFluid(new FluidStack(FluidRegistry.LAVA, 500), 0);
        quad.setFluid(new FluidStack(FluidRegistry.WATER, 8000), 1);
        t[2].setInventorySlotContents(2, new ItemStack(Blocks.gravel, 8));
        for (int i = 0; i < 2 * MTESteamSluice.TICKS_LP && count(t[2], Item.getItemFromBlock(Blocks.gravel)) > 0; i++) {
            tick(t);
            takeAll(t[3]);
        }
        FluidStack behind = quad.getFluid(1);
        c.check(
            "Steam Sluice washes with water from any slot of a Quadruple Input Hatch",
            m.mMachine && count(t[2], Item.getItemFromBlock(Blocks.gravel)) == 0
                && behind != null
                && behind.amount == 8000 - 8 * 100
                && quad.getFluid(0).amount == 500,
            "formed=" + m.mMachine
                + " gravel="
                + count(t[2], Item.getItemFromBlock(Blocks.gravel))
                + " water="
                + (behind == null ? 0 : behind.amount)
                + state(m));
    }

    /** Tops the hatch up with {@code f} and lets the sluice tend its troughs until they are full of it. */
    private static void fillTroughs(MTESteamSluice m, MTEHatchInput hatch, Fluid f) {
        for (int i = 0; i < 40 && !m.troughsFullOf(f); i++) {
            hatch.fill(new FluidStack(f, 4000), true);
            m.tendTroughs();
        }
    }

    private static void highPressure(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        IGregTechTileEntity[] t = build(w, p, SkySteam.stoneGenerator, 2, 2, x, y, z);
        MTESteamStoneGenerator m = (MTESteamStoneGenerator) t[0].getMetaTileEntity();
        hatch(t[4]).fill(new FluidStack(FluidRegistry.WATER, SkySteam.KEPT_FLUID), true);
        hatch(t[5]).fill(new FluidStack(FluidRegistry.LAVA, SkySteam.KEPT_FLUID), true);
        circuit(t[2], 1);
        Item cobble = Item.getItemFromBlock(Blocks.cobblestone);
        for (int i = 0; i < 400 && count(t[3], cobble) < 8; i++) tick(t);
        c.check(
            "Steam Stone Generator forms at high pressure (steel) with 8 parallel",
            m.mMachine && m.getTier() == 2 && m.getMaxParallelRecipes() == 8 && count(t[3], cobble) >= 8,
            "formed=" + m.mMachine + " tier=" + m.getTier() + " cobble=" + count(t[3], cobble) + state(m));
    }

    /** The bus's circuit slot, as a player sets it in the bus GUI. */
    private static void circuit(IGregTechTileEntity bus, int n) {
        int slot = ((MTEHatchInputBus) bus.getMetaTileEntity()).getCircuitSlot();
        bus.setInventorySlotContents(slot, GTUtility.getIntegratedCircuit(n));
    }

    private static String state(MTESteamMultiBlockBase<?> m) {
        return " [check=" + m.getCheckRecipeResult()
            .getID()
            + " recipes="
            + SkySteam.STONE.getAllRecipes()
                .size()
            + " steam="
            + m.getTotalSteamStored()
            + " inputs="
            + m.getStoredInputs()
            + " fluids="
            + m.getStoredFluids()
            + " progress="
            + m.mProgresstime
            + "/"
            + m.mMaxProgresstime
            + "]";
    }
}
