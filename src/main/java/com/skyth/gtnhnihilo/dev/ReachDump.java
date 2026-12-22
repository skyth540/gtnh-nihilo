package com.skyth.gtnhnihilo.dev;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.ChestGenHooks;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.google.gson.Gson;
import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.living.BiomeShrine;
import com.skyth.gtnhnihilo.living.ItemBiomeCatalyst;
import com.skyth.gtnhnihilo.living.SkyLiving;
import com.skyth.gtnhnihilo.voidmine.VoidTables;

import cpw.mods.fml.common.registry.GameData;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.RecipeMapWorkable;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;

/**
 * Dev-only: with -Dgtnhnihilo.dump=true, writes every recipe source the game knows (crafting, furnace, every GT recipe
 * map including this mod's pools and machines, Thaumcraft, Botania, Blood Magic, Forestry, IC2, Railcraft, Tinkers,
 * AE2, Avaritia), the ore dictionary, GT's unification, GT machines and the maps they run, ItemList names, loot chests,
 * biome spawn lists and each dimension's biomes into reach-dump/ in the server folder. tools/reach/ reads it to check
 * that every item from the first tree to the Stargate can be made in the void world.
 */
public final class ReachDump {

    private static final Gson GSON = new Gson();
    /** Reads of each biome's spawn list: a Twilight Forest biome gives its real monster list only once in 20 calls. */
    private static final int SPAWN_READS = 400;
    /** Drops are random, and so is a slime's kind of drop when it is created: this many of each mob, 64 kills each. */
    private static final int MOB_COPIES = 32;
    /**
     * Biomes are read on a grid of this many blocks. Biome maps are built from power-of-two cells, so a step like 256
     * always lands on the same part of a cell and never sees narrow biomes such as the Thornlands; a prime does.
     */
    private static final int BIOME_STEP = 251, BIOME_RANGE = 16384;
    private static BufferedWriter out;
    private static final Map<String, String> names = new LinkedHashMap<>();
    private static final Map<String, Integer> counts = new LinkedHashMap<>();

    private ReachDump() {}

    public static boolean enabled() {
        return Boolean.getBoolean("gtnhnihilo.dump");
    }

    public static void run() {
        File dir = new File("reach-dump");
        dir.mkdirs();
        long t0 = System.currentTimeMillis();
        try (BufferedWriter w = new BufferedWriter(
            new OutputStreamWriter(new FileOutputStream(new File(dir, "recipes.jsonl")), StandardCharsets.UTF_8))) {
            out = w;
            step("crafting", ReachDump::crafting);
            step("furnace", ReachDump::furnace);
            step("gt", ReachDump::gtMaps);
            step("assline", ReachDump::assline);
            step("fluidcontainers", ReachDump::fluidContainers);
            step("thaumcraft", () -> staticLists("thaumcraft.api.ThaumcraftApi", "tc", "getCraftingRecipes"));
            step("botania", () -> staticLists("vazkii.botania.api.BotaniaAPI", "botania", null));
            step(
                "bm.altar",
                () -> staticLists(
                    "WayofTime.alchemicalWizardry.api.altarRecipeRegistry.AltarRecipeRegistry",
                    "bm.altar",
                    null));
            step(
                "bm.alchemy",
                () -> staticLists(
                    "WayofTime.alchemicalWizardry.api.alchemy.AlchemyRecipeRegistry",
                    "bm.alchemy",
                    null));
            step(
                "bm.binding",
                () -> staticLists(
                    "WayofTime.alchemicalWizardry.api.bindingRegistry.BindingRegistry",
                    "bm.binding",
                    null));
            step("forestry", () -> staticLists("forestry.api.recipes.RecipeManagers", "forestry", null));
            step("ic2", () -> staticLists("ic2.api.recipe.Recipes", "ic2", null));
            step(
                "railcraft",
                () -> staticLists("mods.railcraft.api.crafting.RailcraftCraftingManager", "railcraft", null));
            step("tconstruct", ReachDump::tinkers);
            step("ae2", ReachDump::ae2);
            step("avaritia", ReachDump::avaritia);
            step("loot", ReachDump::loot);
            step("fishing", () -> staticLists("net.minecraftforge.common.FishingHooks", "fish", null));
            step("plants", ReachDump::plants);
            step("mobs", ReachDump::mobs);
            step("gc", () -> staticLists("micdoodle8.mods.galacticraft.api.GalacticraftRegistry", "gc", null));
            step("gs.rocket", () -> staticLists("galaxyspace.core.recipe.RocketRecipes", "gs.rocket", null));
            step("gs.station", () -> staticLists("galaxyspace.core.recipe.SpaceStationRecipes", "gs.station", null));
            step("gs.assembly", () -> staticLists("galaxyspace.core.recipe.AssemblyRecipes", "gs.assembly", null));
            step("enderio", ReachDump::enderio);
            for (String wr : new String[] { "Kettle", "Distillery", "Spinning", "Brazier" }) step(
                "witchery." + wr,
                () -> instanceList("com.emoniph.witchery.crafting." + wr + "Recipes", "witchery." + wr));
        } catch (Throwable t) {
            GTNHNihilo.LOG.error("[reachdump] recipes failed", t);
        }
        out = null;
        step("ore", () -> writeJson(new File(dir, "ore.json"), oreDict()));
        step("unify", () -> writeJson(new File(dir, "unify.json"), unification()));
        step("machines", () -> writeJson(new File(dir, "machines.json"), machines()));
        step("itemlist", () -> writeJson(new File(dir, "itemlist.json"), itemList()));
        step("world", () -> writeJson(new File(dir, "world.json"), world()));
        step("names", () -> writeJson(new File(dir, "names.json"), names));
        GTNHNihilo.LOG.info("[reachdump] DONE in {} s: {}", (System.currentTimeMillis() - t0) / 1000, counts);
    }

