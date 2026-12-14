package com.skyth.gtnhnihilo.magic;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;

import com.skyth.gtnhnihilo.Config;
import com.skyth.gtnhnihilo.magic.MagicSelfTest.Check;

import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.nodes.INode;
import thaumcraft.api.research.ResearchCategories;
import thaumcraft.api.research.ResearchItem;
import thaumcraft.api.research.ResearchPage;
import thaumcraft.common.config.ConfigBlocks;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.tiles.TileInfusionMatrix;
import thaumcraft.common.tiles.TilePedestal;

/**
 * Headless checks for the Node Seed, called from SelfTest: research and recipe registered, the phial rules, a real
 * Thaumcraft infusion altar starting the craft with the right seed and ingredients, and the seed planting a node.
 */
public final class NodeSeedSelfTest {

    private NodeSeedSelfTest() {}

    public static void run(WorldServer w, EntityPlayer p, int x, int y, int z, Check c) {
        if (!Config.nodeSeeds || !SkyMagic.thaumcraft) {
            c.check("nodeseed: module off or Thaumcraft missing, nothing registered", true, "");
            return;
        }
        tc4TweaksConfig();
        NodeSeedInfusion r = NodeSeeds.recipe;
        ResearchItem res = ResearchCategories.getResearch(ThaumicIntegration.NODE_SEED);
        c.check(
            "nodeseed: item, infusion and research registered (after Infusion + Thaumium)",
            NodeSeeds.nodeSeed != null && r != null
                && ThaumcraftApi.getCraftingRecipes()
                    .contains(r)
                && res != null
                && ThaumicIntegration.CATEGORY.equals(res.category)
                && res.parentsHidden != null
                && Arrays.asList(res.parentsHidden)
                    .containsAll(Arrays.asList(ThaumicIntegration.TC_INFUSION, ThaumicIntegration.TC_THAUMIUM))
                && ThaumcraftApi.exists(NodeSeeds.nodeSeed, 0),
            "");
        if (r == null || res == null) return;

        Set<String> lang = MagicSelfTest.langKeys();
        List<String> keys = new ArrayList<>(
            Arrays.asList(
                "tc.research_name." + ThaumicIntegration.NODE_SEED,
                "tc.research_text." + ThaumicIntegration.NODE_SEED,
                "item.gtnhnihilo.node_seed.name",
                "gtnhnihilo.tooltip.node_seed",
                "gtnhnihilo.tooltip.node_seed2",
                "gtnhnihilo.tooltip.node_seed_blank",
                "gtnhnihilo.tooltip.node_seed_blank2",
                "gtnhnihilo.node_seed.empty"));
        for (ResearchPage pg : res.getPages()) if (pg.type == ResearchPage.PageType.TEXT) keys.add(pg.text);
        List<String> missing = new ArrayList<>();
        for (String k : keys) if (!lang.contains(k)) missing.add(k);
        c.check("nodeseed: research and item text translated", missing.isEmpty(), missing.toString());

        rules(r, c);
        altar(w, p, x, y, z, r, c);
    }

    private static ItemStack[] core() {
        ItemStack[] comps = NodeSeeds.recipe.getComponents(); // no match pending on this thread: the example list
        return Arrays.copyOf(comps, 4);
    }

    private static ArrayList<ItemStack> list(ItemStack[] core, ItemStack... more) {
        ArrayList<ItemStack> l = new ArrayList<>();
        for (ItemStack s : core) l.add(s.copy());
        for (ItemStack s : more) l.add(s == null ? null : s.copy());
        return l;
    }

    private static boolean is(AspectList a, Object... aspectAmount) {
        if (a == null || a.size() != aspectAmount.length / 2) return false;
        for (int i = 0; i < aspectAmount.length; i += 2)
            if (a.getAmount((Aspect) aspectAmount[i]) != (Integer) aspectAmount[i + 1]) return false;
        return true;
    }

    /** What the pedestals may hold. */
    private static void rules(NodeSeedInfusion r, Check c) {
        ItemStack[] core = core();
        ItemStack fire = ThaumicIntegration.phial(Aspect.FIRE), water = ThaumicIntegration.phial(Aspect.WATER);
        NodeSeedInfusion.Match m = r.match(list(core, fire, fire, water));
        c.check(
            "nodeseed: 2 Ignis + 1 Aqua phials make a seed of Ignis 32, Aqua 16",
            m != null && is(ItemNodeSeed.aspects(m.output), Aspect.FIRE, 32, Aspect.WATER, 16)
                && m.components.length == 7
                && m.output.getItem() == NodeSeeds.nodeSeed,
            m == null ? "no match" : str(ItemNodeSeed.aspects(m.output)));

        List<String> wrong = new ArrayList<>();
        if (r.match(list(core, fire, fire, fire)) != null) wrong.add("3 phials of one aspect");
        if (r.match(list(core)) != null) wrong.add("no phial");
        if (r.match(list(Arrays.copyOf(core, 3), fire)) != null) wrong.add("missing catalyst");
        if (r.match(list(core, fire, new ItemStack(Items.diamond))) != null) wrong.add("stray item");
        ItemStack[] nine = new ItemStack[9];
        Aspect[] nineAspects = { Aspect.FIRE, Aspect.WATER, Aspect.EARTH, Aspect.AIR, Aspect.ORDER, Aspect.ENTROPY,
            Aspect.MAGIC, Aspect.PLANT, Aspect.METAL };
        for (int i = 0; i < 9; i++) nine[i] = ThaumicIntegration.phial(nineAspects[i]);
        if (r.match(list(core, nine)) != null) wrong.add("9 phials");
        if (r.match(list(core, Arrays.copyOf(nine, 8))) == null) wrong.add("8 different phials refused");
        ItemStack empty = new ItemStack(fire.getItem(), 1, 0);
        if (r.match(list(core, fire, empty)) != null) wrong.add("empty phial");
        c.check(
            "nodeseed: refuses 3 of one aspect, no phial, a missing catalyst, stray items, 9 phials, empty phials",
            wrong.isEmpty(),
            wrong.toString());
    }

