package com.skyth.gtnhnihilo.client;

import java.util.Collections;
import java.util.Random;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.client.event.EntityViewRenderEvent;

import com.skyth.gtnhnihilo.living.TileBiomeShrine;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * While a Biome Shrine ritual runs near the player, daylight fades out (sun, sky, clouds and fog; see
 * MixinWorld_RitualSky) and lightning in the ring's colours strikes all around at the edge of the render distance.
 */
public final class RitualSky {

    /** 0 = normal daylight, 1 = fully dimmed. Read by the World mixin. */
    public static float dark;
    /** How much of the daylight goes at full dark. */
    public static final float DIM = 0.85F;

    private static final Set<TileBiomeShrine> SHRINES = Collections.newSetFromMap(new WeakHashMap<>());

    private RitualSky() {}

    /** The horizon fog darkens with the sky. */
    public static final class Fog {

        @SubscribeEvent
        public void fog(EntityViewRenderEvent.FogColors e) {
            if (dark <= 0) return;
            float k = 1F - DIM * dark;
            e.red *= k;
            e.green *= k;
            e.blue *= k;
        }
    }

    public static void track(TileBiomeShrine t) {
        if (t.clientRitual) SHRINES.add(t);
        else SHRINES.remove(t);
    }

    public static void tick() {
        Minecraft mc = Minecraft.getMinecraft();
        World w = mc.theWorld;
        EntityPlayer p = mc.thePlayer;
        TileBiomeShrine near = null;
        if (w != null && p != null) for (TileBiomeShrine t : SHRINES) if (!t.isInvalid() && t.clientRitual
            && t.getWorldObj() == w
            && p.getDistanceSq(t.xCoord, t.yCoord, t.zCoord) < 256 * 256) near = t;
        dark = near != null ? Math.min(1F, dark + 0.04F) : Math.max(0F, dark - 0.02F);
        if (near == null || mc.isGamePaused()) return;
        Random r = w.rand;
        if (dark < 0.5F || r.nextFloat() > 0.3F) return;
        // a strike somewhere on the edge of what the player can see
        double a = r.nextDouble() * Math.PI * 2;
        double d = Math.max(48, mc.gameSettings.renderDistanceChunks * 16 - 12 - r.nextDouble() * 10);
        int x = (int) Math.floor(p.posX + Math.cos(a) * d), z = (int) Math.floor(p.posZ + Math.sin(a) * d);
        int y = w.blockExists(x, 0, z) ? w.getPrecipitationHeight(x, z) : 0;
        if (y <= 0) y = (int) p.posY - 8; // void or not loaded: about the player's level
        int c = near.clientColours[r.nextInt(near.clientColours.length)];
        ColouredBolt b = new ColouredBolt(w, x + 0.5, y, z + 0.5, c);
        b.flash = r.nextInt(5) == 0;
        w.addWeatherEffect(b);
        if (r.nextInt(3) == 0)
            w.playSound(x, y, z, "ambient.weather.thunder", 10000F, 0.7F + r.nextFloat() * 0.3F, false);
    }
}
