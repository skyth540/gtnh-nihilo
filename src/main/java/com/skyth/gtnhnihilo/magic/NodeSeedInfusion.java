package com.skyth.gtnhnihilo.magic;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import thaumcraft.api.ThaumcraftApiHelper;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IEssentiaContainerItem;
import thaumcraft.api.crafting.InfusionRecipe;

/**
 * The Node Seed infusion: a fixed core (center + catalysts on pedestals) plus 1 to {@value #MAX_PHIALS} filled phials
 * of essentia on further pedestals. Every phial adds {@value #PER_PHIAL} of its aspect to the seed, at most
 * {@value #MAX_PER_ASPECT} of one aspect, so a seed holds anything from one aspect at 16 to eight aspects at 16 or four
 * at 32: a small node, like a minor one out in the world.
 * <p>
 * Thaumcraft's infusion matrix asks a recipe for its components, output and instability right after
 * {@link #matches} said yes, on the same thread (TileInfusionMatrix.craftingStart). This recipe keeps what it matched
 * for that thread and answers those calls from it, so the matrix eats exactly the phials it saw and puts out a seed
 * with their aspects. Anyone else (the Thaumonomicon page, NEI, another thread) sees the example recipe.
 */
public class NodeSeedInfusion extends InfusionRecipe {

    public static final int PER_PHIAL = 16, MAX_PER_ASPECT = 32, MAX_PHIALS = 8;
    /** Instability: base, plus one for every two phials (a full altar is a bit wild). */
    public static final int BASE_INSTABILITY = 3;

    /** What {@link #matches} found, for the infusion matrix that asked. */
    public static final class Match {

        public final ItemStack[] components;
        public final ItemStack output;
        public final AspectList nodeAspects;
        public final int phials;

        Match(ItemStack[] components, ItemStack output, AspectList nodeAspects, int phials) {
            this.components = components;
            this.output = output;
            this.nodeAspects = nodeAspects;
            this.phials = phials;
        }
    }

    private final ItemStack[] core;
    private final ItemStack phial;
    private final ItemStack blankSeed;
    private static final ThreadLocal<Match> LAST = new ThreadLocal<>();

    /**
     * @param core       catalysts every seed needs, besides the phials
     * @param phial      a filled Thaumcraft phial (item and meta; its aspects are read per stack)
     * @param example    example phials, shown with the core in the Thaumonomicon and NEI
     * @param exampleOut the seed those example phials make
     */
    public NodeSeedInfusion(String research, ItemStack blankSeed, ItemStack exampleOut, AspectList aspects,
        ItemStack center, ItemStack[] core, ItemStack phial, ItemStack[] example) {
        super(research, exampleOut, BASE_INSTABILITY, aspects, center, concat(core, example));
        this.core = core;
        this.phial = phial;
        this.blankSeed = blankSeed;
    }

    private static ItemStack[] concat(ItemStack[] a, ItemStack[] b) {
        ItemStack[] r = new ItemStack[a.length + b.length];
        System.arraycopy(a, 0, r, 0, a.length);
        System.arraycopy(b, 0, r, a.length, b.length);
        return r;
    }

    @Override
    public boolean matches(ArrayList<ItemStack> input, ItemStack central, World world, EntityPlayer player) {
        LAST.remove();
        if (central == null || getRecipeInput() == null || !areItemStacksEqual(central, getRecipeInput(), true))
            return false;
        if (player != null && research != null
            && !research.isEmpty()
            && !ThaumcraftApiHelper.isResearchComplete(player.getCommandSenderName(), research)) return false;
        Match m = match(input);
        if (m == null) return false;
        LAST.set(m);
        return true;
    }

    /** The seed a set of pedestal items makes, or null if they are not a valid Node Seed infusion. */
    public Match match(List<ItemStack> input) {
        List<ItemStack> left = new ArrayList<>();
        for (ItemStack s : input) if (s != null) left.add(s);
        List<ItemStack> used = new ArrayList<>();
        for (ItemStack want : core) {
            ItemStack found = null;
            for (ItemStack s : left) if (areItemStacksEqual(s, want, true)) {
                found = s;
                break;
            }
            if (found == null) return null;
            left.remove(found);
            used.add(want.copy());
        }
        // everything else must be filled phials of one aspect each
        Map<Aspect, Integer> count = new LinkedHashMap<>();
        for (ItemStack s : left) {
            Aspect a = phialAspect(s);
            if (a == null) return null;
            int n = count.getOrDefault(a, 0) + 1;
            if (n * PER_PHIAL > MAX_PER_ASPECT) return null;
            count.put(a, n);
            ItemStack c = s.copy();
            c.stackSize = 1;
            used.add(c);
        }
        if (left.isEmpty() || left.size() > MAX_PHIALS) return null;
        AspectList node = new AspectList();
        for (Map.Entry<Aspect, Integer> e : count.entrySet()) node.add(e.getKey(), e.getValue() * PER_PHIAL);
        return new Match(used.toArray(new ItemStack[0]), ItemNodeSeed.withAspects(blankSeed, node), node, left.size());
    }

    /** The aspect of a filled phial holding one aspect, else null. */
    public Aspect phialAspect(ItemStack s) {
        if (s == null || s.getItem() != phial.getItem()
            || s.getItemDamage() != phial.getItemDamage()
            || !(s.getItem() instanceof IEssentiaContainerItem c)) return null;
        AspectList al = c.getAspects(s);
        if (al == null || al.size() != 1) return null;
        Aspect a = al.getAspects()[0];
        return a != null && al.getAmount(a) > 0 ? a : null;
    }

    /** The match this thread's last {@link #matches} call made (null if none). */
    public static Match last() {
        return LAST.get();
    }

    @Override
    public ItemStack[] getComponents() {
        Match m = LAST.get();
        return m != null ? m.components : super.getComponents();
    }

    @Override
    public Object getRecipeOutput(ItemStack input) {
        Match m = LAST.get();
        return m != null ? m.output.copy() : super.getRecipeOutput(input);
    }

    @Override
    public int getInstability(ItemStack input) {
        Match m = LAST.get();
        return BASE_INSTABILITY + (m != null ? m.phials / 2 : 1);
    }

    /** The matrix's last question: the match has been used up, forget it. */
    @Override
    public AspectList getAspects(ItemStack input) {
        LAST.remove();
        return super.getAspects(input);
    }
}
