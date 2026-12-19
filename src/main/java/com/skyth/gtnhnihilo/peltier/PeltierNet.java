package com.skyth.gtnhnihilo.peltier;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.Net;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import io.netty.buffer.ByteBuf;

/** The link screen's two messages: the server shows it, the client asks for changes. */
public final class PeltierNet {

    private PeltierNet() {}

    /** Messages arrive off the game thread: their work waits here for the next tick. */
    static final java.util.Queue<Runnable> SERVER = new java.util.concurrent.ConcurrentLinkedQueue<>(),
        CLIENT = new java.util.concurrent.ConcurrentLinkedQueue<>();

    /** Runs the waiting work on the game threads. */
    public static final class Ticker {

        @cpw.mods.fml.common.eventhandler.SubscribeEvent
        public void server(cpw.mods.fml.common.gameevent.TickEvent.ServerTickEvent e) {
            if (e.phase == cpw.mods.fml.common.gameevent.TickEvent.Phase.START) drain(SERVER);
        }

        @cpw.mods.fml.common.eventhandler.SubscribeEvent
        public void client(cpw.mods.fml.common.gameevent.TickEvent.ClientTickEvent e) {
            if (e.phase == cpw.mods.fml.common.gameevent.TickEvent.Phase.START) drain(CLIENT);
        }

        private static void drain(java.util.Queue<Runnable> q) {
            for (Runnable r; (r = q.poll()) != null;) r.run();
        }
    }

    /** Longest link name. */
    public static final int MAX_NAME = 32;

    /** Opens (or refreshes) the link screen for an end. */
    public static void show(PeltierLink.End e, EntityPlayerMP p) {
        IGregTechTileEntity b = e.base();
        Screen s = new Screen();
        s.x = b.getXCoord();
        s.y = b.getYCoord();
        s.z = b.getZCoord();
        s.kind = e.kind();
        s.current = e.link().name;
        PeltierLink.Pair pair = PeltierLink.other(e);
        s.state = pair.state.ordinal();
        s.list = PeltierLink.links(e);
        Net.CHANNEL.sendTo(s, p);
    }

    public static class Screen implements IMessage {

        public int x, y, z, kind, state;
        public String current = "";
        /** Link name and the dimensions of the other ends on it. */
        public List<String[]> list = new ArrayList<>();

        public Screen() {}

        @Override
        public void fromBytes(ByteBuf buf) {
            x = buf.readInt();
            y = buf.readInt();
            z = buf.readInt();
            kind = buf.readByte();
            state = buf.readByte();
            current = ByteBufUtils.readUTF8String(buf);
            int n = buf.readShort();
            list = new ArrayList<>();
            for (int i = 0; i < n; i++)
                list.add(new String[] { ByteBufUtils.readUTF8String(buf), ByteBufUtils.readUTF8String(buf) });
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(x);
            buf.writeInt(y);
            buf.writeInt(z);
            buf.writeByte(kind);
            buf.writeByte(state);
            ByteBufUtils.writeUTF8String(buf, current);
            buf.writeShort(list.size());
            for (String[] f : list) {
                ByteBufUtils.writeUTF8String(buf, f[0]);
                ByteBufUtils.writeUTF8String(buf, f[1]);
            }
        }

        public static class Handler implements IMessageHandler<Screen, IMessage> {

            @Override
            public IMessage onMessage(Screen m, MessageContext ctx) {
                CLIENT.add(() -> GTNHNihilo.proxy.peltierScreen(m));
                return null;
            }
        }
    }

    /** What the player did on the screen. */
    public static class Action implements IMessage {

        public static final int SELECT = 0, CREATE = 1, DELETE = 2, CLEAR = 3;

        public int x, y, z, op;
        public String name = "";

        public Action() {}

        public Action(int x, int y, int z, int op, String name) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.op = op;
            this.name = name == null ? "" : name;
        }

        @Override
        public void fromBytes(ByteBuf buf) {
            x = buf.readInt();
            y = buf.readInt();
            z = buf.readInt();
            op = buf.readByte();
            name = ByteBufUtils.readUTF8String(buf);
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(x);
            buf.writeInt(y);
            buf.writeInt(z);
            buf.writeByte(op);
            ByteBufUtils.writeUTF8String(buf, name);
        }

        public static class Handler implements IMessageHandler<Action, IMessage> {

            @Override
            public IMessage onMessage(Action m, MessageContext ctx) {
                EntityPlayerMP p = ctx.getServerHandler().playerEntity;
                SERVER.add(() -> apply(m, p));
                return null;
            }

            private static void apply(Action m, EntityPlayerMP p) {
                if (p.getDistanceSq(m.x + 0.5, m.y + 0.5, m.z + 0.5) > 64) return;
                TileEntity te = p.worldObj.getTileEntity(m.x, m.y, m.z);
                if (!(te instanceof IGregTechTileEntity b)) return;
                if (!(b.getMetaTileEntity() instanceof PeltierLink.End e)) return;
                String n = m.name.trim();
                if (n.length() > MAX_NAME) n = n.substring(0, MAX_NAME);
                switch (m.op) {
                    case CREATE -> {
                        if (n.isEmpty()) break;
                        PeltierLink.create(e, n);
                        PeltierLink.setLink(e, n);
                    }
                    case SELECT -> PeltierLink.setLink(e, n);
                    case DELETE -> PeltierLink.delete(e, n);
                    case CLEAR -> PeltierLink.setLink(e, "");
                    default -> {}
                }
                show(e, p);
            }
        }
    }
}
