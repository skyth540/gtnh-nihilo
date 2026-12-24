package com.skyth.gtnhnihilo.endgame;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.living.LivingEvent;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.recipe.Stacks;
import com.skyth.gtnhnihilo.voidmine.VoidTables;
import com.skyth.gtnhnihilo.world.PlanetStones;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;

/**
 * Dungeon beacons. In GTNH the rocket schematics of tier 2 to 8 come from the boss dungeons of the Moon,
 * Mars, Ceres, Io, Enceladus, Proteus and Pluto, which a void body doesn't have. A beacon, used on a block of its own
 * body, builds one closed boss room of that body's dungeon brick beside it, with Galacticraft's or GalaxySpace's own
 * boss spawner and treasure chest in it, exactly as their dungeon generators place them. Their own code does the rest:
 * the spawner wakes the boss when a player walks in, the boss drops its key and fills the chest with the schematic when
 * it dies. Used on the spawner of a room whose boss was beaten, a beacon wakes it again.
 * <p>
 * All Galacticraft and GalaxySpace classes are looked up by name, so the mod loads without them; a body whose mod is
 * missing has no beacon.
 */
public final class DungeonBeacons {

    /** Room inside, in blocks: as wide and deep as a Mars boss room is high, tall enough for the 7-block bosses. */
    public static final int INSIDE = 15, HEIGHT = 10;
    /** Outer size along the door axis / across it, and outer height. */
    public static final int OUTER = INSIDE + 2, OUTER_H = HEIGHT + 2;
    /** Bosses fill the first treasure chest of their kind within 100 blocks: none may be that close to a new room. */
    public static final int CHEST_CLEARANCE = 100 + OUTER;

    private static final String GC = "micdoodle8.mods.galacticraft.";
    private static final String GCB = GC + "core.blocks.GCBlocks", MARSB = GC + "planets.mars.blocks.MarsBlocks",
        GSB = "galaxyspace.core.register.GSBlocks", GSS = "galaxyspace.SolarSystem.", GSC = "galaxyspace.core.";

    /** One body's dungeon: what its own dungeon generator places, by class and field name. */
    public static final class Spec {

        public final int meta;
        /** PlanetStones / GalacticGreg body name. */
        public final String body;
        public final String mod;
        final String wallOwner, wallField, spawnerOwner, spawnerField, chestOwner, chestField;
        public final int wallMeta, spawnerMeta;
        final String spawnerTile, chestTile, bossName;
        /** Tier passed to the chest's constructor (Galacticraft's Tier 1 chest), 0 = no-argument constructor. */
        final int chestCtorTier;
        /** Tier of the key the boss drops, which is the chest's tier. */
        public final int keyTier;
        public final String dust;

        // resolved in postInit; null = this body has no beacon
        public Block wall, spawner, chest;
        public Class<?> spawnerClass, chestClass, bossClass;
        /**
         * Chests this boss would fill: every Galacticraft treasure chest for the Moon's boss, its own kind otherwise.
         */
        public Class<?> chestKind;

        Spec(int meta, String body, String mod, String wallOwner, String wallField, int wallMeta, String spawnerOwner,
            String spawnerField, int spawnerMeta, String spawnerTile, String chestOwner, String chestField,
            String chestTile, int chestCtorTier, String boss, int keyTier, String dust) {
            this.meta = meta;
            this.body = body;
            this.mod = mod;
            this.wallOwner = wallOwner;
            this.wallField = wallField;
            this.wallMeta = wallMeta;
            this.spawnerOwner = spawnerOwner;
            this.spawnerField = spawnerField;
            this.spawnerMeta = spawnerMeta;
            this.spawnerTile = spawnerTile;
            this.chestOwner = chestOwner;
            this.chestField = chestField;
            this.chestTile = chestTile;
            this.chestCtorTier = chestCtorTier;
            this.bossName = boss;
            this.keyTier = keyTier;
            this.dust = dust;
        }

