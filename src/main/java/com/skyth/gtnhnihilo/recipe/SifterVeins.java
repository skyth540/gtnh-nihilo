package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.content.BlockCrushed;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.voidmine.VoidTables;
import com.skyth.gtnhnihilo.world.PlanetStones;

import gregtech.api.enums.GTValues;
import gregtech.api.interfaces.IOreMaterial;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.common.WorldgenGTOreLayer;

/**
 * From LV the ores come from GT's Sifter, like mining a vein: a dimension's gravel (Overworld gravel and sand, crushed
 * netherrack, crushed end stone, Twilight Gravel, each planet's crushed stone) and a programmed circuit for the vein.
 * One recipe per GT vein of that dimension. A vein keeps its circuit in every stone it is in (copper is the same
 * circuit in Overworld stone and in netherrack); new veins take the lowest circuit no other vein has yet. No fluid;
 * the stone's own dust comes back as well, the way mining brings up stone.
 * <ul>
 * <li>Yield: the same ores per block the sluice's pool gave for the whole dimension, all from the one vein, split the
 * way GT fills a vein (primary, secondary and in-between 2/7 each, sporadic 1/7).</li>
 * <li>Voltage: the vein's hardest ore (pickaxe level 3 or less LV, 4 MV, 5 HV, 6 EV, 7 and up IV), and at least the
 * voltage the place is reached at (the End HV, a planet its arrival voltage).</li>
 * <li>The things that aren't GT veins get circuits after the veins: Tinkers' cobalt and ardite and the firestone in the
 * Nether, Hardcore Ender Expansion's drops in the End, the Moon's meteoric iron and Mars' slimeling eggs, Sky Stone
 * Dust from the Dust block.</li>
 * <li>GT's own gravel to flint recipe moves to circuit 24.</li>
 * </ul>
 */
public final class SifterVeins {

    /** 5 s a block at its voltage. */
    public static final int TICKS = 100;
    public static final int FLINT_CIRCUIT = 24;
    /** Byproduct: one dust of the stone per block. */
    private static final int DUST_CHANCE = 10000;

    /** One row of the circuit table: input, circuit, what it is (self-test and docs). */
    public static final class Row {

        public final String medium;
        public final int circuit;
        public final String what;
        /** GT's vein name ("ore.mix.copper"), or null for a non-vein circuit. */
        public final String vein;
        public final int tier;
        public final GTRecipe recipe;

        Row(String medium, int circuit, String what, String vein, int tier, GTRecipe recipe) {
            this.medium = medium;
            this.circuit = circuit;
            this.what = what;
            this.vein = vein;
            this.tier = tier;
            this.recipe = recipe;
        }
    }

    public static final List<Row> ROWS = new ArrayList<>();

    /** The lines NEI's ore vein page adds under a vein: where it sifts out, at which circuit (client). */
    public static List<String> lines(String vein) {
        List<String> l = new ArrayList<>();
        if (vein == null) return l;
        for (Row r : ROWS) if (vein.equals(r.vein))
            l.add("Sifter (" + GTValues.VN[r.tier] + "), circuit " + r.circuit + ": " + r.medium);
        return l;
    }

    private SifterVeins() {}

