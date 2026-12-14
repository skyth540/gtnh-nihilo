package com.skyth.gtnhnihilo.magic;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.recipe.Stacks;

import cpw.mods.fml.common.Loader;

/**
 * Magic integration: Thaumcraft, Botania and Blood Magic woven into the void game. Only what GTNH 2.9.2
 * does not already give a void world, each part gated at a GT tier and skipped cleanly when its mod is missing:
 * <ul>
 * <li><b>Thaumcraft</b> ({@link ThaumicIntegration}): a "GTNH Nihilo" Thaumonomicon tab with a void guide, Soils of
 * the Wilds (mycelium, podzol, quicksand), Controlled Corruption (tainted goo and tendrils), Twilight Grafting (the
 * four Twilight Forest magic tree saplings) and aspects on every GTNH Nihilo item.</li>
 * <li><b>Botania</b> ({@link BotanicIntegration}): mana alchemy for the same soils and a Lexica Botania entry on
 * botany in the void.</li>
 * <li><b>Blood Magic</b> ({@link BloodIntegration}): the Ritual of the Sifting Tide, which pays LP for a second roll
 * of every sluice around it.</li>
 * </ul>
 * Witchery has no part of its own: its void gaps are the Book of Biomes soils (covered above) and soul sand (the Stone
 * Barrel, lava + sand), and the Coven Witch (Genesis Chamber).
 */
public final class SkyMagic {

    public static boolean thaumcraft, botania, bloodMagic;

    private SkyMagic() {}

    /** postInit, after every mod registered its items and research. */
    public static void postInit() {
        thaumcraft = Loader.isModLoaded("Thaumcraft");
        botania = Loader.isModLoaded("Botania");
        bloodMagic = Loader.isModLoaded("AWWayofTime");
        if (thaumcraft) run("Thaumcraft", ThaumicIntegration::init);
        if (botania) run("Botania", BotanicIntegration::init);
        // the ritual works on sluices, so it needs the sieving module
        if (bloodMagic && Config.sieving && SkyContent.sluice != null) run("Blood Magic", BloodIntegration::init);
    }

    /** A broken optional integration must never take the whole mod down. */
    private static void run(String mod, Runnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            GTNHNihilo.LOG.error("Magic integration for {} failed, skipped", mod, t);
        }
    }

    // ---- Shared stacks: the Witchery Book of Biomes soils the void never generates ----

    /** Podzol: vanilla dirt meta 2 (mega taiga only). */
    public static ItemStack podzol(int n) {
        return new ItemStack(Blocks.dirt, n, 2);
    }

    public static ItemStack mycelium(int n) {
        return new ItemStack(Blocks.mycelium, n);
    }

    /** Biomes O' Plenty quicksand (mud meta 1), or null without BoP. */
    public static ItemStack quicksand(int n) {
        return Stacks.resolve("BiomesOPlenty:mud@1", n);
    }

    /** Biomes O' Plenty mud (the Wooden Barrel makes it from dirt + water), or null without BoP. */
    public static ItemStack mud(int n) {
        return Stacks.resolve("BiomesOPlenty:mud@0", n);
    }
}
