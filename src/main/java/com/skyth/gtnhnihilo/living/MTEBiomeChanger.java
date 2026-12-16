package com.skyth.gtnhnihilo.living;

import java.lang.reflect.Method;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.Chunk;

import com.skyth.gtnhnihilo.GTNHNihilo;

import gregtech.api.enums.SoundResource;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTEBasicMachineWithRecipe;
import gregtech.api.recipe.RecipeMap;

/**
 * Biome Changer (MV): a GT basic machine that eats 8 Biome Catalysts per run and rewrites the biome of
 * the chunk column it stands in. The void Overworld is plains everywhere, so this stands in for "walk to a jungle";
 * GTNH's own biome tools (Witchery brew, Arcane Terrestrial Reformer, Gaia's Transformation, Personal Dimensions) start
 * at MV too, so this comes no earlier than they do.
 * <p>
 * Overworld only: other dimensions keep their own biome maps (the void keeps them), and Twilight Forest biomes are
 * progression locks that must not be painted over. A catalyst is not used when the whole chunk already has its biome.
 * <p>
 * The biome is written through Thaumcraft's {@code Utils.setBiomeAt}: EndlessIDs (in the pack) patches exactly that
 * method for its wider biome storage, and it syncs the change to nearby clients.
 */
public class MTEBiomeChanger extends MTEBasicMachineWithRecipe {

    private int pendingBiome = -1;

    public MTEBiomeChanger(int id, String name, String nameRegional, int tier, RecipeMap<?> map) {
        super(
            id,
            name,
            nameRegional,
            tier,
            new String[] { "Rewrites the biome of the chunk it stands in",
                BiomeShrine.CATALYSTS[0] + " Biome Catalysts per chunk, Overworld only" },
            map,
            1,
            1,
            false,
            false,
            SoundResource.GTCEU_LOOP_HUM,
            SpecialEffects.NONE,
            "FERMENTER");
    }

    private MTEBiomeChanger(MTEBiomeChanger proto, ITexture[][][] textures) {
        super(
            proto.mName,
            proto.mTier,
            proto.mDescriptionArray,
            proto.mRecipes,
            1,
            1,
            false,
            false,
            0,
            proto.mAmperage,
            textures,
            proto.mSoundResource,
            proto.mSpecialEffect);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity te) {
        MTEBiomeChanger m = new MTEBiomeChanger(this, mTextures);
        m.setProgressBarTexture(progressBarTexture);
        return m;
    }

    @Override
    public int checkRecipe(boolean skipOC) {
        if (SkyLiving.shrine != null) return DID_NOT_FIND_RECIPE; // retired: the Biome Shrine does this now
        IGregTechTileEntity te = getBaseMetaTileEntity();
        BiomeGenBase target = ItemBiomeCatalyst.biome(getInputAt(0));
        if (target == null) return DID_NOT_FIND_RECIPE;
        World w = te.getWorld();
        if (w.provider.dimensionId != 0) return FOUND_RECIPE_BUT_DID_NOT_MEET_REQUIREMENTS;
        int cx = te.getXCoord() >> 4, cz = te.getZCoord() >> 4;
        if (chunkIs(w, cx, cz, target)) return FOUND_RECIPE_BUT_DID_NOT_MEET_REQUIREMENTS;
        int r = super.checkRecipe(skipOC);
        if (r == FOUND_AND_SUCCESSFULLY_USED_RECIPE) pendingBiome = target.biomeID;
        return r;
    }

    @Override
    public void endProcess() {
        super.endProcess();
        IGregTechTileEntity te = getBaseMetaTileEntity();
        if (pendingBiome < 0 || te == null || te.getWorld() == null) return;
        BiomeGenBase[] all = BiomeGenBase.getBiomeGenArray();
        BiomeGenBase b = pendingBiome < all.length ? all[pendingBiome] : null;
        pendingBiome = -1;
        if (b == null) return;
        ShrineDecay.record(te.getWorld(), te.getXCoord() >> 4, te.getZCoord() >> 4, b);
        setChunkBiome(te.getWorld(), te.getXCoord() >> 4, te.getZCoord() >> 4, b);
        playBiomeSound(te.getWorld(), te.getXCoord() + 0.5, te.getYCoord() + 0.5, te.getZCoord() + 0.5);
    }

    /** The end of the Ender Dragon's death, once per change (not per chunk). */
    public static void playBiomeSound(World w, double x, double y, double z) {
        w.playSoundEffect(x, y, z, "gtnhnihilo:biome_change", 4.0F, 1.0F);
    }

    @Override
    public void saveNBTData(NBTTagCompound nbt) {
        super.saveNBTData(nbt);
        nbt.setInteger("skyPendingBiome", pendingBiome);
    }

    @Override
    public void loadNBTData(NBTTagCompound nbt) {
        super.loadNBTData(nbt);
        pendingBiome = nbt.hasKey("skyPendingBiome") ? nbt.getInteger("skyPendingBiome") : -1;
    }

    @Override
    public boolean allowPutStack(IGregTechTileEntity te, int index, net.minecraftforge.common.util.ForgeDirection side,
        ItemStack stack) {
        return ItemBiomeCatalyst.biome(stack) != null && super.allowPutStack(te, index, side, stack);
    }

    // ---- biome writing ----