    /** loadComplete: GT's worldgen lists exist by then. */
    public static void init() {
        ROWS.clear();
        VEIN_CIRCUIT.clear();
        moveGravelFlint();
        showCircuitSlot();
        ItemStack stoneDust = res(first("ore:dustImpureStone", "ore:dustStone"));
        int ow = medium(
            "Overworld gravel",
            new ItemStack(Blocks.gravel),
            new String[] { "Overworld" },
            v -> !WorldgenPools.sandVein(v),
            SieveRegistry.OW_PER_BLOCK,
            1,
            stoneDust);
        medium(
            "Overworld sand",
            new ItemStack(Blocks.sand),
            new String[] { "Overworld" },
            WorldgenPools::sandVein,
            SieveRegistry.SAND_PER_BLOCK,
            1,
            res(first("ore:dustQuartzSand", "ore:dustSand")));
        ItemStack netherrack = crushed(BlockCrushed.NETHERRACK);
        if (netherrack != null) {
            int n = medium(
                "Crushed Netherrack",
                netherrack,
                new String[] { "Nether" },
                v -> true,
                SieveRegistry.NETHER_ORES_PER_DUST * BlockCrushed.DUST_PER_BLOCK,
                1,
                res(first("ore:dustImpureNetherrack", "ore:dustNetherrack")));
            extra(
                "Crushed Netherrack",
                netherrack,
                free(1),
                "Cobalt, ardite and firestone",
                2,
                Stacks.resolve("ore:dustNetherrack", 1),
                new Object[] { "ore:rawOreCobalt", 0.04f },
                new Object[] { "ore:rawOreArdite", 0.04f },
                new Object[] { "ore:rawOreFirestone", 0.02f });
        }
        ItemStack end = crushed(BlockCrushed.END_STONE);
        if (end != null) {
            int n = medium(
                "Crushed End Stone",
                end,
                new String[] { "The End", "EndAsteroid" },
                v -> true,
                SieveRegistry.END_ORES_PER_DUST * BlockCrushed.DUST_PER_BLOCK,
                3,
                Stacks.resolve("ore:dustEndstone", 1));
            ItemStack endDust = Stacks.resolve("ore:dustEndstone", 1);
            // Hardcore Ender Expansion's End drops (the void End has no islands to find them on)
            extra(
                "Crushed End Stone",
                end,
                free(1),
                "Hardcore Ender Expansion: end powder, stardust, igneous rock, instability orbs",
                3,
                endDust,
                new Object[] { "HardcoreEnderExpansion:end_powder", 0.40f },
                new Object[] { "HardcoreEnderExpansion:stardust", 0.12f },
                new Object[] { "HardcoreEnderExpansion:igneous_rock", 0.08f },
                new Object[] { "HardcoreEnderExpansion:instability_orb", 0.04f });
            extra(
                "Crushed End Stone",
                end,
                free(2),
                "Hardcore Ender Expansion: endium, ectoplasm, arcane shards, death flowers",
                4,
                endDust,
                new Object[] { "HardcoreEnderExpansion:endium_ore", 0.02f },
                new Object[] { "HardcoreEnderExpansion:endoplasm", 0.016f },
                new Object[] { "HardcoreEnderExpansion:arcane_shard", 0.012f },
                new Object[] { "HardcoreEnderExpansion:death_flower", 0.008f });
        }
        if (SkyContent.twilightGravel != null) medium(
            "Twilight Gravel",
            new ItemStack(SkyContent.twilightGravel),
            new String[] { "Twilight Forest" },
            v -> true,
            TwilightPool.ORES_PER_BLOCK,
            1,
            stoneDust);
        planets();
        if (SkyContent.dust != null) extra(
            "Dust",
            new ItemStack(SkyContent.dust),
            1,
            "Sky Stone Dust",
            1,
            null,
            new Object[] { "appliedenergistics2:item.ItemMultiMaterial@45", 0.08f });
        GTNHNihilo.LOG.info("Sifter: {} vein recipes ({} for Overworld gravel)", ROWS.size(), ow);
    }

    /** Every planet's crushed stone: its veins (Anubis and Maahes share a stone, so their veins together). */
    private static void planets() {
        Map<BlockCrushed.Entry, List<PlanetStones.Body>> byStone = new LinkedHashMap<>();
        for (PlanetStones.Body b : PlanetStones.BODIES) {
            BlockCrushed.Entry e = BlockCrushed.forStone(b.stack(1));
            if (e != null && e.meta != BlockCrushed.NETHERRACK && e.meta != BlockCrushed.END_STONE)
                byStone.computeIfAbsent(e, k -> new ArrayList<>())
                    .add(b);
        }
        for (Map.Entry<BlockCrushed.Entry, List<PlanetStones.Body>> me : byStone.entrySet()) {
            BlockCrushed.Entry e = me.getKey();
            List<PlanetStones.Body> bodies = me.getValue();
            String[] dims = new String[bodies.size()];
            int minTier = 1;
            for (int i = 0; i < dims.length; i++) {
                dims[i] = bodies.get(i).dimName;
                minTier = Math.max(minTier, VoidTables.arrivalVoltage(bodies.get(i).tier));
            }
            ItemStack in = e.stack(1);
            String name = in.getDisplayName();
            int n = medium(
                name,
                in,
                dims,
                v -> true,
                SieveRegistry.PLANET_ORES_PER_DUST * BlockCrushed.DUST_PER_BLOCK,
                minTier,
                e.dustStack(1));
            // what the body gave from its surface and sky, which a void body loses
            if ("moon".equals(e.body)) extra(
                name,
                in,
                free(1),
                "Meteoric iron (meteors fall into the void)",
                minTier,
                e.dustStack(1),
                new Object[] { first("ore:rawOreMeteoricIron", "GalacticraftCore:item.meteoricIronRaw"), 0.10f });
            else if ("mars".equals(e.body)) extra(
                name,
                in,
                free(1),
                "Slimeling eggs (they sat in Mars' caves)",
                minTier,
                e.dustStack(1),
                new Object[] { first("GalacticraftMars:tile.slimelingEgg@0", "GalacticraftMars:slimelingEgg@0"),
                    0.004f },
                new Object[] { first("GalacticraftMars:tile.slimelingEgg@1", "GalacticraftMars:slimelingEgg@1"),
                    0.004f },
                new Object[] { first("GalacticraftMars:tile.slimelingEgg@2", "GalacticraftMars:slimelingEgg@2"),
                    0.004f });
        }
    }

