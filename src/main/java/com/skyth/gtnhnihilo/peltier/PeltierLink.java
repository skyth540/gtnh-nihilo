package com.skyth.gtnhnihilo.peltier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.util.GTUtility;

/**
 * Pairs the two ends of a Dimensional Peltier by name. Two ends of the same kind and owner on the same link are a pair,
 * in two dimensions or in two places of one. The links live in one save-wide {@link Registry}. Both ends must be loaded
 * to run.
 */
public final class PeltierLink {

    /** One end of a Peltier pair. */
    public interface End {

        /** Ends only pair with their own kind. */
        int kind();

        IGregTechTileEntity base();

        PeltierLink link();

        /** Built and able to run. */
        boolean ready();

        /** Just loaded, not yet known whether it is built. */
        default boolean starting() {
            return false;
        }

        /** Heat of this end (see {@link PeltierHeat}). */
        int heat();

        /** Blocks this end takes up: min x, min z, max x, max z. */
        default int[] footprint() {
            IGregTechTileEntity b = base();
            return new int[] { b.getXCoord(), b.getZCoord(), b.getXCoord(), b.getZCoord() };
        }
    }

    /** Why a pair is not running; {@link #OK} when it is. */
    public enum State {
        OK,
        UNNAMED,
        ALONE,
        CROWDED,
        UNLOADED,
        NOT_READY
    }

    /** Result of looking up the other end; {@link #other} is set only when the state is OK. */
    public static final class Pair {

        public final State state;
        public final End other;

        Pair(State state, End other) {
            this.state = state;
            this.other = other;
        }
    }

    /** Chunks that must lie between two Peltier machines in one dimension for full power. */
    public static final int SPACING_CHUNKS = 2;
    /** Most links one owner can make per kind of machine. */
    private static final int MAX_LINKS = 256;

    /** The link this end is on, "" for none. */
    public String name = "";

    public void save(NBTTagCompound n) {
        n.setString("pName", name);
    }

    public void load(NBTTagCompound n) {
        name = n.getString("pName");
    }

    // ---- one end ----

    /** Links are the machine owner's: only they, or an operator, can change what a machine is linked to. */
    public static boolean mayChange(End e, EntityPlayer p) {
        return p.getUniqueID()
            .equals(ownerId(e)) || p.canCommandSenderUseCommand(2, "");
    }

    private static UUID ownerId(End e) {
        UUID id = e.base()
            .getOwnerUuid();
        return id == null ? GTUtility.defaultUuid : id;
    }

    /** The owner's links for this kind of machine are filed under this. */
    private static String group(End e) {
        return e.kind() + "|" + ownerId(e);
    }

    /** Dimension, x, y, z. */
    private static int[] pos(End e) {
        IGregTechTileEntity b = e.base();
        return new int[] { b.getWorld().provider.dimensionId, b.getXCoord(), b.getYCoord(), b.getZCoord() };
    }

    /** Files this end under its link; called when it loads and when its link changes. */
    public static void register(End self) {
        Registry r = Registry.get();
        if (r != null) r.place(group(self), self.link().name, pos(self));
    }

    /** Takes this end off the registry (it was broken). */
    public static void unregister(End self) {
        Registry r = Registry.get();
        if (r != null) r.place("", "", pos(self));
    }

    /** Puts this end on a link, making the link if there is none; "" takes it off. */
    public static void setLink(End self, String name) {
        self.link().name = name;
        register(self);
        self.base()
            .markDirty();
    }

    /** The one other end on this end's link, if it is loaded and ready. */
    public static Pair other(End self) {
        String name = self.link().name;
        if (name.isEmpty()) return new Pair(State.UNNAMED, null);
        Registry r = Registry.get();
        if (r == null) return new Pair(State.ALONE, null);
        int[] me = pos(self), there = null;
        for (int[] p : r.ends(group(self), name)) {
            if (Arrays.equals(p, me)) continue;
            if (there != null) return new Pair(State.CROWDED, null);
            there = p;
        }
        if (there == null) return new Pair(State.ALONE, null);
        End o = find(there);
        if (o == null || o.kind() != self.kind() || o.starting()) return new Pair(State.UNLOADED, null);
        return o.ready() ? new Pair(State.OK, o) : new Pair(State.NOT_READY, null);
    }

    /** The end at a place, only if its chunk is loaded (never loads one). */
    private static End find(int[] p) {
        WorldServer w = DimensionManager.getWorld(p[0]);
        if (w == null || !w.blockExists(p[1], p[2], p[3])) return null;
        return w.getTileEntity(p[1], p[2], p[3]) instanceof IGregTechTileEntity te
            && te.getMetaTileEntity() instanceof End e ? e : null;
    }

    /** The Heat Difference the pair counts: the gap in heat, more the further apart in space the ends are. */
    public static int difference(End a, End b) {
        return PeltierHeat.difference(a.heat(), b.heat(), PeltierSpace.bonus(pos(a)[0], pos(b)[0]));
    }

    /**
     * True when another Peltier machine in this dimension has any part within {@link #SPACING_CHUNKS} chunks of any
     * part of this one: both then run at half power. Only machines on a link (the ones that can run) count.
     */
    public static boolean tooClose(End self) {
        Registry r = Registry.get();
        if (r == null) return false;
        int[] me = pos(self), a = self.footprint();
        for (Map<String, List<int[]>> links : r.groups.values())
            for (List<int[]> ends : links.values()) for (int[] p : ends) {
                if (p[0] != me[0] || Arrays.equals(p, me)) continue;
                End o = find(p);
                if (o == null) continue;
                int[] b = o.footprint();
                if (chunkGap(a[0], a[2], b[0], b[2]) <= SPACING_CHUNKS
                    && chunkGap(a[1], a[3], b[1], b[3]) <= SPACING_CHUNKS) return true;
            }
        return false;
    }