    private interface Step {

        void run() throws Exception;
    }

    private static void step(String name, Step s) {
        try {
            s.run();
        } catch (Throwable t) {
            GTNHNihilo.LOG.warn("[reachdump] step {} failed: {}", name, t.toString());
        }
    }

    private static void writeJson(File f, Object o) throws Exception {
        try (BufferedWriter w = new BufferedWriter(
            new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8))) {
            w.write(GSON.toJson(o));
        }
    }

    // ---------------------------------------------------------------- keys

    static String key(ItemStack s) {
        if (s == null || s.getItem() == null) return null;
        Object n = GameData.getItemRegistry()
            .getNameForObject(s.getItem());
        if (n == null) return null;
        int meta = s.getItemDamage();
        String k = n + ":" + (meta == OreDictionary.WILDCARD_VALUE ? "*" : String.valueOf(meta));
        if (!names.containsKey(k)) {
            String dn;
            try {
                dn = s.getDisplayName();
            } catch (Throwable t) {
                dn = "?";
            }
            names.put(k, dn);
        }
        return k;
    }

    static String fkey(Fluid f) {
        return f == null ? null : "F:" + f.getName();
    }

    /** Every alternative an ingredient object stands for (one slot). */
    static List<String> alts(Object o) {
        List<String> r = new ArrayList<>();
        addAlts(o, r, 0);
        return r;
    }

    private static void addAlts(Object o, List<String> r, int depth) {
        if (o == null || depth > 4) return;
        if (o instanceof ItemStack) {
            String k = key((ItemStack) o);
            if (k != null) r.add(k);
        } else if (o instanceof String) {
            if (OreDictionary.doesOreNameExist((String) o)) r.add("ore:" + o);
        } else if (o instanceof FluidStack) {
            if (((FluidStack) o).getFluid() != null) r.add(fkey(((FluidStack) o).getFluid()));
        } else if (o instanceof Fluid) {
            r.add(fkey((Fluid) o));
        } else if (o instanceof Item) {
            String k = key(new ItemStack((Item) o, 1, 0));
            if (k != null) r.add(k);
        } else if (o instanceof Block) {
            Item i = Item.getItemFromBlock((Block) o);
            if (i != null) addAlts(new ItemStack(i, 1, 0), r, depth + 1);
            else r.add("block:" + Block.blockRegistry.getNameForObject(o));
        } else if (o instanceof Collection) {
            for (Object e : (Collection<?>) o) addAlts(e, r, depth + 1);
        } else if (o.getClass()
            .isArray()) {
                if (o.getClass()
                    .getComponentType()
                    .isPrimitive()) return;
                for (int i = 0; i < Array.getLength(o); i++) addAlts(Array.get(o, i), r, depth + 1);
            } else {
                // IC2 IRecipeInput / RecipeOutput and the like
                Object v = call(o, "getInputs");
                if (v == null) v = call(o, "getItems");
                if (v == null) v = field(o, "items");
                if (v == null) v = call(o, "getEquivelentInputs"); // EnderIO RecipeInput
                if (v == null) v = call(o, "getInput");
                if (v == null) v = call(o, "getOutput"); // EnderIO RecipeOutput
                if (v != null && v != o) addAlts(v, r, depth + 1);
            }
    }

    private static Object call(Object o, String m) {
        try {
            Method me = o.getClass()
                .getMethod(m);
            me.setAccessible(true);
            return me.invoke(o);
        } catch (Throwable t) {
            return null;
        }
    }

    private static Object field(Object o, String name) {
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(o);
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private static Object staticField(String cls, String name) {
        try {
            Field f = Class.forName(cls)
                .getDeclaredField(name);
            f.setAccessible(true);
            return f.get(null);
        } catch (Throwable t) {
            return null;
        }
    }

    // ---------------------------------------------------------------- records

    private static final class Rec {

        String k, m, cls;
        List<List<String>> in = new ArrayList<>();
        List<Object[]> out = new ArrayList<>();
        List<Object[]> fin = new ArrayList<>(), fout = new ArrayList<>();
        Integer eut, dur, sv;
        Boolean fake, hidden;
        Map<String, Object> meta;
        String[] desc;
        Map<String, Object> nums;

        Rec(String k) {
            this.k = k;
        }

        void slot(Object o) {
            List<String> a = alts(o);
            if (!a.isEmpty()) in.add(a);
        }

        void output(ItemStack s, int chance) {
            String key = key(s);
            if (key != null) out.add(new Object[] { key, s.stackSize, chance });
        }

        void outputAny(Object o) {
            if (o instanceof ItemStack) {
                output((ItemStack) o, 10000);
                return;
            }
            for (String a : alts(o)) out.add(new Object[] { a, 1, 10000 });
        }
    }

    private static void emit(Rec r) throws Exception {
        if (r.out.isEmpty() && r.fout.isEmpty() && r.in.isEmpty() && r.fin.isEmpty()) return;
        out.write(GSON.toJson(r));
        out.write('\n');
        counts.merge(r.k, 1, Integer::sum);
    }

    // ---------------------------------------------------------------- crafting / furnace

    private static void crafting() throws Exception {
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) {
            emit(fromIRecipe("craft", (IRecipe) o));
        }
    }

    private static Rec fromIRecipe(String kind, IRecipe ir) {
        Rec r = new Rec(kind);
        r.cls = ir.getClass()
            .getName();
        ItemStack res = ir.getRecipeOutput();
        if (res != null) r.output(res, 10000);
        if (ir instanceof ShapedOreRecipe) {
            for (Object x : ((ShapedOreRecipe) ir).getInput()) r.slot(x);
        } else if (ir instanceof ShapelessOreRecipe) {
            for (Object x : ((ShapelessOreRecipe) ir).getInput()) r.slot(x);
        } else if (ir instanceof ShapedRecipes) {
            for (ItemStack x : ((ShapedRecipes) ir).recipeItems) r.slot(x);
        } else if (ir instanceof ShapelessRecipes) {
            for (Object x : ((ShapelessRecipes) ir).recipeItems) r.slot(x);
        } else {
            generic(ir, r, true);
        }
        return r;
    }

    private static void furnace() throws Exception {
        for (Object e : FurnaceRecipes.smelting()
            .getSmeltingList()
            .entrySet()) {
            Map.Entry<?, ?> en = (Map.Entry<?, ?>) e;
            Rec r = new Rec("furnace");
            r.slot(en.getKey());
            r.output((ItemStack) en.getValue(), 10000);
            emit(r);
        }
    }

    private static void fluidContainers() throws Exception {
        for (FluidContainerRegistry.FluidContainerData d : FluidContainerRegistry.getRegisteredFluidContainerData()) {
            if (d.fluid == null || d.filledContainer == null) continue;
            Rec fill = new Rec("fill");
            fill.slot(d.emptyContainer);
            fill.fin.add(new Object[] { fkey(d.fluid.getFluid()), d.fluid.amount });
            fill.output(d.filledContainer, 10000);
            emit(fill);
            Rec empty = new Rec("empty");
            empty.slot(d.filledContainer);
            empty.fout.add(new Object[] { fkey(d.fluid.getFluid()), d.fluid.amount });
            if (d.emptyContainer != null) empty.output(d.emptyContainer, 10000);
            emit(empty);
        }
    }

    // ---------------------------------------------------------------- GregTech

    private static void gtMaps() throws Exception {
        for (Map.Entry<String, RecipeMap<?>> e : RecipeMap.ALL_RECIPE_MAPS.entrySet()) {
            for (GTRecipe g : e.getValue()
                .getAllRecipes()) {
                if (!g.mEnabled) continue;
                Rec r = new Rec("gt");
                r.m = e.getKey();
                ItemStack[][] alt = null;
                Object a = field(g, "mOreDictAlt");
                if (a instanceof ItemStack[][]) alt = (ItemStack[][]) a;
                if (g.mInputs != null) for (int i = 0; i < g.mInputs.length; i++) {
                    if (alt != null && i < alt.length && alt[i] != null && alt[i].length > 0) r.slot(alt[i]);
                    else r.slot(g.mInputs[i]);
                }
                if (g.mOutputs != null) for (int i = 0; i < g.mOutputs.length; i++)
                    if (g.mOutputs[i] != null) r.output(g.mOutputs[i], g.getOutputChance(i));
                if (g.mFluidInputs != null) for (FluidStack f : g.mFluidInputs)
                    if (f != null && f.getFluid() != null) r.fin.add(new Object[] { fkey(f.getFluid()), f.amount });
                if (g.mFluidOutputs != null) for (FluidStack f : g.mFluidOutputs)
                    if (f != null && f.getFluid() != null) r.fout.add(new Object[] { fkey(f.getFluid()), f.amount });
                r.eut = g.mEUt;
                r.dur = g.mDuration;
                r.sv = g.mSpecialValue;
                if (g.mFakeRecipe) r.fake = true;
                if (g.mHidden) r.hidden = true;
                if (g.mSpecialItems instanceof ItemStack) {
                    r.nums = new LinkedHashMap<>();
                    r.nums.put("specialItem", key((ItemStack) g.mSpecialItems));
                }
                try {
                    for (Map.Entry<?, Object> me : g.getMetadataStorage()
                        .getEntries()) {
                        if (r.meta == null) r.meta = new LinkedHashMap<>();
                        Object id = field(me.getKey(), "identifier");
                        Object v = me.getValue();
                        if (v instanceof ItemStack) v = key((ItemStack) v);
                        else if (!(v instanceof Number || v instanceof Boolean || v instanceof String))
                            v = String.valueOf(v);
                        r.meta.put(String.valueOf(id), v);
                    }
                } catch (Throwable ignored) {}
                try {
                    String[] d = g.getNeiDesc();
                    if (d != null && d.length > 0) r.desc = d;
                } catch (Throwable ignored) {}
                emit(r);
            }
        }
    }

    private static void assline() throws Exception {
        for (GTRecipe.RecipeAssemblyLine a : GTRecipe.RecipeAssemblyLine.sAssemblylineRecipes) {
            Rec r = new Rec("assline");
            for (int i = 0; i < a.mInputs.length; i++) {
                if (a.mOreDictAlt != null && i < a.mOreDictAlt.length
                    && a.mOreDictAlt[i] != null
                    && a.mOreDictAlt[i].length > 0) r.slot(a.mOreDictAlt[i]);
                else r.slot(a.mInputs[i]);
            }
            if (a.mFluidInputs != null) for (FluidStack f : a.mFluidInputs)
                if (f != null && f.getFluid() != null) r.fin.add(new Object[] { fkey(f.getFluid()), f.amount });
            r.output(a.mOutput, 10000);
            r.eut = a.mEUt;
            r.dur = a.mDuration;
            r.nums = new LinkedHashMap<>();
            r.nums.put("research", key(a.mResearchItem));
            r.nums.put("researchVoltage", a.mResearchVoltage);
            emit(r);
        }
    }

    private static Map<String, Object> machines() {
        Map<String, Object> m = new LinkedHashMap<>();
        Item block = Item.getItemFromBlock(GregTechAPI.sBlockMachines);
        for (int i = 0; i < GregTechAPI.METATILEENTITIES.length; i++) {
            IMetaTileEntity mte = GregTechAPI.METATILEENTITIES[i];
            if (mte == null) continue;
            Map<String, Object> e = new LinkedHashMap<>();
            String k = key(new ItemStack(block, 1, i));
            List<String> cls = new ArrayList<>();
            for (Class<?> c = mte.getClass(); c != null && c != Object.class; c = c.getSuperclass())
                cls.add(c.getSimpleName());
            e.put("cls", cls);
            Object tier = field(mte, "mTier");
            if (tier instanceof Number) e.put("tier", ((Number) tier).intValue());
            List<String> maps = new ArrayList<>();
            if (mte instanceof RecipeMapWorkable) {
                try {
                    for (RecipeMap<?> rm : ((RecipeMapWorkable) mte).getAvailableRecipeMaps())
                        if (rm != null) maps.add(rm.unlocalizedName);
                } catch (Throwable ignored) {}
                try {
                    RecipeMap<?> rm = ((RecipeMapWorkable) mte).getRecipeMap();
                    if (rm != null && !maps.contains(rm.unlocalizedName)) maps.add(rm.unlocalizedName);
                } catch (Throwable ignored) {}
            }
            e.put("maps", maps);
            try {
                e.put("name", mte.getMetaName());
            } catch (Throwable ignored) {}
            m.put(k, e);
        }
        return m;
    }

    private static Map<String, String> itemList() {
        Map<String, String> m = new LinkedHashMap<>();
        for (ItemList l : ItemList.values()) {
            try {
                if (l.hasBeenSet()) m.put(l.name(), key(l.get(1)));
            } catch (Throwable ignored) {}
        }
        return m;
    }

    private static Map<String, List<String>> oreDict() {
        Map<String, List<String>> m = new LinkedHashMap<>();
        for (String n : OreDictionary.getOreNames()) {
            List<String> l = new ArrayList<>();
            for (ItemStack s : OreDictionary.getOres(n)) {
                String k = key(s);
                if (k != null) l.add(k);
            }
            if (!l.isEmpty()) m.put(n, l);
        }
        return m;
    }

    /** GT turns any copy of a material item into its own one in machine inputs: alias -> GT's item. */
    private static Map<String, String> unification() {
        Map<String, String> m = new LinkedHashMap<>();
        for (String n : OreDictionary.getOreNames()) {
            for (ItemStack s : OreDictionary.getOres(n)) {
                try {
                    ItemStack u = GTOreDictUnificator.get_nocopy(s);
                    String a = key(s), b = key(u);
                    if (a != null && b != null && !a.equals(b)) m.put(a, b);
                } catch (Throwable ignored) {}
            }
        }
        return m;
    }

    // ---------------------------------------------------------------- other mods

    /**
     * Every static list/map/collection of a registry class (or the list a no-arg static method returns), each element
     * read by reflection.
     */
    private static void staticLists(String cls, String kind, String method) throws Exception {
        Class<?> c = Class.forName(cls);
        if (method != null) {
            Object v = c.getMethod(method)
                .invoke(null);
            dumpContainer(kind, v);
            return;
        }
        for (Field f : c.getDeclaredFields()) {
            if (!Modifier.isStatic(f.getModifiers())) continue;
            f.setAccessible(true);
            Object v = f.get(null);
            if (v == null) continue;
            if (v instanceof Collection || v instanceof Map) dumpContainer(kind + "." + f.getName(), v);
            else if (!f.getType()
                .isPrimitive() && !(v instanceof String)
                && f.getType()
                    .getName()
                    .startsWith(cls.substring(0, cls.indexOf('.') > 0 ? cls.indexOf('.') : cls.length()))) {
                        // a manager object (Forestry, IC2, Railcraft): its getRecipes()
                        Object rs = call(v, "getRecipes");
                        if (rs == null) rs = call(v, "getRecipeList");
                        if (rs != null) dumpContainer(kind + "." + f.getName(), rs);
                    }
        }
    }

    private static void dumpContainer(String kind, Object v) throws Exception {
        if (v instanceof Map) {
            for (Map.Entry<?, ?> e : ((Map<?, ?>) v).entrySet()) {
                Rec r = new Rec(kind);
                Object k = e.getKey(), val = e.getValue();
                if (isRecipeObject(val) && !isRecipeObject(k)) {
                    // name -> recipe
                    generic(val, r, true);
                } else {
                    r.cls = k == null ? null
                        : k.getClass()
                            .getName();
                    if (k != null && k.getClass()
                        .isArray()) {
                        for (int i = 0; i < Array.getLength(k); i++) r.slot(Array.get(k, i));
                    } else if (k instanceof String && !(val instanceof Number)) r.slot(k);
                    else if (k instanceof String) {
                        // e.g. Botania orechid weights: ore name -> weight
                        r.outputAny(k);
                        r.nums = new LinkedHashMap<>();
                        r.nums.put("weight", val);
                    } else r.slot(k);
                    if (!(val instanceof Number)) r.outputAny(val);
                    else if (r.nums == null) {
                        r.nums = new LinkedHashMap<>();
                        r.nums.put("value", val);
                    }
                }
                emit(r);
            }
        } else if (v instanceof Collection) {
            for (Object o : (Collection<?>) v) {
                if (o == null) continue;
                Rec r = new Rec(kind);
                if (o instanceof IRecipe) r = fromIRecipe(kind, (IRecipe) o);
                else generic(o, r, true);
                emit(r);
            }
        }
    }

    private static boolean isRecipeObject(Object o) {
        if (o == null) return false;
        String n = o.getClass()
            .getName();
        return !(o instanceof ItemStack || o instanceof String
            || o instanceof Number
            || o instanceof Collection
            || o instanceof Map
            || o.getClass()
                .isArray()
            || o instanceof FluidStack
            || n.startsWith("java."));
    }

    private static final String[] OUT_NAMES = { "output", "result", "product" };

    /** Reads a recipe object's fields: output-named ones are outputs, every other item-bearing field an input slot. */
    private static void generic(Object o, Rec r, boolean top) {
        if (top) r.cls = o.getClass()
            .getName();
        if (top) {
            Object res = null;
            for (String m : new String[] { "getRecipeOutput", "getOutput", "getResult", "getOutputs", "getProducts" }) {
                res = call(o, m);
                if (res != null) break;
            }
            if (res != null) r.outputAny(res);
        }
        IdentityHashMap<Object, Boolean> seen = new IdentityHashMap<>();
        for (Class<?> c = o.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) continue;
                try {
                    f.setAccessible(true);
                    Object v = f.get(o);
                    if (v == null || seen.containsKey(v)) continue;
                    seen.put(v, true);
                    String n = f.getName()
                        .toLowerCase();
                    boolean isOut = false;
                    for (String on : OUT_NAMES) if (n.contains(on)) isOut = true;
                    if (v instanceof Number || v instanceof Boolean) {
                        if (r.nums == null) r.nums = new LinkedHashMap<>();
                        r.nums.put(f.getName(), v);
                        continue;
                    }
                    if (v instanceof String && !OreDictionary.doesOreNameExist((String) v)) continue;
                    if (isOut) {
                        if (r.out.isEmpty()) r.outputAny(v);
                        continue;
                    }
                    if (v instanceof Map) {
                        // slot number -> stack (Galacticraft's NASA workbench)
                        for (Object e : ((Map<?, ?>) v).values()) r.slot(e);
                    } else if (v instanceof FluidStack) {
                        if (((FluidStack) v).getFluid() != null)
                            r.fin.add(new Object[] { fkey(((FluidStack) v).getFluid()), ((FluidStack) v).amount });
                    } else if (v instanceof Collection || v.getClass()
                        .isArray()) {
                            // a list/array field: one slot per element
                            if (v.getClass()
                                .isArray()
                                && v.getClass()
                                    .getComponentType()
                                    .isPrimitive())
                                continue;
                            Collection<?> col = v instanceof Collection ? (Collection<?>) v
                                : Arrays.asList((Object[]) v);
                            for (Object e : col) r.slot(e);
                        } else if (isRecipeObject(v) && top
                            && !(v instanceof Item)
                            && !(v instanceof Block)
                            && !(v instanceof Fluid)) {
                                generic(v, r, false); // nested recipe (Forestry carpenter grid etc.)
                            } else r.slot(v);
                } catch (Throwable ignored) {}
            }
        }
    }

    private static void tinkers() throws Exception {
        Class<?> tr = Class.forName("tconstruct.library.TConstructRegistry");
        for (String m : new String[] { "getTableCasting", "getBasinCasting" }) {
            Object casting = tr.getMethod(m)
                .invoke(null);
            dumpContainer("tcon." + m, call(casting, "getCastingRecipes"));
        }
        Class<?> sm = Class.forName("tconstruct.library.crafting.Smeltery");
        dumpContainer(
            "tcon.alloy",
            sm.getMethod("getAlloyList")
                .invoke(null));
        Object smelt = sm.getMethod("getSmeltingList")
            .invoke(null);
        if (smelt instanceof Map) for (Map.Entry<?, ?> e : ((Map<?, ?>) smelt).entrySet()) {
            Rec r = new Rec("tcon.melt");
            Object k = e.getKey();
            Object item = field(k, "item");
            Object meta = field(k, "meta");
            if (item instanceof Item && meta instanceof Integer) r.slot(
                new ItemStack((Item) item, 1, (Integer) meta == -1 ? OreDictionary.WILDCARD_VALUE : (Integer) meta));
            FluidStack f = (FluidStack) e.getValue();
            if (f != null && f.getFluid() != null) r.fout.add(new Object[] { fkey(f.getFluid()), f.amount });
            emit(r);
        }
    }

    private static void ae2() throws Exception {
        Object api = Class.forName("appeng.api.AEApi")
            .getMethod("instance")
            .invoke(null);
        Object regs = call(api, "registries");
        dumpContainer("ae2.inscriber", call(call(regs, "inscriber"), "getRecipes"));
        dumpContainer("ae2.grinder", call(call(regs, "grinder"), "getRecipes"));
    }

    /** EnderIO: every machine's recipes (Slice'N'Splice, Soul Binder, Alloy Smelter, SAG Mill, Vat...). */
    private static void enderio() throws Exception {
        Object reg = staticField("crazypants.enderio.machine.MachineRecipeRegistry", "instance");
        Object map = field(reg, "machineRecipes");
        if (map instanceof Map)
            for (Map.Entry<?, ?> e : ((Map<?, ?>) map).entrySet()) dumpContainer("enderio." + e.getKey(), e.getValue());
        // the many-to-one machines keep their recipes in their own managers
        for (String mgr : new String[] { "slicensplice.SliceAndSpliceRecipeManager", "alloy.AlloyRecipeManager",
            "crusher.CrusherRecipeManager", "vat.VatRecipeManager" }) {
            try {
                Object inst = Class.forName("crazypants.enderio.machine." + mgr)
                    .getMethod("getInstance")
                    .invoke(null);
                dumpContainer("enderio." + mgr.substring(0, mgr.indexOf('.')), call(inst, "getRecipes"));
            } catch (Throwable t) {
                GTNHNihilo.LOG.warn("[reachdump] enderio {}: {}", mgr, t.toString());
            }
        }
    }

    /** A registry reached through its static instance() and its "recipes" list (Witchery). */
    private static void instanceList(String cls, String kind) throws Exception {
        Object inst = Class.forName(cls)
            .getMethod("instance")
            .invoke(null);
        Object l = field(inst, "recipes");
        if (l != null) dumpContainer(kind, l);
    }

    private static void avaritia() throws Exception {
        Object m = Class.forName("fox.spiteful.avaritia.crafting.ExtremeCraftingManager")
            .getMethod("getInstance")
            .invoke(null);
        dumpContainer("avaritia.extreme", call(m, "getRecipeList"));
        Object comp = staticField("fox.spiteful.avaritia.crafting.CompressorManager", "recipes");
        if (comp != null) dumpContainer("avaritia.compressor", comp);
    }

    @SuppressWarnings("unchecked")
    private static void loot() throws Exception {
        Object info = staticField("net.minecraftforge.common.ChestGenHooks", "chestInfo");
        if (!(info instanceof Map)) return;
        for (Map.Entry<String, ChestGenHooks> e : ((Map<String, ChestGenHooks>) info).entrySet()) {
            Object contents = field(e.getValue(), "contents");
            if (!(contents instanceof List)) continue;
            Rec r = new Rec("loot");
            r.m = e.getKey();
            for (Object c : (List<?>) contents) if (c instanceof WeightedRandomChestContent)
                r.output(((WeightedRandomChestContent) c).theItemId, ((WeightedRandomChestContent) c).itemWeight);
            emit(r);
        }
    }

    /**
     * What every living mob drops, by running its own drop code 64 times with Looting III, a player kill and the
     * drops captured (MobsInfo's cache leaves vanilla and many modded mobs empty). Nothing is spawned.
     */
    private static void mobs() throws Exception {
        WorldServer ws = DimensionManager.getWorld(0);
        Method few = null, rare = null, equip = null;
        for (Method m : EntityLivingBase.class.getDeclaredMethods()) {
            Class<?>[] p = m.getParameterTypes();
            String n = m.getName();
            if ((n.equals("dropFewItems") || n.equals("func_70628_a")) && p.length == 2) few = m;
            if ((n.equals("dropRareDrop") || n.equals("func_70600_l")) && p.length == 1) rare = m;
            if ((n.equals("dropEquipment") || n.equals("func_82160_b")) && p.length == 2) equip = m;
        }
        for (Method m : new Method[] { few, rare, equip }) if (m != null) m.setAccessible(true);
        Field hit = null;
        for (String n : new String[] { "recentlyHit", "field_70718_bc" }) {
            try {
                hit = EntityLivingBase.class.getDeclaredField(n);
                hit.setAccessible(true);
            } catch (Throwable ignored) {}
        }
        for (Object o : EntityList.stringToClassMapping.keySet()) {
            String name = String.valueOf(o);
            Rec r = new Rec("mobsim");
            r.m = name;
            Set<String> got = new LinkedHashSet<>();
            EntityLivingBase l = null;
            for (int i = 0; i < 64 * MOB_COPIES; i++) {
                if (i % 64 == 0) {
                    Entity e;
                    try {
                        e = EntityList.createEntityByName(name, ws);
                    } catch (Throwable t) {
                        break;
                    }
                    if (!(e instanceof EntityLivingBase)) break;
                    l = (EntityLivingBase) e;
                }
                try {
                    l.captureDrops = true;
                    l.capturedDrops.clear();
                    if (hit != null) hit.setInt(l, 100);
                    if (few != null) few.invoke(l, true, 3);
                    if (rare != null && i % 4 == 0) rare.invoke(l, 3);
                    if (equip != null) equip.invoke(l, true, 3);
                    for (EntityItem ei : l.capturedDrops) {
                        ItemStack s = ei.getEntityItem();
                        // worn gear drops with random damage: one entry for all of it
                        if (s.isItemStackDamageable() && s.getItemDamage() > 0) s.setItemDamage(1);
                        String k = key(s);
                        if (k != null && got.add(k)) r.output(s, 10000);
                    }
                } catch (Throwable ignored) {}
            }
            if (l != null) emit(r);
        }
    }

    /** What every plantable item's block drops when grown (crops, Pam's, Witchery, Natura...), any meta. */
    private static void plants() throws Exception {
        WorldServer ws = DimensionManager.getWorld(0);
        for (Object o : Item.itemRegistry) {
            Item it = (Item) o;
            Block plant = null;
            if (it instanceof IPlantable) {
                try {
                    plant = ((IPlantable) it).getPlant(ws, 0, 64, 0);
                } catch (Throwable ignored) {}
            }
            if (plant == null || plant == Blocks.air) continue;
            Rec r = new Rec("plant");
            r.slot(new ItemStack(it, 1, 0));
            Set<String> got = new LinkedHashSet<>();
            for (int meta = 0; meta < 16; meta++) {
                try {
                    for (ItemStack d : plant.getDrops(ws, 0, 64, 0, meta, 0)) {
                        String k = key(d);
                        if (k != null && got.add(k)) r.output(d, 10000);
                    }
                } catch (Throwable ignored) {}
            }
            r.m = String.valueOf(Block.blockRegistry.getNameForObject(plant));
            emit(r);
        }
    }

    // ---------------------------------------------------------------- world

    private static Map<String, Object> world() {
        Map<String, Object> w = new LinkedHashMap<>();
        Map<String, Object> biomes = new LinkedHashMap<>();
        for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray()) {
            if (b == null) continue;
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("name", b.biomeName);
            for (EnumCreatureType t : EnumCreatureType.values()) {
                Set<String> l = new TreeSet<>();
                try {
                    for (int i = 0; i < SPAWN_READS; i++) for (Object s : b.getSpawnableList(t)) {
                        Class<?> c = ((BiomeGenBase.SpawnListEntry) s).entityClass;
                        Object n = EntityList.classToStringMapping.get(c);
                        l.add(n != null ? n.toString() : c.getName());
                    }
                } catch (Throwable ignored) {}
                e.put(t.name(), l);
            }
            biomes.put(String.valueOf(b.biomeID), e);
        }
        w.put("biomes", biomes);
        Map<String, Object> dims = new LinkedHashMap<>();
        for (Integer id : DimensionManager.getStaticDimensionIDs()) {
            Map<String, Object> e = new LinkedHashMap<>();
            try {
                WorldServer ws = DimensionManager.getWorld(id);
                if (ws == null) {
                    DimensionManager.initDimension(id);
                    ws = DimensionManager.getWorld(id);
                }
                if (ws == null) continue;
                e.put("name", ws.provider.getDimensionName());
                e.put(
                    "provider",
                    ws.provider.getClass()
                        .getName());
                Set<Integer> seen = new TreeSet<>();
                for (int x = -BIOME_RANGE; x <= BIOME_RANGE; x += BIOME_STEP) {
                    for (int z = -BIOME_RANGE; z <= BIOME_RANGE; z += BIOME_STEP) {
                        BiomeGenBase b = ws.getWorldChunkManager()
                            .getBiomeGenAt(x, z);
                        if (b != null) seen.add(b.biomeID);
                    }
                    ws.getWorldChunkManager()
                        .cleanupCache();
                }
                e.put("biomes", seen);
                e.put("rocketTier", VoidTables.rocketTier(ws));
                e.put("uoName", VoidTables.dimName(ws));
            } catch (Throwable t) {
                e.put("error", t.toString());
            }
            dims.put(String.valueOf(id), e);
        }
        w.put("dims", dims);
        Map<String, String> ents = new LinkedHashMap<>();
        for (Object o : EntityList.stringToClassMapping.entrySet()) {
            Map.Entry<?, ?> en = (Map.Entry<?, ?>) o;
            ents.put(String.valueOf(en.getKey()), ((Class<?>) en.getValue()).getName());
        }
        w.put("entities", ents);
        Map<String, String> ids = new LinkedHashMap<>();
        for (Object o : EntityList.IDtoClassMapping.entrySet()) {
            Map.Entry<?, ?> en = (Map.Entry<?, ?>) o;
            Object n = EntityList.classToStringMapping.get(en.getValue());
            if (n != null) ids.put(String.valueOf(en.getKey()), n.toString());
        }
        w.put("entityIds", ids);
        w.put("shrine", shrine());
        return w;
    }

    /** The Biome Shrine's biomes: which catalyst each takes and the two blocks its ring is built from. */
    private static List<Object> shrine() {
        List<Object> out = new ArrayList<>();
        for (int t = 0; t < ItemBiomeCatalyst.NAMES.length; t++) {
            if (!ItemBiomeCatalyst.exists(t)) continue;
            List<Object> ring = new ArrayList<>();
            for (BiomeShrine.Kind k : BiomeShrine.ring(t)) {
                String id = k.block == Blocks.water ? "F:water"
                    : Block.blockRegistry.getNameForObject(k.block) + ":" + (k.meta < 0 ? "*" : k.meta);
                ring.add(Collections.singletonList(id));
            }
            Map<String, Object> e = new LinkedHashMap<>();
            e.put("biome", ItemBiomeCatalyst.biome(new ItemStack(SkyLiving.biomeCatalyst, 1, t)).biomeID);
            e.put("catalyst", "gtnhnihilo:biome_catalyst:" + t);
            e.put("ring", ring);
            out.add(e);
        }
        return out;
    }
}
