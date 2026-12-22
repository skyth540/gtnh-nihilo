package com.skyth.gtnhnihilo.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.util.ResourceLocation;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.client.GTSoundLoop;

/**
 * The Peltier machines' running sound: a furnace roar on the hot side, chilled air and a compressor on the cold side
 * (tools/peltier_sound.py). It plays while the machine is active and fades out once it stops.
 */
@SideOnly(Side.CLIENT)
public final class PeltierSound {

    private static final ResourceLocation LOOP = new ResourceLocation("gtnhnihilo", "peltier_loop");

    /** A new loop for this machine (fades by itself when the machine goes inactive). */
    public static GTSoundLoop loop(IGregTechTileEntity base) {
        return new GTSoundLoop(LOOP, base, false, true);
    }

    /**
     * For a machine that plays the loop itself (the generators), on a client tick or when its active state arrives:
     * starts the loop while the machine runs, and a fresh one if the last one ended (started before the sound system
     * was ready, or pushed out by other sounds). Returns the loop to keep.
     */
    public static Object update(IGregTechTileEntity base, Object current) {
        GTSoundLoop l = (GTSoundLoop) current;
        SoundHandler h = Minecraft.getMinecraft()
            .getSoundHandler();
        if (l != null && (l.isDonePlaying() || base.getTimer() % 20 == 0 && !h.isSoundPlaying(l))) {
            l.stop(); // it may only be slow to start: never leave two running
            l = null;
        }
        if (!base.isActive() || base.isMuffled()) {
            if (l != null) l.setFadeMe(true);
            return null;
        }
        if (l == null) {
            l = loop(base);
            h.playSound(l);
        }
        return l;
    }

    private PeltierSound() {}
}
