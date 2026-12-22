package com.skyth.gtnhnihilo.world;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.UUID;
import java.util.function.Predicate;

import net.minecraft.block.Block;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.ItemInWorldManager;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.DamageSource;
import net.minecraft.world.EnumDifficulty;
import net.minecraft.world.GameRules;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;

import com.mojang.authlib.GameProfile;
import com.skyth.gtnhnihilo.Check;
import com.skyth.gtnhnihilo.Config;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.EventBus;
import cpw.mods.fml.common.eventhandler.IEventListener;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * Self-test of dying and falling in the void: what goes into the grave, and hunger after a death, the End's exit, a
 * rescue and a logout. The test player never joins the world, so each event goes only to the registered listeners under
 * test, in the event bus's own order; other mods may not expect a player who never logged in.
 */
final class VoidDeathSelfTest {

    private static final String OURS = "ASM: com.skyth.gtnhnihilo.world.";
    private static final String SOULBOUND = "crazypants.enderio.enchantment.EnchantmentSoulBound";
    private static final String KEEP_IVY = "vazkii.botania.common.item.ItemKeepIvy";
    private static final String BAUBLES = "baubles.common.event.EventHandlerEntity";
    private static final String GRAVES = "openblocks.common.PlayerDeathHandler";

    private static final int X = 5040, Y = 100, Z = 5260;

    private VoidDeathSelfTest() {}

    static void run(Check c) {
        WorldServer w = DimensionManager.getWorld(0);
        if (!VoidWorlds.isVoid(w)) {
            c.check("the Overworld is void (void death tests need it)", !Config.voidEnabled, "");
            return;
        }
        dropOrder(w, c);
        grave(w, c);
        if (!Config.voidRescue) return;
        respawnHunger(w, c);
        rescueHunger(w, c);
        logoutArrival(w, c);
    }

    /** Kept items leave the drops and baubles join them before the grave is filled; OpenBlocks comes last. */
    private static void dropOrder(WorldServer w, Check c) {
        PlayerDropsEvent e = new PlayerDropsEvent(player(w), DamageSource.outOfWorld, new ArrayList<>(), false);
        IEventListener[] all = listeners(MinecraftForge.EVENT_BUS, e);
        int merge = index(all, OURS + "VoidGraves", "mergeDrops");
        c.check("void grave listens to player drops", merge >= 0, "");
        for (String mod : new String[] { SOULBOUND, KEEP_IVY, BAUBLES }) {
            int at = index(all, mod, "");
            if (exists(mod)) c.check("before the void grave: " + mod, at >= 0 && at < merge, at + " < " + merge);
        }
        int graves = index(all, GRAVES, "");
        if (exists(GRAVES)) c.check("OpenBlocks' grave after the void grave", graves > merge, graves + " > " + merge);
    }

