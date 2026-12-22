package com.skyth.gtnhnihilo.peltier;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import gregtech.api.enums.GTValues;

/**
 * The "Currently generates" line on a Dimensional Peltier Generator's WAILA, and amounts of power as amps of a tier.
 */
public final class PeltierWaila {

    private static final String KEY = "peltierEUt";

    private PeltierWaila() {}

    static void put(NBTTagCompound tag, long eut, int tier) {
        tag.setLong(KEY, eut);
        tag.setInteger(KEY + "Tier", tier);
    }

    /** The highest tier {@code eut} makes at least 1 amp of (ULV below that). */
    public static int outTier(long eut) {
        int t = 0;
        while (t + 1 < GTValues.V.length && GTValues.V[t + 1] <= eut) t++;
        return t;
    }

    /** "1.5A" of a tier, rounded down so it never says more than it makes. */
    public static String amps(long eut, int tier) {
        double amps = Math.floor(eut * 10.0 / GTValues.V[tier]) / 10;
        return (amps == Math.floor(amps) ? String.valueOf((long) amps) : String.format("%.1f", amps)) + "A ";
    }

    static void line(List<String> tip, NBTTagCompound tag) {
        if (tag == null || !tag.hasKey(KEY)) return;
        long eut = tag.getLong(KEY);
        int tier = tag.getInteger(KEY + "Tier");
        tip.add(
            StatCollector.translateToLocalFormatted(
                "gtnhnihilo.peltier.waila.generates",
                EnumChatFormatting.GREEN + String.format("%,d", eut) + EnumChatFormatting.RESET,
                amps(eut, tier) + GTValues.TIER_COLORS[tier] + GTValues.VN[tier] + EnumChatFormatting.RESET));
    }
}
