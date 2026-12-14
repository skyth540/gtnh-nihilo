package com.skyth.gtnhnihilo.client;

import java.awt.image.BufferedImage;
import java.io.InputStream;

import javax.imageio.ImageIO;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;

import com.skyth.gtnhnihilo.GTNHNihilo;
import com.skyth.gtnhnihilo.content.BlockCrushed;

/**
 * A crushed stone's icon, made from that stone's own texture when the block atlas is stitched: the stone's colours with
 * gravel's grain on them (each pixel scaled by how light vanilla gravel is there). No new art, and whatever resource
 * pack draws the stone and the gravel draws its crushed block too.
 */
public class CrushedSprite extends TextureAtlasSprite {

    private final java.util.function.Supplier<ItemStack> source;

    private CrushedSprite(String name, java.util.function.Supplier<ItemStack> source) {
        super(name);
        this.source = source;
    }

    public static IIcon register(IIconRegister reg, BlockCrushed.Entry e) {
        return register(reg, "crushed_" + e.name, e::stone);
    }

    /** A crushed-looking icon of any block (rubble: mossy cobblestone, cracked stone bricks). */
    public static IIcon register(IIconRegister reg, String id, java.util.function.Supplier<ItemStack> stone) {
        String name = "gtnhnihilo:" + id;
        if (reg instanceof TextureMap map) {
            CrushedSprite s = new CrushedSprite(name, stone);
            if (map.setTextureEntry(name, s)) return s;
            IIcon have = map.getTextureExtry(name);
            if (have != null) return have;
        }
        return reg.registerIcon("gravel");
    }

    @Override
    public boolean hasCustomLoader(IResourceManager manager, ResourceLocation location) {
        return true;
    }

    /** False = loaded (the atlas then stitches it); true = failed. */
    @Override
    public boolean load(IResourceManager manager, ResourceLocation location) {
        try {
            BufferedImage gravel = read(manager, "minecraft", "gravel");
            BufferedImage stone = stoneImage(manager);
            if (gravel == null) return true;
            if (stone == null) stone = gravel;
            int w = stone.getWidth(), h = Math.min(stone.getHeight(), w); // first frame of an animated texture
            int gw = gravel.getWidth(), gh = Math.min(gravel.getHeight(), gw);
            double mean = 0;
            for (int y = 0; y < gh; y++) for (int x = 0; x < gw; x++) mean += lum(gravel.getRGB(x, y));
            mean = Math.max(1, mean / (gw * gh));
            BufferedImage out = new BufferedImage(w, w, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < w; y++) for (int x = 0; x < w; x++) {
                int s = stone.getRGB(x, Math.min(h - 1, y));
                double f = lum(gravel.getRGB(x * gw / w, y * gh / w)) / mean;
                f = Math.max(0.45, Math.min(1.55, f)) * 0.95; // a touch darker: loose grit, not polished stone
                int r = clamp(((s >> 16) & 255) * f), g = clamp(((s >> 8) & 255) * f), b = clamp((s & 255) * f);
                out.setRGB(x, y, 0xFF000000 | r << 16 | g << 8 | b);
            }
            BufferedImage[] levels = new BufferedImage[1 + Minecraft.getMinecraft().gameSettings.mipmapLevels];
            levels[0] = out;
            loadSprite(levels, null, Minecraft.getMinecraft().gameSettings.anisotropicFiltering > 1);
            return false;
        } catch (Throwable t) {
            GTNHNihilo.LOG.warn("Crushed texture {} failed", getIconName(), t);
            return true;
        }
    }

    /** The stone's top icon, read from its texture file. */
    private BufferedImage stoneImage(IResourceManager manager) {
        ItemStack stone = source.get();
        Block b = stone == null ? null : Block.getBlockFromItem(stone.getItem());
        if (b == null) return null;
        IIcon icon;
        try {
            icon = b.getIcon(1, stone.getItemDamage());
        } catch (Throwable t) {
            return null;
        }
        if (icon == null || icon.getIconName() == null) return null;
        String n = icon.getIconName();
        int c = n.indexOf(':');
        return read(manager, c < 0 ? "minecraft" : n.substring(0, c), c < 0 ? n : n.substring(c + 1));
    }

    private static BufferedImage read(IResourceManager manager, String domain, String path) {
        try (InputStream in = manager.getResource(new ResourceLocation(domain, "textures/blocks/" + path + ".png"))
            .getInputStream()) {
            return ImageIO.read(in);
        } catch (Throwable t) {
            return null;
        }
    }

    private static double lum(int argb) {
        return 0.299 * ((argb >> 16) & 255) + 0.587 * ((argb >> 8) & 255) + 0.114 * (argb & 255);
    }

    private static int clamp(double v) {
        return Math.max(0, Math.min(255, (int) Math.round(v)));
    }
}