        public boolean available() {
            return wall != null && spawner != null
                && chest != null
                && spawnerClass != null
                && chestClass != null
                && bossClass != null;
        }

        public PlanetStones.Body planet() {
            return PlanetStones.byName(body);
        }

        /** GT voltage tier of the recipe: the one GTNH reaches the body at ({@link VoidTables#arrivalVoltage}). */
        public int voltage() {
            PlanetStones.Body b = planet();
            return VoidTables.arrivalVoltage(b == null ? 1 : b.tier);
        }

        public String display() {
            PlanetStones.Body b = planet();
            return b == null ? body : b.display;
        }

        /** Lang key part: moon, mars, ceres, io, enceladus, proteus, pluto. */
        public String key() {
            return "iojupiter".equals(body) ? "io" : body;
        }

        public ItemStack stack(int n) {
            return item == null ? null : new ItemStack(item, n, meta);
        }

        TileEntity newSpawner() throws ReflectiveOperationException {
            return (TileEntity) spawnerClass.getConstructor()
                .newInstance();
        }

        TileEntity newChest() throws ReflectiveOperationException {
            return (TileEntity) (chestCtorTier > 0 ? chestClass.getConstructor(int.class)
                .newInstance(chestCtorTier)
                : chestClass.getConstructor()
                    .newInstance());
        }
    }

    // spotless:off
    // Order is save data (item metas): only ever append. Bricks, spawner block and chest as each body's own dungeon
    // generator places them (GC MapGenDungeon/RoomBoss*/RoomTreasure*, GalaxySpace's per-body copies).
    public static final Spec[] SPECS = {
        new Spec(0, "moon", "GalacticraftCore", GCB, "blockMoon", 14, GCB, "blockMoon", 15,
            GC + "core.tile.TileEntityDungeonSpawner", GCB, "treasureChestTier1",
            GC + "core.tile.TileEntityTreasureChest", 1, GC + "core.entities.EntitySkeletonBoss", 1,
            "dreamcraft:MoonStoneDust"),
        new Spec(1, "mars", "GalacticraftMars", MARSB, "marsBlock", 7, MARSB, "marsBlock", 10,
            GC + "planets.mars.tile.TileEntityDungeonSpawnerMars", MARSB, "tier2TreasureChest",
            GC + "planets.mars.tile.TileEntityTreasureChestMars", 0, GC + "planets.mars.entities.EntityCreeperBoss", 2,
            "dreamcraft:MarsStoneDust"),
        new Spec(2, "ceres", "GalaxySpace", GSB, "CeresBlocks", 2, MARSB, "marsBlock", 10,
            GSS + "planets.ceres.tile.TileEntityDungeonSpawnerCeres", GSB, "CeresTChestT4",
            GSC + "tile.chest.TileEntityTreasureChestT4", 0, GSC + "entity.boss.EntityBlazeBoss", 4,
            "dreamcraft:CeresStoneDust"),
        new Spec(3, "iojupiter", "GalaxySpace", GSB, "IoBlocks", 3, MARSB, "marsBlock", 10,
            GSS + "moons.io.tile.TileEntityDungeonSpawnerIO", GSB, "IoTChestT5",
            GSC + "tile.chest.TileEntityTreasureChestT5", 0, GSC + "entity.boss.EntityGhastBoss", 5,
            "dreamcraft:IoStoneDust"),
        new Spec(4, "enceladus", "GalaxySpace", GSB, "EnceladusBlocks", 2, MARSB, "marsBlock", 10,
            GSS + "moons.enceladus.tile.TileEntityDungeonSpawnerEnceladus", GSB, "EnceladusTChestT6",
            GSC + "tile.chest.TileEntityTreasureChestT6", 0, GSC + "entity.boss.EntityCrystalBoss", 6,
            "dreamcraft:EnceladusStoneDust"),
        new Spec(5, "proteus", "GalaxySpace", GSB, "ProteusBlocks", 3, MARSB, "marsBlock", 10,
            GSS + "moons.proteus.tile.TileEntityDungeonSpawnerProteus", GSB, "ProteusTChestT7",
            GSC + "tile.chest.TileEntityTreasureChestT7", 0, GSC + "entity.boss.EntitySlimeBoss", 7,
            "dreamcraft:ProteusStoneDust"),
        new Spec(6, "pluto", "GalaxySpace", GSB, "PlutoBlocks", 6, MARSB, "marsBlock", 10,
            GSS + "planets.pluto.tile.TileEntityDungeonSpawnerPluto", GSB, "PlutoTChestT8",
            GSC + "tile.chest.TileEntityTreasureChestT8", 0, GSC + "entity.boss.EntityWolfBoss", 8,
            "dreamcraft:PlutoStoneDust"),
    };
    // spotless:on

