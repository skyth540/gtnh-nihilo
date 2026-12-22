package com.skyth.gtnhnihilo.world;

import net.minecraft.block.Block;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.IFluidBlock;

import com.skyth.gtnhnihilo.content.FluidNature;
import com.skyth.gtnhnihilo.content.SkyFluids;
import com.skyth.gtnhnihilo.recipe.StoneGenTable;

/**
 * In-world stone generators, called from the liquid block updates (mixins on BlockLiquid's lava/water
 * mixing check and on Forge fluid blocks' added/neighbour-changed hooks), so nothing scans or ticks. A flowing block
 * of a row's hot fluid next to (or on top of) its signature fluid turns into the row's stone (on a
 * planet only on top of it; beside it, the surface block). Cheap rows keep the
 * signature fluid, valuable ones need a source block and use it up on 1 formation in {@code perBucket}. A hot source
 * block next to a valuable signature source (or a cheap one vanilla doesn't mix, like chorus juice) makes obsidian, as
 * lava does with water; next to blood vanilla decides.
 */
public final class StoneGenWorld {

    private StoneGenWorld() {}

    /** The fluid a block is (vanilla lava/water included), or null. */
    public static Fluid fluidOf(Block b) {
        if (b instanceof IFluidBlock f) return f.getFluid();
        if (b == Blocks.lava || b == Blocks.flowing_lava) return FluidRegistry.LAVA;
        if (b == Blocks.water || b == Blocks.flowing_water) return FluidRegistry.WATER;
        return b instanceof BlockLiquid ? FluidRegistry.lookupFluidForBlock(b) : null;
    }

    /**
     * Mixing check for the liquid block at x, y, z. Returns true if a row of this dimension took it (the block became
     * stone or obsidian, or would on the server): vanilla's own check is then skipped.
     */
    public static boolean mix(World w, int x, int y, int z) {
        Fluid hot = fluidOf(w.getBlock(x, y, z));
        // every water update comes through here: out first
        if (hot == null || hot == FluidRegistry.WATER || !FluidNature.hot(hot)) return false;
        boolean source = w.getBlockMetadata(x, y, z) == 0;
        for (StoneGenTable.Row r : StoneGenTable.inWorldRows(w)) {
            if (r.hotFluid() != hot) continue;
            for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
                int nx = x + d.offsetX, ny = y + d.offsetY, nz = z + d.offsetZ;
                Block n = w.getBlock(nx, ny, nz);
                if (!r.isCatalyst(fluidOf(n))) continue;
                if (source && r.cheap() && n.getMaterial() == Material.water) continue; // lava source + blood: vanilla
                boolean nSource = w.getBlockMetadata(nx, ny, nz) == 0;
                if (!r.cheap() && !nSource) continue; // a valuable stone needs the source block itself
                if (w.isRemote) return true; // the server decides (the random use-up)
                Block out;
                int meta = 0;
                if (source) {
                    if (hot != FluidRegistry.LAVA) return false; // molten metal source: none
                    out = Blocks.obsidian;
                } else {
                    ItemStack s = d == ForgeDirection.DOWN ? r.output() : r.beside();
                    out = s == null ? null : Block.getBlockFromItem(s.getItem());
                    if (out == null || out == Blocks.air) return false;
                    meta = s.getItemDamage();
                }
                w.setBlock(x, y, z, out, meta, 3);
                fizz(w, x, y, z);
                if (!source && !r.cheap() && w.rand.nextInt(r.perBucket) == 0) w.setBlockToAir(nx, ny, nz);
                return true;
            }
        }
        return cobble(w, x, y, z, hot, source);
    }

    /**
     * No row of this world took it: lava or a molten metal touching a room-temperature liquid (sulfuric acid in the
     * Overworld, molten lead off Io) mixes like lava and water. Flowing makes cobblestone, a lava source obsidian; the
     * liquid stays.
     */
    private static boolean cobble(World w, int x, int y, int z, Fluid hot, boolean source) {
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            Fluid n = fluidOf(w.getBlock(x + d.offsetX, y + d.offsetY, z + d.offsetZ));
            if (!FluidNature.roomTemperature(n)) continue;
            if (w.isRemote) return true;
            Block out;
            if (!source) out = Blocks.cobblestone;
            else if (hot == FluidRegistry.LAVA) out = Blocks.obsidian;
            else return false; // a molten metal source: nothing, as on its planet
            w.setBlock(x, y, z, out, 0, 3);
            fizz(w, x, y, z);
            return true;
        }
        return false;
    }

    private static void fizz(World w, int x, int y, int z) {
        w.playSoundEffect(
            x + 0.5,
            y + 0.5,
            z + 0.5,
            "random.fizz",
            0.5f,
            2.6f + (w.rand.nextFloat() - w.rand.nextFloat()) * 0.8f);
        SkyFluids.smoke(w, x, y + 0.7, z, 4);
    }
}
