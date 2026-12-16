package com.skyth.gtnhnihilo.content;

import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/**
 * Self-test of the sluice line, called from {@code SelfTest}: every tier's recipe at its voltage, the
 * mesh cap, speed and parallel washing, pulling from inventories, the output buffer, the Tungstensteel filter, crushed
 * blocks from 2x2 dust, and the per-tick cost of 1000 top-tier sluices.
 */
public final class SluiceSelfTest {

    public interface Check {

        void check(String name, boolean ok, String detail);
    }

    private SluiceSelfTest() {}

    private static final long[] EU = { 0, 0, TierEU.RECIPE_LV, TierEU.RECIPE_MV, TierEU.RECIPE_HV, TierEU.RECIPE_EV,
        TierEU.RECIPE_IV };

    public static void run(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        if (SkyContent.sluice == null) return;
        recipes(w, c);
        oreRates();
        int lane = 0;
        for (int t = 0; t < SluiceTier.COUNT; t++) speed(w, x + 4 * lane++, y, z, t, c);
        TileSluice ms = place(w, x + 4 * lane++, y, z, SluiceTier.WOOD, true);
        ms.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.FLINT);
        com.skyth.gtnhnihilo.recipe.DropTable.Drop probe = new com.skyth.gtnhnihilo.recipe.DropTable("probe")
            .tier(ItemMesh.STRING)
            .add(new ItemStack(Blocks.dirt), 0.5f)
            .getDrops()
            .get(0);
        c.check(
            "finer meshes wash faster, small drop bonus: Flint Mesh in a Wooden Sluice 2880 ticks, string drop 50% -> 52.5%",
            ms.ticksPerBatch() == 2880 && Math.abs(probe.chanceAt(ItemMesh.FLINT) - 0.525f) < 1e-4,
            ms.ticksPerBatch() + " ticks, " + probe.chanceAt(ItemMesh.FLINT));
        ms.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.IRON);
        c.check(
            "a retired Iron Mesh still works, as a Flint Mesh",
            ItemMesh.tier(ms.mesh) == ItemMesh.FLINT && ms.ticksPerBatch() == 2880,
            ItemMesh.tier(ms.mesh) + " / " + ms.ticksPerBatch() + " ticks");
        ms.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.FLINT);
        meshCap(w, p, x, y + 4, z, c);
        pulls(w, x, y + 8, z, c);
        buffer(w, x + 8, y + 8, z, c);
        filter(w, x + 16, y + 8, z, c);
        hopperBowl(w, x + 24, y + 8, z, c);
        loneBox(w, x + 32, y + 8, z, c);
        thousand(w, x, y + 12, z + 20, c);
    }

    /** Logs the raw ore a block of gravel or sand gives per mesh (for balancing against the Void Extractor). */
    private static void oreRates() {
        for (ItemStack in : new ItemStack[] { new ItemStack(Blocks.gravel), new ItemStack(Blocks.sand) }) {
            com.skyth.gtnhnihilo.recipe.DropTable t = com.skyth.gtnhnihilo.recipe.SieveRegistry
                .find(in, FluidRegistry.WATER);
            if (t == null) continue;
            StringBuilder b = new StringBuilder("[orerate] " + in.getDisplayName() + ":");
            for (int m = 0; m <= ItemMesh.MAX_TIER; m++) {
                float ore = 0, all = 0;
                for (com.skyth.gtnhnihilo.recipe.DropTable.Drop d : t.getDrops()) {
                    if (d.stack == null) continue;
                    float n = d.chanceAt(m) * d.stack.stackSize;
                    all += n;
                    for (int id : net.minecraftforge.oredict.OreDictionary.getOreIDs(d.stack)) {
                        String name = net.minecraftforge.oredict.OreDictionary.getOreName(id);
                        if (name.startsWith("rawOre") || name.startsWith("ore")) {
                            ore += n;
                            break;
                        }
                    }
                }
                b.append(String.format(" m%d ore=%.3f all=%.3f;", m, ore, all));
            }
            com.skyth.gtnhnihilo.GTNHNihilo.LOG.info(b.toString());
        }
    }

    // ---- recipes ----

    private static void recipes(WorldServer w, Check c) {
        // Steel and up are retired: no recipe anywhere, hidden in NEI
        StringBuilder made = new StringBuilder();
        for (int t = SluiceTier.STEEL; t < SluiceTier.COUNT; t++) {
            ItemStack want = SkyContent.sluiceStack(t);
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes())
                if (r.mOutputs != null && r.mOutputs.length > 0 && GTUtility.areStacksEqual(r.mOutputs[0], want))
                    made.append(SluiceTier.get(t).name)
                        .append(' ');
        }
        c.check("sluice: Steel..Tungstensteel retired (no Assembler recipe)", made.length() == 0, made.toString());
        boolean hand = false;
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) {
            ItemStack out = ((IRecipe) o).getRecipeOutput();
            if (out != null && GTUtility.areStacksEqual(out, SkyContent.sluiceStack(SluiceTier.STEEL))) hand = true;
        }
        c.check("sluice: no hand recipe for the Steel Sluice", !hand, "");
        // the Wooden Sluice is the first machine: its fence must be craftable by hand
        StringBuilder fence = new StringBuilder();
        boolean wooden = false;
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) {
            ItemStack out = ((IRecipe) o).getRecipeOutput();
            if (out == null) continue;
            if (out.getItem() == net.minecraft.item.Item.getItemFromBlock(net.minecraft.init.Blocks.fence)) fence
                .append(
                    o.getClass()
                        .getSimpleName())
                .append(' ');
            if (GTUtility.areStacksEqual(out, SkyContent.sluiceStack(SluiceTier.WOOD))) wooden = true;
        }
        c.check(
            "sluice: Wooden Sluice crafts by hand, and its oak fence has a hand recipe",
            wooden && fence.length() > 0,
            "fence recipes: " + fence);

        // crushed blocks: Forge Hammer from the stone, Macerator to one dust (no 2x2 of dust)
        StringBuilder bad = new StringBuilder();
        int ok = 0;
        for (BlockCrushed.Entry e : BlockCrushed.ENTRIES) {
            ItemStack stone = e.stone(), crushed = e.stack(1);
            if (stone == null || e.dustStack(1) == null) continue;
            boolean hammer = false, mac = false;
            for (GTRecipe r : RecipeMaps.hammerRecipes.getAllRecipes())
                hammer |= r.mInputs.length > 0 && GTUtility.areStacksEqual(r.mInputs[0], stone)
                    && r.mOutputs.length > 0
                    && GTUtility.areStacksEqual(r.mOutputs[0], crushed);
            for (GTRecipe r : RecipeMaps.maceratorRecipes.getAllRecipes())
                mac |= r.mInputs.length > 0 && GTUtility.areStacksEqual(r.mInputs[0], crushed)
                    && r.mOutputs.length > 0
                    && r.mOutputs[0].stackSize == 1;
            InventoryCrafting grid = new InventoryCrafting(new Container() {

                @Override
                public boolean canInteractWith(EntityPlayer player) {
                    return true;
                }
            }, 2, 2);
            for (int i = 0; i < 4; i++) grid.setInventorySlotContents(i, e.dustStack(1));
            ItemStack r = CraftingManager.getInstance()
                .findMatchingRecipe(grid, w);
            boolean grid2x2 = r != null && GTUtility.areStacksEqual(r, crushed);
            if (hammer && mac && !grid2x2) ok++;
            else bad.append(e.name)
                .append(hammer ? "" : " no-hammer")
                .append(mac ? "" : " no-macerator")
                .append(grid2x2 ? " 2x2" : "")
                .append("; ");
        }
        c.check(
            "crushed stone: Forge Hammer from the stone, Macerator to one dust, no 2x2",
            bad.length() == 0 && ok >= 20,
            ok + " ok " + bad);
    }

    // ---- behaviour ----

    private static TileSluice place(WorldServer w, int x, int y, int z, int tier, boolean chest) {
        w.getChunkProvider()
            .loadChunk(x >> 4, z >> 4);
        ItemStack s = SkyContent.sluiceStack(tier);
        w.setBlock(x, y, z, Blocks.air, 0, 2);
        w.setBlock(x, y, z, net.minecraft.block.Block.getBlockFromItem(s.getItem()), s.getItemDamage(), 3); // chute +Z
        if (chest) w.setBlock(x, y, z + 2, Blocks.chest);
        return (TileSluice) w.getTileEntity(x, y, z);
    }

    /** Washes 3 batches: exactly 3 x parallel blocks in about 3 x the tier's ticks, results in the chest. */
    private static void speed(WorldServer w, int x, int y, int z, int tier, Check c) {
        SluiceTier t = SluiceTier.get(tier);
        TileSluice s = place(w, x, y, z, tier, true);
        s.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.STRING);
        s.fill(null, new FluidStack(FluidRegistry.WATER, t.tank), true);
        s.load(new ItemStack(Blocks.gravel, 64), true);
        int ticks = 3 * (t.ticks + 1) + 2;
        for (int i = 0; i < ticks; i++) s.updateEntity();
        int washed = 64 - s.queued() - (s.contents == null ? 0 : s.contents.stackSize);
        int water = s.tank.getFluidAmount();
        TileEntityChest chest = (TileEntityChest) w.getTileEntity(x, y, z + 2);
        // below Aluminium results drop off the end (for a hopper) even with a chest there; from Aluminium up they go in
        AxisAlignedBB end = AxisAlignedBB.getBoundingBox(x - 1, y - 1, z + 1, x + 2, y + 3, z + 4);
        int got = 0, dropped = 0;
        // a few blocks through a String Mesh can find nothing: keep washing (up to the stack) until something lands
        for (int i = 0; i < 64 * (t.ticks + 1) && got + dropped == 0; i++) {
            if (i > 0) s.updateEntity();
            for (int k = 0; k < chest.getSizeInventory(); k++)
                if (chest.getStackInSlot(k) != null) got += chest.getStackInSlot(k).stackSize;
            for (Object o : w.getEntitiesWithinAABB(EntityItem.class, end))
                dropped += ((EntityItem) o).getEntityItem().stackSize;
        }
        // what drops lands on top of a hopper under the end: inside the column past the chute, moving away from it
        boolean overHopper = true;
        for (Object o : w.getEntitiesWithinAABB(EntityItem.class, end)) {
            EntityItem e = (EntityItem) o;
            overHopper &= e.posX >= x && e.posX < x + 1 && e.posZ >= z + 2 && e.posZ < z + 3 && e.motionZ >= 0;
            e.setDead();
        }
        boolean placed = t.buffer ? got > 0 && dropped == 0 : got == 0 && dropped > 0 && overHopper;
        c.check(
            "sluice " + t.name
                + ": "
                + t.parallel
                + " a batch, 3 batches in "
                + ticks
                + " ticks, "
                + (t.buffer ? "into the chest" : "dropped off the end onto a hopper under it, not into the chest"),
            washed == 3 * t.parallel && placed && water == t.tank - washed * 100 && s.capacity() == t.tank,
            washed + " washed, " + got + " items in chest, " + dropped + " dropped, " + water + " L left");
        c.check(
            "sluice " + t.name + ": lava " + (t.lava ? "taken" : "refused"),
            (s.canFill(null, FluidRegistry.LAVA)) == t.lava,
            "");
        c.check(
            "sluice " + t.name + ": hoppers " + (t.automated ? "insert" : "can't"),
            s.canInsertItem(0, new ItemStack(Blocks.gravel), 1) == t.automated || s.queued() >= 64,
            "");
    }

    private static void meshCap(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        StringBuilder bad = new StringBuilder();
        for (int tier = 0; tier < SluiceTier.COUNT; tier++) {
            SluiceTier t = SluiceTier.get(tier);
            if (SluiceTier.retired(tier)) continue;
            TileSluice s = place(w, x + 4 * tier, y, z, tier, false);
            if (t.maxMesh < ItemMesh.BRONZE) {
                // the next mesh that is still made (the retired Iron Mesh works as a Flint Mesh)
                int finer = ItemMesh.retired(t.maxMesh + 1) ? t.maxMesh + 2 : t.maxMesh + 1;
                p.inventory.setInventorySlotContents(p.inventory.currentItem, new ItemStack(SkyContent.mesh, 1, finer));
                s.onActivated(p, 1);
                if (s.mesh != null) bad.append(t.name)
                    .append(" took mesh ")
                    .append(finer)
                    .append("; ");
                // a too-fine mesh put in by other means does no work
                s.mesh = new ItemStack(SkyContent.mesh, 1, finer);
                s.fill(null, new FluidStack(FluidRegistry.WATER, 1000), true);
                s.load(new ItemStack(Blocks.gravel, 4), true);
                for (int i = 0; i < t.ticks + 5; i++) s.updateEntity();
                if (s.queued() != 4) bad.append(t.name)
                    .append(" worked with a too-fine mesh; ");
                s.mesh = null;
            }
            p.inventory.setInventorySlotContents(p.inventory.currentItem, new ItemStack(SkyContent.mesh, 1, t.maxMesh));
            s.onActivated(p, 1);
            if (s.mesh == null || ItemMesh.tier(s.mesh) != t.maxMesh) bad.append(t.name)
                .append(" refused its own mesh; ");
            s.mesh = null;
        }
        p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
        c.check(
            "sluice: a mesh above the sluice's tier doesn't fit (Wooden: String ... Bronze: all)",
            bad.length() == 0,
            bad.toString());
    }

    /** Steel and up pull washable blocks out of a chest beside them; Wooden and Bronze don't. */
    private static void pulls(WorldServer w, int x, int y, int z, Check c) {
        int[] tiers = { SluiceTier.BRONZE, SluiceTier.STEEL };
        int[] got = new int[2];
        for (int k = 0; k < 2; k++) {
            int sx = x + 4 * k;
            TileSluice s = place(w, sx, y, z, tiers[k], false);
            w.setBlock(sx - 1, y, z, Blocks.chest);
            TileEntityChest ch = (TileEntityChest) w.getTileEntity(sx - 1, y, z);
            ch.setInventorySlotContents(0, new ItemStack(Items.flint, 5)); // not washable: stays
            ch.setInventorySlotContents(1, new ItemStack(Blocks.gravel, 40));
            for (int i = 0; i < 45; i++) s.updateEntity();
            got[k] = s.queued();
            if (k == 1) c.check(
                "sluice steel: leaves what it can't wash in the chest",
                ch.getStackInSlot(0) != null && ch.getStackInSlot(0).stackSize == 5,
                "");
        }
        c.check(
            "sluice: Steel pulls gravel from a chest beside it, Bronze doesn't",
            got[0] == 0 && got[1] == 40,
            got[0] + " / " + got[1]);
    }

    /**
     * Aluminium keeps what has nowhere to go (dropping the rest once full) and empties into a chest once there is one.
     */
    private static void buffer(WorldServer w, int x, int y, int z, Check c) {
        TileSluice s = place(w, x, y, z, SluiceTier.ALUMINIUM, false);
        s.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.STRING);
        s.fill(null, new FluidStack(FluidRegistry.WATER, 48000), true);
        s.load(new ItemStack(Blocks.gravel, 64), true);
        for (int i = 0; i < (s.ticksPerBatch() + 1) * 12; i++) s.updateEntity();
        int spilled = 0;
        for (Object o : w.getEntitiesWithinAABB(
            EntityItem.class,
            AxisAlignedBB.getBoundingBox(x - 2, y - 2, z - 2, x + 3, y + 3, z + 4))) {
            EntityItem e = (EntityItem) o;
            if (!e.isDead) spilled++;
            e.setDead();
        }
        int kept = s.buffered();
        boolean pipeable = false;
        for (int slot : s.getAccessibleSlotsFromSide(0))
            if (s.getStackInSlot(slot) != null && s.canExtractItem(slot, s.getStackInSlot(slot), 0)) pipeable = true;
        w.setBlock(x, y, z + 2, Blocks.chest);
        for (int i = 0; i < 25; i++) s.updateEntity();
        c.check(
            "sluice aluminium: keeps results with no chest (pipes can pull), drops the rest when full, then empties into a chest",
            kept > 0 && (spilled == 0 || kept >= 9) && pipeable && s.buffered() == 0,
            kept + " kept, " + spilled + " spilled, " + s.buffered() + " left after the chest");
    }

    /** Tungstensteel filter: flint down the chute, everything else into the chest under the box. */
    private static void filter(WorldServer w, int x, int y, int z, Check c) {
        TileSluice s = place(w, x, y, z, SluiceTier.TUNGSTENSTEEL, true);
        w.setBlock(x, y - 1, z, Blocks.chest);
        // set the way a player does: sneak-right-click with flint (the click Minecraft would otherwise skip)
        net.minecraft.entity.player.EntityPlayer p = net.minecraftforge.common.util.FakePlayerFactory
            .get(w, new com.mojang.authlib.GameProfile(null, "[SluiceTest]"));
        p.inventory.setInventorySlotContents(p.inventory.currentItem, new ItemStack(Items.flint, 5));
        p.setSneaking(true);
        boolean cancelled = net.minecraftforge.event.ForgeEventFactory
            .onPlayerInteract(
                p,
                net.minecraftforge.event.entity.player.PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,
                x,
                y,
                z,
                1,
                w)
            .isCanceled();
        c.check(
            "sluice tungstensteel: sneak-right-click with flint sets the filter (and places nothing)",
            cancelled && s.filter != null && s.filter.getItem() == Items.flint,
            "cancelled=" + cancelled + " filter=" + s.filter);
        p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
        p.setSneaking(false);
        if (s.filter == null) s.filter = new ItemStack(Items.flint);
        s.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.STRING);
        s.fill(null, new FluidStack(FluidRegistry.WATER, 128000), true);
        s.load(new ItemStack(Blocks.gravel, 64), true);
        for (int i = 0; i < (s.ticksPerBatch() + 1) * 11; i++) s.updateEntity();
        int[] end = count((TileEntityChest) w.getTileEntity(x, y, z + 2)),
            under = count((TileEntityChest) w.getTileEntity(x, y - 1, z));
        c.check(
            "sluice tungstensteel: filter sends flint down the chute, the rest under the box",
            end[0] > 0 && end[1] == 0 && under[0] == 0 && under[1] > 0,
            "chute: " + end[0]
                + " flint + "
                + end[1]
                + " other; under: "
                + under[0]
                + " flint + "
                + under[1]
                + " other");
    }

    /** A result lying in the bowl of the hopper under the end of the chute goes into the hopper. */
    private static void hopperBowl(WorldServer w, int x, int y, int z, Check c) {
        TileSluice s = place(w, x, y, z, SluiceTier.WOOD, false);
        w.setBlock(x, y - 1, z + 2, Blocks.hopper);
        EntityItem e = new EntityItem(w, x + 0.5, y - 0.25, z + 2.5, new ItemStack(Items.flint, 3));
        e.motionX = e.motionY = e.motionZ = 0;
        w.spawnEntityInWorld(e);
        for (int i = 0; i < 21; i++) s.updateEntity();
        net.minecraft.inventory.IInventory h = (net.minecraft.inventory.IInventory) w.getTileEntity(x, y - 1, z + 2);
        int in = 0;
        for (int i = 0; i < h.getSizeInventory(); i++)
            if (h.getStackInSlot(i) != null) in += h.getStackInSlot(i).stackSize;
        c.check(
            "sluice: an item stuck in the bowl of the hopper under the chute goes into it",
            in == 3 && e.isDead,
            in + " in the hopper");
    }

    /** A box set down on its own (a command, a schematic) puts its chute in front of it. */
    private static void loneBox(WorldServer w, int x, int y, int z, Check c) {
        TileSluice s = place(w, x, y, z, SluiceTier.WOOD, false);
        boolean before = w.getBlock(x, y, z + 1) == SkyContent.sluice;
        for (int i = 0; i < 21; i++) s.updateEntity();
        int meta = w.getBlockMetadata(x, y, z + 1);
        c.check(
            "sluice: a box placed without its chute puts the chute in front of it",
            !before && w.getBlock(x, y, z + 1) == SkyContent.sluice
                && BlockSluice.isFoot(meta)
                && BlockSluice.facing(meta) == BlockSluice.facing(w.getBlockMetadata(x, y, z)),
            "before=" + before + " meta=" + meta);
    }

    /** {flint, other} */
    private static int[] count(TileEntityChest ch) {
        int[] r = new int[2];
        for (int i = 0; i < ch.getSizeInventory(); i++) {
            ItemStack s = ch.getStackInSlot(i);
            if (s != null) r[s.getItem() == Items.flint ? 0 : 1] += s.stackSize;
        }
        return r;
    }

    /** 1000 working Tungstensteel Sluices (the busiest tier): server tick well under a millisecond each. */
    private static void thousand(WorldServer w, int x, int y, int z, Check c) {
        List<TileSluice> all = new java.util.ArrayList<>();
        ItemStack st = SkyContent.sluiceStack(SluiceTier.TUNGSTENSTEEL);
        net.minecraft.block.Block b = net.minecraft.block.Block.getBlockFromItem(st.getItem());
        for (int i = 0; i < 1000; i++) {
            int sx = x + (i % 40) * 2, sz = z + (i / 40) * 3;
            w.getChunkProvider()
                .loadChunk(sx >> 4, sz >> 4);
            w.setBlock(sx, y, sz, b, 0, 2);
            TileSluice s = (TileSluice) w.getTileEntity(sx, y, sz);
            s.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.FLINT);
            s.fill(null, new FluidStack(FluidRegistry.WATER, 128000), true);
            for (int k = 0; k < 8; k++) s.load(new ItemStack(Blocks.gravel, 64), true);
            all.add(s);
        }
        for (TileSluice s : all) s.updateEntity(); // warm up
        long t0 = System.nanoTime();
        int ticks = 200;
        for (int t = 0; t < ticks; t++) for (TileSluice s : all) s.updateEntity();
        double ms = (System.nanoTime() - t0) / 1e6 / ticks;
        c.check("1000 working Tungstensteel Sluices cost under 5 ms a tick", ms < 5, String.format("%.3f ms/tick", ms));
        for (int i = 0; i < 1000; i++) w.setBlock(x + (i % 40) * 2, y, z + (i / 40) * 3, Blocks.air, 0, 2);
        for (Object o : w.getEntitiesWithinAABB(
            EntityItem.class,
            AxisAlignedBB.getBoundingBox(x - 2, y - 3, z - 2, x + 82, y + 3, z + 80))) ((EntityItem) o).setDead();
    }
}