    /** Null when the module is off or Galacticraft is missing. */
    public static ItemDungeonBeacon item;

    // Galacticraft's spawner API, looked up once
    private static Class<?> vector3, spawnerBase;
    private static Field fDefeated, fSpawned, fBoss, fLastInRange, fCheated, fRoomCoords;
    private static Method mBossSpawned;

    private DungeonBeacons() {}

    public static Spec spec(int meta) {
        return meta >= 0 && meta < SPECS.length ? SPECS[meta] : null;
    }

    public static boolean enabled() {
        return Config.dungeonBeacons && Loader.isModLoaded("GalacticraftCore");
    }

    /** preInit. */
    public static void register() {
        if (!enabled()) return;
        item = new ItemDungeonBeacon();
        GameRegistry.registerItem(item, "dungeon_beacon");
    }

    /** postInit: resolves each body's blocks and classes, then adds the Assembler recipes. */
    public static void recipes() {
        if (item == null) return;
        resolve();
        int n = 0;
        for (Spec s : SPECS) {
            ItemStack dust = s.available() ? Stacks.resolve(s.dust, 16) : null;
            if (dust == null) continue;
            int v = s.voltage();
            GTValues.RA.stdBuilder()
                .itemInputs(
                    dust,
                    sensor(v),
                    new Object[] { OrePrefixes.circuit.get(circuit(v)), 2 }, // any circuit of the tier
                    GTOreDictUnificator.get(OrePrefixes.plate, plate(v), 4),
                    new ItemStack(Items.ender_eye))
                .itemOutputs(s.stack(1))
                .duration(30 * 20)
                .eut(GTValues.VP[v])
                .addTo(RecipeMaps.assemblerRecipes);
            n++;
        }
        GTNHNihilo.LOG.info("Dungeon beacons: {} of {} bodies", n, SPECS.length);
    }

    /** Sensor of the voltage: the beacon's locator. */
    static ItemStack sensor(int v) {
        return switch (v) {
            case 3 -> ItemList.Sensor_HV.get(1);
            case 4 -> ItemList.Sensor_EV.get(1);
            case 5 -> ItemList.Sensor_IV.get(1);
            case 6 -> ItemList.Sensor_LuV.get(1);
            case 7 -> ItemList.Sensor_ZPM.get(1);
            default -> ItemList.Sensor_UV.get(1);
        };
    }

    static Materials circuit(int v) {
        return switch (v) {
            case 3 -> Materials.HV;
            case 4 -> Materials.EV;
            case 5 -> Materials.IV;
            case 6 -> Materials.LuV;
            case 7 -> Materials.ZPM;
            default -> Materials.UV;
        };
    }

    /** The voltage's machine hull metal. */
    static Materials plate(int v) {
        return switch (v) {
            case 3 -> Materials.StainlessSteel;
            case 4 -> Materials.Titanium;
            case 5 -> Materials.TungstenSteel;
            case 6 -> Materials.Chrome;
            case 7 -> Materials.Iridium;
            default -> Materials.Osmium;
        };
    }

    // ---------------------------------------------------------------- lookups

