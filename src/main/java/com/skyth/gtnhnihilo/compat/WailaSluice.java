package com.skyth.gtnhnihilo.compat;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import com.skyth.gtnhnihilo.content.BlockSluice;
import com.skyth.gtnhnihilo.content.TileSluice;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaDataAccessor;
import mcp.mobius.waila.api.IWailaDataProvider;
import mcp.mobius.waila.api.IWailaRegistrar;

/** Waila: what is inside a sluice (mesh, the batch being washed, the queue, the filter and held results). */
public final class WailaSluice implements IWailaDataProvider {

    /** Called by Waila (IMC "register"). */
    public static void register(IWailaRegistrar r) {
        WailaSluice p = new WailaSluice();
        r.registerBodyProvider(p, BlockSluice.class);
        r.registerNBTProvider(p, BlockSluice.class);
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, TileEntity te, NBTTagCompound tag, World w, int x, int y,
        int z) {
        TileSluice s = BlockSluice.head(w, x, y, z);
        if (s != null) {
            NBTTagCompound all = new NBTTagCompound();
            s.writeToNBT(all);
            tag.setTag("sluice", all);
        }
        return tag;
    }

    @Override
    public List<String> getWailaBody(ItemStack stack, List<String> tip, IWailaDataAccessor acc,
        IWailaConfigHandler config) {
        NBTTagCompound t = acc.getNBTData() != null && acc.getNBTData()
            .hasKey("sluice") ? acc.getNBTData()
                .getCompoundTag("sluice") : null;
        if (t == null) {
            // the chute has no tile entity, so the server sends nothing: use what the client has
            TileSluice s = BlockSluice
                .head(acc.getWorld(), acc.getPosition().blockX, acc.getPosition().blockY, acc.getPosition().blockZ);
            if (s == null) return tip;
            t = new NBTTagCompound();
            s.writeToNBT(t);
        }
        ItemStack mesh = read(t, "mesh"), contents = read(t, "contents"), filter = read(t, "filter");
        tip.add(
            mesh == null ? EnumChatFormatting.RED + tr("gtnhnihilo.waila.no_mesh")
                : tr("gtnhnihilo.waila.mesh", mesh.getDisplayName()));
        if (contents != null) tip.add(
            tr(
                "gtnhnihilo.waila.washing",
                contents.stackSize,
                contents.getDisplayName(),
                Math.round(Math.min(1f, t.getFloat("progress")) * 100)));
        Map<String, Integer> queued = new LinkedHashMap<>();
        add(queued, read(t, "input"));
        for (int i = 1; i < 32; i++) add(queued, read(t, "in" + i));
        for (Map.Entry<String, Integer> e : queued.entrySet())
            tip.add(tr("gtnhnihilo.waila.queued", e.getValue(), e.getKey()));
        if (filter != null) tip.add(tr("gtnhnihilo.waila.filter", filter.getDisplayName()));
        Map<String, Integer> held = new LinkedHashMap<>();
        for (int i = 0; i < 32; i++) add(held, read(t, "out" + i));
        for (Map.Entry<String, Integer> e : held.entrySet())
            tip.add(tr("gtnhnihilo.waila.holding", e.getValue(), e.getKey()));
        return tip;
    }

    private static ItemStack read(NBTTagCompound t, String key) {
        return t.hasKey(key) ? ItemStack.loadItemStackFromNBT(t.getCompoundTag(key)) : null;
    }

    private static void add(Map<String, Integer> m, ItemStack s) {
        if (s != null) m.merge(s.getDisplayName(), s.stackSize, Integer::sum);
    }

    static String tr(String key, Object... args) {
        return net.minecraft.util.StatCollector.translateToLocalFormatted(key, args);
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
