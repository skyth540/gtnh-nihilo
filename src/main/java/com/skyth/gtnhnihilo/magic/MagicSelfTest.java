package com.skyth.gtnhnihilo.magic;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.content.ItemMesh;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.content.TileSluice;

/** Headless checks for the magic integration, called from SelfTest. Each mod's part only when that mod is loaded. */
public final class MagicSelfTest {

    @FunctionalInterface
    public interface Check {

        void check(String name, boolean ok, String detail);
    }

    private MagicSelfTest() {}

    public static void run(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        if (!Config.magicIntegration) {
            c.check("magic: module off, nothing registered", true, "");
            return;
        }
        Set<String> lang = langKeys();
        c.check("magic: lang file present", !lang.isEmpty(), lang.size() + " keys");
        if (SkyMagic.thaumcraft) Thaum.run(c, lang);
        if (SkyMagic.botania) Bot.run(c, lang);
        if (SkyMagic.bloodMagic && SkyContent.sluice != null) Blood.run(w, x, y, z, c, lang);
        c.check(
            "magic: mods seen",
            true,
            "Thaumcraft=" + SkyMagic.thaumcraft
                + " Botania="
                + SkyMagic.botania
                + " BloodMagic="
                + SkyMagic.bloodMagic);
    }

    /** Keys in our own lang file (assets/gtnhnihilomagic, kept apart from the shared one). */
    static Set<String> langKeys() {
        Set<String> keys = new HashSet<>();
        try (InputStream in = MagicSelfTest.class.getResourceAsStream("/assets/gtnhnihilomagic/lang/en_US.lang")) {
            if (in == null) return keys;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null;) {
                int eq = line.indexOf('=');
                if (eq > 0 && !line.startsWith("#")) keys.add(line.substring(0, eq));
            }
        } catch (Exception ignored) {}
        return keys;
    }

    private static boolean all(Set<String> lang, List<String> keys, List<String> missing) {
        for (String k : keys) if (!lang.contains(k)) missing.add(k);
        return missing.isEmpty();
    }

    // ---- Thaumcraft ----

    private static final class Thaum {

        static void run(Check c, Set<String> lang) {
            c.check(
                "magic/tc: Thaumonomicon tab",
                thaumcraft.api.research.ResearchCategories.researchCategories.containsKey(ThaumicIntegration.CATEGORY),
                "");
            List<String> research = new ArrayList<>();
            for (String k : new String[] { ThaumicIntegration.VOID, ThaumicIntegration.SOILS, ThaumicIntegration.TAINT,
                ThaumicIntegration.TWILIGHT })
                if (thaumcraft.api.research.ResearchCategories.getResearch(k) != null) research.add(k);
            boolean twilight = ThaumicIntegration.tfSapling(4) != null;
            c.check("magic/tc: research registered", research.size() == (twilight ? 4 : 3), research.toString());
            boolean parents = true;
            for (String k : new String[] { ThaumicIntegration.TC_CRUCIBLE, ThaumicIntegration.TC_THAUMIUM,
                ThaumicIntegration.TC_INFUSION })
                parents &= thaumcraft.api.research.ResearchCategories.getResearch(k) != null;
            c.check("magic/tc: Thaumcraft parent research exists (else ours could never unlock)", parents, "");

            boolean bop = SkyMagic.quicksand(1) != null;
            c.check(
                "magic/tc: crucible recipes (soils + goo + tendril)",
                ThaumicIntegration.CRUCIBLE.size() == (bop ? 5 : 4),
                ThaumicIntegration.CRUCIBLE.keySet()
                    .toString());
            int inBook = 0;
            for (Object r : thaumcraft.api.ThaumcraftApi.getCraftingRecipes())
                if (ThaumicIntegration.CRUCIBLE.containsValue(r) || ThaumicIntegration.INFUSION.containsValue(r))
                    inBook++;
            c.check(
                "magic/tc: recipes are in Thaumcraft's list (NEI, Thaumonomicon)",
                inBook == ThaumicIntegration.CRUCIBLE.size() + ThaumicIntegration.INFUSION.size(),
                inBook + "");

            // behaviour: a crucible holding Praecantatio 4, Perditio 4, Limus 2 turns a slime ball into goo
            thaumcraft.api.crafting.CrucibleRecipe goo = ThaumicIntegration.CRUCIBLE.get("tainted_goo");
            thaumcraft.api.aspects.AspectList pot = new thaumcraft.api.aspects.AspectList()
                .add(thaumcraft.api.aspects.Aspect.MAGIC, 5)
                .add(thaumcraft.api.aspects.Aspect.ENTROPY, 4)
                .add(thaumcraft.api.aspects.Aspect.SLIME, 2);
            c.check(
                "magic/tc: slime ball in a Praecantatio/Perditio/Limus crucible makes tainted goo",
                goo != null && goo.matches(pot, new ItemStack(Items.slime_ball))
                    && !goo.matches(pot, new ItemStack(Items.string))
                    && goo.getRecipeOutput()
                        .isItemEqual(ThaumicIntegration.taintedGoo()),
                "");
            thaumcraft.api.crafting.CrucibleRecipe myc = ThaumicIntegration.CRUCIBLE.get("mycelium");
            c.check(
                "magic/tc: dirt + Herba/Tenebrae/Perditio makes mycelium, not without the aspects",
                myc != null
                    && myc.matches(
                        new thaumcraft.api.aspects.AspectList().add(thaumcraft.api.aspects.Aspect.PLANT, 2)
                            .add(thaumcraft.api.aspects.Aspect.DARKNESS, 2)
                            .add(thaumcraft.api.aspects.Aspect.ENTROPY, 2),
                        new ItemStack(Blocks.dirt))
                    && !myc.matches(
                        new thaumcraft.api.aspects.AspectList().add(thaumcraft.api.aspects.Aspect.PLANT, 2),
                        new ItemStack(Blocks.dirt)),
                "");
            if (twilight) {
                String[] trees = { "tree_of_time", "tree_of_transformation", "miners_tree", "sorting_tree" };
                boolean outs = true;
                for (String k : trees) {
                    thaumcraft.api.crafting.InfusionRecipe r = ThaumicIntegration.INFUSION.get(k);
                    outs &= r != null && r.getRecipeInput()
                        .isItemEqual(ThaumicIntegration.tfSapling(4)) && r.getRecipeOutput() instanceof ItemStack;
                }
                c.check(
                    "magic/tc: Robust Twilight Oak infuses into the 4 magic saplings",
                    outs,
                    ThaumicIntegration.INFUSION.keySet()
                        .toString());
            }
            thaumcraft.api.crafting.InfusionRecipe sr = ThaumicIntegration.INFUSION.get("biome_shrine");
            c.check(
                "magic/tc: Biome Shrine infuses from an Arcane Pedestal",
                com.skyth.gtnhnihilo.living.SkyLiving.shrine == null
                    || sr != null && sr.getRecipeOutput() instanceof ItemStack o
                        && net.minecraft.block.Block.getBlockFromItem(o.getItem())
                            == com.skyth.gtnhnihilo.living.SkyLiving.shrine,
                "");
            boolean tagged = SkyContent.dust == null
                || thaumcraft.api.ThaumcraftApi.exists(net.minecraft.item.Item.getItemFromBlock(SkyContent.dust), 0);
            c.check(
                "magic/tc: GTNH Nihilo items carry aspects",
                tagged && ThaumicIntegration.taggedItems > 0,
                ThaumicIntegration.taggedItems + " items");

            List<String> keys = new ArrayList<>();
            keys.add("tc.research_category." + ThaumicIntegration.CATEGORY);
            List<String> translated = new ArrayList<>(research);
            // (the Node Seed's text is NodeSeedSelfTest's)
            if (thaumcraft.api.research.ResearchCategories.getResearch(ThaumicIntegration.SHRINE) != null)
                translated.add(ThaumicIntegration.SHRINE);
            for (String k : translated) {
                keys.add("tc.research_name." + k);
                keys.add("tc.research_text." + k);
                for (thaumcraft.api.research.ResearchPage pg : thaumcraft.api.research.ResearchCategories.getResearch(k)
                    .getPages()) if (pg.type == thaumcraft.api.research.ResearchPage.PageType.TEXT) keys.add(pg.text);
            }
            List<String> missing = new ArrayList<>();
            c.check("magic/tc: every research text is translated", all(lang, keys, missing), missing.toString());
        }
    }

    // ---- Botania ----

    private static final class Bot {

        static void run(Check c, Set<String> lang) {
            int alchemy = 0;
            for (vazkii.botania.api.recipe.RecipeManaInfusion r : vazkii.botania.api.BotaniaAPI.manaInfusionRecipes)
                if (BotanicIntegration.ALCHEMY.contains(r) && r.isAlchemy()) alchemy++;
            boolean bop = SkyMagic.quicksand(1) != null;
            c.check("magic/botania: mana alchemy recipes", alchemy == (bop ? 3 : 2), alchemy + "");
            boolean dirtToPodzol = false;
            for (vazkii.botania.api.recipe.RecipeManaInfusion r : BotanicIntegration.ALCHEMY)
                if (r.matches(new ItemStack(Blocks.dirt)) && r.getOutput()
                    .isItemEqual(SkyMagic.podzol(1))) dirtToPodzol = true;
            c.check("magic/botania: alchemy turns dirt into podzol", dirtToPodzol, "");
            c.check(
                "magic/botania: Lexica Botania entry",
                BotanicIntegration.entry != null && vazkii.botania.api.BotaniaAPI.getAllEntries()
                    .contains(BotanicIntegration.entry) && BotanicIntegration.entry.pages.size() == 5,
                "");
            List<String> keys = new ArrayList<>();
            keys.add(BotanicIntegration.ENTRY);
            for (int i = 0; i <= 4; i++) keys.add(BotanicIntegration.ENTRY + "." + i);
            List<String> missing = new ArrayList<>();
            c.check("magic/botania: Lexica text translated", all(lang, keys, missing), missing.toString());
        }
    }

    // ---- Blood Magic ----

    private static final class Blood {

        static void run(WorldServer w, int x, int y, int z, Check c, Set<String> lang) {
            c.check(
                "magic/bm: Ritual of the Sifting Tide registered",
                BloodIntegration.registered
                    && WayofTime.alchemicalWizardry.api.rituals.Rituals.ritualMap.containsKey(BloodIntegration.KEY)
                    && WayofTime.alchemicalWizardry.api.rituals.Rituals.getRitualList(BloodIntegration.KEY)
                        .size() == 12,
                "");
            c.check("magic/bm: ritual name translated", lang.contains("ritual." + BloodIntegration.KEY + ".name"), "");

            // behaviour: two wooden sluices washing gravel, one in range of the "master stone" at (x, y, z), one out
            TileSluice in = sluice(w, x + 3, y, z), out = sluice(w, x + SiftingTide.RADIUS + 6, y, z);
            try {
                // a chance draw that always hits: every block in range rolls once, each roll paid
                SiftingTide.chance = new FixedRandom(0f);
                int[] r1 = wash(w, x, y, z, in, out, true);
                c.check(
                    "magic/bm: a hit gives one paid bonus roll per block washed in range, none out of range",
                    r1[0] == 10 && r1[1] == 10 && r1[2] == 10,
                    r1[0] + " washed, " + r1[1] + " bonus rolls, " + r1[2] + " paid");

                // a draw that never hits: no roll and no LP
                in.input = new ItemStack(Blocks.gravel, 10);
                out.input = new ItemStack(Blocks.gravel, 10);
                SiftingTide.chance = new FixedRandom(SiftingTide.ROLL_CHANCE);
                int[] r2 = wash(w, x, y, z, in, out, true);
                c.check(
                    "magic/bm: a miss gives no roll and costs no LP",
                    r2[0] == 10 && r2[1] == 0 && r2[2] == 0,
                    r2[0] + " washed, " + r2[1] + " bonus rolls, " + r2[2] + " paid");

                // seeded: one draw per block, a roll exactly when it is under ROLL_CHANCE
                long seed = 42L;
                java.util.Random replay = new java.util.Random(seed);
                int want = 0;
                for (int k = 0; k < 10; k++) if (replay.nextFloat() < SiftingTide.ROLL_CHANCE) want++;
                in.input = new ItemStack(Blocks.gravel, 10);
                out.input = new ItemStack(Blocks.gravel, 10);
                SiftingTide.chance = new java.util.Random(seed);
                int[] r3 = wash(w, x, y, z, in, out, true);
                c.check(
                    "magic/bm: " + (int) (SiftingTide.ROLL_CHANCE * 100) + "% of the blocks washed get a paid roll",
                    r3[0] == 10 && r3[1] == want && r3[2] == want,
                    r3[0] + " washed, " + r3[1] + " bonus rolls (want " + want + "), " + r3[2] + " paid");

                // no LP, no bonus (the draw always hits, so the network is asked every block)
                in.input = new ItemStack(Blocks.gravel, 3);
                out.input = null;
                SiftingTide.chance = new FixedRandom(0f);
                int[] r4 = wash(w, x, y, z, in, out, false);
                c.check(
                    "magic/bm: an empty soul network gets no bonus",
                    r4[1] == 0 && r4[2] > 0,
                    r4[1] + " rolls, asked " + r4[2] + " times");
            } finally {
                SiftingTide.chance = null;
            }
        }

        /** Runs both sluices through 10 blocks; returns { washed in range, bonus rolls, payer calls }. */
        private static int[] wash(WorldServer w, int x, int y, int z, TileSluice in, TileSluice out, boolean pays) {
            int[] asked = { 0 };
            int start = in.input == null ? 0 : in.input.stackSize, rolls = 0;
            for (int t = 0; t < TileSluice.WOOD_TICKS * 11 + 20; t++) {
                in.updateEntity();
                out.updateEntity();
                if (t % SiftingTide.INTERVAL == 0) rolls += SiftingTide.scan(w, x, y, z, () -> {
                    asked[0]++;
                    return pays;
                });
            }
            int washed = start - (in.input == null ? 0 : in.input.stackSize);
            return new int[] { washed, rolls, asked[0] };
        }

        /** A random whose nextFloat is always the same. */
        private static final class FixedRandom extends java.util.Random {

            private final float value;

            FixedRandom(float value) {
                this.value = value;
            }

            @Override
            public float nextFloat() {
                return value;
            }
        }

        private static TileSluice sluice(WorldServer w, int x, int y, int z) {
            w.setBlock(x, y, z, SkyContent.sluice, 0, 3); // wooden, low end +Z
            w.setBlock(x, y, z + 2, Blocks.chest);
            TileSluice s = (TileSluice) w.getTileEntity(x, y, z);
            s.mesh = new ItemStack(SkyContent.mesh, 1, ItemMesh.STRING);
            s.fill(null, new FluidStack(FluidRegistry.WATER, TileSluice.WOOD_TANK), true);
            s.input = new ItemStack(Blocks.gravel, 10);
            return s;
        }
    }
}
