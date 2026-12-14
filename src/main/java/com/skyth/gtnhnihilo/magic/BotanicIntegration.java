package com.skyth.gtnhnihilo.magic;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

import com.skyth.gtnhnihilo.GTNHNihilo;

import vazkii.botania.api.BotaniaAPI;
import vazkii.botania.api.lexicon.LexiconEntry;
import vazkii.botania.api.recipe.RecipeManaInfusion;

/**
 * Botania part of the magic integration.
 * <ul>
 * <li><b>Mana alchemy</b> (Alchemy Catalyst on a mana pool): dirt to podzol to mycelium, mud to quicksand. The second
 * route to the Book of Biomes soils (the first is the Thaumcraft Crucible), cycling blocks the way Botania's own
 * alchemy cycles flowers and logs.</li>
 * <li><b>Lexica Botania entry "Botany in the Void"</b>: what in Botania is the void world's answer to which missing
 * thing (Orechid: infused stones, amber and cinnabar from stone; Loonium: dungeon loot; Hiveacynth: bees; Gaia: a
 * solid floor), plus the alchemy pages.</li>
 * </ul>
 * Not added because GTNH already has it: the Orechid already places Thaumcraft's infused stones, amber and cinnabar
 * (its GTNH ore list, GT ore blocks filtered out), Mana Conjuration already duplicates netherrack, soul sand, gravel,
 * glowstone and quartz, and the Pure Daisy already makes packed ice and obsidian.
 */
public final class BotanicIntegration {

    public static final String ENTRY = "gtnhnihilo.lexicon.voidBotany";
    public static final List<RecipeManaInfusion> ALCHEMY = new ArrayList<>();
    public static LexiconEntry entry;

    private BotanicIntegration() {}

    static void init() {
        ALCHEMY.clear();
        alchemy(SkyMagic.podzol(1), new ItemStack(Blocks.dirt), 200);
        alchemy(SkyMagic.mycelium(1), SkyMagic.podzol(1), 200);
        ItemStack mud = SkyMagic.mud(1), quicksand = SkyMagic.quicksand(1);
        if (mud != null && quicksand != null) alchemy(quicksand, mud, 200);

        entry = new LexiconEntry(ENTRY, BotaniaAPI.categoryMisc);
        entry.setKnowledgeType(BotaniaAPI.basicKnowledge);
        entry.setIcon(SkyMagic.mycelium(1));
        entry.setLexiconPages(
            BotaniaAPI.internalHandler.textPage(ENTRY + ".0"),
            BotaniaAPI.internalHandler.textPage(ENTRY + ".1"),
            BotaniaAPI.internalHandler.textPage(ENTRY + ".2"),
            BotaniaAPI.internalHandler.textPage(ENTRY + ".3"),
            BotaniaAPI.internalHandler.manaInfusionRecipesPage(ENTRY + ".4", ALCHEMY));
        BotaniaAPI.addEntry(entry, BotaniaAPI.categoryMisc);
        GTNHNihilo.LOG.info("Botania: {} mana alchemy recipes, Lexica entry \"Botany in the Void\"", ALCHEMY.size());
    }

    private static void alchemy(ItemStack out, ItemStack in, int mana) {
        RecipeManaInfusion r = BotaniaAPI.registerManaAlchemyRecipe(out, in, mana);
        ALCHEMY.add(r);
    }
}