    public static boolean chunkIs(World w, int cx, int cz, BiomeGenBase b) {
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++) if (w.getBiomeGenForCoords((cx << 4) + x, (cz << 4) + z) != b) return false;
        return true;
    }

    public static void setChunkBiome(World w, int cx, int cz, BiomeGenBase b) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) setBiome(w, (cx << 4) + x, (cz << 4) + z, b);
        Chunk c = w.getChunkFromChunkCoords(cx, cz);
        c.setChunkModified();
        // clients redraw only chunks where a block changes, so tell them directly: they set the biome and redraw
        if (w instanceof net.minecraft.world.WorldServer ws) com.skyth.gtnhnihilo.Net.biome(ws, cx, cz, b.biomeID);
    }

    /**
     * Sets only the columns that have biome {@code from} to {@code to}, then resends the chunk to the players who see
     * it (the biome packet covers whole chunks only).
     */
    public static void setColumns(World w, int cx, int cz, BiomeGenBase from, BiomeGenBase to) {
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int bx = (cx << 4) + x, bz = (cz << 4) + z;
            if (w.getBiomeGenForCoords(bx, bz) == from) setBiome(w, bx, bz, to);
        }
        Chunk c = w.getChunkFromChunkCoords(cx, cz);
        c.setChunkModified();
        if (w instanceof net.minecraft.world.WorldServer ws) for (Object o : ws.playerEntities)
            if (o instanceof net.minecraft.entity.player.EntityPlayerMP p && ws.getPlayerManager()
                .isPlayerWatchingChunk(p, cx, cz))
                p.playerNetServerHandler
                    .sendPacket(new net.minecraft.network.play.server.S21PacketChunkData(c, true, 65535));
    }

    /** Client side: writes the chunk's biome and redraws it at once. */
    public static void setChunkBiomeClient(World w, int cx, int cz, int biomeId) {
        BiomeGenBase b = BiomeGenBase.getBiome(biomeId);
        if (b == null || !w.getChunkProvider()
            .chunkExists(cx, cz)) return;
        String how = writeChunkBiome(w.getChunkFromChunkCoords(cx, cz), b);
        // Angelica keeps copies of chunk sections and their biomes for a few seconds and rebuilds the colours (with
        // blending) only when told the biomes changed, which it hears from vanilla's byte array, not EndlessIDs'
        String angelica = angelicaBiomesChanged(cx, cz);
        // vanilla renderer (and a backup): one block past each side too, since grass colour blends across chunk edges
        w.markBlockRangeForRenderUpdate((cx << 4) - 1, 0, (cz << 4) - 1, (cx << 4) + 16, 255, (cz << 4) + 16);
        GTNHNihilo.LOG.info(
            "Biome redraw for chunk {},{}: {}, corners now {} and {}, Angelica {}",
            cx,
            cz,
            how,
            w.getBiomeGenForCoords(cx << 4, cz << 4).biomeName,
            w.getBiomeGenForCoords((cx << 4) + 15, (cz << 4) + 15).biomeName,
            angelica);
    }

    /** Writes the whole chunk's biome: EndlessIDs' short array when it is there, else vanilla's byte array. */
    private static String writeChunkBiome(Chunk c, BiomeGenBase b) {
        try {
            Method get = c.getClass()
                .getMethod("getBiomeShortArray");
            short[] a = (short[]) get.invoke(c);
            if (a != null) {
                java.util.Arrays.fill(a, (short) b.biomeID);
                c.setChunkModified();
                return "EndlessIDs array";
            }
        } catch (NoSuchMethodException e) {
            // no EndlessIDs
        } catch (Throwable e) {
            GTNHNihilo.LOG.warn("EndlessIDs biome write failed", e);
        }
        byte[] a = c.getBiomeArray();
        java.util.Arrays.fill(a, (byte) (b.biomeID & 255));
        c.setBiomeArray(a);
        return "vanilla array";
    }

    /** Tells Angelica's render manager that the chunk's biomes changed (it rebuilds it and its neighbours). */
    private static String angelicaBiomesChanged(int cx, int cz) {
        Object renderer;
        try {
            renderer = Class.forName("com.gtnewhorizons.angelica.rendering.celeritas.CeleritasWorldRenderer")
                .getMethod("getInstanceOrNull")
                .invoke(null);
        } catch (ClassNotFoundException e) {
            return "not installed";
        } catch (Throwable e) {
            return "not reached: " + e;
        }
        if (renderer == null) return "renderer not running";
        try {
            if (!(Boolean) renderer.getClass()
                .getMethod("isActive")
                .invoke(renderer)) return "renderer not active";
            Object manager = renderer.getClass()
                .getMethod("getRenderSectionManager")
                .invoke(renderer);
            manager.getClass()
                .getMethod("onBiomesChanged", int.class, int.class)
                .invoke(manager, cx, cz);
            return "rebuilding";
        } catch (Throwable e) {
            return "failed: " + (e.getCause() != null ? e.getCause() : e);
        }
    }

    private static Method tcSetBiome;
    private static boolean tcLooked;

    private static void setBiome(World w, int x, int z, BiomeGenBase b) {
        if (!tcLooked) {
            tcLooked = true;
            try {
                tcSetBiome = Class.forName("thaumcraft.common.lib.utils.Utils")
                    .getMethod("setBiomeAt", World.class, int.class, int.class, BiomeGenBase.class);
            } catch (Throwable t) {
                GTNHNihilo.LOG.warn("Thaumcraft Utils.setBiomeAt not found, writing biomes directly");
            }
        }
        if (tcSetBiome != null) {
            try {
                tcSetBiome.invoke(null, w, x, z, b);
                return;
            } catch (Throwable t) {
                GTNHNihilo.LOG.warn("Thaumcraft Utils.setBiomeAt failed", t);
                tcSetBiome = null;
            }
        }
        // Without EndlessIDs (dev environment) the vanilla byte array is the real storage.
        Chunk c = w.getChunkFromBlockCoords(x, z);
        byte[] a = c.getBiomeArray();
        a[(z & 15) << 4 | (x & 15)] = (byte) (b.biomeID & 255);
        c.setBiomeArray(a);
    }
}