    /** A real infusion altar: research gate, then the matrix starts with our seed and exactly the pedestal items. */
    private static void altar(WorldServer w, EntityPlayer p, int x, int y, int z, NodeSeedInfusion r, Check c) {
        // matrix at (x, y+3, z); centre pedestal 2 below; pillars on the diagonals; 7 pedestals in a ring
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            w.setBlock(x + dx, y, z + dz, Blocks.stone);
            for (int dy = 1; dy <= 4; dy++) w.setBlockToAir(x + dx, y + dy, z + dz);
        }
        int my = y + 3;
        w.setBlock(x, my, z, ConfigBlocks.blockStoneDevice, 2, 3);
        w.setBlock(x, my - 2, z, ConfigBlocks.blockStoneDevice, 1, 3);
        for (int[] d : new int[][] { { 1, 1 }, { -1, -1 }, { 1, -1 }, { -1, 1 } })
            w.setBlock(x + d[0], my - 2, z + d[1], ConfigBlocks.blockStoneDevice, 3, 3);
        ItemStack[] core = core();
        ItemStack[] ring = { core[0], core[1], core[2], core[3], ThaumicIntegration.phial(Aspect.ORDER),
            ThaumicIntegration.phial(Aspect.ORDER), ThaumicIntegration.phial(Aspect.ENTROPY) };
        int[][] spots = { { 3, 0 }, { -3, 0 }, { 0, 3 }, { 0, -3 }, { 3, 3 }, { -3, -3 }, { 3, -3 } };
        for (int i = 0; i < ring.length; i++) {
            w.setBlock(x + spots[i][0], my - 2, z + spots[i][1], ConfigBlocks.blockStoneDevice, 1, 3);
            ((TilePedestal) w.getTileEntity(x + spots[i][0], my - 2, z + spots[i][1]))
                .setInventorySlotContents(0, ring[i].copy());
        }
        ((TilePedestal) w.getTileEntity(x, my - 2, z)).setInventorySlotContents(
            0,
            r.getRecipeInput()
                .copy());
        TileEntity te = w.getTileEntity(x, my, z);
        if (!(te instanceof TileInfusionMatrix matrix)) {
            c.check("nodeseed: infusion altar built", false, "no matrix tile");
            return;
        }
        String name = p.getCommandSenderName();
        boolean hadResearch = ResearchManager.isResearchComplete(name, ThaumicIntegration.NODE_SEED);
        matrix.craftingStart(p);
        boolean lockedOut = !Boolean.TRUE.equals(get(matrix, "crafting"));
        ResearchManager.completeResearchUnsaved(name, ThaumicIntegration.NODE_SEED);
        matrix.craftingStart(p);
        Object out = get(matrix, "recipeOutput");
        @SuppressWarnings("unchecked")
        List<ItemStack> ingredients = (List<ItemStack>) get(matrix, "recipeIngredients");
        Object instability = get(matrix, "recipeInstability");
        ItemStack seed = out instanceof ItemStack s ? s.copy() : null;
        int phials = 0;
        if (ingredients != null) for (ItemStack s : ingredients) if (r.phialAspect(s) != null) phials++;
        c.check(
            "nodeseed: the altar needs the research, then infuses Ordo/Ordo/Perditio phials into Ordo 32, Perditio 16",
            (hadResearch || lockedOut) && Boolean.TRUE.equals(get(matrix, "crafting"))
                && seed != null
                && seed.getItem() == NodeSeeds.nodeSeed
                && is(ItemNodeSeed.aspects(seed), Aspect.ORDER, 32, Aspect.ENTROPY, 16)
                && ingredients != null
                && ingredients.size() == 7
                && phials == 3
                && Integer.valueOf(NodeSeedInfusion.BASE_INSTABILITY + 1)
                    .equals(instability)
                && NodeSeedInfusion.last() == null,
            "lockedOut=" + lockedOut
                + " out="
                + (seed == null ? out : str(ItemNodeSeed.aspects(seed)))
                + " ingredients="
                + (ingredients == null ? null : ingredients.size())
                + " phials="
                + phials
                + " instability="
                + instability);
        // the matrix pulls each ingredient off the pedestal whose item matches it (Thaumcraft's own test, as patched
        // by Thaumcraft4Tweaks): every one finds its pedestal, and an Ordo phial never takes the Perditio one
        List<String> pull = new ArrayList<>();
        if (ingredients != null) for (ItemStack want : ingredients) {
            int hits = 0;
            for (ItemStack onPedestal : ring)
                if (thaumcraft.api.crafting.InfusionRecipe.areItemStacksEqual(onPedestal, want, true)) hits++;
            int expected = 0;
            for (ItemStack onPedestal : ring) if (sameStack(onPedestal, want)) expected++;
            if (hits != expected || hits == 0) pull.add(want.getDisplayName() + " " + hits + "/" + expected);
        }
        c.check(
            "nodeseed: the altar can pull every ingredient from its own pedestal, phials by aspect",
            ingredients != null && pull.isEmpty(),
            pull.toString());
        // tear the altar down before the world ticks it
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++) for (int dy = 1; dy <= 4; dy++) w.setBlockToAir(x + dx, y + dy, z + dz);

        plant(w, p, x, y, z, seed, c);
    }

    private static void plant(WorldServer w, EntityPlayer p, int x, int y, int z, ItemStack seed, Check c) {
        if (seed == null) seed = ItemNodeSeed.withAspects(
            new ItemStack(NodeSeeds.nodeSeed),
            new AspectList().add(Aspect.ORDER, 32)
                .add(Aspect.ENTROPY, 16));
        AspectList want = ItemNodeSeed.aspects(seed);
        ItemStack held = seed.copy();
        held.stackSize = 2;
        boolean used = held.getItem()
            .onItemUse(held, p, w, x, y, z, 1, 0.5f, 1f, 0.5f); // top face of the floor
        TileEntity te = w.getTileEntity(x, y + 1, z);
        INode node = te instanceof INode n ? n : null;
        c.check(
            "nodeseed: using a seed on a block grows a pale normal node of its aspects above it",
            used && node != null
                && is(
                    node.getAspects(),
                    Aspect.ORDER,
                    want.getAmount(Aspect.ORDER),
                    Aspect.ENTROPY,
                    want.getAmount(Aspect.ENTROPY))
                && is(
                    node.getAspectsBase(),
                    Aspect.ORDER,
                    want.getAmount(Aspect.ORDER),
                    Aspect.ENTROPY,
                    want.getAmount(Aspect.ENTROPY))
                && node.getNodeType() == ItemNodeSeed.TYPE
                && node.getNodeModifier() == ItemNodeSeed.MODIFIER
                && held.stackSize == 1,
            node == null ? "no node"
                : str(node.getAspects()) + " " + node.getNodeType() + " " + node.getNodeModifier());

        // no second node in the same spot, no node from a blank seed
        AspectList before = node == null ? null
            : node.getAspects()
                .copy();
        boolean again = held.getItem()
            .onItemUse(held, p, w, x, y, z, 1, 0.5f, 1f, 0.5f);
        ItemStack blank = new ItemStack(NodeSeeds.nodeSeed);
        boolean blankUsed = blank.getItem()
            .onItemUse(blank, p, w, x + 2, y, z, 1, 0.5f, 1f, 0.5f);
        c.check(
            "nodeseed: a seed never overwrites a node, a blank seed plants nothing",
            !again && held.stackSize == 1
                && (before == null || is(
                    node.getAspects(),
                    Aspect.ORDER,
                    before.getAmount(Aspect.ORDER),
                    Aspect.ENTROPY,
                    before.getAmount(Aspect.ENTROPY)))
                && !blankUsed
                && blank.stackSize == 1
                && w.getTileEntity(x + 2, y + 1, z) == null,
            "");
        w.setBlockToAir(x, y + 1, z);
    }

    private static boolean sameStack(ItemStack a, ItemStack b) {
        return a.getItem() == b.getItem() && a.getItemDamage() == b.getItemDamage()
            && ItemStack.areItemStackTagsEqual(a, b);
    }

    private static String str(AspectList a) {
        StringBuilder b = new StringBuilder();
        for (Aspect k : a.getAspectsSorted()) b.append(k.getTag())
            .append('=')
            .append(a.getAmount(k))
            .append(' ');
        return b.toString()
            .trim();
    }

    /**
     * Thaumcraft4Tweaks (GTNH) loads its infusion ore-dictionary setting in its own FMLServerStartedEvent handler,
     * which
     * may run after ours; infusion matching needs it. A real player's infusion always comes later.
     */
    private static void tc4TweaksConfig() {
        try {
            Class<?> nc = Class.forName("net.glease.tc4tweak.network.NetworkedConfiguration");
            if (nc.getMethod("getInfusionOreDictMode")
                .invoke(null) == null)
                nc.getMethod("resetServer")
                    .invoke(null);
        } catch (Throwable ignored) {}
    }

    private static Object get(Object o, String field) {
        try {
            Field f = TileInfusionMatrix.class.getDeclaredField(field);
            f.setAccessible(true);
            return f.get(o);
        } catch (Exception e) {
            return null;
        }
    }
}
