package com.skyth.gtnhnihilo.client;

import net.minecraft.client.Minecraft;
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

    public static final ResourceLocation LOOP = new ResourceLocation("gtnhnihilo", "peltier_loop");

    /** A new loop for this machine (fades by itself when the machine goes inactive). */
    public static GTSoundLoop loop(IGregTechTileEntity base) {
        return new GTSoundLoop(LOOP, base, false, true);
    }

    /**
     * For a machine that plays the loop itself (the generators), on a client tick or when its active state arrives:
     * starts the loop while the machine runs, and starts a fresh one if the last one ended (started before the sound
     * system was ready, or stopped while the player was away). Once the machine stops the loop fades on its own.
     * Returns the loop to keep.
     */
    public static Object update(IGregTechTileEntity base, Object current) {
        GTSoundLoop l = (GTSoundLoop) current;
        net.minecraft.client.audio.SoundHandler h = Minecraft.getMinecraft()
            .getSoundHandler();
        // a loop that ended, or never got going, is dropped so a new one can start (checked once a second)
        if (l != null && (l.isDonePlaying() || base.getTimer() % 20 == 0 && !h.isSoundPlaying(l))) l = null;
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
