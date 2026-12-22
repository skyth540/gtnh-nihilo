package com.skyth.gtnhnihilo.living;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.Net;
import com.skyth.gtnhnihilo.client.HintCleaner;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Biome Shrine: holds a Token of Travel in the middle and Biome Catalysts around it, and runs the ritual. A wand starts
 * it: the shrine charges, lightning and explosions take the ring away one block at a time, the chunk turns into the
 * catalyst's biome, and fireworks go up over it. A ritual uses up the token, 8 catalysts and the ring.
 */
public class TileBiomeShrine extends TileEntity implements ISurvivalConstructable {

    /** 10 s of charging, a ring block every 0.5 s, then one volley of fireworks over the chunk. */
    public static final int CHARGE_TICKS = 200, TICKS_PER_BLOCK = 10, FINALE_TICKS = 60;
    /** Length of the biome change sound (the dragon's death crackle): it ends as the chunk changes. */
    public static final int SOUND_TICKS = 156;
    /** Ticks the final bolt stays lit. */
    public static final int FINAL_BOLT_TICKS = 60;

    /** The catalysts on the shrine (one type, up to {@link BiomeShrine#MAX_CATALYSTS}). */
    public ItemStack catalysts;
    /** The Token of Travel in the middle (one; a ritual needs it full and uses it up). */
    public ItemStack token;

    /** Ritual state: -1 idle, otherwise ticks since it started. */
    private int ticks = -1;
    /** Ticks into the closing fireworks, -1 before them. */
    private int finale = -1;
    /** The ring blocks the running ritual takes, in order. */
    private List<int[]> ring = Collections.emptyList();
    /** The map colours of the ring's two blocks. */
    private int[] colours;
    /** The catalyst this ritual uses (one of them), and how many it has spent; above 0 only while it can still stop. */
    private ItemStack used;
    private int spent;

    public boolean busy() {
        return ticks >= 0;
    }

    public int count() {
        return catalysts == null ? 0 : catalysts.stackSize;
    }

    /** Puts a token or catalysts from the held stack on the shrine; returns how many were taken. */
    public int insert(ItemStack held) {
        if (busy() || held == null) return 0;
        if (held.getItem() instanceof ItemTravelToken) {
            if (token != null) return 0;
            token = held.splitStack(1);
            changed();
            return 1;
        }
        if (ItemBiomeCatalyst.biome(held) == null) return 0;
        if (catalysts != null && catalysts.getItemDamage() != held.getItemDamage()) return 0;
        int n = Math.min(held.stackSize, BiomeShrine.MAX_CATALYSTS - count());
        if (n <= 0) return 0;
        addCatalysts(held, n);
        held.stackSize -= n;
        changed();
        return n;
    }

    private void addCatalysts(ItemStack kind, int n) {
        if (catalysts == null) {
            catalysts = kind.copy();
            catalysts.stackSize = 0;
        }
        catalysts.stackSize += n;
    }

    /** Takes the token and catalysts back off the shrine (nothing while a ritual runs). */
    public List<ItemStack> takeAll() {
        if (busy() || catalysts == null && token == null) return Collections.emptyList();
        List<ItemStack> out = new ArrayList<>();
        if (token != null) out.add(token);
        if (catalysts != null) out.add(catalysts);
        catalysts = null;
        token = null;
        changed();
        return out;
    }

    /** Starts the ritual; returns false (and tells the player why) when it can't. */
    public boolean start(EntityPlayer player) {
        if (busy()) return false;
        if (worldObj.provider.dimensionId != 0) return tell(player, "gtnhnihilo.shrine.overworld");
        if (catalysts == null) return tell(player, "gtnhnihilo.shrine.empty");
        if (token == null) return tell(player, "gtnhnihilo.shrine.token");
        if (!ItemTravelToken.full(token))
            return tell(player, "gtnhnihilo.shrine.token_walk", ItemTravelToken.FULL - ItemTravelToken.steps(token));
        if (count() < BiomeShrine.MAX_CATALYSTS)
            return tell(player, "gtnhnihilo.tt.shrine.size1", BiomeShrine.MAX_CATALYSTS);
        int type = catalysts.getItemDamage();
        if (!BiomeShrine.ringComplete(worldObj, xCoord, yCoord, zCoord, 1, type)) {
            if (player != null)
                player.addChatMessage(BiomeShrine.ringReport(worldObj, xCoord, yCoord, zCoord, 1, type));
            return false;
        }
        if (ChunkBiomes.chunkIs(worldObj, xCoord >> 4, zCoord >> 4, ItemBiomeCatalyst.biome(catalysts)))
            return tell(player, "gtnhnihilo.shrine.already");
        used = catalysts.copy();
        used.stackSize = 1;
        spent = 0;
        ring = BiomeShrine.ringPositions(xCoord, yCoord, zCoord, 1);
        BiomeShrine.Kind[] kinds = BiomeShrine.ring(type);
        colours = new int[] { mapColour(kinds[0], type), mapColour(kinds[1], type) };
        ticks = 0;
        worldObj.playSoundEffect(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, "portal.trigger", 1.0F, 1.6F);
        changed(); // clients spin the catalysts faster while it runs
        return true;
    }

