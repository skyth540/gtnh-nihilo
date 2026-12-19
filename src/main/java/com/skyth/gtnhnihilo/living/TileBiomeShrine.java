package com.skyth.gtnhnihilo.living;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;

/**
 * Biome Shrine: holds a Token of Travel in the middle and Biome Catalysts around it, and runs the ritual. Each ritual
 * uses up one full token. A wand starts it: the shrine charges, then lightning in the
 * biome's colour and explosions take the rings away one block at a time, the chunks turn into the catalyst's biome, and
 * fireworks go up from the middle of every changed chunk.
 */
public class TileBiomeShrine extends TileEntity
    implements com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable {

    /** 10 s of charging, a ring block every 0.5 s, then one volley of fireworks over the changed chunks. */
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
    private int size, type;
    /** Ticks into the closing fireworks, -1 before them. */
    private int finale = -1;
    private final List<int[]> finaleChunks = new ArrayList<>();
    private final List<int[]> ring = new ArrayList<>();
    /** The catalyst this ritual uses (one of them), and how many it has spent so far. */
    private ItemStack used;
    private int spent;

    public boolean busy() {
        return ticks >= 0;
    }

    public int count() {
        return catalysts == null ? 0 : catalysts.stackSize;
    }

    /** Puts catalysts from the player's hand on the shrine; returns how many were taken. */
    public int insert(ItemStack held) {
        if (!busy() && held != null && held.getItem() instanceof ItemTravelToken) {
            if (token != null) return 0;
            token = held.copy();
            token.stackSize = 1;
            held.stackSize--;
            changed();
            return 1;
        }
        if (busy() || ItemBiomeCatalyst.biome(held) == null || ItemBiomeCatalyst.retired(held.getItemDamage()))
            return 0;
        if (catalysts != null && catalysts.getItemDamage() != held.getItemDamage()) return 0;
        int n = Math.min(held.stackSize, BiomeShrine.MAX_CATALYSTS - count());
        if (n <= 0) return 0;
        if (catalysts == null) {
            catalysts = held.copy();
            catalysts.stackSize = 0;
        }
        catalysts.stackSize += n;
        held.stackSize -= n;
        changed();
        return n;
    }

    /**
     * Takes the token and catalysts back off the shrine, catalysts in normal-size stacks (empty while a ritual runs).
     */
    public java.util.List<ItemStack> takeAll() {
        if (busy() || (catalysts == null && token == null)) return java.util.Collections.emptyList();
        java.util.List<ItemStack> out = stacks(catalysts);
        if (token != null) out.add(0, token);
        catalysts = null;
        token = null;
        changed();
        return out;
    }

    /** The shrine holds more than one stack: split what it holds into stacks of at most the item's max size. */
    public static java.util.List<ItemStack> stacks(ItemStack held) {
        java.util.List<ItemStack> out = new java.util.ArrayList<>();
        if (held == null) return out;
        int left = held.stackSize, max = Math.max(1, held.getMaxStackSize());
        while (left > 0) {
            ItemStack s = held.copy();
            s.stackSize = Math.min(max, left);
            left -= s.stackSize;
            out.add(s);
        }
        return out;
    }

    /** Starts the ritual; returns false (and tells the player why) when it can't. */
    public boolean start(EntityPlayer player) {
        if (busy()) return false;
        if (worldObj.provider.dimensionId != 0) return tell(player, "gtnhnihilo.shrine.overworld");
        if (catalysts == null) return tell(player, "gtnhnihilo.shrine.empty");
        if (token == null) return tell(player, "gtnhnihilo.shrine.token");
        if (!ItemTravelToken.full(token)) {
            if (player != null) player.addChatMessage(
                new ChatComponentTranslation(
                    "gtnhnihilo.shrine.token_walk",
                    ItemTravelToken.FULL - ItemTravelToken.steps(token)));
            return false;
        }
        int t = catalysts.getItemDamage();
        int s = BiomeShrine.size(worldObj, xCoord, yCoord, zCoord, t, count());
        if (s < 0) {
            BiomeShrine.Kind[] k = BiomeShrine.ring(t);
            if (k == null) return tell(player, "gtnhnihilo.shrine.empty");
            if (player != null) player.addChatMessage(BiomeShrine.ringReport(worldObj, xCoord, yCoord, zCoord, 1, t));
            return false;
        }
        BiomeGenBase target = ItemBiomeCatalyst.biome(catalysts);
        boolean any = false;
        for (int[] c : BiomeShrine.chunks(xCoord, zCoord, s))
            if (!MTEBiomeChanger.chunkIs(worldObj, c[0], c[1], target)) any = true;
        if (!any) return tell(player, "gtnhnihilo.shrine.already");
        type = t;
        size = s;
        used = catalysts.copy();
        used.stackSize = 1;
        spent = 0;
        ring.clear();
        for (int r = 1; r <= BiomeShrine.RINGS[s]; r++)
            ring.addAll(BiomeShrine.ringPositions(xCoord, yCoord, zCoord, r));
        ticks = 0;
        worldObj.playSoundEffect(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, "portal.trigger", 1.0F, 1.6F);
        changed(); // clients spin the catalysts faster while it runs
        return true;
    }

    private static boolean tell(EntityPlayer p, String key) {
        if (p != null) p.addChatMessage(new ChatComponentTranslation(key));
        return false;
    }

    @Override
    public void updateEntity() {
        if (worldObj.isRemote || ticks < 0) return;
        WorldServer w = (WorldServer) worldObj;
        int c = BiomeShrine.color(type);
        double r = ((c >> 16) & 255) / 255.0, g = ((c >> 8) & 255) / 255.0, b = (c & 255) / 255.0;
        double cx = xCoord + 0.5, cy = yCoord + 1.2, cz = zCoord + 0.5;
        // the dragon's death crackle, timed to end as the chunk changes (right before the fireworks)
        if (ticks == Math.max(0, CHARGE_TICKS + ring.size() * TICKS_PER_BLOCK - SOUND_TICKS))
            MTEBiomeChanger.playBiomeSound(w, cx, cy, cz);
        if (ticks < CHARGE_TICKS) {
            // a spiral closing in on the shrine, in the ring's two colours
            int[] two = ringColours(c);
            double radius = 3.5 * (1 - ticks / (double) CHARGE_TICKS) + 0.4;
            for (int i = 0; i < 3; i++) {
                double a = ticks * 0.25 + i * 2.094;
                dust(
                    w,
                    cx + Math.cos(a) * radius,
                    cy + ticks * 3.5 / CHARGE_TICKS,
                    cz + Math.sin(a) * radius,
                    two[i % 2]);
            }
            if (ticks % 20 == 0)
                w.playSoundEffect(cx, cy, cz, "fireworks.twinkle", 1.0F, 0.8F + ticks * 1.4F / CHARGE_TICKS);
        } else if (finale >= 0) {
            finaleTick(w, c);
            return;
        } else {
            // a 5x5 ritual takes one block a step; bigger ones two, each struck by its own bolt
            int per = size == 0 ? 1 : 2;
            int step = (ticks - CHARGE_TICKS) / TICKS_PER_BLOCK, i = step * per;
            // the ring must still be whole when the charge ends, and each block must still be the ring's
            if (ticks == CHARGE_TICKS && BiomeShrine.size(w, xCoord, yCoord, zCoord, type, count()) < size) {
                cancel(w);
                return;
            }
            if ((ticks - CHARGE_TICKS) % TICKS_PER_BLOCK == 0)
                for (int k = 0; k < per && i + k < ring.size(); k++) if (!ringBlock(w, ring.get(i + k))) {
                    cancel(w);
                    return;
                }
            if ((ticks - CHARGE_TICKS) % TICKS_PER_BLOCK == 0) for (int k = 0; k < per && i + k < ring.size(); k++)
                consume(w, ring.get(i + k), per == 1 ? i : step, k == 0, r, g, b);
            if ((ticks - CHARGE_TICKS) % TICKS_PER_BLOCK == 0) spend(Math.min(ring.size(), i + per));
            if (i >= ring.size()) {
                finish(w, cx, cy, cz, c);
                return;
            }
        }
        ticks++;
    }

    private boolean ringBlock(WorldServer w, int[] p) {
        BiomeShrine.Kind[] k = BiomeShrine.ring(type);
        if (k == null) return false;
        Block bl = w.getBlock(p[0], p[1], p[2]);
        int m = w.getBlockMetadata(p[0], p[1], p[2]);
        for (BiomeShrine.Kind kind : k) if (kind.matches(bl, m)) return true;
        return false;
    }

    /** A ring block was taken away mid-ritual: it stops, the biome stays, and the spent catalysts go back on. */
    private void cancel(WorldServer w) {
        refundSpent();
        ticks = -1;
        ring.clear();
        w.playSoundEffect(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, "random.fizz", 1.0F, 0.6F);
        changed();
    }

    /** Puts what a running ritual has spent back on the shrine (before the biome changed). */
    public void refundSpent() {
        if (!busy() || finale >= 0 || spent <= 0 || used == null) return;
        if (catalysts == null) {
            catalysts = used.copy();
            catalysts.stackSize = 0;
        }
        catalysts.stackSize += spent;
        spent = 0;
    }

    /** i: the step (every other one is struck by lightning); first: the first block of the step (plays the sounds). */
    private void consume(WorldServer w, int[] p, int i, boolean first, double r, double g, double b) {
        Block bl = w.getBlock(p[0], p[1], p[2]);
        int m = w.getBlockMetadata(p[0], p[1], p[2]);
        if (!bl.isAir(w, p[0], p[1], p[2])) {
            w.playAuxSFX(2001, p[0], p[1], p[2], Block.getIdFromBlock(bl) + (m << 12));
            w.setBlockToAir(p[0], p[1], p[2]);
            // blocks the lightning hits are thrown into the sky
            if (i % 2 == 0 && !bl.getMaterial()
                .isLiquid()) launch(w, p, bl, m);
        }
        int[] two = ringColours(BiomeShrine.color(type));
        for (int k = 0; k < 6; k++) dust(
            w,
            p[0] + w.rand.nextDouble(),
            p[1] + w.rand.nextDouble() * 1.5,
            p[2] + w.rand.nextDouble(),
            two[k % 2]);
        // a boom at every block, a coloured strike at every other one
        w.func_147487_a(
            i % 4 == 0 ? "hugeexplosion" : "largeexplode",
            p[0] + 0.5,
            p[1] + 0.5,
            p[2] + 0.5,
            1,
            0,
            0,
            0,
            0);
        if (!first) { // the step's second block: its own bolt, the sounds play once
            if (i % 2 == 0) com.skyth.gtnhnihilo.Net.bolt(w, p[0] + 0.5, p[1], p[2] + 0.5, boltColour(w));
            return;
        }
        w.playSoundEffect(p[0] + 0.5, p[1], p[2] + 0.5, "random.explode", 1.6F, 0.7F + w.rand.nextFloat() * 0.4F);
        if (i % 2 == 0) {
            com.skyth.gtnhnihilo.Net.bolt(w, p[0] + 0.5, p[1], p[2] + 0.5, boltColour(w));
            w.playSoundEffect(
                p[0] + 0.5,
                p[1],
                p[2] + 0.5,
                "ambient.weather.thunder",
                2.0F,
                0.9F + w.rand.nextFloat() * 0.3F);
        } else w.playSoundEffect(p[0] + 0.5, p[1], p[2] + 0.5, "fireworks.blast", 1.5F, 0.8F);
    }

    /** The catalysts go with the lightning, in step with the ring: the last one goes with the last block. */
    private void spend(int blocksDone) {
        int total = BiomeShrine.CATALYSTS[size];
        int due = Math.min(total, (int) Math.ceil(total * blocksDone / (double) Math.max(1, ring.size())));
        boolean any = false;
        while (spent < due && catalysts != null) {
            spent++;
            any = true;
            if (--catalysts.stackSize <= 0) catalysts = null;
        }
        if (any) changed();
    }

    private static void launch(WorldServer w, int[] p, Block bl, int m) {
        ThrownBlock e = new ThrownBlock(w, p[0] + 0.5, p[1] + 0.5, p[2] + 0.5, bl, m);
        e.motionY = 0.5 + w.rand.nextDouble() * 0.3;
        w.spawnEntityInWorld(e);
    }

    private void finish(WorldServer w, double cx, double cy, double cz, int color) {
        BiomeGenBase target = ItemBiomeCatalyst.biome(used);
        finaleChunks.clear();
        for (int[] ch : BiomeShrine.chunks(xCoord, zCoord, size)) {
            if (target != null) {
                ShrineDecay.record(w, ch[0], ch[1], target);
                MTEBiomeChanger.setChunkBiome(w, ch[0], ch[1], target);
            }
            finaleChunks.add(ch);
        }
        com.skyth.gtnhnihilo.GTNHNihilo.LOG.info(
            "Biome Shrine at {},{},{}: rings {} turned {} chunks to {}",
            xCoord,
            yCoord,
            zCoord,
            BiomeShrine.RINGS[size],
            finaleChunks.size(),
            target == null ? "none" : target.biomeName);
        // whatever is left of this ritual's share goes now (the shrine holds no more than it needed)
        for (; spent < BiomeShrine.CATALYSTS[size] && catalysts != null; spent++)
            if (--catalysts.stackSize <= 0) catalysts = null;
        spent = 0;
        token = null; // walked out
        w.playSoundEffect(cx, cy, cz, "random.explode", 4.0F, 0.6F);
        w.playSoundEffect(cx, cy, cz, "random.explode", 4.0F, 0.8F);
        w.func_147487_a("hugeexplosion", cx, cy, cz, 3, 1.0, 0.5, 1.0, 0);
        // the final note: a giant bolt on the shrine (three side by side) that stays lit for 3 seconds, and a loud
        // thunderclap heard at full volume from far away (volume over 1 only widens the range)
        int bolt = boltColour(w);
        for (int k = 0; k < 3; k++)
            com.skyth.gtnhnihilo.Net.bolt(w, cx + (k - 1) * 0.3, yCoord + 1, cz, bolt, 512, FINAL_BOLT_TICKS);
        w.playSoundEffect(cx, cy, cz, "gtnhnihilo:ritual_thunder", 10000.0F, 1.0F);
        w.playSoundEffect(cx, cy, cz, "gtnhnihilo:ritual_thunder", 10000.0F, 0.85F);
        w.playSoundEffect(cx, cy, cz, "ambient.weather.thunder", 10000.0F, 0.7F);
        finale = 0;
        changed();
    }

    /**
     * One volley: three rockets at the middle and each corner of every changed chunk, bursting at three heights, in
     * shades of the ring's two blocks. Then the shrine is idle again once they have burst.
     */
    private void finaleTick(WorldServer w, int color) {
        if (finale == 0) {
            int[] two = ringColours(color);
            java.util.Set<Long> done = new java.util.HashSet<>();
            for (int[] ch : finaleChunks)
                for (int[] o : new int[][] { { 8, 8 }, { 0, 0 }, { 16, 0 }, { 0, 16 }, { 16, 16 } }) {
                    int x = ch[0] * 16 + o[0], z = ch[1] * 16 + o[1];
                    if (!done.add(((long) x << 32) ^ (z & 0xffffffffL))) continue; // corners shared by chunks fire once
                    int y = Math.max(yCoord, w.getHeightValue(x, z));
                    for (int flight = 0; flight < 3; flight++) firework(w, x + 0.5, y + 0.5, z + 0.5, two, flight);
                }
        }
        if (++finale >= FINALE_TICKS) {
            finale = -1;
            finaleChunks.clear();
            ticks = -1;
            ring.clear();
            changed();
        }
    }

    /** The map colours of the ring's two blocks (the biome's colour if a block has none). */
    private int[] ringColours(int fallback) {
        BiomeShrine.Kind[] k = BiomeShrine.ring(type);
        int[] c = new int[2];
        for (int i = 0; i < 2; i++) {
            int v = 0;
            if (k != null && k[i] != null) {
                net.minecraft.block.material.MapColor m = k[i].block.getMapColor(Math.max(0, k[i].meta));
                if (m != null) v = m.colorValue;
            }
            c[i] = v == 0 ? fallback : v;
        }
        return c;
    }

    /** A bolt's colour: one of the ring's two block colours, picked at random. */
    private int boltColour(WorldServer w) {
        return ringColours(BiomeShrine.color(type))[w.rand.nextInt(2)];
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
    private static int shade(java.util.Random r, int c) {
        double f = 0.7 + r.nextDouble() * 0.6;
        int red = (int) Math.min(255, (c >> 16 & 255) * f), g = (int) Math.min(255, (c >> 8 & 255) * f),
            b = (int) Math.min(255, (c & 255) * f);
        return red << 16 | g << 8 | b;
    }

    /** A burst in the air over the point (higher for a higher flight), with a TNT boom; no rocket. */
    private static void firework(WorldServer w, double x, double y, double z, int[] two, int flight) {
        java.util.Random r = w.rand;
        NBTTagCompound exp = new NBTTagCompound();
        exp.setByte("Type", (byte) (flight == 2 ? 1 : r.nextInt(3) == 0 ? 4 : 0)); // the highest bursts big
        exp.setIntArray("Colors", new int[] { shade(r, two[0]), shade(r, two[1]), shade(r, two[r.nextInt(2)]) });
        exp.setIntArray("FadeColors", new int[] { shade(r, two[r.nextInt(2)]) });
        NBTTagList list = new NBTTagList();
        list.appendTag(exp);
        NBTTagCompound fw = new NBTTagCompound();
        fw.setTag("Explosions", list);
        double by = y + 8 + flight * 8 + r.nextDouble() * 4;
        com.skyth.gtnhnihilo.Net.burst(w, x, by, z, fw);
        w.playSoundEffect(x, by, z, "random.explode", 4.0F, 0.6F + r.nextFloat() * 0.4F);
    }

    private void changed() {
        markDirty();
        if (worldObj != null) worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    // ---- saving and client sync ----

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        if (catalysts != null) nbt.setTag("catalysts", catalysts.writeToNBT(new NBTTagCompound()));
        if (token != null) nbt.setTag("token", token.writeToNBT(new NBTTagCompound()));
        // a ritual cut short by a save gives back what it had spent
        if (busy() && finale < 0 && spent > 0 && used != null) {
            ItemStack back = used.copy();
            back.stackSize = spent;
            nbt.setTag("refund", back.writeToNBT(new NBTTagCompound()));
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        catalysts = nbt.hasKey("catalysts") ? ItemStack.loadItemStackFromNBT(nbt.getCompoundTag("catalysts")) : null;
        token = nbt.hasKey("token") ? ItemStack.loadItemStackFromNBT(nbt.getCompoundTag("token")) : null;
        if (nbt.hasKey("refund") && (worldObj == null || !worldObj.isRemote)) {
            ItemStack back = ItemStack.loadItemStackFromNBT(nbt.getCompoundTag("refund"));
            if (back != null) {
                if (catalysts == null) catalysts = back;
                else catalysts.stackSize += back.stackSize;
            }
        }
        // a ritual cut short by a save doesn't resume: the catalysts and the unused ring stay
        ticks = -1;
        finale = -1;
    }

    // ---- Hologram Projector: see ShrineBuilder ----

    @Override
    public void construct(ItemStack trigger, boolean hintsOnly) {
        if (!busy()) ShrineBuilder.construct(this, trigger, hintsOnly);
    }

    @Override
    public int survivalConstruct(ItemStack trigger, int budget,
        com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment env) {
        if (busy()) return -1;
        return ShrineBuilder.survival(this, trigger, budget, env.getSource(), env.getActor());
    }

    @Override
    public String[] getStructureDescription(ItemStack trigger) {
        return new String[] { net.minecraft.util.StatCollector.translateToLocal("gtnhnihilo.shrine.projector") };
    }

    /** The orbiting catalysts reach past the block. */
    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.AxisAlignedBB getRenderBoundingBox() {
        return net.minecraft.util.AxisAlignedBB
            .getBoundingBox(xCoord - 1, yCoord, zCoord - 1, xCoord + 2, yCoord + 3, zCoord + 2);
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
        if (busy()) nbt.setIntArray("colours", ringColours(BiomeShrine.color(type)));
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, nbt);
    }

    /** The client forgets a ritual whose chunk it unloads, so the sky doesn't stay dark. */
    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (worldObj != null && worldObj.isRemote && clientRitual) {
            clientRitual = false;
            com.skyth.gtnhnihilo.GTNHNihilo.proxy.shrineRitual(this);
        }
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        readFromNBT(pkt.func_148857_g());
        boolean was = clientRitual;
        clientRitual = pkt.func_148857_g()
            .getBoolean("ritual");
        // the projector's ghost blocks go when the ritual starts
        if (clientRitual && !was) com.skyth.gtnhnihilo.client.HintCleaner.clear(worldObj, xCoord, yCoord, zCoord, 9);
        if (pkt.func_148857_g()
            .hasKey("colours"))
            clientColours = pkt.func_148857_g()
                .getIntArray("colours");
        com.skyth.gtnhnihilo.GTNHNihilo.proxy.shrineRitual(this);
    }
}
