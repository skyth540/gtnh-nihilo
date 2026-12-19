package com.skyth.gtnhnihilo.nei;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.Tags;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.recipe.SkyRecipeMaps;

import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;

/** Puts our blocks on the GT-made NEI pages as catalysts (the blocks to click for "uses"). */
public class NEIGTNHNihiloConfig implements IConfigureNEI {

    @Override
    public void loadConfig() {
        // the Peltier calculator's biome icons
        if (com.skyth.gtnhnihilo.peltier.SkyPeltier.biomeDisplay != null)
            for (int m = 0; m < com.skyth.gtnhnihilo.peltier.BlockBiomeDisplay.NAMES.length; m++)
                API.hideItem(new ItemStack(com.skyth.gtnhnihilo.peltier.SkyPeltier.biomeDisplay, 1, m));
        for (net.minecraft.block.Block b : com.skyth.gtnhnihilo.content.SkyFluids.FLUID_BLOCKS)
            API.hideItem(new ItemStack(b)); // world blocks; NEI shows the fluids themselves
        joinBucketGroup();
        groups();
        if (com.skyth.gtnhnihilo.living.SkyLiving.shrine != null) {
            // the ritual replaced the Biome Changer machines
            API.addRecipeCatalyst(
                new ItemStack(com.skyth.gtnhnihilo.living.SkyLiving.shrine),
                com.skyth.gtnhnihilo.living.SkyLiving.BIOME_CHANGER.unlocalizedName);
            for (ItemStack m : com.skyth.gtnhnihilo.living.SkyLiving.BIOME_CHANGERS) if (m != null) {
                API.hideItem(m);
                try {
                    API.class.getMethod("removeRecipeCatalyst", ItemStack.class, String.class)
                        .invoke(null, m, com.skyth.gtnhnihilo.living.SkyLiving.BIOME_CHANGER.unlocalizedName);
                } catch (ReflectiveOperationException ignored) {}
            }
        }
        if (cpw.mods.fml.common.Loader.isModLoaded("blockrenderer6343"))
            com.skyth.gtnhnihilo.nei.ritual.RitualPreview.register(); // ritual structures on the Multiblock Structure
                                                                      // tab
        if (SkyContent.sluice == null) return; // sieving off
        // every sluice tier (its tooltip lists the best mesh it takes and what it adds)
        for (int t = 0; t < com.skyth.gtnhnihilo.content.SluiceTier.COUNT; t++) {
            if (com.skyth.gtnhnihilo.content.SluiceTier.retired(t)) API.hideItem(SkyContent.sluiceStack(t));
            else API.addRecipeCatalyst(SkyContent.sluiceStack(t), SkyRecipeMaps.SLUICE.unlocalizedName);
        }
        API.addRecipeCatalyst(new ItemStack(SkyContent.barrel, 1, 0), SkyRecipeMaps.BARREL.unlocalizedName);
        API.addRecipeCatalyst(new ItemStack(SkyContent.barrel, 1, 1), SkyRecipeMaps.BARREL.unlocalizedName);
        API.addRecipeCatalyst(new ItemStack(SkyContent.crucible, 1, 0), SkyRecipeMaps.CRUCIBLE.unlocalizedName);
        API.addRecipeCatalyst(new ItemStack(SkyContent.crucible, 1, 1), SkyRecipeMaps.CRUCIBLE_FIRED.unlocalizedName);
        API.addRecipeCatalyst(new ItemStack(SkyContent.crucible, 1, 1), SkyRecipeMaps.CRUCIBLE_HEAT.unlocalizedName);
    }