    static void resolve() {
        try {
            vector3 = Class.forName(GC + "api.vector.Vector3");
            spawnerBase = Class.forName(GC + "core.tile.TileEntityDungeonSpawner");
            fDefeated = spawnerBase.getField("isBossDefeated");
            fSpawned = spawnerBase.getField("spawned");
            fBoss = spawnerBase.getField("boss");
            fLastInRange = spawnerBase.getField("lastPlayerInRange");
            fCheated = spawnerBase.getField("playerCheated");
            fRoomCoords = spawnerBase.getDeclaredField("roomCoords");
            fRoomCoords.setAccessible(true);
            mBossSpawned = Class.forName(GC + "core.entities.IBoss")
                .getMethod("onBossSpawned", spawnerBase);
        } catch (Throwable t) {
            GTNHNihilo.LOG.warn("Galacticraft's dungeon spawner not found, no dungeon beacons", t);
            return;
        }
        Class<?> anyChest = find(GC + "core.tile.TileEntityTreasureChest");
        for (Spec s : SPECS) {
            if (!Loader.isModLoaded(s.mod)) continue;
            s.wall = block(s.wallOwner, s.wallField);
            s.spawner = block(s.spawnerOwner, s.spawnerField);
            s.chest = block(s.chestOwner, s.chestField);
            s.spawnerClass = find(s.spawnerTile);
            s.chestClass = find(s.chestTile);
            s.bossClass = find(s.bossName);
            s.chestKind = s.meta == 0 ? anyChest : s.chestClass;
            if (!s.available()) GTNHNihilo.LOG.warn("Dungeon beacon {}: dungeon blocks or boss not found", s.body);
        }
    }

