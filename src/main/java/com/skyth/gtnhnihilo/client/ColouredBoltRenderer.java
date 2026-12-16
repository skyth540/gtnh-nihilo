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

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
        if (!(e instanceof ColouredBolt b)) return;
        float r = (b.colour >> 16 & 255) / 255F, g = (b.colour >> 8 & 255) / 255F, bl = (b.colour & 255) / 255F;
        float fade = b.alpha();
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
        // outer glow to core: wide and coloured, then thin and nearly white
        float[][] layers = { { 0.55F, 0.18F, 0F }, { 0.32F, 0.35F, 0.15F }, { 0.16F, 0.6F, 0.4F },
            { 0.06F, 0.9F, 0.8F } };
        for (float[] l : layers) {
            float cr = r + (1 - r) * l[2], cg = g + (1 - g) * l[2], cb = bl + (1 - bl) * l[2];
            path(x, y, z, px, pz, l[0], cr, cg, cb, l[1] * fade);
        }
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
            double top = y + HEIGHT * (1 - from / (double) SEGMENTS);
            for (float[] l : new float[][] { { 0.3F, 0.25F, 0.1F }, { 0.08F, 0.7F, 0.6F } }) {
                float cr = r + (1 - r) * l[2], cg = g + (1 - g) * l[2], cb = bl + (1 - bl) * l[2];
                strip(x, top, z, fx, fz, HEIGHT / SEGMENTS, l[0] * 0.7, cr, cg, cb, l[1] * fade);
            }
        }
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    private static void path(double x, double y, double z, double[] px, double[] pz, double w, float r, float g,
        float b, float a) {
        strip(x, y + HEIGHT, z, px, pz, HEIGHT / SEGMENTS, w, r, g, b, a);
    }

    /** A square tube through the points, going down by step per point from top. */
    private static void strip(double x, double top, double z, double[] px, double[] pz, double step, double w, float r,
        float g, float b, float a) {
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(r, g, b, a);
        double[][] corners = { { -w, -w }, { w, -w }, { w, w }, { -w, w } };
        for (int i = 0; i + 1 < px.length; i++) {
            double y0 = top - i * step, y1 = top - (i + 1) * step;
            for (int c = 0; c < 4; c++) {
                double[] c0 = corners[c], c1 = corners[(c + 1) % 4];
                t.addVertex(x + px[i] + c0[0], y0, z + pz[i] + c0[1]);
                t.addVertex(x + px[i] + c1[0], y0, z + pz[i] + c1[1]);
                t.addVertex(x + px[i + 1] + c1[0], y1, z + pz[i + 1] + c1[1]);
                t.addVertex(x + px[i + 1] + c0[0], y1, z + pz[i + 1] + c0[1]);
            }
        }
        t.draw();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return null;
    }
}
