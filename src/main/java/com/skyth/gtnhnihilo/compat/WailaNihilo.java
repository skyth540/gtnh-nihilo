package com.skyth.gtnhnihilo.compat;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.content.BlockBarrel;
import com.skyth.gtnhnihilo.content.BlockCrucible;
import com.skyth.gtnhnihilo.content.TileBarrel;
import com.skyth.gtnhnihilo.content.TileCrucible;
import com.skyth.gtnhnihilo.living.SkyLiving;
import com.skyth.gtnhnihilo.living.TileBiomeShrine;
import com.skyth.gtnhnihilo.recipe.CrucibleRegistry;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;

/**
 * Waila for the barrels (tank, Stone Barrel mix, compost, what it is making and what is done), the crucibles (tank,
 * what is left to melt, the heat under a Fired Crucible) and the Biome Shrine (catalysts, ritual).
 */
public final class WailaNihilo implements IWailaDataProvider {

    /** Server-computed values added next to the tile entity's own NBT. */
    private static final String HEAT = "wailaHeat", BUDGET = "wailaBudget", RITUAL = "wailaRitual";

    /** Called by Waila (IMC "register"). */
    public static void register(IWailaRegistrar r) {
        WailaNihilo p = new WailaNihilo();
        r.registerBodyProvider(p, BlockBarrel.class);
        r.registerNBTProvider(p, BlockBarrel.class);
        r.registerBodyProvider(p, BlockCrucible.class);
        r.registerNBTProvider(p, BlockCrucible.class);
        // the shrine block implements a Thaumcraft interface: only touch its class when it exists
        Block shrine = SkyLiving.shrine;
        if (shrine != null) {
            r.registerBodyProvider(p, shrine.getClass());
            r.registerNBTProvider(p, shrine.getClass());
        }
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World w, int x, int y,
        int z) {
        if (te == null) return tag;
        te.writeToNBT(tag);
        if (te instanceof TileCrucible) {
            tag.setInteger(HEAT, CrucibleRegistry.heat(w, x, y - 1, z));
            tag.setInteger(BUDGET, CrucibleRegistry.budget(w, x, y - 1, z));
        } else if (te instanceof TileBiomeShrine s) tag.setBoolean(RITUAL, s.busy());
        return tag;
    }

    @Override
    public List<String> getWailaBody(ItemStack stack, List<String> tip, IWailaDataAccessor acc,
        IWailaConfigHandler config) {
        TileEntity te = acc.getTileEntity();
        if (te == null) return tip;
        NBTTagCompound t = acc.getNBTData();
        boolean fromServer = t != null && t.hasKey("x");
        if (!fromServer) { // nothing from the server yet: what the client has
            t = new NBTTagCompound();
            te.writeToNBT(t);
        }
        if (te instanceof TileBarrel b) barrel(tip, t, b.isStone());
        else if (te instanceof TileCrucible c) crucible(tip, t, c, fromServer);
        else if (te instanceof TileBiomeShrine s) shrine(tip, t, fromServer ? t.getBoolean(RITUAL) : s.clientRitual);
        return tip;
    }

    private static void barrel(List<String> tip, NBTTagCompound t, boolean stone) {
        FluidStack fluid = FluidStack.loadFluidStackFromNBT(t);
        FluidStack mix = FluidStack.loadFluidStackFromNBT(t.getCompoundTag("mix"));
        ItemStack pending = read(t, "pending"), output = read(t, "output");
        float compost = t.getFloat("compost");
        boolean any = false;
        if (fluid != null && fluid.amount > 0) {
            tip.add(tank(fluid, TileBarrel.CAPACITY));
            any = true;
        }
        if (stone && mix != null && mix.amount > 0) {
            tip.add(
                WailaSluice.tr("gtnhnihilo.waila.mix", String.format("%,d", mix.amount), name(mix.getFluid(), mix)));
            any = true;
        }
        if (compost > 0 && pending == null && output == null) {
            tip.add(WailaSluice.tr("gtnhnihilo.waila.compost", Math.round(Math.min(1f, compost) * 100)));
            any = true;
        }
        if (pending != null) {
            int total = Math.max(1, t.getInteger("pendingTicks"));
            int pct = Math.round(Math.min(1f, t.getInteger("timer") / (float) total) * 100);
            tip.add(WailaSluice.tr("gtnhnihilo.waila.making", pending.getDisplayName(), pct));
            any = true;
        }
        if (output != null) {
            tip.add(WailaSluice.tr("gtnhnihilo.waila.done", output.stackSize, output.getDisplayName()));
            any = true;
        }
        if (!any) tip.add(WailaSluice.tr("gtnhnihilo.waila.empty"));
    }

