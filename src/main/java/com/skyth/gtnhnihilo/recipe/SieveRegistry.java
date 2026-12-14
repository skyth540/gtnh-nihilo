package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.ChestGenHooks;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.content.BlockCrushed;
import com.skyth.gtnhnihilo.content.ItemMesh;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.voidmine.VoidTables;

import galacticgreg.api.enums.DimensionDef;

/**
 * Sieve pools. Every ore drop is GT's own <b>Raw Ore</b>, the same
 * item mining an ore gives in GTNH 2.9, so sieved ore runs through normal GT processing (hand hammer to crushed,
 * furnace, macerator, ...). No custom ore pieces.
 * <p>
 * Sieving is washing: each block uses {@value #FLUID_PER_BLOCK} L of the sieve's fluid. Water runs the normal pools;
 * lava (iron Auto Sieve only) washes netherrack for the Nether ores. The mesh sets the tier: each drop has the lowest
 * mesh that finds it, so ores follow GT's age (Twig = Stone Age, String = Steam, Bronze = LV assembler, Steel = LV/MV,
 * Aluminium = MV, Stainless = HV, Titanium = EV, Tungstensteel = IV), and each mesh above that finds it 5% more
 * often (of its base chance). Chances are per sieved block and rolled independently.
 * <p>
 * Late pools: end stone dust (HV, Hardcore Ender Expansion's End ores + the End's GT veins) and one pool per planet
 * stone dust (GTNH's own crushed planet stone), filled from GT's ore table of that body in {@link #addOreTables()}.
 */
public final class SieveRegistry {

    public static final int FLUID_PER_BLOCK = 100;
    /** Everywhere pools that lose the Twilight-only ores in {@link #addOreTables()}; NEI shows them from there. */
    private static final java.util.Set<String> LATE_POOLS = new java.util.HashSet<>(
        java.util.Arrays.asList("gravel", "sand", "dust"));

    /** Pools NEI gets in loadComplete (from {@link #addOreTables()}), not in postInit. */
    public static boolean filledLate(DropTable t) {
        return t.id.equals(END_TABLE) || LATE_POOLS.contains(t.id)
            || t.dimensionBound()
            || t.id.equals("netherrack")
            || t.id.equals(TwilightPool.TABLE);
    }

    /** Pool ids of the gap fillers (soul sand, rubble). */
    public static final String SOUL_SAND_TABLE = "soul_sand", RUBBLE_TABLE = "rubble_mossy",
        RUBBLE_BRICK_TABLE = "rubble_brick";

    private static final List<DropTable> TABLES = new ArrayList<>();

    private SieveRegistry() {}

    public static List<DropTable> all() {
        return Collections.unmodifiableList(TABLES);
    }

    /** Any table for this input, whatever the fluid (for loading). */
    public static DropTable find(ItemStack stack) {
        if (stack == null) return null;
        for (DropTable t : TABLES) if (t.accepts(stack)) return t;
        return null;
    }

    /** The everywhere table for this block and fluid (no dimension-bound one). */
    public static DropTable find(ItemStack stack, Fluid fluid) {
        if (stack == null || fluid == null) return null;
        for (DropTable t : TABLES) if (!t.dimensionBound() && t.fluid == fluid && t.accepts(stack)) return t;
        return null;
    }

    /**
     * The table a sluice standing in this world washes: the world's own dimension-bound table (the Twilight Forest's
     * gravel) first, else the everywhere one.
     */
    public static DropTable find(ItemStack stack, Fluid fluid, net.minecraft.world.World world) {
        if (stack == null || fluid == null) return null;
        if (world != null && world.provider != null) for (DropTable t : TABLES)
            if (t.dimension == world.provider.dimensionId && t.fluid == fluid && t.accepts(stack)) return t;
        return find(stack, fluid);
    }

    private static DropTable table(String id, Fluid fluid, ItemStack... inputs) {
        DropTable t = new DropTable(id, inputs).fluid(fluid);
        TABLES.add(t);
        return t;
    }

