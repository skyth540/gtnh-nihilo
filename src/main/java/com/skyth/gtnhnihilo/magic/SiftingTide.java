package com.skyth.gtnhnihilo.magic;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.content.ItemMesh;
import com.skyth.gtnhnihilo.content.TileSluice;
import com.skyth.gtnhnihilo.recipe.DropTable;
import com.skyth.gtnhnihilo.recipe.SieveRegistry;

/**
 * The Ritual of the Sifting Tide without Blood Magic in it (so it can be tested headless): each block a sluice in range
 * finishes has a {@link #ROLL_CHANCE} chance of an extra roll of the same pool at its own mesh tier, paid per roll.
 * <p>
 * Works from outside the sluice: it watches each sluice's public state between scans and treats "the block it was
 * washing is gone and it was nearly done" as a finished block. At most one bonus per block, however many rituals
 * overlap.
 */
public final class SiftingTide {

    /** Horizontal reach from the master stone, and how far below and above it. */
    public static final int RADIUS = 8, BELOW = 3, ABOVE = 4;
    /** Ticks between scans. */
    public static final int INTERVAL = 4;
    /** Chance a finished block gets the extra roll (LP is paid only when it does). */
    public static final float ROLL_CHANCE = 0.25f;
    /** Draws the roll chance; null = the world's random. The self-test sets its own. */
    static Random chance;

    /** Pays for one bonus roll; false = not enough, no roll. */
    @FunctionalInterface
    public interface Payer {

        boolean pay();
    }

    private static final class Watch {

        ItemStack washing;
        Fluid fluid;
        int tier;
        /** World time of the last look. */
        long seen;
    }

    private static final Map<TileSluice, Watch> WATCH = new WeakHashMap<>();

    private SiftingTide() {}

    /** Scans every sluice around (cx, cy, cz); returns the bonus rolls made. */
    public static int scan(World w, int cx, int cy, int cz, Payer payer) {
        List<TileSluice> sluices = new ArrayList<>();
        int x0 = (cx - RADIUS) >> 4, x1 = (cx + RADIUS) >> 4, z0 = (cz - RADIUS) >> 4, z1 = (cz + RADIUS) >> 4;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (!w.blockExists(x << 4, cy, z << 4)) continue;
            for (Object te : w.getChunkFromChunkCoords(x, z).chunkTileEntityMap.values())
                if (te instanceof TileSluice s && !s.isInvalid() && inReach(s, cx, cy, cz)) sluices.add(s);
        }
        int rolls = 0;
        for (TileSluice s : sluices) rolls += watch(s, payer);
        return rolls;
    }

    private static boolean inReach(TileSluice s, int cx, int cy, int cz) {
        return Math.abs(s.xCoord - cx) <= RADIUS && Math.abs(s.zCoord - cz) <= RADIUS
            && s.yCoord >= cy - BELOW
            && s.yCoord <= cy + ABOVE;
    }

    /**
     * Bonus rolls given to the sluice since the last look: each block of a batch it finished (higher sluices wash
     * several at once) has a {@link #ROLL_CHANCE} chance of one, each paid.
     */
    static int watch(TileSluice s, Payer payer) {
        Watch o = WATCH.computeIfAbsent(s, k -> new Watch());
        int bonus = 0;
        long now = s.getWorldObj()
            .getTotalWorldTime();
        // the block on the mesh only changes when it is done; one from before the ritual last stopped doesn't count
        boolean fresh = now - o.seen <= 2 * INTERVAL;
        if (o.washing != null && s.contents != o.washing && fresh) {
            DropTable table = SieveRegistry.find(o.washing, o.fluid);
            Random r = chance != null ? chance : s.getWorldObj().rand;
            for (int k = 0; table != null && o.tier >= 0 && k < o.washing.stackSize; k++) {
                if (r.nextFloat() >= ROLL_CHANCE) continue;
                if (!payer.pay()) break;
                for (ItemStack d : table.roll(s.getWorldObj().rand, 1f, o.tier)) s.output(d);
                bonus++;
            }
        }
        o.washing = s.contents;
        o.seen = now;
        FluidStack f = s.tank.getFluid();
        o.fluid = f == null ? null : f.getFluid();
        o.tier = ItemMesh.tier(s.mesh);
        return bonus;
    }
}