    private static void crucible(List<String> tip, NBTTagCompound t, TileCrucible c, boolean fromServer) {
        FluidStack fluid = FluidStack.loadFluidStackFromNBT(t);
        int solid = t.getInteger("solid");
        Fluid solidFluid = t.hasKey("solidFluid") ? FluidRegistry.getFluid(t.getString("solidFluid")) : null;
        if (fluid != null && fluid.amount > 0) tip.add(tank(fluid, TileCrucible.CAPACITY));
        else tip.add(WailaSluice.tr("gtnhnihilo.waila.empty"));
        if (solid > 0 && solidFluid != null) tip.add(
            WailaSluice.tr(
                "gtnhnihilo.waila.to_melt",
                String.format("%,d", solid),
                name(solidFluid, new FluidStack(solidFluid, solid))));
        if (!c.isFired()) return;
        World w = c.getWorldObj();
        int heat = fromServer ? t.getInteger(HEAT) : CrucibleRegistry.heat(w, c.xCoord, c.yCoord - 1, c.zCoord);
        int budget = fromServer ? t.getInteger(BUDGET) : CrucibleRegistry.budget(w, c.xCoord, c.yCoord - 1, c.zCoord);
        if (heat <= 0) {
            tip.add(EnumChatFormatting.RED + WailaSluice.tr("gtnhnihilo.waila.no_heat"));
            return;
        }
        // heatUsed counts for the kind of heat in "heatKind" (ticks per bucket); another kind starts a fresh budget
        int kind = t.getInteger("heatKind");
        int used = kind != 0 && kind != heat ? 0 : t.getInteger("heatUsed");
        int left = Math.max(0, budget - used);
        tip.add(WailaSluice.tr("gtnhnihilo.waila.heat", time(heat), String.format("%,d", left)));
    }

    private static void shrine(List<String> tip, NBTTagCompound t, boolean ritual) {
        ItemStack cat = read(t, "catalysts");
        if (cat == null) tip.add(WailaSluice.tr("gtnhnihilo.waila.no_catalysts"));
        else tip.add(WailaSluice.tr("gtnhnihilo.waila.catalysts", cat.stackSize, cat.getDisplayName()));
        ItemStack tok = read(t, "token");
        if (tok == null) tip.add(WailaSluice.tr("gtnhnihilo.waila.no_token"));
        else tip.add(
            WailaSluice.tr(
                "gtnhnihilo.waila.token",
                com.skyth.gtnhnihilo.living.ItemTravelToken.steps(tok),
                com.skyth.gtnhnihilo.living.ItemTravelToken.FULL));
        if (ritual) tip.add(EnumChatFormatting.LIGHT_PURPLE + WailaSluice.tr("gtnhnihilo.waila.ritual"));
    }

    private static String tank(FluidStack f, int capacity) {
        return WailaSluice.tr(
            "gtnhnihilo.waila.tank",
            name(f.getFluid(), f),
            String.format("%,d", f.amount),
            String.format("%,d", capacity));
    }

    private static String name(Fluid f, FluidStack s) {
        return f == null ? "?" : f.getLocalizedName(s);
    }

    /** Ticks per bucket as "6 min" or "45 s". */
    private static String time(int ticks) {
        return ticks % 1200 == 0 ? ticks / 1200 + " min" : ticks / 20 + " s";
    }

    private static ItemStack read(NBTTagCompound t, String key) {
        return t.hasKey(key) ? ItemStack.loadItemStackFromNBT(t.getCompoundTag(key)) : null;
    }

    @Override
    public ItemStack getWailaStack(IWailaDataAccessor acc, IWailaConfigHandler config) {
        return null;
    }

    @Override
    public List<String> getWailaHead(ItemStack stack, List<String> tip, IWailaDataAccessor acc,
        IWailaConfigHandler config) {
        return tip;
    }

    @Override
    public List<String> getWailaTail(ItemStack stack, List<String> tip, IWailaDataAccessor acc,
        IWailaConfigHandler config) {
        return tip;
    }
}
