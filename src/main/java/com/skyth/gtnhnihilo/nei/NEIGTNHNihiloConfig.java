package com.skyth.gtnhnihilo.nei;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.Tags;
import com.skyth.gtnhnihilo.content.DimensionAirs;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.content.SkyFluids;
import com.skyth.gtnhnihilo.content.SluiceTier;
import com.skyth.gtnhnihilo.living.SkyLiving;
import com.skyth.gtnhnihilo.nei.ritual.RitualPreview;
import com.skyth.gtnhnihilo.peltier.BlockBiomeDisplay;
import com.skyth.gtnhnihilo.peltier.SkyPeltier;
import com.skyth.gtnhnihilo.recipe.SkyRecipeMaps;

import codechicken.nei.CollapsibleItems;
import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import codechicken.nei.api.ItemFilter;
import cpw.mods.fml.common.Loader;

/** Our part of NEI: what to hide, item groups, and our blocks as catalysts on the GT-made recipe pages. */
public class NEIGTNHNihiloConfig implements IConfigureNEI {

    @Override
    public void loadConfig() {
        // the Peltier calculator's biome icons
        if (SkyPeltier.biomeDisplay != null) for (int m = 0; m < BlockBiomeDisplay.NAMES.length; m++)
            API.hideItem(new ItemStack(SkyPeltier.biomeDisplay, 1, m));
        for (Block b : SkyFluids.FLUID_BLOCKS) API.hideItem(new ItemStack(b)); // NEI shows the fluids themselves
        joinBucketGroup();
        groups();
        // ritual structures on the Multiblock Structure tab
        if (Loader.isModLoaded("blockrenderer6343")) RitualPreview.register();
        if (DimensionAirs.INTAKE != null) for (ItemStack hatch : DimensionAirs.hatches())
            API.addRecipeCatalyst(hatch, DimensionAirs.INTAKE.unlocalizedName);
        if (SkyContent.sluice == null) return; // sieving off
        for (int t = 0; t < SluiceTier.COUNT; t++)
            API.addRecipeCatalyst(SkyContent.sluiceStack(t), SkyRecipeMaps.SLUICE.unlocalizedName);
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
        if (SkyFluids.bucket == null) return;
        try {
            Class<?> group = Class.forName("codechicken.nei.CollapsibleItems$GroupItem");
            Field api = CollapsibleItems.class.getDeclaredField("apiGroups");
            Field all = CollapsibleItems.class.getDeclaredField("groups");
            Field filter = group.getField("filter");
            Method setFilter = group.getMethod("setFilter", ItemFilter.class, String.class);
            Constructor<?> make = group.getDeclaredConstructor();
            api.setAccessible(true);
            all.setAccessible(true);
            make.setAccessible(true);
            ItemStack water = new ItemStack(Items.water_bucket);
            Item ours = SkyFluids.bucket;
            ((List<Supplier<Object>>) api.get(null)).add(() -> {
                try {
                    for (Object g : (List<Object>) all.get(null)) {
                        ItemFilter old = (ItemFilter) filter.get(g);
                        if (old == null || !old.matches(water)) continue;
                        ItemFilter widened = st -> old.matches(st) || st != null && st.getItem() == ours;
                        filter.set(g, widened);
                        break;
                    }
                    Object none = make.newInstance();
                    ItemFilter nothing = st -> false;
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
        group("sluices", item(SkyContent.sluice));
        group(
            "crushed",
            item(SkyContent.crushed),
            item(SkyContent.twilightGravel),
            item(SkyContent.dust),
            item(SkyContent.rubble));
        group("meshes", SkyContent.mesh);
        group("tiny_dusts", (Item) Item.itemRegistry.getObject("gtnhnihilo:tiny_dust"));
        group("catalysts", SkyLiving.biomeCatalyst);
        group("beacons", (Item) Item.itemRegistry.getObject("gtnhnihilo:dungeon_beacon"));
    }

    private static Item item(Block b) {
        return b == null ? null : Item.getItemFromBlock(b);
    }

    private static void group(String name, Item... items) {
        List<ItemStack> l = new ArrayList<>();
        for (Item item : items) if (item != null) item.getSubItems(item, null, l);
        if (l.size() < 2) return;
        // the NEI we build against predates addCollapsibleGroup: call it by name
        try {
            Object g = API.class.getMethod("addCollapsibleGroup", Iterable.class)
                .invoke(null, l);
            g.getClass()
                .getMethod("setName", String.class)
                .invoke(g, StatCollector.translateToLocal("gtnhnihilo.nei.group." + name));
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
