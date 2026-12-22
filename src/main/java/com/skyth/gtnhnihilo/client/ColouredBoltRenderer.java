package com.skyth.gtnhnihilo.client;

import java.util.Random;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

/**
 * A jagged bolt from high above down to the strike point: a white-hot core inside glowing layers of the bolt's
 * colour, with a few forks.
 */
public class ColouredBoltRenderer extends Render {

    private static final int SEGMENTS = 10;
    private static final double HEIGHT = 96;
    /** Outer glow to core, wide and coloured to thin and nearly white: half width, alpha, how far towards white. */
    private static final float[][] LAYERS = { { 0.55F, 0.18F, 0F }, { 0.32F, 0.35F, 0.15F }, { 0.16F, 0.6F, 0.4F },
        { 0.06F, 0.9F, 0.8F } }, FORK_LAYERS = { { 0.21F, 0.25F, 0.1F }, { 0.056F, 0.7F, 0.6F } };
    private static final int[][] CORNERS = { { -1, -1 }, { 1, -1 }, { 1, 1 }, { -1, 1 } };

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
        if (!(e instanceof ColouredBolt b)) return;
        Random rand = new Random(b.boltVertex);
        // the main path, top to bottom
        double[] px = new double[SEGMENTS + 1], pz = new double[SEGMENTS + 1];
        for (int i = 1; i < SEGMENTS; i++) {
            px[i] = px[i - 1] + (rand.nextDouble() - 0.5) * 3.0;
            pz[i] = pz[i - 1] + (rand.nextDouble() - 0.5) * 3.0;
        }
        px[SEGMENTS] = pz[SEGMENTS] = 0; // ends on the strike point
        px[0] = px[1] * 0.5;
        pz[0] = pz[1] * 0.5;

        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        strips(LAYERS, b, x, y + HEIGHT, z, px, pz);
        // forks off the upper part of the bolt
        for (int f = 0; f < 3; f++) {
            int from = 1 + rand.nextInt(SEGMENTS / 2);
            int len = 2 + rand.nextInt(3);
            double[] fx = new double[len + 1], fz = new double[len + 1];
            fx[0] = px[from];
            fz[0] = pz[from];
            double dx = (rand.nextDouble() - 0.5) * 4, dz = (rand.nextDouble() - 0.5) * 4;
            for (int i = 1; i <= len; i++) {
                fx[i] = fx[i - 1] + dx + (rand.nextDouble() - 0.5) * 2;
                fz[i] = fz[i - 1] + dz + (rand.nextDouble() - 0.5) * 2;
            }
            strips(FORK_LAYERS, b, x, y + HEIGHT * (1 - from / (double) SEGMENTS), z, fx, fz);
        }
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    /** One path in every layer: a square tube through the points, going down a segment per point from top. */
    private static void strips(float[][] layers, ColouredBolt b, double x, double top, double z, double[] px,
        double[] pz) {
        float r = (b.colour >> 16 & 255) / 255F, g = (b.colour >> 8 & 255) / 255F, bl = (b.colour & 255) / 255F;
        double step = HEIGHT / SEGMENTS;
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        for (float[] l : layers) {
            float w = l[0], white = l[2];
            t.setColorRGBA_F(r + (1 - r) * white, g + (1 - g) * white, bl + (1 - bl) * white, l[1] * b.alpha());
            for (int i = 0; i + 1 < px.length; i++) {
                double y0 = top - i * step, y1 = y0 - step;
                for (int c = 0; c < 4; c++) {
                    int[] c0 = CORNERS[c], c1 = CORNERS[(c + 1) % 4];
                    t.addVertex(x + px[i] + c0[0] * w, y0, z + pz[i] + c0[1] * w);
                    t.addVertex(x + px[i] + c1[0] * w, y0, z + pz[i] + c1[1] * w);
                    t.addVertex(x + px[i + 1] + c1[0] * w, y1, z + pz[i + 1] + c1[1] * w);
                    t.addVertex(x + px[i + 1] + c0[0] * w, y1, z + pz[i + 1] + c0[1] * w);
                }
            }
        }
        t.draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return null;
    }
}
