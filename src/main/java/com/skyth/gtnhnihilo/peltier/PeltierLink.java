package com.skyth.gtnhnihilo.peltier;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

/**
 * Pairs the two ends of a Dimensional Peltier by name, from a Tesseract-style screen: make a link name or join one of
 * yours. Two ends of the same kind on the same link, owned by the same player, are a pair (in two dimensions, or in
 * two places of one). The names live in one save-wide registry ({@link Registry}, kept with the Overworld). Both ends
 * must be loaded
 * to run.
 */
public final class PeltierLink {

    /** One end of a Peltier pair. */
    public interface End {

        /** Ends only pair with their own kind. */
        int kind();

        IGregTechTileEntity base();

        PeltierLink link();

        /** Built and ready (a multiblock's structure formed). */
        boolean ready();

        /** Heat of this end (see {@link PeltierHeat}). */
        int heat();

        /** Biggest difference this end can use. */
        int cap();

        /** Slices this end counts (1 for a generator). */
        int slices();

        /** Efficiency in percent (100 for a generator). */
        int efficiency();

        /** Most EU/t the pair may make through this end (no limit for a generator). */
        default long ceiling() {
            return Long.MAX_VALUE;
        }

        /** This end has somewhere to put power out. */
        boolean outputs();

        /** Blocks this end takes up: min x, min z, max x, max z (one block for a generator). */
        default int[] footprint() {
            IGregTechTileEntity b = base();
            return new int[] { b.getXCoord(), b.getZCoord(), b.getXCoord(), b.getZCoord() };
        }
    }

    /** Chunks that must lie between two Peltier machines in one dimension for full power. */
    public static final int SPACING_CHUNKS = 2;

    /**
     * True when another Peltier machine in this dimension has any part within {@link #SPACING_CHUNKS} chunks of any
     * part of this one: both then run at half power. Only machines on a link (the ones that can run) count.
     */
    public static boolean tooClose(End self) {
        Registry r = Registry.get();
        if (r == null) return false;
        int[] me = pos(self.base());
        int[] a = chunks(self.footprint());
        for (int[] p : r.all()) {
            if (p[0] != me[0] || java.util.Arrays.equals(p, me)) continue;
            End o = find(p);
            if (o == null) continue;
            int[] b = chunks(o.footprint());
            int dx = Math.max(0, Math.max(a[0] - b[2], b[0] - a[2]));
            int dz = Math.max(0, Math.max(a[1] - b[3], b[1] - a[3]));
            if (Math.max(dx, dz) <= SPACING_CHUNKS) return true;
        }
        return false;
    }

    private static int[] chunks(int[] f) {
        return new int[] { f[0] >> 4, f[1] >> 4, f[2] >> 4, f[3] >> 4 };
    }

    /** This end's name, "" until named. */
    public String name = "";

    public void save(NBTTagCompound n) {
        n.setString("pName", name);
    }

