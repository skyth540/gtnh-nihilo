package com.skyth.gtnhnihilo;

import java.lang.reflect.Field;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFireworkStarterFX;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.MinecraftForge;

import com.skyth.gtnhnihilo.client.BiomeShrineRenderer;
import com.skyth.gtnhnihilo.client.ColouredBolt;
import com.skyth.gtnhnihilo.client.ColouredBoltRenderer;
import com.skyth.gtnhnihilo.client.ContentsRenderer;
import com.skyth.gtnhnihilo.client.GuiPeltierLink;
import com.skyth.gtnhnihilo.client.RitualSky;
import com.skyth.gtnhnihilo.client.ShapedBlockRenderer;
import com.skyth.gtnhnihilo.client.ThrownBlockRenderer;
import com.skyth.gtnhnihilo.client.Tooltips;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.content.TileBarrel;
import com.skyth.gtnhnihilo.content.TileCrucible;
import com.skyth.gtnhnihilo.content.TileSluice;
import com.skyth.gtnhnihilo.living.ChunkBiomes;
import com.skyth.gtnhnihilo.living.ThrownBlock;
import com.skyth.gtnhnihilo.living.TileBiomeShrine;
import com.skyth.gtnhnihilo.nei.ritual.RitualPreview;
import com.skyth.gtnhnihilo.peltier.PeltierNet;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public class ClientProxy extends CommonProxy {

    /** EntityFireworkStarterFX.fireworkAge, its first int field in both dev and obfuscated names. */
    private static final Field FIREWORK_AGE = fireworkAge();

    private static Field fireworkAge() {
        for (Field f : EntityFireworkStarterFX.class.getDeclaredFields()) if (f.getType() == int.class) {
            f.setAccessible(true);
            return f;
        }
        return null;
    }

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        FMLCommonHandler.instance()
            .bus()
            .register(new ReloadTicker());
        MinecraftForge.EVENT_BUS.register(new RitualSky.Fog());
        SkyContent.shapedRenderId = RenderingRegistry.getNextAvailableRenderId();
        super.preInit(event);
        RenderingRegistry.registerBlockHandler(new ShapedBlockRenderer(SkyContent.shapedRenderId));
        RenderingRegistry.registerEntityRenderingHandler(ThrownBlock.class, new ThrownBlockRenderer());
        RenderingRegistry.registerEntityRenderingHandler(ColouredBolt.class, new ColouredBoltRenderer());
        ContentsRenderer contents = new ContentsRenderer();
        ClientRegistry.bindTileEntitySpecialRenderer(TileSluice.class, contents);
        ClientRegistry.bindTileEntitySpecialRenderer(TileBarrel.class, contents);
        ClientRegistry.bindTileEntitySpecialRenderer(TileCrucible.class, contents);
        ClientRegistry.bindTileEntitySpecialRenderer(TileBiomeShrine.class, new BiomeShrineRenderer());
        MinecraftForge.EVENT_BUS.register(new Tooltips());
        if (Loader.isModLoaded("blockrenderer6343")) RitualPreview.registerInfo();
    }

    @Override
    public void burst(double x, double y, double z, NBTTagCompound fireworks) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.func_152344_a(() -> {
            if (mc.theWorld == null || fireworks == null) return;
            // the burst's own blast sound plays on its first tick: start it one tick in, after a blank explosion
            // (bursts go off on even ticks), so only the shrine's TNT booms are heard
            NBTTagList real = fireworks.getTagList("Explosions", 10), list = new NBTTagList();
            list.appendTag(new NBTTagCompound());
            for (int i = 0; i < real.tagCount(); i++) list.appendTag(real.getCompoundTagAt(i));
            NBTTagCompound tag = new NBTTagCompound();
            tag.setTag("Explosions", list);
            EntityFireworkStarterFX fx = new EntityFireworkStarterFX(
                mc.theWorld,
                x,
                y,
                z,
                0,
                0,
                0,
                mc.effectRenderer,
                tag);
            try {
                if (FIREWORK_AGE != null) FIREWORK_AGE.setInt(fx, 1);
            } catch (IllegalAccessException e) {
                GTNHNihilo.LOG.debug("firework age", e);
            }
            mc.effectRenderer.addEffect(fx);
        });
    }

    @Override
    public void colouredBolt(double x, double y, double z, int colour, int linger) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.func_152344_a(() -> {
            if (mc.theWorld == null) return;
            ColouredBolt b = new ColouredBolt(mc.theWorld, x, y, z, colour);
            b.linger(linger);
            mc.theWorld.addWeatherEffect(b);
        });
    }

    private static int rendererReloadTicks;

    /** Counts down to the renderer reload a biome change asks for. */
    public static final class ReloadTicker {

        @SubscribeEvent
        public void tick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            RitualSky.tick();
            if (rendererReloadTicks == 0 || --rendererReloadTicks > 0) return;
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.renderGlobal != null && mc.theWorld != null) mc.renderGlobal.loadRenderers();
        }
    }

    @Override
    public void shrineRitual(TileBiomeShrine t) {
        RitualSky.track(t);
    }

    @Override
    public void chunkBiome(int cx, int cz, int biomeId) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.func_152344_a(() -> {
            // scheduled tasks swallow exceptions, so report them
            try {
                if (mc.theWorld != null) ChunkBiomes.setChunkBiomeClient(mc.theWorld, cx, cz, biomeId);
                // once the ritual's chunks are all written, rebuild everything in view (as F3+A does): Angelica's own
                // biome rebuild doesn't pick up EndlessIDs' biomes, and only a full rebuild blends them in
                // (a few ticks later, so every chunk of the ritual has arrived)
                rendererReloadTicks = 3;
            } catch (Throwable e) {
                GTNHNihilo.LOG.error("biome redraw failed for chunk " + cx + "," + cz, e);
            }
        });
    }

    @Override
    public void peltierScreen(PeltierNet.Screen m) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen instanceof GuiPeltierLink g && g.isFor(m)) g.refresh(m);
        else if (m.open) mc.displayGuiScreen(new GuiPeltierLink(m));
    }
}
