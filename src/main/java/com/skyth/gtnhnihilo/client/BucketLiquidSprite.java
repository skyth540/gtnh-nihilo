package com.skyth.gtnhnihilo.client;

import java.awt.image.BufferedImage;
import java.io.InputStream;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.util.ResourceLocation;

import com.skyth.gtnhnihilo.GTNHNihilo;

/**
 * Our fluid buckets, cut from whatever bucket textures are loaded (Modernity's or vanilla's): the water bucket with its
 * water recoloured. Two sprites: the water bucket itself ({@code base}, lip and rim included) and its water in grey,
 * shaded like that water, for the fluid's colour to tint. Falls back to the plain empty bucket and our drawn overlay.
 */
public class BucketLiquidSprite extends TextureAtlasSprite {

    private final boolean base;

    /** {@code base}: the bucket (render pass 0); otherwise the liquid (pass 1). */
    public BucketLiquidSprite(String name, boolean base) {
        super(name);
        this.base = base;
    }

    @Override
    public boolean hasCustomLoader(IResourceManager manager, ResourceLocation location) {
        return true;
    }

    /** False = loaded (Forge's convention). */
    @Override
    public boolean load(IResourceManager manager, ResourceLocation location) {
        BufferedImage img = null;
        try {
            img = cut(
                read(manager, "minecraft", "textures/items/bucket_water.png"),
                read(manager, "minecraft", "textures/items/bucket_empty.png"),
                base);
        } catch (Exception e) {
            GTNHNihilo.LOG
                .warn("Bucket liquid: couldn't read the bucket textures ({}), using the drawn one", e.toString());
        }
        try {
            if (img == null) img = base ? read(manager, "minecraft", "textures/items/bucket_empty.png")
                : read(manager, "gtnhnihilo", "textures/items/bucket_fluid_overlay.png");
            BufferedImage[] mips = new BufferedImage[1 + Minecraft.getMinecraft().gameSettings.mipmapLevels];
            mips[0] = img;
            loadSprite(mips, null, false);
            return false;
        } catch (Exception e) {
            GTNHNihilo.LOG.warn("Bucket liquid: no texture ({})", e.toString());
            return true;
        }
    }

    private static BufferedImage read(IResourceManager m, String domain, String path) throws Exception {
        try (InputStream in = m.getResource(new ResourceLocation(domain, path))
            .getInputStream()) {
            return ImageIO.read(in);
        }
    }

    /**
     * The bucket (the water bucket itself: its lip and rim pixels stay) or the grey liquid: the water bucket's coloured
     * pixels that the empty bucket doesn't have. Null if the two textures don't line up.
     */
    private static BufferedImage cut(BufferedImage water, BufferedImage empty, boolean base) {
        int w = water.getWidth(), h = water.getHeight();
        if (w != empty.getWidth() || h != empty.getHeight() || w < 16 || w % 16 != 0) return null;
        boolean[][] liquid = new boolean[h][w];
        int count = 0, bright = 1;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int a = water.getRGB(x, y), b = empty.getRGB(x, y);
            if (a >>> 24 < 128 || a == b || saturation(a) < 24) continue; // grey lip pixels stay the bucket's
            liquid[y][x] = true;
            bright = Math.max(bright, grey(a));
            count++;
        }
        if (count == 0) return null;
        if (base) return copy(water);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            if (!liquid[y][x]) continue;
            int g = Math.min(255, grey(water.getRGB(x, y)) * 255 / bright);
            out.setRGB(x, y, 0xFF000000 | g << 16 | g << 8 | g);
        }
        return out;
    }

    private static int saturation(int argb) {
        int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
        return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b));
    }

    private static BufferedImage copy(BufferedImage src) {
        BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++)
            for (int x = 0; x < src.getWidth(); x++) out.setRGB(x, y, src.getRGB(x, y));
        return out;
    }

    private static int grey(int argb) {
        return ((argb >> 16 & 255) * 3 + (argb >> 8 & 255) * 6 + (argb & 255)) / 10;
    }
}