    /** Chunks from one block range to another along one axis, 0 when they share a chunk. */
    private static int chunkGap(int minA, int maxA, int minB, int maxB) {
        return Math.max(0, Math.max((minA >> 4) - (maxB >> 4), (minB >> 4) - (maxA >> 4)));
    }

    // ---- the owner's links ----

    /** The links this end's owner has made for this kind of end: name, and the dimensions of the other ends on it. */
    public static List<String[]> links(End self) {
        List<String[]> out = new ArrayList<>();
        Registry r = Registry.get();
        if (r == null) return out;
        int[] me = pos(self);
        for (Map.Entry<String, List<int[]>> link : r.links(group(self))
            .entrySet()) {
            List<String> where = new ArrayList<>();
            for (int[] p : link.getValue()) if (!Arrays.equals(p, me)) where.add(dimName(p[0]));
            out.add(new String[] { link.getKey(), String.join(", ", where) });
        }
        return out;
    }

    public static boolean exists(End self, String name) {
        Registry r = Registry.get();
        return r != null && r.links(group(self))
            .containsKey(name);
    }

    /** Makes a link for this end's owner. False when they have too many. */
    public static boolean create(End self, String name) {
        if (exists(self, name)) return true;
        Registry r = Registry.get();
        if (r == null || r.links(group(self))
            .size() >= MAX_LINKS) return false;
        r.create(group(self), name);
        return true;
    }

    /** Deletes a link of this end's owner if no end uses it. */
    public static boolean delete(End self, String name) {
        Registry r = Registry.get();
        return r != null && r.delete(group(self), name);
    }

    private static String dimName(int dim) {
        WorldServer w = DimensionManager.getWorld(dim);
        try {
            return (w != null ? w.provider : DimensionManager.createProviderFor(dim)).getDimensionName();
        } catch (RuntimeException e) { // a dimension that no longer exists
            return String.valueOf(dim);
        }
    }

    /** Save-wide list of links: owner group, link name, the places (dimension, x, y, z) of the ends on it. */
    public static final class Registry extends WorldSavedData {

        private static final String ID = "gtnhnihilo_peltier";
        /** "base" and "Base" are two links, listed next to each other. */
        private static final Comparator<String> BY_NAME = String.CASE_INSENSITIVE_ORDER
            .thenComparing(Comparator.naturalOrder());

        private final Map<String, Map<String, List<int[]>>> groups = new HashMap<>();

        public Registry(String id) {
            super(id);
        }

        /** The registry, kept with the Overworld; null before the server has worlds. */
        static Registry get() {
            WorldServer ow = DimensionManager.getWorld(0);
            if (ow == null) return null;
            Registry r = (Registry) ow.mapStorage.loadData(Registry.class, ID);
            if (r == null) {
                r = new Registry(ID);
                ow.mapStorage.setData(ID, r);
            }
            return r;
        }

        Map<String, List<int[]>> links(String group) {
            return groups.getOrDefault(group, Collections.emptyMap());
        }

        List<int[]> ends(String group, String name) {
            return links(group).getOrDefault(name, Collections.emptyList());
        }

        List<int[]> create(String group, String name) {
            return groups.computeIfAbsent(group, k -> new TreeMap<>(BY_NAME))
                .computeIfAbsent(name, k -> {
                    markDirty();
                    return new ArrayList<>();
                });
        }

        boolean delete(String group, String name) {
            List<int[]> ends = links(group).get(name);
            if (ends == null || !ends.isEmpty()) return false;
            links(group).remove(name);
            markDirty();
            return true;
        }

        /** Moves the end at {@code p} to this link and off any other; name "" only takes it off. */
        void place(String group, String name, int[] p) {
            List<int[]> now = name.isEmpty() ? null : create(group, name);
            boolean there = false;
            for (Map<String, List<int[]>> links : groups.values()) for (List<int[]> ends : links.values()) {
                if (ends == now) there = ends.stream()
                    .anyMatch(q -> Arrays.equals(q, p));
                else if (ends.removeIf(q -> Arrays.equals(q, p))) markDirty();
            }
            if (now == null || there) return;
            now.add(p);
            markDirty();
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            groups.clear();
            NBTTagList list = n.getTagList("links", 10);
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound e = list.getCompoundTagAt(i);
                List<int[]> ends = create(e.getString("group"), e.getString("name"));
                NBTTagList places = e.getTagList("ends", 11);
                for (int k = 0; k < places.tagCount(); k++) ends.add(places.func_150306_c(k));
            }
            setDirty(false);
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            NBTTagList list = new NBTTagList();
            groups.forEach((group, links) -> links.forEach((name, ends) -> {
                NBTTagCompound e = new NBTTagCompound();
                e.setString("group", group);
                e.setString("name", name);
                NBTTagList places = new NBTTagList();
                for (int[] p : ends) places.appendTag(new NBTTagIntArray(p));
                e.setTag("ends", places);
                list.appendTag(e);
            }));
            n.setTag("links", list);
        }
    }
}
