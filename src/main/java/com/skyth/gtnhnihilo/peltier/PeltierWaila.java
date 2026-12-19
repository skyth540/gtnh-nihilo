package com.skyth.gtnhnihilo.peltier;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import gregtech.api.enums.GTValues;

/** The "Currently generates" line on a Dimensional Peltier Generator's WAILA, as on GT's own generators. */
final class PeltierWaila {

    private static final String KEY = "peltierEUt";

    private PeltierWaila() {}

    /** For a machine that always sends at one voltage. */
    static void put(NBTTagCompound tag, long eut, int tier) {
        tag.setLong(KEY, eut);
        tag.setInteger(KEY + "Tier", tier);
    }

    /** The highest tier {@code eut} makes at least 1 amp of (ULV below that). */
    static int outTier(long eut) {
        int t = 0;
        while (t + 1 < GTValues.V.length && GTValues.V[t + 1] <= eut) t++;
        return t;
    }

    static void line(List<String> tip, NBTTagCompound tag) {
        if (tag == null || !tag.hasKey(KEY)) return;
        long eut = tag.getLong(KEY);
        int tier = tag.hasKey(KEY + "Tier") ? tag.getInteger(KEY + "Tier") : outTier(eut);
        double amps = Math.floor(eut * 10.0 / GTValues.V[tier]) / 10; // rounded down
        String a = amps == Math.floor(amps) ? String.valueOf((long) amps) : String.format("%.1f", amps);
        tip.add(
            StatCollector.translateToLocalFormatted(
                "gtnhnihilo.peltier.waila.generates",
                EnumChatFormatting.GREEN + String.format("%,d", eut) + EnumChatFormatting.RESET,
                a + "A " + GTValues.TIER_COLORS[tier] + GTValues.VN[tier] + EnumChatFormatting.RESET));
    }
}
