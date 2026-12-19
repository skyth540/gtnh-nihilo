package com.skyth.gtnhnihilo;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.WorldServer;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;

/** GTNH Nihilo's network channel. */
public final class Net {

    public static SimpleNetworkWrapper CHANNEL;

    private Net() {}

    public static void init() {
        CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel("gtnhnihilo");
        CHANNEL.registerMessage(Bolt.Handler.class, Bolt.class, 0, Side.CLIENT);
        CHANNEL.registerMessage(Biome.Handler.class, Biome.class, 1, Side.CLIENT);
        CHANNEL.registerMessage(Burst.Handler.class, Burst.class, 2, Side.CLIENT);
        CHANNEL.registerMessage(
            com.skyth.gtnhnihilo.peltier.PeltierNet.Screen.Handler.class,
            com.skyth.gtnhnihilo.peltier.PeltierNet.Screen.class,
            3,
            Side.CLIENT);
        CHANNEL.registerMessage(
            com.skyth.gtnhnihilo.peltier.PeltierNet.Action.Handler.class,
            com.skyth.gtnhnihilo.peltier.PeltierNet.Action.class,
            4,
            Side.SERVER);
    }

    /** Shows a lightning bolt in the given colour to players within 160 blocks. Only for show. */
    public static void bolt(WorldServer w, double x, double y, double z, int colour) {
        bolt(w, x, y, z, colour, 160);
    }

    /** A coloured bolt for players within range blocks. */
    public static void bolt(WorldServer w, double x, double y, double z, int colour, int range) {
        bolt(w, x, y, z, colour, range, 0);
    }

    /** A coloured bolt for players within range blocks that stays lit for linger ticks, crackling. */
    public static void bolt(WorldServer w, double x, double y, double z, int colour, int range, int linger) {
        for (Object o : w.playerEntities) if (o instanceof EntityPlayerMP p && p.playerNetServerHandler != null
            && p.getDistanceSq(x, y, z) < (double) range * range) CHANNEL.sendTo(new Bolt(x, y, z, colour, linger), p);
    }

    /** A firework burst in the air with no rocket (no launch sound, no trail), for players within 160 blocks. */
    public static void burst(WorldServer w, double x, double y, double z, net.minecraft.nbt.NBTTagCompound fireworks) {
        for (Object o : w.playerEntities) if (o instanceof EntityPlayerMP p && p.playerNetServerHandler != null
            && p.getDistanceSq(x, y, z) < 160 * 160) CHANNEL.sendTo(new Burst(x, y, z, fireworks), p);
    }

    public static class Burst implements IMessage {

        double x, y, z;
        net.minecraft.nbt.NBTTagCompound tag;

        public Burst() {}

        Burst(double x, double y, double z, net.minecraft.nbt.NBTTagCompound tag) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.tag = tag;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            x = buf.readDouble();
            y = buf.readDouble();
            z = buf.readDouble();
            tag = cpw.mods.fml.common.network.ByteBufUtils.readTag(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeDouble(x);
            buf.writeDouble(y);
            buf.writeDouble(z);
            cpw.mods.fml.common.network.ByteBufUtils.writeTag(buf, tag);
        }

        public static class Handler implements IMessageHandler<Burst, IMessage> {

            @Override
            public IMessage onMessage(Burst m, MessageContext ctx) {
                GTNHNihilo.proxy.burst(m.x, m.y, m.z, m.tag);
                return null;
            }
        }
    }

    /** Tells every player in the dimension that a chunk's biome changed, so their client redraws it at once. */
    public static void biome(WorldServer w, int cx, int cz, int biomeId) {
        CHANNEL.sendToDimension(new Biome(cx, cz, biomeId), w.provider.dimensionId);
    }

    public static class Biome implements IMessage {

        int cx, cz, id;

        public Biome() {}

        Biome(int cx, int cz, int id) {
            this.cx = cx;
            this.cz = cz;
            this.id = id;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            cx = buf.readInt();
            cz = buf.readInt();
            id = buf.readInt();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(cx);
            buf.writeInt(cz);
            buf.writeInt(id);
        }

        public static class Handler implements IMessageHandler<Biome, IMessage> {

            @Override
            public IMessage onMessage(Biome m, MessageContext ctx) {
                GTNHNihilo.proxy.chunkBiome(m.cx, m.cz, m.id);
                return null;
            }
        }
    }

    public static class Bolt implements IMessage {

        double x, y, z;
        int colour, linger;

        public Bolt() {}

        Bolt(double x, double y, double z, int colour, int linger) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.colour = colour;
            this.linger = linger;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            x = buf.readDouble();
            y = buf.readDouble();
            z = buf.readDouble();
            colour = buf.readInt();
            linger = buf.readInt();
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeDouble(x);
            buf.writeDouble(y);
            buf.writeDouble(z);
            buf.writeInt(colour);
            buf.writeInt(linger);
        }

        public static class Handler implements IMessageHandler<Bolt, IMessage> {

            @Override
            public IMessage onMessage(Bolt m, MessageContext ctx) {
                GTNHNihilo.proxy.colouredBolt(m.x, m.y, m.z, m.colour, m.linger);
                return null;
            }
        }
    }
}
