package com.skyth.gtnhnihilo;

import com.skyth.gtnhnihilo.client.ContentsRenderer;
import com.skyth.gtnhnihilo.client.ShapedBlockRenderer;
import com.skyth.gtnhnihilo.content.SkyContent;
import com.skyth.gtnhnihilo.content.TileBarrel;
import com.skyth.gtnhnihilo.content.TileCrucible;
import com.skyth.gtnhnihilo.content.TileSluice;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new ReloadTicker());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new com.skyth.gtnhnihilo.client.RitualSky.Fog());
        SkyContent.shapedRenderId = RenderingRegistry.getNextAvailableRenderId();
        super.preInit(event);
        RenderingRegistry.registerBlockHandler(new ShapedBlockRenderer(SkyContent.shapedRenderId));
        RenderingRegistry.registerEntityRenderingHandler(
            com.skyth.gtnhnihilo.living.ThrownBlock.class,
            new com.skyth.gtnhnihilo.client.ThrownBlockRenderer());
        RenderingRegistry.registerEntityRenderingHandler(
            com.skyth.gtnhnihilo.client.ColouredBolt.class,
            new com.skyth.gtnhnihilo.client.ColouredBoltRenderer());
        ContentsRenderer contents = new ContentsRenderer();
        ClientRegistry.bindTileEntitySpecialRenderer(TileSluice.class, contents);
        ClientRegistry.bindTileEntitySpecialRenderer(TileBarrel.class, contents);
        ClientRegistry.bindTileEntitySpecialRenderer(TileCrucible.class, contents);
        ClientRegistry.bindTileEntitySpecialRenderer(
            com.skyth.gtnhnihilo.living.TileBiomeShrine.class,
            new com.skyth.gtnhnihilo.client.BiomeShrineRenderer());
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new com.skyth.gtnhnihilo.client.Tooltips());
        if (cpw.mods.fml.common.Loader.isModLoaded("blockrenderer6343"))
            com.skyth.gtnhnihilo.nei.ritual.RitualPreview.registerInfo();
    }

    @Override
    public void burst(double x, double y, double z, net.minecraft.nbt.NBTTagCompound fireworks) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        mc.func_152344_a(() -> {
            if (mc.theWorld == null || fireworks == null) return;
            // the burst's own blast sound plays on its first tick: start it one tick in, after a blank explosion
            // (bursts go off on even ticks), so only the shrine's TNT booms are heard
            net.minecraft.nbt.NBTTagList real = fireworks.getTagList("Explosions", 10),
                list = new net.minecraft.nbt.NBTTagList();
            list.appendTag(new net.minecraft.nbt.NBTTagCompound());
            for (int i = 0; i < real.tagCount(); i++) list.appendTag(real.getCompoundTagAt(i));
            net.minecraft.nbt.NBTTagCompound tag = new net.minecraft.nbt.NBTTagCompound();
            tag.setTag("Explosions", list);
            net.minecraft.client.particle.EntityFireworkStarterFX fx = new net.minecraft.client.particle.EntityFireworkStarterFX(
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
                for (java.lang.reflect.Field f : net.minecraft.client.particle.EntityFireworkStarterFX.class
                    .getDeclaredFields()) if (f.getType() == int.class) {
                        f.setAccessible(true);
                        f.setInt(fx, 1); // fireworkAge
                        break;
                    }
            } catch (Exception e) {
                GTNHNihilo.LOG.debug("firework age", e);
            }
            mc.effectRenderer.addEffect(fx);
        });
    }

    @Override
    public void colouredBolt(double x, double y, double z, int colour, int linger) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        mc.func_152344_a(() -> {
            if (mc.theWorld == null) return;
            com.skyth.gtnhnihilo.client.ColouredBolt b = new com.skyth.gtnhnihilo.client.ColouredBolt(
                mc.theWorld,
                x,
                y,
                z,
                colour);
            b.linger(linger);
            mc.theWorld.addWeatherEffect(b);
        });
    }

    private static int rendererReloadTicks;

    /** Counts down to the renderer reload a biome change asks for. */
    public static final class ReloadTicker {

        @cpw.mods.fml.common.eventhandler.SubscribeEvent
        public void tick(cpw.mods.fml.common.gameevent.TickEvent.ClientTickEvent e) {
            if (e.phase != cpw.mods.fml.common.gameevent.TickEvent.Phase.END) return;
            com.skyth.gtnhnihilo.client.RitualSky.tick();
            if (rendererReloadTicks <= 0) return;
            if (--rendererReloadTicks > 0) return;
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
            if (mc.renderGlobal != null && mc.theWorld != null) mc.renderGlobal.loadRenderers();
        }
    }

    @Override
    public void shrineRitual(com.skyth.gtnhnihilo.living.TileBiomeShrine t) {
        com.skyth.gtnhnihilo.client.RitualSky.track(t);
    }

    @Override
    public void chunkBiome(int cx, int cz, int biomeId) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        mc.func_152344_a(() -> {
            // scheduled tasks swallow exceptions, so report them
            try {
                if (mc.theWorld != null)
                    com.skyth.gtnhnihilo.living.MTEBiomeChanger.setChunkBiomeClient(mc.theWorld, cx, cz, biomeId);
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
    public void peltierScreen(com.skyth.gtnhnihilo.peltier.PeltierNet.Screen m) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        if (mc.currentScreen instanceof com.skyth.gtnhnihilo.client.GuiPeltierLink g && g.isFor(m)) g.refresh(m);
        else mc.displayGuiScreen(new com.skyth.gtnhnihilo.client.GuiPeltierLink(m));
    }
}
