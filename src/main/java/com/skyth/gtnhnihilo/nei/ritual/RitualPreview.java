package com.skyth.gtnhnihilo.nei.ritual;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import com.gtnewhorizon.structurelib.StructureLibAPI;
import com.gtnewhorizon.structurelib.alignment.constructable.IConstructable;
import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.living.BiomeShrine;
import com.skyth.gtnhnihilo.living.SkyLiving;
import com.skyth.gtnhnihilo.living.TileBiomeShrine;

import blockrenderer6343.client.utils.ConstructableData;
import blockrenderer6343.client.utils.GuiSlider;
import blockrenderer6343.integration.nei.GuiMultiblockHandler;
import blockrenderer6343.integration.nei.MultiblockHandler;
import codechicken.nei.api.API;
import codechicken.nei.event.NEIRegisterHandlerInfosEvent;
import codechicken.nei.recipe.HandlerInfo;
import codechicken.nei.recipe.TemplateRecipeHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectSet;

/**
 * Biome Shrine rituals on BlockRenderer6343's "Multiblock Structure" NEI page: the shrine with its catalysts and the
 * rings, 1 to 3 of them on the slider. Uses (U) on a catalyst, the shrine or a ring block opens it.
 */
public final class RitualPreview {

    /** One ritual: the catalyst type it shows. */
    public static final class Ritual implements IConstructable {

        public final int type;

        Ritual(int type) {
            this.type = type;
        }

        /** Built by {@link Gui#placeMultiblock()}, which has the preview world. */
        @Override
        public void construct(ItemStack trigger, boolean hintsOnly) {}

        @Override
        public String[] getStructureDescription(ItemStack trigger) {
            return new String[0];
        }
    }

    static final List<Ritual> ALL = new ArrayList<>();
    private static final Gui GUI = new Gui();

    private RitualPreview() {}

    /** NEI load, only with BlockRenderer6343 and the shrine. */
    public static void register() {
        if (SkyLiving.shrine == null || SkyLiving.biomeCatalyst == null) return;
        for (int t = 0; t < 32; t++) if (BiomeShrine.ring(t) != null) {
            Ritual r = new Ritual(t);
            ALL.add(r);
            ConstructableData d = new ConstructableData();
            d.setMaxTier(BiomeShrine.RINGS.length, Collections.<String>emptyList());
            ConstructableData.addConstructableData(r, d);
        }
        Handler h = new Handler();
        API.registerRecipeHandler(h);
        API.registerUsageHandler(h);
        GTNHNihilo.LOG.info("Ritual previews: {}", ALL.size());
    }

    /** Client init (NEI asks for tab sizes before loading configs). */
    public static void registerInfo() {
        MinecraftForge.EVENT_BUS.register(new Info());
    }

    /** Same page size as BlockRenderer6343's own structure tabs. */
    public static final class Info {

        @SubscribeEvent
        public void onInfos(NEIRegisterHandlerInfosEvent e) {
            e.registerHandlerInfo(
                new HandlerInfo.Builder(Handler.class, "GTNH Nihilo", "gtnhnihilo")
                    .setDisplayStack(new ItemStack(StructureLibAPI.getDefaultHologramItem()))
                    .setHeight(168)
                    .setAllowOverflowX(true)
                    .setAllowOverflowY(true)
                    .setMultipleWidgetsAllowed(false)
                    .setShiftY(6)
                    .build());
        }
    }

    public static final class Handler extends MultiblockHandler {

        public Handler() {
            super(GUI);
        }

        @Override
        public TemplateRecipeHandler newInstance() {
            return new Handler();
        }

        @Override
        public ItemStack getConstructableStack(IConstructable c) {
            return new ItemStack(SkyLiving.shrine);
        }

        @Override
        protected IConstructable[] getAllMultiblocks() {
            return ALL.toArray(new IConstructable[0]);
        }

        /** A catalyst opens its ritual; the shrine all of them; a ring block every ritual that uses it. */
        @Override
        protected ObjectSet<IConstructable> tryLoadingMultiblocks(ItemStack s) {
            ObjectSet<IConstructable> out = new ObjectOpenHashSet<>();
            if (s == null || s.getItem() == null) return out;
            if (s.getItem() == SkyLiving.biomeCatalyst) {
                for (Ritual r : ALL) if (r.type == s.getItemDamage()) out.add(r);
            } else if (Block.getBlockFromItem(s.getItem()) == SkyLiving.shrine) {
                out.addAll(ALL);
            } else {
                for (Ritual r : ALL) for (BiomeShrine.Kind k : BiomeShrine.ring(r.type)) {
                    ItemStack d = k.display();
                    if (d.getItem() == s.getItem() && d.getItemDamage() == s.getItemDamage()) out.add(r);
                }
            }
            return out;
        }
    }

