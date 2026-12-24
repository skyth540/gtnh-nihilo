package com.skyth.gtnhnihilo.peltier;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatAllowedCharacters;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.Net;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import io.netty.buffer.ByteBuf;

/**
 * The link screen's two messages: the server shows it, the client asks for changes. In 1.7.10 both are handled on the
 * game thread.
 */
public final class PeltierNet {

    /** Longest link name. */
    public static final int MAX_NAME = 32;

    private PeltierNet() {}

    /** Opens the link screen of an end for a player. */
    public static void show(PeltierLink.End e, EntityPlayerMP p) {
        send(e, p, true);
    }

    private static void send(PeltierLink.End e, EntityPlayerMP p, boolean open) {
        if (p.playerNetServerHandler == null) return; // a fake player: nobody to show it to
        IGregTechTileEntity b = e.base();
        Screen s = new Screen();
        s.x = b.getXCoord();
        s.y = b.getYCoord();
        s.z = b.getZCoord();
        s.open = open;
        s.kind = e.kind();
        s.state = PeltierLink.other(e).state.ordinal();
        s.mayChange = PeltierLink.mayChange(e, p);
        s.owner = b.getOwnerName();
        s.current = e.link().name;
        s.list = PeltierLink.links(e);
        Net.CHANNEL.sendTo(s, p);
    }

    /** Server to client: what the link screen shows. */
    public static class Screen implements IMessage {

        public int x, y, z, kind, state;
        /** True to open the screen, false to refresh it if the player still has it open. */
        public boolean open;
        /** This player may change the machine's link. */
        public boolean mayChange;
        /** Name of the machine's owner. */
        public String owner = "";
        /** The link the machine is on, "" for none. */
        public String current = "";
        /** Link name and the dimensions of the other ends on it. */
        public List<String[]> list = new ArrayList<>();

        public Screen() {}

        @Override
        public void fromBytes(ByteBuf buf) {
            x = buf.readInt();
            y = buf.readInt();
            z = buf.readInt();
            open = buf.readBoolean();
            kind = buf.readByte();
            state = buf.readByte();
            mayChange = buf.readBoolean();
            owner = ByteBufUtils.readUTF8String(buf);
            current = ByteBufUtils.readUTF8String(buf);
            int n = buf.readShort();
            for (int i = 0; i < n; i++)
                list.add(new String[] { ByteBufUtils.readUTF8String(buf), ByteBufUtils.readUTF8String(buf) });
        }

        @Override
        public void toBytes(ByteBuf buf) {
            buf.writeInt(x);
            buf.writeInt(y);
            buf.writeInt(z);
            buf.writeBoolean(open);
            buf.writeByte(kind);
            buf.writeByte(state);
            buf.writeBoolean(mayChange);
            ByteBufUtils.writeUTF8String(buf, owner);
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
                GTNHNihilo.proxy.peltierScreen(m);
                return null;
            }
        }
    }

    /** Client to server: what the player did on the screen. */
    public static class Action implements IMessage {

        public static final int SELECT = 0, CREATE = 1, DELETE = 2, CLEAR = 3;

        private int x, y, z, op;
        private String name;

        public Action() {}

        public Action(int x, int y, int z, int op, String name) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.op = op;
            this.name = name;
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
                PeltierLink.End e = handle(m, p);
                if (e != null) send(e, p, false);
                return null;
            }
        }
    }

    /** Carries out a request if the player may make it. Returns the end to show them again, null if out of reach. */
    static PeltierLink.End handle(Action m, EntityPlayerMP p) {
        // near enough first, so a made-up position can't load a chunk
        if (p.getDistanceSq(m.x + 0.5, m.y + 0.5, m.z + 0.5) >= 64
            || !(p.worldObj.getTileEntity(m.x, m.y, m.z) instanceof IGregTechTileEntity b)
            || !b.isUseableByPlayer(p)
            || !(b.getMetaTileEntity() instanceof PeltierLink.End e)) return null;
        if (PeltierLink.mayChange(e, p)) apply(e, m.op, m.name);
        return e;
    }

    /** Does what a player who may change the end asked for. The name comes from the client: it can be anything. */
    static void apply(PeltierLink.End e, int op, String asked) {
        String n = cleanName(asked);
        switch (op) {
            case Action.CREATE -> {
                if (!n.isEmpty() && PeltierLink.create(e, n)) PeltierLink.setLink(e, n);
            }
            case Action.SELECT -> {
                if (PeltierLink.exists(e, n)) PeltierLink.setLink(e, n);
            }
            case Action.DELETE -> PeltierLink.delete(e, n);
            case Action.CLEAR -> PeltierLink.setLink(e, "");
            default -> {}
        }
    }

    static String cleanName(String s) {
        String n = ChatAllowedCharacters.filerAllowedCharacters(s)
            .trim();
        return n.length() <= MAX_NAME ? n
            : n.substring(0, MAX_NAME)
                .trim();
    }
}