    /** One recipe per vein GT generates in any of the dimensions; returns how many. */
    private static int medium(String name, ItemStack in, String[] dims, Predicate<WorldgenGTOreLayer> filter,
        float perBlock, int minTier, ItemStack dust) {
        List<WorldgenGTOreLayer> veins = new ArrayList<>();
        for (WorldgenGTOreLayer v : WorldgenGTOreLayer.sList) {
            if (!filter.test(v)) continue;
            for (String d : dims) if (WorldgenPools.inDim(v, d)) {
                veins.add(v);
                break;
            }
        }
        veins.sort((a, b) -> a.mWorldGenName.compareTo(b.mWorldGenName));
        java.util.Map<WorldgenGTOreLayer, Integer> circuits = circuits(veins);
        LAST_USED.clear();
        LAST_USED.addAll(circuits.values());
        int max = 0;
        for (WorldgenGTOreLayer v : veins) {
            Integer c = circuits.get(v);
            if (c == null) continue; // more than 23 veins: no circuit left (24 is GT's gravel to flint)
            int circuit = c;
            max = Math.max(max, circuit);
            Map<String, float[]> share = new LinkedHashMap<>();
            Map<String, ItemStack> raws = new LinkedHashMap<>();
            int level = 0;
            IOreMaterial[] ms = { v.mPrimary, v.mSecondary, v.mBetween, v.mSporadic };
            float[] w = { 2 / 7f, 2 / 7f, 2 / 7f, 1 / 7f };
            for (int i = 0; i < 4; i++) {
                ItemStack raw = WorldgenPools.rawOre(ms[i]);
                if (raw == null) continue;
                String k = ms[i].getInternalName();
                raws.putIfAbsent(k, raw);
                share.computeIfAbsent(k, x -> new float[1])[0] += w[i] * perBlock;
                level = Math.max(level, WorldgenPools.level(ms[i]));
            }
            if (raws.isEmpty()) continue;
            List<ItemStack> outs = new ArrayList<>();
            List<Integer> chances = new ArrayList<>();
            for (Map.Entry<String, ItemStack> r : raws.entrySet()) {
                outs.add(r.getValue());
                chances.add(Math.max(1, Math.round(share.get(r.getKey())[0] * 10000)));
            }
            if (dust != null) {
                outs.add(dust.copy());
                chances.add(DUST_CHANCE);
            }
            String label = v.mPrimary == null ? v.mWorldGenName : v.mPrimary.getDefaultLocalName() + " vein";
            add(name, in, circuit, label, v.mWorldGenName, Math.max(minTier, tierOf(level)), outs, chances);
        }
        return max;
    }

    /** The circuits the last stone's veins took. */
    private static final java.util.Set<Integer> LAST_USED = new java.util.HashSet<>();

    /** The i-th lowest circuit the last stone's veins left free (its extra pages go there), or 25 if none. */
    private static int free(int i) {
        for (int c = 1; c < FLINT_CIRCUIT; c++) if (!LAST_USED.contains(c) && --i == 0) return c;
        return FLINT_CIRCUIT + 1;
    }

    /** Vein name -> its circuit, the same in every stone (filled as the stones are added, Overworld first). */
    private static final Map<String, Integer> VEIN_CIRCUIT = new LinkedHashMap<>();

    /**
     * Circuits for one stone's veins: a vein seen in an earlier stone keeps its circuit; the others take the lowest
     * circuit no vein has anywhere yet, then any circuit still free in this stone. Veins without raw ores get none.
     */
    private static java.util.Map<WorldgenGTOreLayer, Integer> circuits(List<WorldgenGTOreLayer> veins) {
        java.util.Map<WorldgenGTOreLayer, Integer> out = new java.util.LinkedHashMap<>();
        java.util.Set<Integer> used = new java.util.HashSet<>();
        List<WorldgenGTOreLayer> rest = new ArrayList<>();
        for (WorldgenGTOreLayer v : veins) {
            if (!hasRawOre(v)) continue;
            Integer c = VEIN_CIRCUIT.get(v.mWorldGenName);
            if (c != null && used.add(c)) out.put(v, c);
            else rest.add(v);
        }
        java.util.Collection<Integer> claimed = VEIN_CIRCUIT.values();
        for (WorldgenGTOreLayer v : rest) {
            int pick = 0;
            for (int c = 1; c < FLINT_CIRCUIT && pick == 0; c++)
                if (!used.contains(c) && !claimed.contains(c)) pick = c;
            for (int c = 1; c < FLINT_CIRCUIT && pick == 0; c++) if (!used.contains(c)) pick = c;
            if (pick == 0) continue;
            used.add(pick);
            out.put(v, pick);
            VEIN_CIRCUIT.putIfAbsent(v.mWorldGenName, pick);
        }
        return out;
    }