    /** A void death with a grave already at spawn: kept items stay with the player, the rest is in the grave whole. */
    private static void grave(WorldServer w, Check c) {
        Block block = Block.getBlockFromName("OpenBlocks:grave");
        if (block == null || block == Blocks.air) return;
        Enchantment soulbound = null;
        for (Enchantment ench : Enchantment.enchantmentsList) if (ench != null && SOULBOUND.equals(
            ench.getClass()
                .getName()))
            soulbound = ench;
        if (exists(SOULBOUND)) c.check("Ender IO's Soulbound enchantment found", soulbound != null, "");

        EntityPlayerMP p = player(w);
        p.inventory.mainInventory[0] = new ItemStack(Items.iron_pickaxe);
        p.inventory.mainInventory[1] = new ItemStack(Blocks.dirt, 200); // more than a slot holds
        if (soulbound != null) {
            p.inventory.mainInventory[2] = new ItemStack(Items.diamond_sword);
            p.inventory.mainInventory[2].addEnchantment(soulbound, 1);
            p.inventory.armorInventory[3] = new ItemStack(Items.diamond_helmet);
            p.inventory.armorInventory[3].addEnchantment(soulbound, 1);
        }
        boolean ivy = exists(KEEP_IVY);
        if (ivy) {
            ItemStack kept = new ItemStack(Items.golden_axe);
            kept.setTagCompound(new NBTTagCompound());
            kept.getTagCompound()
                .setBoolean("Botania_keepIvy", true);
            p.inventory.mainInventory[3] = kept;
        }

        ChunkCoordinates spawn = w.getSpawnPoint();
        GameRules rules = w.getGameRules();
        String keep = rules.getGameRuleStringValue("keepInventory");
        try {
            rules.setOrCreateGameRule("keepInventory", "false");
            w.setBlock(X, Y, Z, Blocks.dirt);
            w.setBlock(X, Y + 1, Z, block);
            w.setSpawnLocation(X, Y + 1, Z);
            TileEntity grave = w.getTileEntity(X, Y + 1, Z);
            grave.getClass()
                .getMethod("setUsername", String.class)
                .invoke(grave, p.getCommandSenderName());
            VoidGraves.addToGrave(grave, Arrays.asList(new ItemStack(Blocks.dirt, 60)));

            p.setPosition(X + 0.5, -70, Z + 0.5);
            post(MinecraftForge.EVENT_BUS, new LivingDeathEvent(p, DamageSource.outOfWorld), VoidDeathSelfTest::ours);
            c.check("a void death moves the body to spawn", p.posY > Y && p.getDistance(X, Y, Z) < 8, "y " + p.posY);
            // as EntityPlayerMP.onDeath collects them
            p.captureDrops = true;
            p.capturedDrops.clear();
            p.inventory.dropAllItems();
            p.captureDrops = false;
            PlayerDropsEvent drops = new PlayerDropsEvent(p, DamageSource.outOfWorld, p.capturedDrops, false);
            post(
                MinecraftForge.EVENT_BUS,
                drops,
                name -> ours(name) || name.contains(SOULBOUND) || name.contains(KEEP_IVY));

            IInventory in = (IInventory) grave.getClass()
                .getMethod("getInventory")
                .invoke(grave);
            int biggest = 0;
            for (int i = 0; i < in.getSizeInventory(); i++)
                if (in.getStackInSlot(i) != null) biggest = Math.max(biggest, in.getStackInSlot(i).stackSize);
            int dirt = count(in, Item.getItemFromBlock(Blocks.dirt));
            c.check(
                "void grave takes a stack of 200 whole, split into slots",
                dirt == 260 && biggest <= 64 && count(in, Items.iron_pickaxe) == 1,
                "dirt " + dirt + ", biggest stack " + biggest);
            StringBuilder left = new StringBuilder();
            for (EntityItem it : drops.drops) left.append(it.getEntityItem())
                .append(' ');
            c.check("nothing left over for a second grave", drops.drops.isEmpty(), left.toString());
            if (soulbound != null) {
                int lost = count(in, Items.diamond_sword) + count(in, Items.diamond_helmet);
                int kept = count(p.inventory, Items.diamond_sword) + count(p.inventory, Items.diamond_helmet);
                c.check(
                    "soulbound items stay with the player, not in the void grave",
                    lost == 0 && kept == 2,
                    lost + " in the grave, " + kept + " kept");
            }
            if (ivy) {
                boolean saved = p.getEntityData()
                    .toString()
                    .contains("dropCount");
                c.check(
                    "Resolute Ivy items stay out of the void grave",
                    count(in, Items.golden_axe) == 0 && saved,
                    count(in, Items.golden_axe) + " in the grave, saved " + saved);
            }
        } catch (ReflectiveOperationException ex) {
            c.check("OpenBlocks grave can be filled", false, String.valueOf(ex));
        } finally {
            rules.setOrCreateGameRule("keepInventory", keep);
            w.setSpawnLocation(spawn.posX, spawn.posY, spawn.posZ);
            w.setBlockToAir(X, Y + 1, Z);
            w.setBlockToAir(X, Y, Z);
        }
    }

    /** Half a hunger bar after a death; the End's exit respawns the player too, but keeps their hunger. */
    private static void respawnHunger(WorldServer w, Check c) {
        int died = afterRespawn(w, false, false), left = afterRespawn(w, true, false);
        c.check("a death in a void world leaves half a hunger bar", died == 10, died + " hunger");
        c.check("the End's exit portal keeps hunger", left == 18, left + " hunger");
        int relogged = afterRespawn(w, false, true);
        c.check("a logout forgets the death: hunger kept on the next login", relogged == 18, relogged + " hunger");
    }

    /** Hunger of a player who had 18, one tick after coming back. */
    private static int afterRespawn(WorldServer w, boolean leftEnd, boolean logout) {
        EntityPlayerMP old = player(w), p = player(w);
        old.playerConqueredTheEnd = leftEnd;
        // the server hands the connection to the new body, which it learns of only after the event
        p.playerNetServerHandler = old.playerNetServerHandler;
        setFood(p, 18);
        fml(new PlayerEvent.PlayerRespawnEvent(p));
        p.playerNetServerHandler.playerEntity = p;
        if (logout) fml(new PlayerEvent.PlayerLoggedOutEvent(p));
        tick(p);
        return food(p);
    }

