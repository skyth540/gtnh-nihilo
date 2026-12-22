package com.skyth.gtnhnihilo.content;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.skyth.gtnhnihilo.Check;
import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.recipe.DropTable;
import com.skyth.gtnhnihilo.recipe.SieveRegistry;

import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/**
 * Self-test of the sluices and the blocks around them, called from {@code SelfTest}: recipes, the mesh cap, speed, the
 * hopper under the chute, crushed blocks, a barrel's leftover fluid and Twilight Gravel.
 */
public final class SluiceSelfTest {

    private SluiceSelfTest() {}

    public static void run(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        if (SkyContent.sluice == null) return;
        recipes(w, c);
        oreRates();
        int lane = 0;
        for (int t = 0; t < SluiceTier.COUNT; t++) speed(w, x + 4 * lane++, y, z, t, c);
        TileSluice ms = place(w, x + 4 * lane++, y, z, SluiceTier.WOOD, true);
        ms.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.FLINT);
        DropTable.Drop probe = new DropTable("probe").tier(ItemMesh.STRING)
            .add(new ItemStack(Blocks.dirt), 0.5f)
            .getDrops()
            .get(0);
        c.check(
            "finer meshes wash faster, small drop bonus: Flint Mesh in a Wooden Sluice 2880 ticks, "
                + "string drop 50% -> 52.5%",
            ms.ticksPerBatch() == 2880 && Math.abs(probe.chanceAt(ItemMesh.FLINT) - 0.525f) < 1e-4,
            ms.ticksPerBatch() + " ticks, " + probe.chanceAt(ItemMesh.FLINT));
        NBTTagCompound old = new NBTTagCompound(), loaded = new NBTTagCompound();
        ms.writeToNBT(old);
        old.removeTag("startMesh"); // as saved by 1.0.7
        ms.readFromNBT(old);
        ms.writeToNBT(loaded);
        c.check(
            "a sluice saved mid-wash by 1.0.7 keeps its mesh tier for that block",
            loaded.getInteger("startMesh") == ItemMesh.tier(ms.mesh),
            loaded.toString());
        meshCap(w, p, x, y + 4, z, c);
        unwashable(w, x + 8, y + 8, z, c);
        leftoverFluid(w, p, x + 16, y + 8, z, c);
        hopperBowl(w, x + 24, y + 8, z, c);
        loneBox(w, x + 32, y + 8, z, c);
        gravelName(c);
    }

    /** Logs the raw ore a block of gravel or sand gives per mesh (for balancing against the Void Extractor). */
    private static void oreRates() {
        for (ItemStack in : new ItemStack[] { new ItemStack(Blocks.gravel), new ItemStack(Blocks.sand) }) {
            DropTable t = SieveRegistry.find(in, FluidRegistry.WATER);
            if (t == null) continue;
            StringBuilder b = new StringBuilder("[orerate] " + in.getDisplayName() + ":");
            for (int m : ItemMesh.TIERS) {
                float ore = 0, all = 0;
                for (DropTable.Drop d : t.getDrops()) {
                    if (d.stack == null) continue;
                    float n = d.chanceAt(m) * d.stack.stackSize;
                    all += n;
                    for (int id : OreDictionary.getOreIDs(d.stack)) {
                        String name = OreDictionary.getOreName(id);
                        if (name.startsWith("rawOre") || name.startsWith("ore")) {
                            ore += n;
                            break;
                        }
                    }
                }
                b.append(String.format(" m%d ore=%.3f all=%.3f;", m, ore, all));
            }
            GTNHNihilo.LOG.info(b.toString());
        }
    }

    // ---- recipes ----

    private static void recipes(WorldServer w, Check c) {
        // the Wooden Sluice is the first machine: its fence must be craftable by hand
        StringBuilder fence = new StringBuilder();
        boolean wooden = false;
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) {
            ItemStack out = ((IRecipe) o).getRecipeOutput();
            if (out == null) continue;
            if (out.getItem() == Item.getItemFromBlock(Blocks.fence)) fence.append(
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
        w.setBlock(x, y, z, Block.getBlockFromItem(s.getItem()), s.getItemDamage(), 3); // chute +Z
        if (chest) w.setBlock(x, y, z + 2, Blocks.chest);
        return (TileSluice) w.getTileEntity(x, y, z);
    }

    /** Washes 3 blocks in about 3 x the tier's ticks; the results drop off the end, even with a chest there. */
    private static void speed(WorldServer w, int x, int y, int z, int tier, Check c) {
        SluiceTier t = SluiceTier.get(tier);
        TileSluice s = place(w, x, y, z, tier, true);
        s.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.STRING);
        s.fill(null, new FluidStack(FluidRegistry.WATER, t.tank), true);
        s.load(new ItemStack(Blocks.gravel, 64));
        int ticks = 3 * (t.ticks + 1) + 2;
        for (int i = 0; i < ticks; i++) s.updateEntity();
        int washed = 64 - s.input.stackSize - (s.contents == null ? 0 : 1);
        int water = s.tank.getFluidAmount();
        TileEntityChest chest = (TileEntityChest) w.getTileEntity(x, y, z + 2);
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
        c.check(
            "sluice " + t.name
                + ": 3 blocks in "
                + ticks
                + " ticks, dropped off the end onto a hopper under it, not into the chest",
            washed == 3 && got == 0 && dropped > 0 && overHopper && water == t.tank - 300 && s.capacity() == t.tank,
            washed + " washed, " + got + " items in chest, " + dropped + " dropped, " + water + " L left");
        c.check(
            "sluice " + t.name + ": lava " + (t.lava ? "taken" : "refused"),
            s.canFill(null, FluidRegistry.LAVA) == t.lava,
            "");
        c.check(
            "sluice " + t.name + ": hoppers " + (t.automated ? "insert" : "can't"),
            s.canInsertItem(0, new ItemStack(Blocks.gravel), 1) == t.automated,
            "");
    }

    private static void meshCap(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        StringBuilder bad = new StringBuilder();
        for (int tier = 0; tier < SluiceTier.COUNT; tier++) {
            SluiceTier t = SluiceTier.get(tier);
            TileSluice s = place(w, x + 4 * tier, y, z, tier, false);
            if (t.maxMesh < ItemMesh.BRONZE) {
                int finer = ItemMesh.BRONZE;
                p.inventory.setInventorySlotContents(p.inventory.currentItem, new ItemStack(SkyContent.mesh, 1, finer));
                s.onActivated(p, 1);
                if (s.mesh != null) bad.append(t.name)
                    .append(" took mesh ")
                    .append(finer)
                    .append("; ");
                // a too-fine mesh put in by other means does no work
                s.mesh = new ItemStack(SkyContent.mesh, 1, finer);
                s.fill(null, new FluidStack(FluidRegistry.WATER, 1000), true);
                s.load(new ItemStack(Blocks.gravel, 4));
                for (int i = 0; i < t.ticks + 5; i++) s.updateEntity();
                if (s.input == null || s.input.stackSize != 4) bad.append(t.name)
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
            "sluice: a mesh above the sluice's tier doesn't fit (Wooden: up to Flint, Bronze: all)",
            bad.length() == 0,
            bad.toString());
    }

    /** A block on the mesh that has no sifting pool any more comes back out. */
    private static void unwashable(WorldServer w, int x, int y, int z, Check c) {
        TileSluice s = place(w, x, y, z, SluiceTier.WOOD, false);
        s.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.STRING);
        s.fill(null, new FluidStack(FluidRegistry.WATER, 1000), true);
        s.contents = new ItemStack(Blocks.iron_block);
        s.progress = 1f;
        s.updateEntity();
        int out = 0;
        for (EntityItem e : w.getEntitiesWithinAABB(
            EntityItem.class,
            AxisAlignedBB.getBoundingBox(x - 1, y - 1, z, x + 2, y + 2, z + 4))) {
            if (e.getEntityItem()
                .getItem() == Item.getItemFromBlock(Blocks.iron_block)) out += e.getEntityItem().stackSize;
            e.setDead();
        }
        c.check(
            "sluice: a block it can't wash comes out whole and uses no water",
            out == 1 && s.contents == null && s.tank.getFluidAmount() == 1000,
            out + " out, " + s.tank.getFluidAmount() + " L left");
    }

    /** With the main tank empty, an empty bucket takes what is left of the mixing fluid. */
    private static void leftoverFluid(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        w.getChunkProvider()
            .loadChunk(x >> 4, z >> 4);
        w.setBlock(x, y, z, SkyContent.barrel, 1, 3);
        TileBarrel b = (TileBarrel) w.getTileEntity(x, y, z);
        b.mix.fill(new FluidStack(FluidRegistry.WATER, 1000), true);
        p.inventory.setInventorySlotContents(p.inventory.currentItem, new ItemStack(Items.bucket));
        b.onActivated(p, 1);
        p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
        c.check(
            "barrel: a bucket takes the leftover mixing fluid once the main fluid is gone",
            b.mix.getFluidAmount() == 0,
            b.mix.getFluidAmount() + " L left");
        w.setBlockToAir(x, y, z);
    }

    /** Renamed gravel keeps its name when it turns into Twilight Gravel. */
    private static void gravelName(Check c) {
        if (SkyContent.twilightGravel == null) return;
        ItemStack named = new ItemStack(Blocks.gravel, 5).setStackDisplayName("Test");
        ItemStack got = BlockTwilightGravel.swapped(named, true);
        c.check(
            "twilight gravel: a renamed stack keeps its name and size",
            got.getItem() == Item.getItemFromBlock(SkyContent.twilightGravel) && got.stackSize == 5
                && "Test".equals(got.getDisplayName()),
            got.stackSize + " " + got.getDisplayName());
    }

    /** A result lying in the bowl of the hopper under the end of the chute goes into the hopper. */
    private static void hopperBowl(WorldServer w, int x, int y, int z, Check c) {
        TileSluice s = place(w, x, y, z, SluiceTier.WOOD, false);
        w.setBlock(x, y - 1, z + 2, Blocks.hopper);
        EntityItem e = new EntityItem(w, x + 0.5, y - 0.25, z + 2.5, new ItemStack(Items.flint, 3));
        e.motionX = e.motionY = e.motionZ = 0;
        w.spawnEntityInWorld(e);
        for (int i = 0; i < 21; i++) s.updateEntity();
        IInventory h = (IInventory) w.getTileEntity(x, y - 1, z + 2);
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
}