    private static boolean tell(EntityPlayer p, String key, Object... args) {
        if (p != null) p.addChatMessage(new ChatComponentTranslation(key, args));
        return false;
    }

    /** The block's map colour, or the biome's colour if it has none. */
    private static int mapColour(BiomeShrine.Kind kind, int type) {
        MapColor m = kind.block.getMapColor(Math.max(0, kind.meta));
        return m == null || m.colorValue == 0 ? ItemBiomeCatalyst.color(type) : m.colorValue;
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote || !busy()) return;
        WorldServer w = (WorldServer) worldObj;
        if (finale >= 0) {
            finaleTick(w);
            return;
        }
        double cx = xCoord + 0.5, cy = yCoord + 1.2, cz = zCoord + 0.5;
        if (ticks == CHARGE_TICKS + ring.size() * TICKS_PER_BLOCK - SOUND_TICKS)
            w.playSoundEffect(cx, cy, cz, "gtnhnihilo:biome_change", 4.0F, 1.0F);
        int striking = ticks - CHARGE_TICKS;
        if (striking < 0) chargeTick(w, cx, cy, cz);
        else if (striking % TICKS_PER_BLOCK == 0) {
            int i = striking / TICKS_PER_BLOCK;
            if (i >= ring.size()) {
                finish(w, cx, cy, cz);
                return;
            }
            // the ring must still be whole when the charge ends, and each block must still be the ring's
            if (i == 0 ? !BiomeShrine.ringComplete(w, xCoord, yCoord, zCoord, 1, used.getItemDamage())
                : !ringBlock(w, ring.get(i))) {
                cancel(w);
                return;
            }
            strike(w, ring.get(i), i);
            spend(i + 1);
        }
        ticks++;
    }

    /** A spiral closing in on the shrine, in the ring's two colours. */
    private void chargeTick(WorldServer w, double cx, double cy, double cz) {
        double radius = 3.5 * (1 - ticks / (double) CHARGE_TICKS) + 0.4;
        for (int i = 0; i < 3; i++) {
            double a = ticks * 0.25 + i * 2.094;
            dust(
                w,
                cx + Math.cos(a) * radius,
                cy + ticks * 3.5 / CHARGE_TICKS,
                cz + Math.sin(a) * radius,
                colours[i % 2]);
        }
        if (ticks % 20 == 0)
            w.playSoundEffect(cx, cy, cz, "fireworks.twinkle", 1.0F, 0.8F + ticks * 1.4F / CHARGE_TICKS);
    }

    private boolean ringBlock(WorldServer w, int[] p) {
        Block b = w.getBlock(p[0], p[1], p[2]);
        int m = w.getBlockMetadata(p[0], p[1], p[2]);
        BiomeShrine.Kind[] k = BiomeShrine.ring(used.getItemDamage());
        return k[0].matches(b, m) || k[1].matches(b, m);
    }

    /** A ring block was taken away mid-ritual: it stops, the biome stays, and the spent catalysts go back on. */
    private void cancel(WorldServer w) {
        refundSpent();
        ticks = -1;
        w.playSoundEffect(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, "random.fizz", 1.0F, 0.6F);
        changed();
    }

    /** Puts what a running ritual has spent back on the shrine (before the biome changed). */
    public void refundSpent() {
        if (spent > 0) addCatalysts(used, spent);
        spent = 0;
    }

    /** Takes ring block i away with an explosion; every other one is struck by lightning and thrown into the sky. */
    private void strike(WorldServer w, int[] p, int i) {
        Block b = w.getBlock(p[0], p[1], p[2]);
        int m = w.getBlockMetadata(p[0], p[1], p[2]);
        boolean bolt = i % 2 == 0;
        double x = p[0] + 0.5, y = p[1], z = p[2] + 0.5;
        w.playAuxSFX(2001, p[0], p[1], p[2], Block.getIdFromBlock(b) + (m << 12));
        w.setBlockToAir(p[0], p[1], p[2]);
        if (bolt && !b.getMaterial()
            .isLiquid()) {
            ThrownBlock e = new ThrownBlock(w, x, y + 0.5, z, b, m);
            e.motionY = 0.5 + w.rand.nextDouble() * 0.3;
            w.spawnEntityInWorld(e);
        }
        for (int k = 0; k < 6; k++) dust(
            w,
            p[0] + w.rand.nextDouble(),
            p[1] + w.rand.nextDouble() * 1.5,
            p[2] + w.rand.nextDouble(),
            colours[k % 2]);
        w.func_147487_a(i % 4 == 0 ? "hugeexplosion" : "largeexplode", x, y + 0.5, z, 1, 0, 0, 0, 0);
        w.playSoundEffect(x, y, z, "random.explode", 1.6F, 0.7F + w.rand.nextFloat() * 0.4F);
        if (bolt) {
            Net.bolt(w, x, y, z, colours[w.rand.nextInt(2)]);
            w.playSoundEffect(x, y, z, "ambient.weather.thunder", 2.0F, 0.9F + w.rand.nextFloat() * 0.3F);
        } else w.playSoundEffect(x, y, z, "fireworks.blast", 1.5F, 0.8F);
    }

    /** The catalysts go in step with the ring: the last one goes with the last block. */
    private void spend(int blocksDone) {
        int due = (BiomeShrine.MAX_CATALYSTS * blocksDone + ring.size() - 1) / ring.size();
        if (spent >= due) return;
        catalysts.stackSize -= due - spent;
        spent = due;
        if (catalysts.stackSize <= 0) catalysts = null;
        changed();
    }

    private void finish(WorldServer w, double cx, double cy, double cz) {
        BiomeGenBase target = ItemBiomeCatalyst.biome(used);
        int chunkX = xCoord >> 4, chunkZ = zCoord >> 4;
        ShrineDecay.record(w, chunkX, chunkZ, target);
        ChunkBiomes.setChunkBiome(w, chunkX, chunkZ, target);
        GTNHNihilo.LOG.info(
            "Biome Shrine at {},{},{} turned chunk {},{} to {}",
            xCoord,
            yCoord,
            zCoord,
            chunkX,
            chunkZ,
            target.biomeName);
        spent = 0;
        token = null;
        w.playSoundEffect(cx, cy, cz, "random.explode", 4.0F, 0.6F);
        w.playSoundEffect(cx, cy, cz, "random.explode", 4.0F, 0.8F);
        w.func_147487_a("hugeexplosion", cx, cy, cz, 3, 1.0, 0.5, 1.0, 0);
        // a giant bolt on the shrine (three side by side) and a thunderclap heard at full volume from far away
        // (volume over 1 only widens the range)
        int colour = colours[w.rand.nextInt(2)];
        for (int k = 0; k < 3; k++) Net.bolt(w, cx + (k - 1) * 0.3, yCoord + 1, cz, colour, 512, FINAL_BOLT_TICKS);
        w.playSoundEffect(cx, cy, cz, "gtnhnihilo:ritual_thunder", 10000.0F, 1.0F);
        w.playSoundEffect(cx, cy, cz, "gtnhnihilo:ritual_thunder", 10000.0F, 0.85F);
        w.playSoundEffect(cx, cy, cz, "ambient.weather.thunder", 10000.0F, 0.7F);
        finale = 0;
        changed();
    }

    /**
     * One volley: three bursts at three heights over the middle and each corner of the chunk. The shrine is idle again
     * once they are over.
     */
    private void finaleTick(WorldServer w) {
        if (finale == 0) for (int[] o : new int[][] { { 8, 8 }, { 0, 0 }, { 16, 0 }, { 0, 16 }, { 16, 16 } }) {
            int x = (xCoord & ~15) + o[0], z = (zCoord & ~15) + o[1];
            int y = Math.max(yCoord, w.getHeightValue(x, z));
            for (int flight = 0; flight < 3; flight++) firework(w, x + 0.5, y + 0.5, z + 0.5, colours, flight);
        }
        if (++finale >= FINALE_TICKS) {
            finale = -1;
            ticks = -1;
            changed();
        }
    }

    /** One dust particle in a random shade of the colour. */
    private static void dust(WorldServer w, double x, double y, double z, int colour) {
        int c = shade(w.rand, colour);
        // reddust takes the colour from the motion; red 0 would fall back to plain red
        w.func_147487_a(
            "reddust",
            x,
            y,
            z,
            0,
            Math.max((c >> 16 & 255) / 255.0, 0.01),
            (c >> 8 & 255) / 255.0,
            (c & 255) / 255.0,
            1.0);
    }

    /** A random shade (darker to lighter) of a colour. */
    private static int shade(Random r, int c) {
        double f = 0.7 + r.nextDouble() * 0.6;
        int red = (int) Math.min(255, (c >> 16 & 255) * f), g = (int) Math.min(255, (c >> 8 & 255) * f),
            b = (int) Math.min(255, (c & 255) * f);
        return red << 16 | g << 8 | b;
    }

    /** A burst in the air over the point (higher for a higher flight), with a TNT boom; no rocket. */
    private static void firework(WorldServer w, double x, double y, double z, int[] two, int flight) {
        Random r = w.rand;
        NBTTagCompound exp = new NBTTagCompound();
        exp.setByte("Type", (byte) (flight == 2 ? 1 : r.nextInt(3) == 0 ? 4 : 0)); // the highest bursts big
        exp.setIntArray("Colors", new int[] { shade(r, two[0]), shade(r, two[1]), shade(r, two[r.nextInt(2)]) });
        exp.setIntArray("FadeColors", new int[] { shade(r, two[r.nextInt(2)]) });
        NBTTagList list = new NBTTagList();
        list.appendTag(exp);
        NBTTagCompound fw = new NBTTagCompound();
        fw.setTag("Explosions", list);
        double by = y + 8 + flight * 8 + r.nextDouble() * 4;
        Net.burst(w, x, by, z, fw);
        w.playSoundEffect(x, by, z, "random.explode", 4.0F, 0.6F + r.nextFloat() * 0.4F);
    }

    private void changed() {
        markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    // ---- saving and client sync ----

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        if (catalysts != null) nbt.setTag("catalysts", catalysts.writeToNBT(new NBTTagCompound()));
        if (token != null) nbt.setTag("token", token.writeToNBT(new NBTTagCompound()));
        // a ritual cut short by a save gives back what it had spent
        if (spent > 0) {
            ItemStack back = used.copy();
            back.stackSize = spent;
            nbt.setTag("refund", back.writeToNBT(new NBTTagCompound()));
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        catalysts = nbt.hasKey("catalysts") ? ItemStack.loadItemStackFromNBT(nbt.getCompoundTag("catalysts")) : null;
        if (ItemBiomeCatalyst.biome(catalysts) == null) catalysts = null; // a type that no longer exists
        token = nbt.hasKey("token") ? ItemStack.loadItemStackFromNBT(nbt.getCompoundTag("token")) : null;
        if (nbt.hasKey("refund") && (worldObj == null || !worldObj.isRemote)) {
            ItemStack back = ItemStack.loadItemStackFromNBT(nbt.getCompoundTag("refund"));
            if (back != null) addCatalysts(back, back.stackSize);
        }
        // a ritual cut short by a save doesn't resume: the catalysts and the unused ring stay
        ticks = -1;
        finale = -1;
        spent = 0;
    }

    // ---- Hologram Projector: see ShrineBuilder ----

    @Override
    public void construct(ItemStack trigger, boolean hintsOnly) {
        if (!busy()) ShrineBuilder.construct(this, trigger, hintsOnly);
    }

    @Override
    public int survivalConstruct(ItemStack trigger, int budget, ISurvivalBuildEnvironment env) {
        if (busy()) return -1;
        return ShrineBuilder.survival(this, trigger, budget, env.getSource(), env.getActor());
    }

    @Override
    public String[] getStructureDescription(ItemStack trigger) {
        return new String[] { StatCollector.translateToLocal("gtnhnihilo.shrine.projector") };
    }

    /** The orbiting catalysts reach past the block. */
    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord - 1, yCoord, zCoord - 1, xCoord + 2, yCoord + 3, zCoord + 2);
    }

    /** Client side: whether a ritual is running, for the renderer. */
    public boolean clientRitual;
    /** Client side: the ring's two colours, for the far lightning. */
    public int[] clientColours = { 0xFFFFFF, 0xFFFFFF };

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound nbt = new NBTTagCompound();
        writeToNBT(nbt);
        nbt.setBoolean("ritual", busy() && finale < 0);
        if (busy()) nbt.setIntArray("colours", colours);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, nbt);
    }

    /** The client forgets a ritual whose chunk it unloads, so the sky doesn't stay dark. */
    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (clientRitual) {
            clientRitual = false;
            GTNHNihilo.proxy.shrineRitual(this);
        }
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        NBTTagCompound nbt = pkt.func_148857_g();
        readFromNBT(nbt);
        boolean was = clientRitual;
        clientRitual = nbt.getBoolean("ritual");
        // the projector's ghost blocks go when the ritual starts
        if (clientRitual && !was) HintCleaner.clear(worldObj, xCoord, yCoord, zCoord, 9);
        if (nbt.hasKey("colours")) clientColours = nbt.getIntArray("colours");
        GTNHNihilo.proxy.shrineRitual(this);
    }
}