    /** A rescue leaves hunger alone unless the bar is empty, and logging out and in again changes nothing. */
    private static void rescueHunger(WorldServer w, Check c) {
        EnumDifficulty was = w.difficultySetting;
        w.difficultySetting = EnumDifficulty.PEACEFUL;
        w.setBlock(X, Y, Z, Blocks.stone);
        try {
            for (int before : new int[] { 7, 0 }) {
                int want = before == 0 ? 10 : before;
                EntityPlayerMP p = player(w);
                p.setPosition(X + 0.5, Y + 1, Z + 0.5);
                p.onGround = true;
                tick(p); // remembers the spot
                p.onGround = false;
                p.setPosition(X + 0.5, -20, Z + 0.5);
                setFood(p, before);
                tick(p);
                int rescued = food(p);
                boolean back = p.posY >= Y + 1 && p.posY < Y + 3;
                NBTTagCompound saved = new NBTTagCompound();
                fml(new PlayerEvent.PlayerLoggedOutEvent(p));
                p.getFoodStats()
                    .writeNBT(saved);
                EntityPlayerMP again = player(w);
                again.getFoodStats()
                    .readNBT(saved);
                again.setPosition(X + 0.5, Y + 1, Z + 0.5);
                tick(again);
                c.check(
                    "void rescue at " + before + " hunger: " + want + ", also after a relog",
                    back && rescued == want && food(again) == want,
                    "y " + p.posY + ", " + rescued + " then " + food(again) + " hunger");
            }
        } finally {
            w.difficultySetting = was;
            w.setBlockToAir(X, Y, Z);
        }
    }

    /** An arrival is checked for footing a few ticks later, unless the player logged out in between. */
    private static void logoutArrival(WorldServer w, Check c) {
        boolean stayed = arrives(w, false), loggedOut = arrives(w, true);
        c.check(
            "arrival platform is built, but not after a logout",
            stayed && !loggedOut,
            "stayed " + stayed + ", logged out " + loggedOut);
    }

    private static boolean arrives(WorldServer w, boolean logout) {
        EntityPlayerMP p = player(w);
        p.setPosition(X + 0.5, Y + 20, Z + 0.5);
        fml(new PlayerEvent.PlayerChangedDimensionEvent(p, -1, 0));
        if (logout) fml(new PlayerEvent.PlayerLoggedOutEvent(p));
        for (int i = 0; i < 4; i++) tick(p);
        boolean built = !w.isAirBlock(X, Y + 19, Z);
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) w.setBlockToAir(X + dx, Y + 19, Z + dz);
        return built;
    }

    /** Not a FakePlayer, which Ender IO skips. Its connection has no channel, so packets to it only queue up. */
    private static EntityPlayerMP player(WorldServer w) {
        MinecraftServer server = MinecraftServer.getServer();
        UUID id = UUID.nameUUIDFromBytes("SkyFaller".getBytes(StandardCharsets.UTF_8));
        EntityPlayerMP p = new EntityPlayerMP(server, w, new GameProfile(id, "SkyFaller"), new ItemInWorldManager(w));
        new NetHandlerPlayServer(server, new NetworkManager(false), p); // sets the player's handler
        return p;
    }

    private static int count(IInventory inv, Item item) {
        int n = 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && s.getItem() == item) n += s.stackSize;
        }
        return n;
    }

    private static int food(EntityPlayer p) {
        return p.getFoodStats()
            .getFoodLevel();
    }

    /** FoodStats.setFoodLevel is client-only; addStats works on the server. */
    private static void setFood(EntityPlayer p, int food) {
        p.getFoodStats()
            .addStats(food - food(p), 0f);
    }

    private static void tick(EntityPlayer p) {
        fml(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
    }

    private static void fml(Event e) {
        post(
            FMLCommonHandler.instance()
                .bus(),
            e,
            name -> name.startsWith(OURS + "VoidRescue"));
    }

    private static boolean ours(String listener) {
        return listener.startsWith(OURS + "VoidGraves");
    }

    private static void post(EventBus bus, Event e, Predicate<String> wanted) {
        for (IEventListener l : listeners(bus, e)) if (wanted.test(String.valueOf(l))) l.invoke(e);
    }

    /** The registered listeners in the order the bus calls them. */
    private static IEventListener[] listeners(EventBus bus, Event e) {
        int id = ReflectionHelper.<Integer, EventBus>getPrivateValue(EventBus.class, bus, "busID");
        return e.getListenerList()
            .getListeners(id);
    }

    private static int index(IEventListener[] all, String owner, String method) {
        for (int i = 0; i < all.length; i++) {
            String name = String.valueOf(all[i]);
            if (name.contains(owner) && name.contains(method)) return i;
        }
        return -1;
    }

    private static boolean exists(String type) {
        try {
            Class.forName(type, false, VoidDeathSelfTest.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException ex) {
            return false;
        }
    }
}