    private static Class<?> find(String name) {
        try {
            return Class.forName(name);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Block block(String owner, String field) {
        try {
            Object b = Class.forName(owner)
                .getField(field)
                .get(null);
            return b instanceof Block bl && bl != Blocks.air ? bl : null;
        } catch (Throwable t) {
            return null;
        }
    }

    // ---------------------------------------------------------------- using a beacon

    /** What a use did, for the item and the self-test. */
    public enum Result {
        BUILT,
        WOKEN,
        WRONG_WORLD,
        UNAVAILABLE,
        NO_SPACE,
        CHEST_NEAR,
        NOT_BEATEN,
        CHEST_FULL,
        ERROR
    }

    /** The outer box of a room: origin is the door wall's centre column, d the way the room goes. */
    public static final class Room {

        public final int ox, oy, oz, dx, dz;

        public Room(int ox, int oy, int oz, int dx, int dz) {
            this.ox = ox;
            this.oy = oy;
            this.oz = oz;
            this.dx = dx;
            this.dz = dz;
        }

        /** World x of local (a along the door axis 0..OUTER-1, b across it -OUTER/2..OUTER/2). */
        public int x(int a, int b) {
            return ox + a * dx - b * dz;
        }

        public int z(int a, int b) {
            return oz + a * dz + b * dx;
        }

        public int spawnerX() {
            return x(OUTER / 2, 0);
        }

        public int spawnerZ() {
            return z(OUTER / 2, 0);
        }

        public int chestX() {
            return x(OUTER - 2, 0);
        }

        public int chestZ() {
            return z(OUTER - 2, 0);
        }

        /** Chest facing the door (vanilla chest metas, which Galacticraft's treasure chests use too). */
        int chestMeta() {
            if (dx == 1) return 4;
            if (dx == -1) return 5;
            return dz == 1 ? 2 : 3;
        }
    }

    /**
     * Server side of a right-click with a beacon on block x, y, z: wakes a beaten boss when that block is its spawner,
     * else builds a room beside the block (on the clicked side, or the way the player looks when the top or bottom is
     * clicked). Tells the player what happened; the caller uses the beacon up on {@link Result#BUILT} or
     * {@link Result#WOKEN}.
     */
    public static Result use(Spec s, EntityPlayer p, World w, int x, int y, int z, int side) {
        Result r = useQuiet(s, p, w, x, y, z, side);
        tell(p, s, r);
        return r;
    }

    static Result useQuiet(Spec s, EntityPlayer p, World w, int x, int y, int z, int side) {
        if (s == null || !s.available()) return Result.UNAVAILABLE;
        PlanetStones.Body here = PlanetStones.body(w);
        if (here == null || !here.dimName.equals(s.body)) return Result.WRONG_WORLD;
        TileEntity te = w.getTileEntity(x, y, z);
        if (te != null && te.getClass() == s.spawnerClass) return wake(s, te);
        ForgeDirection way = side >= 2 && side <= 5 ? ForgeDirection.getOrientation(side) : looking(p);
        int dx = way.offsetX, dz = way.offsetZ;
        // the door goes at the first empty block beside the clicked one (past the landing platform's edge)
        int ox = x, oz = z;
        boolean found = false;
        for (int k = 1; k <= 12 && !found; k++) {
            ox = x + k * dx;
            oz = z + k * dz;
            found = w.isAirBlock(ox, y, oz);
        }
        if (!found) return Result.NO_SPACE;
        Room room = new Room(ox, y, oz, dx, dz);
        Result r = check(s, w, room);
        if (r != null) return r;
        try {
            build(s, w, room);
        } catch (Throwable t) {
            GTNHNihilo.LOG.warn("Dungeon beacon {} could not build its room", s.body, t);
            return Result.ERROR;
        }
        GTNHNihilo.LOG.info(
            "Dungeon beacon: {} boss room at {}, {}, {} in dimension {}",
            s.body,
            room.spawnerX(),
            y,
            room.spawnerZ(),
            w.provider.dimensionId);
        return Result.BUILT;
    }

    private static ForgeDirection looking(EntityPlayer p) {
        return switch (MathHelper.floor_double(p.rotationYaw * 4.0F / 360.0F + 0.5D) & 3) {
            case 0 -> ForgeDirection.SOUTH;
            case 1 -> ForgeDirection.WEST;
            case 2 -> ForgeDirection.NORTH;
            default -> ForgeDirection.EAST;
        };
    }

    /** Null if the room fits: all air, inside the build height, no treasure chest the boss would take instead. */
    static Result check(Spec s, World w, Room room) {
        if (room.oy < 1 || room.oy + OUTER_H > w.getHeight()) return Result.NO_SPACE;
        int half = OUTER / 2;
        for (int a = 0; a < OUTER; a++) for (int b = -half; b <= half; b++) for (int h = 0; h < OUTER_H; h++)
            if (!w.isAirBlock(room.x(a, b), room.oy + h, room.z(a, b))) return Result.NO_SPACE;
        return chests(s, w, room.spawnerX() + 0.5, room.oy + OUTER_H / 2.0, room.spawnerZ() + 0.5).isEmpty() ? null
            : Result.CHEST_NEAR;
    }

    /** The loaded treasure chests around a spot that this body's boss could fill. */
    private static List<TileEntity> chests(Spec s, World w, double x, double y, double z) {
        List<TileEntity> l = new ArrayList<>();
        for (Object o : w.loadedTileEntityList) if (o instanceof TileEntity t && s.chestKind.isInstance(t)
            && !t.isInvalid()
            && t.getDistanceFrom(x, y, z) < (double) CHEST_CLEARANCE * CHEST_CLEARANCE) l.add(t);
        return l;
    }

    private static boolean empty(TileEntity chest) {
        if (chest instanceof IInventory inv) for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack in = inv.getStackInSlot(i);
            if (in != null && in.stackSize > 0) return false;
        }
        return true;
    }

    /** A living boss of this body in or around the spawner's room, or null. */
    private static Entity livingBoss(Spec s, TileEntity spawner) {
        AxisAlignedBB around = AxisAlignedBB
            .getBoundingBox(
                spawner.xCoord,
                spawner.yCoord,
                spawner.zCoord,
                spawner.xCoord,
                spawner.yCoord,
                spawner.zCoord)
            .expand(OUTER, OUTER, OUTER);
        for (Object o : spawner.getWorldObj()
            .getEntitiesWithinAABB(s.bossClass, around)) if (o instanceof Entity e && !e.isDead) return e;
        return null;
    }

    /**
     * The room: dungeon brick all round with a two-high doorway in the middle of the near wall, four glowstone in the
     * ceiling, the body's spawner in the middle of the floor (the boss appears on it) and its treasure chest against
     * the far wall, facing the door. Spawner and chest get their tile entities and room bounds the way the dungeon
     * generators give them.
     */
    static void build(Spec s, World w, Room room) throws ReflectiveOperationException {
        int half = OUTER / 2, y = room.oy;
        for (int a = 0; a < OUTER; a++) for (int b = -half; b <= half; b++) for (int h = 0; h < OUTER_H; h++) {
            boolean shell = a == 0 || a == OUTER - 1 || b == -half || b == half || h == 0 || h == OUTER_H - 1;
            if (!shell) continue;
            if (a == 0 && b == 0 && (h == 1 || h == 2)) continue; // doorway
            boolean light = h == OUTER_H - 1 && (a == 4 || a == OUTER - 5) && Math.abs(b) == 4;
            if (light) w.setBlock(room.x(a, b), y + h, room.z(a, b), Blocks.glowstone, 0, 2);
            else w.setBlock(room.x(a, b), y + h, room.z(a, b), s.wall, s.wallMeta, 2);
        }
        int sx = room.spawnerX(), sz = room.spawnerZ();
        w.setBlock(sx, y, sz, s.spawner, s.spawnerMeta, 3);
        // the block makes its own tile; GalaxySpace's rooms swap it for the body's spawner
        TileEntity spawner = w.getTileEntity(sx, y, sz);
        if (spawner == null || spawner.getClass() != s.spawnerClass) {
            spawner = s.newSpawner();
            w.setTileEntity(sx, y, sz, spawner);
        }
        int minX = Math.min(room.x(1, -(half - 1)), room.x(OUTER - 2, half - 1));
        int minZ = Math.min(room.z(1, -(half - 1)), room.z(OUTER - 2, half - 1));
        Constructor<?> vector = vector3.getConstructor(double.class, double.class, double.class);
        Object coords = vector.newInstance(minX, y + 1, minZ);
        Object size = vector.newInstance(INSIDE, HEIGHT, INSIDE);
        spawnerBase.getMethod("setRoom", vector3, vector3)
            .invoke(spawner, coords, size);
        spawner.markDirty();

        int cx = room.chestX(), cz = room.chestZ();
        w.setBlock(cx, y + 1, cz, s.chest, room.chestMeta(), 3);
        // a replaced tile stays in the world's list until the next tick, where a dying boss would find it first
        TileEntity chest = w.getTileEntity(cx, y + 1, cz);
        if (chest == null || chest.getClass() != s.chestClass || tier(chest) != s.keyTier)
            w.setTileEntity(cx, y + 1, cz, s.newChest());
    }

    /** A treasure chest's key tier, -1 if it has none. */
    static int tier(TileEntity chest) {
        try {
            return chest.getClass()
                .getField("tier")
                .getInt(chest);
        } catch (Throwable t) {
            return -1;
        }
    }

    /**
     * A beaten boss's spawner: arm it again, so the boss comes back as soon as a player is in the room. So does one
     * whose boss is out but gone (Galacticraft lost track of it over a restart, before {@link Relink}). The boss
     * empties the chest when it dies, so the chest has to be empty first.
     */
    static Result wake(Spec s, TileEntity spawner) {
        try {
            if (!fDefeated.getBoolean(spawner) && !fSpawned.getBoolean(spawner) || livingBoss(s, spawner) != null)
                return Result.NOT_BEATEN;
            for (TileEntity chest : chests(
                s,
                spawner.getWorldObj(),
                spawner.xCoord + 0.5,
                spawner.yCoord + 0.5,
                spawner.zCoord + 0.5)) if (!empty(chest)) return Result.CHEST_FULL;
            fBoss.set(spawner, null);
            fDefeated.setBoolean(spawner, false);
            fSpawned.setBoolean(spawner, false);
            fCheated.setBoolean(spawner, false);
            fLastInRange.setBoolean(spawner, false);
            spawner.markDirty();
            return Result.WOKEN;
        } catch (Throwable t) {
            GTNHNihilo.LOG.warn(
                "Could not wake the dungeon spawner at {}, {}, {}",
                spawner.xCoord,
                spawner.yCoord,
                spawner.zCoord,
                t);
            return Result.ERROR;
        }
    }

    /**
     * Galacticraft tells a boss which spawner it belongs to only when it first appears. One loaded from a save doesn't
     * know: its death never counts, and if the players leave or die it is gone for good. This tells it again.
     */
    public static final class Relink {

        @SubscribeEvent
        public void onLivingUpdate(LivingEvent.LivingUpdateEvent e) {
            Entity boss = e.entity;
            // its first second in the world, whether new or loaded
            if (boss.worldObj.isRemote || boss.ticksExisted > 20 || boss instanceof EntityPlayer) return;
            for (Spec s : SPECS) if (s.bossClass == boss.getClass()) relink(boss);
        }

        static void relink(Entity boss) {
            int x = MathHelper.floor_double(boss.posX), z = MathHelper.floor_double(boss.posZ);
            TileEntity best = null;
            for (int cx = (x - OUTER) >> 4; cx <= (x + OUTER) >> 4; cx++)
                for (int cz = (z - OUTER) >> 4; cz <= (z + OUTER) >> 4; cz++) {
                    if (!boss.worldObj.blockExists(cx << 4, 64, cz << 4)) continue;
                    for (Object o : boss.worldObj.getChunkFromChunkCoords(cx, cz).chunkTileEntityMap.values())
                        if (spawnerBase.isInstance(o) && o instanceof TileEntity t
                            && !t.isInvalid()
                            && (best == null || boss.getDistanceSq(t.xCoord, t.yCoord, t.zCoord)
                                < boss.getDistanceSq(best.xCoord, best.yCoord, best.zCoord)))
                            best = t;
                }
            if (best == null) return;
            try {
                mBossSpawned.invoke(boss, best);
            } catch (ReflectiveOperationException e) {
                GTNHNihilo.LOG.warn("Could not tell {} its spawner", boss, e);
            }
        }
    }

    /** Whether the spawner has room bounds (it does nothing without them). Self-test. */
    static boolean hasRoom(TileEntity spawner) {
        try {
            return fRoomCoords != null && fRoomCoords.get(spawner) != null;
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean defeated(TileEntity spawner) {
        try {
            return fDefeated.getBoolean(spawner);
        } catch (Throwable t) {
            return false;
        }
    }

    static void setDefeated(TileEntity spawner) throws IllegalAccessException {
        fDefeated.setBoolean(spawner, true);
        fBoss.set(spawner, null);
        fSpawned.setBoolean(spawner, false);
    }

    private static void tell(EntityPlayer p, Spec s, Result r) {
        if (s == null) return;
        String key = "gtnhnihilo.dungeon_beacon.msg." + r.name()
            .toLowerCase(Locale.ROOT);
        EnumChatFormatting c = r == Result.BUILT || r == Result.WOKEN ? EnumChatFormatting.AQUA
            : EnumChatFormatting.RED;
        ChatComponentTranslation m = r == Result.CHEST_NEAR ? new ChatComponentTranslation(key, CHEST_CLEARANCE)
            : new ChatComponentTranslation(key, s.display());
        m.getChatStyle()
            .setColor(c);
        p.addChatComponentMessage(m);
    }

    /** Bodies with a beacon, for NEI and the self-test. */
    public static List<Spec> available() {
        List<Spec> l = new ArrayList<>();
        for (Spec s : SPECS) if (s.available()) l.add(s);
        return l;
    }
}