    public static final class Gui extends GuiMultiblockHandler {

        /** What the shown build needs, set by {@link #placeMultiblock()}. */
        private List<ItemStack> needs = java.util.Collections.emptyList();

        /**
         * BlockRenderer lists what the preview's blocks drop, so stone showed as cobblestone and gravel sometimes as
         * flint. List the shrine, its catalysts and the ring blocks themselves instead.
         */
        @Override
        public void setOnIngredientChanged(java.util.function.Consumer<List<ItemStack>> c) {
            super.setOnIngredientChanged(c == null ? null : list -> c.accept(needs.isEmpty() ? list : needs));
        }

        /** The shrine with its catalysts, then rings 1..tier: half of each block, alternating. */
        @Override
        protected void placeMultiblock() {
            if (!(renderingController instanceof Ritual r)) return;
            World w = renderer.world;
            int x = MB_PLACE_POS.x, y = MB_PLACE_POS.y, z = MB_PLACE_POS.z;
            int rings = Math.max(1, Math.min(BiomeShrine.RINGS.length, getBuildTriggerStack().stackSize));
            // C copies these to the player's projector, so one projector builds any number of rings, for this biome
            com.gtnewhorizon.structurelib.alignment.constructable.ChannelDataAccessor
                .setChannelData(getBuildTriggerStack(), com.skyth.gtnhnihilo.living.ShrineBuilder.CHANNEL, rings);
            com.gtnewhorizon.structurelib.alignment.constructable.ChannelDataAccessor
                .setChannelData(getBuildTriggerStack(), com.skyth.gtnhnihilo.living.ShrineBuilder.BIOME, r.type + 1);
            w.setBlock(x, y, z, SkyLiving.shrine, 0, 2);
            TileEntity te = w.getTileEntity(x, y, z);
            if (te instanceof TileBiomeShrine shrine) {
                try {
                    shrine.insert(new ItemStack(SkyLiving.biomeCatalyst, BiomeShrine.CATALYSTS[rings - 1], r.type));
                } catch (RuntimeException ignored) {} // the preview still shows the rings
            }
            BiomeShrine.Kind[] kinds = BiomeShrine.ring(r.type);
            int blocks = 0;
            for (int n = 1; n <= rings; n++) blocks += BiomeShrine.ringPositions(x, y, z, n)
                .size();
            List<ItemStack> list = new java.util.ArrayList<>();
            list.add(new ItemStack(SkyLiving.shrine));
            list.add(new ItemStack(SkyLiving.biomeCatalyst, BiomeShrine.CATALYSTS[rings - 1], r.type));
            for (BiomeShrine.Kind k : kinds) {
                ItemStack s = k.display();
                s.stackSize = blocks / 2;
                list.add(s);
            }
            needs = list;
            for (int n = 1; n <= rings; n++) {
                // half of each block, in a new random order every time the preview is built
                List<int[]> ps = new java.util.ArrayList<>(BiomeShrine.ringPositions(x, y, z, n));
                java.util.Collections.shuffle(ps);
                for (int i = 0; i < ps.size(); i++) {
                    BiomeShrine.Kind k = kinds[i % 2];
                    int[] p = ps.get(i);
                    w.setBlock(p[0], p[1], p[2], k.block, Math.max(0, k.meta), 2);
                }
            }
        }

        @Override
        protected String getMultiblockName() {
            if (renderingController instanceof Ritual r)
                return new ItemStack(SkyLiving.biomeCatalyst, 1, r.type).getDisplayName();
            return super.getMultiblockName();
        }

        /** "Rings" instead of "Tier"; no layer slider (the ritual is one layer). */
        @Override
        protected void initGui() {
            super.initGui();
            String layer = I18n.format("blockrenderer6343.nei.layer");
            allButtons.removeIf(b -> b instanceof GuiSlider s && s != tierSlider && layer.equals(s.name));
            if (tierSlider != null) {
                try {
                    java.lang.reflect.Field f = GuiSlider.class.getField("name");
                    f.setAccessible(true);
                    sun.misc.Unsafe u = unsafe();
                    u.putObject(tierSlider, u.objectFieldOffset(f), "Rings");
                } catch (ReflectiveOperationException | RuntimeException ignored) {}
            }
            // C, like GT's previews: copies the Rings setting to the held Hologram Projector as its "rings" channel
            addButtonInRow("C").setTooltip(I18n.format("blockrenderer6343.multiblock.copy_channels"))
                .setClickAction(() -> blockrenderer6343.client.utils.BRUtil.copyToHologram(getBuildTriggerStack()));
        }

        private static sun.misc.Unsafe unsafe() throws ReflectiveOperationException {
            java.lang.reflect.Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            return (sun.misc.Unsafe) f.get(null);
        }
    }
}
