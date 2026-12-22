package com.skyth.gtnhnihilo.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.oredict.OreDictionary;

import com.skyth.gtnhnihilo.content.SkyContent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Reclamation Bone Meal is made in the world, not in a grid: drop one bone meal, one apatite dust, one dirt, one
 * sapling and one redstone dust into water, close together, and they bind into one Reclamation Bone Meal. Each
 * ingredient must be a single item: a stack of two or more of any of them nearby and nothing happens, so it can't be
 * made in
 * bulk. There is no machine recipe either: it stands in for the grind of exploring (droppers or AE2 annihilation /
 * formation planes can feed the water for anyone who wants more). Redstone (gravel washed with a Flint Mesh) is the
 * gate.
 */
public class InWaterCrafting {

    /** One ingredient: the stack NEI shows and the test. */
    public static final class Ingredient {

        public final ItemStack display;
        final Predicate<ItemStack> test;

        Ingredient(ItemStack display, Predicate<ItemStack> test) {
            this.display = display;
            this.test = test;
        }
    }

    public static final List<Ingredient> RECLAMATION = new ArrayList<>();
    /** How far around the bone meal the other items may float (blocks). */
    public static final double REACH = 1.5;
    private static final int EVERY_TICKS = 10;

    private int tick;

    public static void init() {
        RECLAMATION.clear();
        RECLAMATION.add(
            new Ingredient(new ItemStack(Items.dye, 1, 15), s -> s.getItem() == Items.dye && s.getItemDamage() == 15));
        RECLAMATION.add(ore("dustApatite"));
        RECLAMATION.add(
            new Ingredient(
                new ItemStack(Blocks.dirt),
                s -> s.getItem() == Item.getItemFromBlock(Blocks.dirt) && s.getItemDamage() == 0));
        RECLAMATION.add(ore("treeSapling"));
        int redstone = OreDictionary.getOreID("dustRedstone");
        RECLAMATION.add(
            new Ingredient(new ItemStack(Items.redstone), s -> s.getItem() == Items.redstone || hasOre(s, redstone)));
    }

    private static Ingredient ore(String name) {
        List<ItemStack> ores = OreDictionary.getOres(name);
        ItemStack display = ores.isEmpty() ? new ItemStack(Blocks.sapling)
            : ores.get(0)
                .copy();
        if (display.getItemDamage() == OreDictionary.WILDCARD_VALUE) display.setItemDamage(0);
        display.stackSize = 1;
        int id = OreDictionary.getOreID(name);
        return new Ingredient(display, s -> hasOre(s, id));
    }

    private static boolean hasOre(ItemStack s, int id) {
        for (int i : OreDictionary.getOreIDs(s)) if (i == id) return true;
        return false;
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ++tick % EVERY_TICKS != 0) return;
        for (WorldServer w : DimensionManager.getWorlds()) craftAll(w);
    }

    /** Runs every in-water craft in this world once. Returns how many Reclamation Bone Meal were made. */
    public static int craftAll(World w) {
        if (RECLAMATION.isEmpty()) return 0;
        List<EntityItem> triggers = new ArrayList<>();
        // the bone meal is the trigger: comparing its item is the cheapest check, and few dropped items pass it
        Predicate<ItemStack> boneMeal = RECLAMATION.get(0).test;
        for (Object o : w.loadedEntityList) if (o instanceof EntityItem ei && !ei.isDead) {
            ItemStack s = ei.getEntityItem();
            if (boneMeal.test(s) && s.stackSize == 1 && inWater(w, ei)) triggers.add(ei);
        }
        int made = 0;
        for (EntityItem t : triggers) if (!t.isDead && tryCraft(w, t)) made++;
        return made;
    }

    static boolean inWater(World w, Entity e) {
        return w
            .getBlock(
                MathHelper.floor_double(e.posX),
                MathHelper.floor_double(e.posY + 0.1),
                MathHelper.floor_double(e.posZ))
            .getMaterial() == Material.water;
    }

    private static boolean tryCraft(World w, EntityItem trigger) {
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
            trigger.posX - REACH,
            trigger.posY - REACH,
            trigger.posZ - REACH,
            trigger.posX + REACH,
            trigger.posY + REACH,
            trigger.posZ + REACH);
        List<?> near = w.getEntitiesWithinAABB(EntityItem.class, box);
        EntityItem[] found = new EntityItem[RECLAMATION.size()];
        for (Object o : near) {
            EntityItem ei = (EntityItem) o;
            if (ei.isDead) continue;
            ItemStack s = ei.getEntityItem();
            for (int i = 0; i < found.length; i++) {
                if (!RECLAMATION.get(i).test.test(s)) continue;
                // one of each, single items only: a stack, or a second one of the same ingredient, stops it
                if (s.stackSize != 1 || found[i] != null) return false;
                if (!inWater(w, ei)) return false;
                found[i] = ei;
                break;
            }
        }
        for (EntityItem f : found) if (f == null) return false;
        for (EntityItem f : found) f.setDead();
        EntityItem out = new EntityItem(
            w,
            trigger.posX,
            trigger.posY,
            trigger.posZ,
            new ItemStack(SkyContent.reclamationBoneMeal));
        out.motionX = out.motionZ = 0;
        out.motionY = 0.2;
        out.delayBeforeCanPickup = 10;
        w.spawnEntityInWorld(out);
        int x = MathHelper.floor_double(trigger.posX), y = MathHelper.floor_double(trigger.posY),
            z = MathHelper.floor_double(trigger.posZ);
        w.playAuxSFX(2005, x, y, z, 0); // bone meal sparkles
        w.playSoundEffect(trigger.posX, trigger.posY, trigger.posZ, "game.neutral.swim.splash", 0.4f, 1.2f);
        return true;
    }
}