    public void load(NBTTagCompound n) {
        name = n.getString("pName");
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

    /** Result of looking up the other end. */
    public static final class Pair {

        public final State state;
        public final End other;
        /** Where the other end is, when known. */
        public final int[] where;

        Pair(State state, End other, int[] where) {
            this.state = state;
            this.other = other;
            this.where = where;
        }
    }

    static String key(End e) {
        return e.kind() + "|"
            + e.base()
                .getOwnerName()
            + "|"
            + e.link().name;
    }

    static int[] pos(IGregTechTileEntity b) {
        return new int[] { b.getWorld().provider.dimensionId, b.getXCoord(), b.getYCoord(), b.getZCoord() };
    }

    /** Puts this end in the registry under its name (again); called on load and on naming. */
    public static void register(End self) {
        Registry r = Registry.get();
        if (r == null) return;
        r.remove(pos(self.base()));
        if (!self.link().name.isEmpty()) r.add(key(self), pos(self.base()));
    }

    /** Takes this end out of the registry (it was broken). */
    public static void unregister(End self) {
        Registry r = Registry.get();
        if (r != null) r.remove(pos(self.base()));
    }

    /** The other end: the one other end of the same name, loaded and ready. */
    public static Pair other(End self) {
        if (self.link().name.isEmpty()) return new Pair(State.UNNAMED, null, null);
        Registry r = Registry.get();
        if (r == null) return new Pair(State.ALONE, null, null);
        int[] me = pos(self.base());
        List<int[]> ends = r.ends(key(self));
        int[] there = null;
        int count = 0;
        for (int[] p : ends) {
            if (java.util.Arrays.equals(p, me)) continue;
            count++;
            there = p;
        }
        if (count == 0) return new Pair(State.ALONE, null, null);
        if (count > 1) return new Pair(State.CROWDED, null, there);
        End o = find(there);
        if (o == null || o.kind() != self.kind()) return new Pair(State.UNLOADED, null, there);
        if (!o.ready()) return new Pair(State.NOT_READY, o, there);
        return new Pair(State.OK, o, there);
    }

    /** The end at a place, only if its chunk is loaded (never loads one). */
    static End find(int[] p) {
        WorldServer w = DimensionManager.getWorld(p[0]);
        if (w == null || !w.getChunkProvider()
            .chunkExists(p[1] >> 4, p[3] >> 4)) return null;
        TileEntity te = w.getTileEntity(p[1], p[2], p[3]);
        if (!(te instanceof IGregTechTileEntity)) return null;
        Object m = ((IGregTechTileEntity) te).getMetaTileEntity();
        return m instanceof End ? (End) m : null;
    }

    /** Sets this end's link ("" clears it). */
    public static void setLink(End self, String n) {
        self.link().name = n == null ? "" : n.trim();
        register(self);
        self.base()
            .markDirty();
    }

    /** The links this end's owner has made for this kind of end, each with where it is used. */
    public static List<String[]> links(End self) {
        List<String[]> out = new ArrayList<>();
        Registry r = Registry.get();
        if (r == null) return out;
        String owner = self.kind() + "|"
            + self.base()
                .getOwnerName()
            + "|";
        int[] me = pos(self.base());
        for (String f : r.links(owner)) {
            StringBuilder where = new StringBuilder();
            for (int[] p : r.ends(owner + f)) {
                if (java.util.Arrays.equals(p, me)) continue;
                if (where.length() > 0) where.append(", ");
                where.append(dimName(p[0]));
            }
            out.add(new String[] { f, where.toString() });
        }
        return out;
    }

    /** Makes a link for this end's owner. */
    public static void create(End self, String f) {
        Registry r = Registry.get();
        if (r != null && !f.trim()
            .isEmpty()) r.create(
                self.kind() + "|"
                    + self.base()
                        .getOwnerName()
                    + "|",
                f.trim());
    }

    /** Deletes a link of this end's owner if no end uses it. */
    public static boolean delete(End self, String f) {
        Registry r = Registry.get();
        String owner = self.kind() + "|"
            + self.base()
                .getOwnerName()
            + "|";
        if (r == null || !r.ends(owner + f)
            .isEmpty()) return false;
        r.delete(owner, f);
        return true;
    }

    static String dimName(int dim) {
        WorldServer w = DimensionManager.getWorld(dim);
        return w == null ? String.valueOf(dim) : w.provider.getDimensionName();
    }

    /**
     * EU/t this end puts out: the pair's output split between the ends that can put power out, halved when another
     * Peltier machine is too close ({@link #tooClose}).
     */
    public static long share(End self, End other, long pairOutput) {
        if (!self.outputs()) return 0;
        long mine = other.outputs() ? pairOutput / 2 : pairOutput;
        return tooClose(self) ? mine / 2 : mine;
    }

    /** The Heat Difference the pair counts: the gap in heat, more the further apart in space the ends are. */
    public static int difference(End a, End b) {
        return PeltierHeat.difference(a.heat(), b.heat(), PeltierSpace.bonus(dim(a), dim(b)));
    }

    private static int dim(End e) {
        return e.base() == null ? 0
            : e.base()
                .getWorld().provider.dimensionId;
    }

    /** The pair's output: the weaker end sets the limit, slices, efficiency and ceiling. */
    public static long pairOutput(End a, End b) {
        int diff = difference(a, b);
        int cap = Math.min(a.cap(), b.cap());
        long out = PeltierHeat
            .arrayOutput(diff, cap, Math.min(a.slices(), b.slices()), Math.min(a.efficiency(), b.efficiency()));
        return Math.min(out, Math.min(a.ceiling(), b.ceiling()));
    }

    /** Save-wide registry of named ends: name key to the ends' places (dimension, x, y, z). */
    public static final class Registry extends WorldSavedData {

        public static final String ID = "gtnhnihilo_peltier";
        private final Map<String, List<int[]>> names = new LinkedHashMap<>();
        /** Links made, by owner key (kind|owner|). */
        private final Map<String, java.util.Set<String>> made = new LinkedHashMap<>();

        public Registry(String id) {
            super(id);
        }

        /** The registry, kept with the Overworld; null before the server has worlds. */
        public static Registry get() {
            WorldServer ow = DimensionManager.getWorld(0);
            if (ow == null) return null;
            Registry r = (Registry) ow.mapStorage.loadData(Registry.class, ID);
            if (r == null) {
                r = new Registry(ID);
                ow.mapStorage.setData(ID, r);
            }
            return r;
        }

        /** Every registered end's place. */
        List<int[]> all() {
            List<int[]> l = new ArrayList<>();
            for (List<int[]> v : names.values()) l.addAll(v);
            return l;
        }

        List<int[]> ends(String key) {
            List<int[]> l = names.get(key);
            return l == null ? new ArrayList<>() : l;
        }

        java.util.Set<String> links(String owner) {
            java.util.Set<String> s = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            java.util.Set<String> m = made.get(owner);
            if (m != null) s.addAll(m);
            for (String k : names.keySet()) if (k.startsWith(owner)) s.add(k.substring(owner.length()));
            return s;
        }

        void create(String owner, String f) {
            if (made.computeIfAbsent(owner, k -> new java.util.LinkedHashSet<>())
                .add(f)) markDirty();
        }

        void delete(String owner, String f) {
            java.util.Set<String> m = made.get(owner);
            if (m != null && m.remove(f)) markDirty();
        }

        void add(String key, int[] p) {
            names.computeIfAbsent(key, k -> new ArrayList<>())
                .add(p);
            markDirty();
        }

        void remove(int[] p) {
            for (Iterator<Map.Entry<String, List<int[]>>> it = names.entrySet()
                .iterator(); it.hasNext();) {
                List<int[]> l = it.next()
                    .getValue();
                if (l.removeIf(q -> java.util.Arrays.equals(q, p))) markDirty();
                if (l.isEmpty()) it.remove();
            }
        }

        @Override
        public void readFromNBT(NBTTagCompound n) {
            names.clear();
            made.clear();
            NBTTagList fl = n.getTagList("made", 10);
            for (int i = 0; i < fl.tagCount(); i++) {
                NBTTagCompound e = fl.getCompoundTagAt(i);
                made.computeIfAbsent(e.getString("owner"), k -> new java.util.LinkedHashSet<>())
                    .add(e.getString("f"));
            }
            NBTTagList list = n.getTagList("ends", 10);
            for (int i = 0; i < list.tagCount(); i++) {
                NBTTagCompound e = list.getCompoundTagAt(i);
                names.computeIfAbsent(e.getString("key"), k -> new ArrayList<>())
                    .add(e.getIntArray("pos"));
            }
        }

        @Override
        public void writeToNBT(NBTTagCompound n) {
            NBTTagList list = new NBTTagList();
            for (Map.Entry<String, List<int[]>> en : names.entrySet()) for (int[] p : en.getValue()) {
                NBTTagCompound e = new NBTTagCompound();
                e.setString("key", en.getKey());
                e.setIntArray("pos", p);
                list.appendTag(e);
            }
            n.setTag("ends", list);
            NBTTagList fl = new NBTTagList();
            for (Map.Entry<String, java.util.Set<String>> en : made.entrySet()) for (String f : en.getValue()) {
                NBTTagCompound e = new NBTTagCompound();
                e.setString("owner", en.getKey());
                e.setString("f", f);
                fl.appendTag(e);
            }
            n.setTag("made", fl);
        }
    }
}
