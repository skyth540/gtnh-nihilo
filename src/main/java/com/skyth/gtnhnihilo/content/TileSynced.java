package com.skyth.gtnhnihilo.content;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.server.management.PlayerManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;

/** Tile entity whose whole NBT is sent to clients so the renderer can show contents and fill levels. */
public abstract class TileSynced extends TileEntity {

    private boolean syncQueued;

    /** Marks dirty and re-sends to clients (batched to once per tick). */
    protected void sync() {
        markDirty();
        syncQueued = true;
    }

    /**
     * Call at the end of updateEntity. Sends the tile's data only to players watching this chunk. No block update: the
     * contents are drawn by a TileEntitySpecialRenderer, so the client never has to rebuild the chunk mesh (which is
     * what makes hundreds of busy machines lag).
     */
    protected void flushSync() {
        if (!syncQueued || !(worldObj instanceof WorldServer ws)) return;
        syncQueued = false;
        PlayerManager watchers = ws.getPlayerManager();
        Packet pkt = null;
        for (EntityPlayer o : ws.playerEntities) {
            if (!(o instanceof EntityPlayerMP p) || p.playerNetServerHandler == null
                || !watchers.isPlayerWatchingChunk(p, xCoord >> 4, zCoord >> 4)) continue;
            if (pkt == null) pkt = getDescriptionPacket();
            p.playerNetServerHandler.sendPacket(pkt);
        }
    }

    /**
     * True once every {@code period} ticks, at a tick that depends on the position, so a thousand machines don't all
     * do their periodic work on the same tick.
     */
    protected boolean slowTick(int period) {
        long t = worldObj.getTotalWorldTime() + (xCoord * 31L + zCoord * 17L + yCoord);
        return Math.floorMod(t, period) == 0;
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        readFromNBT(pkt.func_148857_g());
    }

    protected static void writeStack(NBTTagCompound tag, String key, ItemStack s) {
        if (s != null) tag.setTag(key, s.writeToNBT(new NBTTagCompound()));
    }

    protected static ItemStack readStack(NBTTagCompound tag, String key) {
        return tag.hasKey(key) ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag(key)) : null;
    }
}