    /**
     * Our buckets go into NEI's collapsible bucket group (GTNH's {@code collapsibleitems.cfg} lists mods by name, and a
     * group of our own would stand apart). NEI rebuilds its groups from the file, then calls the API groups: ours finds
     * the group holding the water bucket, widens its filter to our bucket and adds nothing itself.
     */
    @SuppressWarnings("unchecked")
    private static void joinBucketGroup() {
        if (com.skyth.gtnhnihilo.content.SkyFluids.bucket == null) return;
        try {
            Class<?> items = codechicken.nei.CollapsibleItems.class;
            Class<?> group = Class.forName("codechicken.nei.CollapsibleItems$GroupItem");
            java.lang.reflect.Field api = items.getDeclaredField("apiGroups");
            java.lang.reflect.Field all = items.getDeclaredField("groups");
            java.lang.reflect.Field filter = group.getField("filter");
            java.lang.reflect.Method setFilter = group
                .getMethod("setFilter", codechicken.nei.api.ItemFilter.class, String.class);
            java.lang.reflect.Constructor<?> make = group.getDeclaredConstructor();
            api.setAccessible(true);
            all.setAccessible(true);
            make.setAccessible(true);
            ItemStack water = new ItemStack(net.minecraft.init.Items.water_bucket);
            net.minecraft.item.Item ours = com.skyth.gtnhnihilo.content.SkyFluids.bucket;
            ((java.util.List<java.util.function.Supplier<Object>>) api.get(null)).add(() -> {
                try {
                    for (Object g : (java.util.List<Object>) all.get(null)) {
                        codechicken.nei.api.ItemFilter old = (codechicken.nei.api.ItemFilter) filter.get(g);
                        if (old == null || !old.matches(water)) continue;
                        codechicken.nei.api.ItemFilter widened = st -> old.matches(st)
                            || st != null && st.getItem() == ours;
                        filter.set(g, widened);
                        break;
                    }
                    Object none = make.newInstance();
                    codechicken.nei.api.ItemFilter nothing = st -> false;
                    setFilter.invoke(none, nothing, "gtnhnihilo-none");
                    return none;
                } catch (ReflectiveOperationException e) {
                    throw new RuntimeException(e);
                }
            });
        } catch (ReflectiveOperationException | RuntimeException e) {
            GTNHNihilo.LOG.warn("NEI: couldn't put our buckets in the bucket group ({})", e.toString());
        }
    }

    /** Like the buckets and hoes: one collapsible box each for our item families. */
    private static void groups() {
        // the sluice tiers are spread over several blocks
        java.util.List<Item> sluices = new java.util.ArrayList<>();
        for (net.minecraft.block.Block b : SkyContent.SLUICES) {
            Item i = b == null ? null : Item.getItemFromBlock(b);
            if (i != null && !sluices.contains(i)) sluices.add(i);
        }
        group("gtnhnihilo.nei.group.sluices", sluices.toArray(new Item[0]));
        group(
            "gtnhnihilo.nei.group.crushed",
            item(SkyContent.crushed),
            item(SkyContent.twilightGravel),
            item(SkyContent.dust),
            item(SkyContent.rubble));
        group("gtnhnihilo.nei.group.meshes", SkyContent.mesh);
        group("gtnhnihilo.nei.group.catalysts", com.skyth.gtnhnihilo.living.SkyLiving.biomeCatalyst);
        group("gtnhnihilo.nei.group.beacons", (Item) Item.itemRegistry.getObject("gtnhnihilo:dungeon_beacon"));
    }

    private static Item item(net.minecraft.block.Block b) {
        return b == null ? null : Item.getItemFromBlock(b);
    }

    @SuppressWarnings("unchecked")
    private static void group(String name, Item... items) {
        java.util.List<ItemStack> l = new java.util.ArrayList<>();
        for (Item item : items) if (item != null) item.getSubItems(item, null, l);
        if (l.size() < 2) return;
        // the NEI we build against predates addCollapsibleGroup: call it by name
        try {
            Object g = API.class.getMethod("addCollapsibleGroup", Iterable.class)
                .invoke(null, l);
            g.getClass()
                .getMethod("setName", String.class)
                .invoke(g, net.minecraft.util.StatCollector.translateToLocal(name));
        } catch (ReflectiveOperationException e) {
            GTNHNihilo.LOG.warn("NEI: no collapsible group for {} ({})", name, e.toString());
        }
    }

    @Override
    public String getName() {
        return GTNHNihilo.MODID;
    }

    @Override
    public String getVersion() {
        return Tags.VERSION;
    }
}