    private static void ores(DropTable t, float chance, String... materials) {
        for (String m : materials) t.add("ore:rawOre" + m, chance);
    }

    /** The first spec that resolves (quietly: the later ones are fallbacks). */
    private static void addFirst(DropTable t, float chance, String... specs) {
        for (String s : specs) if (Stacks.exists(s)) {
            t.add(s, chance);
            return;
        }
    }

    /** Witchery's ingredient by the end of its unlocalized name (Witchery assigns the metas in code), or null. */
    public static ItemStack witcheryIngredient(String key) {
        net.minecraft.item.Item item = cpw.mods.fml.common.registry.GameRegistry.findItem("witchery", "ingredient");
        if (item == null) return null;
        for (int meta = 0; meta < 512; meta++) {
            ItemStack s = new ItemStack(item, 1, meta);
            try {
                String n = item.getUnlocalizedName(s);
                if (n != null && n.toLowerCase(Locale.ROOT)
                    .endsWith(key)) return s;
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private static ItemStack crushed(int meta) {
        return BlockCrushed.entry(meta)
            .stack(1);
    }

    /**
     * True for an ore block (GT's, bartworks', any mod's "ore*" block): the sluice never gives those, only what mining
     * them gives.
     */
    public static boolean isOreBlock(ItemStack s) {
        if (s == null || !(s.getItem() instanceof net.minecraft.item.ItemBlock)) return false;
        try {
            if (gregtech.common.ores.OreManager.getMaterial(s) != null) return true;
        } catch (Throwable ignored) {}
        for (int id : net.minecraftforge.oredict.OreDictionary.getOreIDs(s)) {
            String n = net.minecraftforge.oredict.OreDictionary.getOreName(id);
            if (n.startsWith("ore") && n.length() > 3 && Character.isUpperCase(n.charAt(3))) return true;
        }
        return false;
    }

    /** Every ore block a pool would give becomes the Raw Ore mining it gives (a mod ore GT has no form of stays). */
    private static void rawOresOnly(DropTable t) {
        int n = t.mapDrops(s -> isOreBlock(s) ? VoidTables.rawOre(s) : s);
        if (n > 0) GTNHNihilo.LOG.info("Sieve pool '{}': {} ore blocks given as raw ore", t.id, n);
    }

    /** Called in postInit, after every mod registered its items and GT unified its ore dictionary. */
    public static void init() {
        TABLES.clear();
        worldgenFilled = false;

        Fluid water = FluidRegistry.WATER, lava = FluidRegistry.LAVA;
        final int TWIG = ItemMesh.TWIG, STRING = ItemMesh.STRING, IRON = ItemMesh.IRON, BRONZE = ItemMesh.BRONZE,
            STEEL = ItemMesh.STEEL, ALU = ItemMesh.ALUMINIUM, STAINLESS = ItemMesh.STAINLESS,
            TITANIUM = ItemMesh.TITANIUM;

        // Gravel and sand + water: the Overworld's GT ores, filled from GT's worldgen in addOreTables()
        // (WorldgenPools):
        // sand takes the sand veins (mineral sand, cassiterite sand, oilsands, kaolinite), gravel every other vein and
        // the small ores. Gravel's flint is its own.
        DropTable gravel = table("gravel", water, new ItemStack(Blocks.gravel));
        gravel.tier(TWIG)
            .add("minecraft:flint", 0.25f);
        table("sand", water, new ItemStack(Blocks.sand, 1, 0));

        // Dust block + water: no ores, the fine stuff in it: clay, then sulfur and saltpeter (rubber, gunpowder), sky
        // stone dust later.
        DropTable dust = table("dust", water, new ItemStack(com.skyth.gtnhnihilo.content.SkyContent.dust));
        dust.tier(TWIG)
            .add("minecraft:clay_ball", 0.15f);
        dust.tier(STRING);
        dust.add("ore:dustSmallSulfur", 0.08f);
        dust.add("ore:dustSmallSaltpeter", 0.04f);
        dust.tier(STEEL);
        dust.add("appliedenergistics2:item.ItemMultiMaterial@45", 0.02f); // Sky Stone Dust

        // Dirt + water: the bootstrap for plants and the first flint. No grass seeds here: in GTNH those come
        // from hoeing grass (Hunger Overhaul), Pasture Seeds turn the first dirt into grass.
        DropTable dirt = table("dirt", water, new ItemStack(Blocks.dirt, 1, 0));
        dirt.tier(TWIG)
            .add("Botania:grassSeeds", 0.2f); // Pasture Seeds: dirt -> grass
        dirt.add("minecraft:sapling", 0.06f);
        dirt.add("minecraft:flint", 0.05f);
        dirt.add("minecraft:potato", 0.03f);
        dirt.add("minecraft:carrot", 0.03f);
        dirt.add("minecraft:pumpkin_seeds", 0.02f);
        dirt.add("minecraft:melon_seeds", 0.02f);
        dirt.add("minecraft:reeds", 0.02f);
        // wild hives: GTNH's beekeeper vending and the Hiveacynth, not the sluice

        // Crushed Netherrack (2x2 netherrack dust) + lava: the Nether's GT veins and small ores, filled in
        // addOreTables(). A crushed block is 4 dusts, so it gives 4 netherrack's worth (K). Here: what isn't a GT ore.
        final float K = BlockCrushed.DUST_PER_BLOCK;
        DropTable nether = table("netherrack", lava, crushed(BlockCrushed.NETHERRACK));
        nether.tier(STRING);
        nether.add("minecraft:glowstone_dust", 0.01f * K);
        nether.tier(BRONZE);
        // Tinkers' cobalt and ardite generate only in the Nether: GT's own raw ore for them (GT has both materials),
        // never the Tinkers ore block
        addFirst(nether, 0.0025f * K, "ore:rawOreCobalt", "ore:crushedCobalt", "ore:dustCobalt");
        addFirst(nether, 0.0025f * K, "ore:rawOreArdite", "ore:crushedArdite", "ore:dustArdite");
        ores(nether, 0.0025f * K, "Firestone"); // once at the bottom of the lava ocean

        // Soul sand + lava (the Stone Barrel's lava + sand): what grows on the Nether's soil and nowhere else. Nether
        // wart's GTNH route is THE NETHER's 16 wart, farmed on soul sand; a little washes out here in case the quest
        // book is off. Glow flowers and Natura's Nether trees grow wild there only. Not here: glowshrooms and
        // thornvines (CropsNH), the Nether berry bushes (the Reclamation Nether pool), the Infernal hive (the End's
        // Beekeeper vending, the Hiveacynth).
        DropTable soul = table(SOUL_SAND_TABLE, lava, new ItemStack(Blocks.soul_sand));
        soul.tier(STRING)
            .add("minecraft:nether_wart", 0.02f);
        soul.add("minecraft:glowstone_dust", 0.06f); // lava-washed: the Stone Barrel's netherrack catalyst
        soul.add("fether:glow_flower_seeds", 0.02f);
        for (int m = 4; m <= 7; m++) soul.add("Natura:florasapling@" + m, 0.008f); // Bloodwood, Ghost, Fuse, Dark

        // Rubble + water: old structures' chest loot, rolled live from Forge's chest tables (every mod's additions
        // included, see ChestLoot). A side line: one chest item per 50 blocks at first, gated like the places
        // themselves
        // (dungeons and mineshafts first, then villages, temples, strongholds; libraries last).
        if (SkyContent.rubble != null) {
            ChestLoot.init();
            DropTable mossy = table(
                RUBBLE_TABLE,
                water,
                new ItemStack(SkyContent.rubble, 1, com.skyth.gtnhnihilo.content.BlockRubble.MOSSY));
            mossy.tier(STRING)
                .addLoot(ChestGenHooks.DUNGEON_CHEST, 0.01f)
                .addLoot(ChestGenHooks.MINESHAFT_CORRIDOR, 0.01f);
            mossy.tier(BRONZE)
                .addLoot(ChestGenHooks.VILLAGE_BLACKSMITH, 0.008f);
            // Witchery's village book shops are the only home of its vampire book pages
            mossy.add(witcheryIngredient("vbookpage"), 0.003f);
            mossy.tier(STEEL)
                .addLoot(ChestGenHooks.PYRAMID_DESERT_CHEST, 0.006f)
                .addLoot(ChestGenHooks.PYRAMID_JUNGLE_CHEST, 0.006f);
            DropTable brick = table(
                RUBBLE_BRICK_TABLE,
                water,
                new ItemStack(SkyContent.rubble, 1, com.skyth.gtnhnihilo.content.BlockRubble.BRICK));
            brick.tier(STEEL)
                .addLoot(ChestGenHooks.STRONGHOLD_CORRIDOR, 0.01f)
                .addLoot(ChestGenHooks.STRONGHOLD_CROSSING, 0.01f);
            brick.tier(ALU)
                .addLoot(ChestGenHooks.STRONGHOLD_LIBRARY, 0.006f);
        }

        // Crushed End Stone (2x2 end stone dust) + water (end stone is an HV recipe, so Stainless mesh first): Hardcore
        // Ender Expansion's End drops (the Ender hive is a Beekeeper vending trade). The End's GT veins are added from
        // GT's own table in addOreTables(). HEE's sphalerite ore is GT's raw sphalerite; endium has no GT form, so it
        // stays HEE's.
        DropTable end = table(END_TABLE, water, crushed(BlockCrushed.END_STONE));
        end.tier(STAINLESS)
            .add("HardcoreEnderExpansion:end_powder", 0.10f * K);
        end.add("HardcoreEnderExpansion:stardust", 0.03f * K);
        end.add("HardcoreEnderExpansion:igneous_rock", 0.02f * K);
        end.add("ore:rawOreSphalerite", 0.01f * K); // Find all the Ores in the End: HEE's sphalerite, as GT's
        end.add("HardcoreEnderExpansion:instability_orb", 0.01f * K);
        end.add("HardcoreEnderExpansion:endium_ore", 0.005f * K);
        // Ectoplasm: only Spooky Logs on HEE's Infested islands drop it, and the void End has no islands
        end.add("HardcoreEnderExpansion:endoplasm", 0.004f * K);
        end.tier(TITANIUM)
            .add("HardcoreEnderExpansion:arcane_shard", 0.003f * K);
        end.add("HardcoreEnderExpansion:death_flower", 0.002f * K);

        for (DropTable t : TABLES) rawOresOnly(t);
        for (DropTable t : TABLES) GTNHNihilo.LOG.info(
            "Sieve pool '{}': {} drops",
            t.id,
            t.getDrops()
                .size());
    }

    // ---------------------------------------------------------------- planet stone dust (GT ore tables)

    /**
     * Ores per gravel or Twilight Gravel block, all meshes in (split by GT's weights). Sluices stay at or under 1/8 of
     * the raw ore of the Void Extractor of their voltage.
     */
    public static final float OW_PER_BLOCK = 0.4f;
    /** Same for sand (the sand veins). */
    public static final float SAND_PER_BLOCK = 0.37f;
    private static final int TWIG0 = ItemMesh.TWIG;
    private static boolean worldgenFilled;

    private static boolean isOrePool(DropTable t) {
        return LATE_POOLS.contains(t.id) || t.id.equals("netherrack")
            || t.id.equals(TwilightPool.TABLE)
            || t.id.equals(END_TABLE)
            || t.id.startsWith("planet_");
    }

    /** Ore yield of one planet stone dust at its first mesh: Raw Ores per dust, split by GT's own vein weights. */
    public static final float PLANET_ORES_PER_DUST = 0.1f;
    /** Same for netherrack dust (the Nether's GT veins, on top of glowstone, cobalt, ardite and firestone). */
    public static final float NETHER_ORES_PER_DUST = 0.085f;
    /** Same for end stone dust (the End's GT veins, on top of the HEE drops). */
    public static final float END_ORES_PER_DUST = 0.1f;
    /** Pool id of end stone dust; finished in {@link #addOreTables()}, so NEI shows it from there. */
    public static final String END_TABLE = "end_stone_dust";

    /** Mesh a planet pool needs: the mesh of the voltage GTNH reaches the body at (Moon HV = Stainless, ...). */
    public static int planetMesh(int rocketTier) {
        return ItemMesh.ALUMINIUM + VoidTables.arrivalVoltage(rocketTier) - 2; // MV Aluminium ... IV Tungstensteel
    }

    /**
     * loadComplete, after bartworks built GT's Void Miner tables: one sluice pool per body whose crushed stone GTNH
     * has, giving that body's GT ore table as Raw Ores (the same table the Void Extractor and GT's Void Miner read),
     * and
     * the End's veins on the end stone dust pool. Only bodies a mesh reaches (rocket tier 3 at most, Tungstensteel
     * mesh); farther out is GT's Void Miner. Returns the tables that changed (for NEI).
     */
    public static List<DropTable> addOreTables() {
        List<DropTable> added = new ArrayList<>();
        if (VoidTables.oreTables()
            .isEmpty()) VoidTables.init();
        Map<String, VoidTables.OreTable> byName = new HashMap<>();
        for (VoidTables.OreTable o : VoidTables.oreTables()) byName.put(o.dimName, o);

        // one pool per crushed planet stone (BlockCrushed: 2x2 of GTNH's own "X Stone Dust")
        for (BlockCrushed.Entry e : BlockCrushed.ENTRIES) {
            if (e.dimDef == null) continue;
            DimensionDef def;
            try {
                def = DimensionDef.valueOf(e.dimDef);
            } catch (IllegalArgumentException ex) {
                continue;
            }
            VoidTables.OreTable o = byName.get(def.modDimensionDef.getDimensionName());
            if (o == null || e.stack(1) == null) continue;
            int mesh = planetMesh(o.rocketTier);
            if (mesh > ItemMesh.MAX_TIER) continue;
            DropTable t = table("planet_" + e.dimDef.toLowerCase(Locale.ROOT), FluidRegistry.WATER, e.stack(1));
            t.tier(mesh);
            List<WorldgenPools.Entry> gt = WorldgenPools.entries(o.dimName, v -> true, true, mesh);
            if (!gt.isEmpty()) WorldgenPools.fill(t, gt, PLANET_ORES_PER_DUST * BlockCrushed.DUST_PER_BLOCK);
            else addOres(t, o, PLANET_ORES_PER_DUST * BlockCrushed.DUST_PER_BLOCK); // not in GT's lists: its Void Miner
            rawOresOnly(t);
            surfaceExtras(t, e.dimDef); // after: it looks for GT's raw ores
            added.add(t);
        }

        VoidTables.OreTable endOres = byName.get(DimensionDef.TheEnd.modDimensionDef.getDimensionName());
        for (DropTable t : TABLES) if (t.id.equals(END_TABLE)) {
            t.tier(ItemMesh.STAINLESS);
            List<WorldgenPools.Entry> gt = WorldgenPools.entries("The End", v -> true, true, ItemMesh.STAINLESS);
            if (!gt.isEmpty()) WorldgenPools.fill(t, gt, END_ORES_PER_DUST * BlockCrushed.DUST_PER_BLOCK);
            else if (endOres != null) addOres(t, endOres, END_ORES_PER_DUST * BlockCrushed.DUST_PER_BLOCK);
            rawOresOnly(t);
            added.add(t);
        }
        // The Overworld, the Nether and the Twilight Forest from GT's worldgen (lists built after postInit)
        if (!worldgenFilled) for (DropTable t : TABLES) {
            if (t.id.equals("gravel")) WorldgenPools.fill(
                t,
                WorldgenPools.entries("Overworld", v -> !WorldgenPools.sandVein(v), true, TWIG0),
                OW_PER_BLOCK);
            else if (t.id.equals("sand")) WorldgenPools
                .fill(t, WorldgenPools.entries("Overworld", WorldgenPools::sandVein, false, TWIG0), SAND_PER_BLOCK);
            else if (t.id.equals("netherrack")) WorldgenPools.fill(
                t,
                WorldgenPools.entries("Nether", v -> true, true, ItemMesh.STRING),
                NETHER_ORES_PER_DUST * BlockCrushed.DUST_PER_BLOCK);
            else continue;
            rawOresOnly(t);
            added.add(t);
        }
        worldgenFilled = true;
        boolean haveTf = false;
        for (DropTable t : TABLES) haveTf |= t.id.equals(TwilightPool.TABLE);
        if (!haveTf && cpw.mods.fml.common.Loader.isModLoaded("TwilightForest")) {
            TwilightPool.read();
            ItemStack tfGravel = SkyContent.twilightGravel != null ? new ItemStack(SkyContent.twilightGravel)
                : new ItemStack(Blocks.gravel);
            DropTable tf = table(TwilightPool.TABLE, FluidRegistry.WATER, tfGravel);
            if (SkyContent.twilightGravel == null)
                tf.dimension(TwilightPool.twilightDimension(), "gtnhnihilo.dim.twilight");
            WorldgenPools.fill(tf, WorldgenPools.entries("Twilight Forest", v -> true, true, TWIG0), OW_PER_BLOCK);
            rawOresOnly(tf);
        }
        WorldgenPools.logLevels();
        for (DropTable t : TABLES) if (isOrePool(t)) WorldgenPools.log(t);
        for (DropTable t : TABLES) if ((isOrePool(t) || filledLate(t)) && !added.contains(t)) added.add(t);
        GTNHNihilo.LOG.info("Sieve: {} pools filled from GT's ore tables", added.size());
        return added;
    }

    /**
     * What a body gave from its surface and sky rather than its ore veins, which a void body loses: Galacticraft's
     * meteors (meteoric iron, the tier 2 rocket's metal) fall into the void, and Mars' slimeling eggs sat in its caves.
     * Each is added only if GT's ore table doesn't already have it.
     */
    private static void surfaceExtras(DropTable t, String dimDef) {
        final float K = BlockCrushed.DUST_PER_BLOCK;
        if ("Moon".equals(dimDef)) {
            if (!hasAny(t, "ore:rawOreMeteoricIron", "GalacticraftCore:item.meteoricIronRaw"))
                addFirst(t, 0.01f * K, "ore:rawOreMeteoricIron", "GalacticraftCore:item.meteoricIronRaw");
        } else if ("Mars".equals(dimDef)) {
            for (int m = 0; m <= 2; m++) // red, blue, yellow
                addFirst(
                    t,
                    0.0005f * K,
                    "GalacticraftMars:tile.slimelingEgg@" + m,
                    "GalacticraftMars:slimelingEgg@" + m);
        }
    }

    private static boolean hasAny(DropTable t, String... specs) {
        for (String spec : specs) {
            if (!Stacks.exists(spec)) continue;
            ItemStack s = Stacks.resolve(spec, 1);
            for (DropTable.Drop d : t.getDrops()) if (Stacks.matches(d.stack, s)) return true;
        }
        return false;
    }

    private static void addOres(DropTable t, VoidTables.OreTable o, float perDust) {
        for (int i = 0; i < o.stacks.size(); i++) {
            float c = perDust * o.chance(i);
            if (c >= 0.0001f) t.add(o.stacks.get(i), c);
        }
    }
}