    private static boolean hasRawOre(WorldgenGTOreLayer v) {
        for (IOreMaterial m : new IOreMaterial[] { v.mPrimary, v.mSecondary, v.mBetween, v.mSporadic })
            if (WorldgenPools.rawOre(m) != null) return true;
        return false;
    }

    /** A non-vein circuit: {spec, chance} pairs. */
    private static void extra(String name, ItemStack in, int circuit, String label, int tier, ItemStack dust,
        Object[]... drops) {
        if (circuit > 23) return;
        List<ItemStack> outs = new ArrayList<>();
        List<Integer> chances = new ArrayList<>();
        for (Object[] d : drops) {
            String spec = (String) d[0];
            if (spec == null || !Stacks.exists(spec)) continue;
            outs.add(Stacks.resolve(spec, 1));
            chances.add(Math.max(1, Math.round((Float) d[1] * 10000)));
        }
        if (outs.isEmpty()) return;
        if (dust != null) {
            outs.add(dust.copy());
            chances.add(DUST_CHANCE);
        }
        add(name, in, circuit, label, null, tier, outs, chances);
    }

    private static void add(String name, ItemStack in, int circuit, String label, String vein, int tier,
        List<ItemStack> outs, List<Integer> chances) {
        int[] c = new int[chances.size()];
        for (int i = 0; i < c.length; i++) c[i] = chances.get(i);
        for (GTRecipe r : GTValues.RA.stdBuilder()
            .itemInputs(in.copy(), GTUtility.getIntegratedCircuit(circuit))
            .itemOutputs(outs.toArray(new ItemStack[0]))
            .outputChances(c)
            .duration(TICKS)
            .eut(GTValues.VP[Math.max(1, Math.min(tier, GTValues.VP.length - 1))])
            .addTo(RecipeMaps.sifterRecipes)) ROWS.add(new Row(name, circuit, label, vein, tier, r));
    }

    /**
     * GT's Sifter page has one input slot, and NEI shows only as many inputs as there are slots: the circuit, the
     * second input, never showed. Two slots, as on the machines that take a circuit.
     */
    private static void showCircuitSlot() {
        gregtech.api.recipe.BasicUIProperties ui = RecipeMaps.sifterRecipes.getFrontend()
            .getUIProperties();
        if (ui.maxItemInputs >= 2) return;
        try {
            java.lang.reflect.Field f = gregtech.api.recipe.BasicUIProperties.class.getField("maxItemInputs");
            f.setAccessible(true);
            f.setInt(ui, 2);
        } catch (ReflectiveOperationException | RuntimeException e) {
            com.skyth.gtnhnihilo.GTNHNihilo.LOG.warn("Sifter NEI page: can't add the circuit slot", e);
        }
    }

    /** Pickaxe level to voltage: 3 or less LV, 4 MV, 5 HV, 6 EV, 7 and up IV. */
    static int tierOf(int level) {
        return Math.max(1, Math.min(5, level - 2));
    }

    /** GT's gravel to flint takes no circuit, so it would take every gravel vein recipe's place: circuit 24. */
    private static void moveGravelFlint() {
        ItemStack gravel = new ItemStack(Blocks.gravel);
        List<GTRecipe> old = new ArrayList<>();
        for (GTRecipe r : RecipeMaps.sifterRecipes.getAllRecipes())
            if (r.mInputs != null && r.mInputs.length == 1 && GTUtility.areStacksEqual(r.mInputs[0], gravel))
                old.add(r);
        for (GTRecipe r : old) {
            RecipeMaps.sifterRecipes.getBackend()
                .removeRecipe(r);
            GTValues.RA.stdBuilder()
                .itemInputs(gravel.copy(), GTUtility.getIntegratedCircuit(FLINT_CIRCUIT))
                .itemOutputs(r.mOutputs)
                .outputChances(chances(r))
                .duration(r.mDuration)
                .eut(r.mEUt)
                .addTo(RecipeMaps.sifterRecipes);
        }
    }

    private static ItemStack crushed(int meta) {
        return SkyContent.crushed == null ? null : new ItemStack(SkyContent.crushed, 1, meta);
    }

    private static String first(String... specs) {
        for (String s : specs) if (Stacks.exists(s)) return s;
        return null;
    }

    private static ItemStack res(String spec) {
        return spec == null ? null : Stacks.resolve(spec, 1);
    }

    private static int[] chances(GTRecipe r) {
        int[] c = new int[r.mOutputs.length];
        for (int i = 0; i < c.length; i++) c[i] = r.getOutputChance(i);
        return c;
    }
}
