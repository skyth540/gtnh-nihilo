package com.skyth.gtnhnihilo.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.opengl.GL11;

import com.skyth.gtnhnihilo.content.BlockSluice;
import com.skyth.gtnhnihilo.content.TileBarrel;
import com.skyth.gtnhnihilo.content.TileCrucible;
import com.skyth.gtnhnihilo.content.TileSluice;

/** Shows what's inside sieves, barrels and crucibles as a flat surface at the right height. */
public class ContentsRenderer extends TileEntitySpecialRenderer {

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        if (te instanceof TileSluice s) {
            int f = BlockSluice.facing(s.getBlockMetadata());
            FluidStack fl = s.tank.getFluid();
            if (s.contents != null) { // the block sitting on the mesh, sinking into it as it is washed
                float p = s.progress;
                if (s.working()) p = Math.min(1f, p + partial / s.ticksPerBatch());
                drawSinkingBlock(x, y, z, s.contents, p);
            }
            if (fl != null && fl.amount > 0) {
                IIcon still = fl.getFluid()
                    .getStillIcon(),
                    flowing = fl.getFluid()
                        .getFlowingIcon();
                if (still == null) still = fl.getFluid()
                    .getIcon();
                if (flowing == null) flowing = still;
                int color = fl.getFluid()
                    .getColor(fl);
                boolean glow = fl.getFluid()
                    .getLuminosity(fl) > 0;
                // the box fills up to just under the rim
                float level = 9.5f + 6f * Math.min(1f, fl.amount / (float) s.capacity());
                drawRect(x, y, z, still, f, 1, 1, 15, 15, level, color, 0.8f, glow);
                // while it washes, it runs out under the lip and down every step of the chute (next block, z 16..32)
                if (s.working()) {
                    drawRect(x, y, z, flowing, f, 1, 15, 15, 16, 9.2f, color, 0.8f, glow);
                    drawRect(x, y, z, flowing, f, 1, 16, 15, 20, 8.2f, color, 0.8f, glow);
                    drawRect(x, y, z, flowing, f, 1, 20, 15, 24, 7.2f, color, 0.8f, glow);
                    drawRect(x, y, z, flowing, f, 1, 24, 15, 28, 6.2f, color, 0.8f, glow);
                    drawRect(x, y, z, flowing, f, 1, 28, 15, 32, 5.2f, color, 0.8f, glow);
                }
            }
        } else if (te instanceof TileBarrel b) {
            float inner0 = 1 / 16f;
            if (b.output != null || b.pending != null) {
                ItemStack shown = b.output != null ? b.output : b.pending;
                float alpha = b.output != null ? 1f : 0.4f + 0.6f * b.timer / Math.max(1f, b.pendingTicks);
                drawLayer(x, y, z, iconOf(shown), 2 / 16f, 15 / 16f, 0xFFFFFF, alpha);
                if (b.output == null) drawFluid(x, y, z, b.tank.getFluid(), 1000, 2 / 16f, inner0, 15 / 16f);
            } else if (b.compost > 0) {
                // green leaves turning into dirt
                drawLayer(x, y, z, Blocks.dirt.getIcon(1, 0), 2 / 16f, inner0 + b.compost * 14 / 16f, 0x6a8a3a, 1f);
            } else drawFluid(x, y, z, b.tank.getFluid(), TileBarrel.CAPACITY, 2 / 16f, inner0, 15 / 16f);
        } else if (te instanceof TileCrucible c) {
            float bottom = 2 / 16f, top = 14 / 16f;
            if (c.shown != null && c.solid > 0) {
                float h = bottom + Math.min(1f, (float) c.solid / TileCrucible.CAPACITY) * (top - bottom);
                drawLayer(x, y, z, iconOf(c.shown), 3 / 16f, h, 0xFFFFFF, 1f);
            }
            drawFluid(x, y, z, c.tank.getFluid(), TileCrucible.CAPACITY, 3 / 16f, bottom, top);
        }
    }

    /**
     * The washed block as a real little cube on the mesh: it shrinks down into the mesh as the work goes on (top
     * lowers, sides draw in), cut from the block's own textures so it looks like the block wearing away.
     */
    private void drawSinkingBlock(double x, double y, double z, ItemStack s, float p) {
        Block b = Block.getBlockFromItem(s.getItem());
        if (b == null || b == Blocks.air) return;
        int meta = s.getItemDamage();
        float ease = p * p * (3 - 2 * p); // slow start, slow finish
        float half = 5f - 1.5f * ease; // 10 px wide, drawing in to 7
        float bottom = 10.1f, top = bottom + 5.5f * (1f - ease);
        if (top - bottom < 0.05f) return;
        float x0 = 8 - half, x1 = 8 + half;
        bindTexture(TextureMap.locationBlocksTexture);
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glTranslated(x, y, z);
        GL11.glScalef(1 / 16f, 1 / 16f, 1 / 16f);
        GL11.glDisable(GL11.GL_LIGHTING);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        // top
        IIcon i = b.getIcon(1, meta);
        if (i != null) {
            t.setColorOpaque_F(1f, 1f, 1f);
            t.addVertexWithUV(x0, top, x0, i.getInterpolatedU(x0), i.getInterpolatedV(x0));
            t.addVertexWithUV(x0, top, x1, i.getInterpolatedU(x0), i.getInterpolatedV(x1));
            t.addVertexWithUV(x1, top, x1, i.getInterpolatedU(x1), i.getInterpolatedV(x1));
            t.addVertexWithUV(x1, top, x0, i.getInterpolatedU(x1), i.getInterpolatedV(x0));
        }
        // sides, the part above the mesh: texture rows from the bottom of the face up
        double vTop = 16 - (top - bottom), vBot = 16;
        side(t, b.getIcon(2, meta), 0.8f, x1, x0, x0, x0, bottom, top, x0, x1, vTop, vBot); // north (-z)
        side(t, b.getIcon(3, meta), 0.8f, x0, x1, x1, x1, bottom, top, x0, x1, vTop, vBot); // south (+z)
        side(t, b.getIcon(4, meta), 0.6f, x0, x0, x0, x1, bottom, top, x0, x1, vTop, vBot); // west (-x)
        side(t, b.getIcon(5, meta), 0.6f, x1, x1, x1, x0, bottom, top, x0, x1, vTop, vBot); // east (+x)
        t.draw();
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    /** One upright face from (ax, az) to (bx, bz), y from y0 to y1. */
    private static void side(Tessellator t, IIcon i, float shade, float ax, float bx, float az, float bz, float y0,
        float y1, float u0, float u1, double vTop, double vBot) {
        if (i == null) return;
        t.setColorOpaque_F(shade, shade, shade);
        double ua = i.getInterpolatedU(u0), ub = i.getInterpolatedU(u1);
        double vt = i.getInterpolatedV(vTop), vb = i.getInterpolatedV(vBot);
        t.addVertexWithUV(ax, y1, az, ua, vt);
        t.addVertexWithUV(ax, y0, az, ua, vb);
        t.addVertexWithUV(bx, y0, bz, ub, vb);
        t.addVertexWithUV(bx, y1, bz, ub, vt);
    }

    private static IIcon iconOf(ItemStack s) {
        Block b = Block.getBlockFromItem(s.getItem());
        if (b != null && b != Blocks.air) return b.getIcon(1, s.getItemDamage());
        return null; // only blocks are drawn as a layer
    }

    private void drawFluid(double x, double y, double z, FluidStack f, int cap, float inset, float bottom, float top) {
        if (f == null || f.amount <= 0) return;
        IIcon icon = f.getFluid()
            .getStillIcon();
        if (icon == null) icon = f.getFluid()
            .getIcon();
        if (icon == null) return;
        float h = bottom + Math.min(1f, (float) f.amount / cap) * (top - bottom);
        boolean glow = f.getFluid()
            .getLuminosity(f) > 0;
        drawLayer(
            x,
            y,
            z,
            icon,
            inset,
            h,
            f.getFluid()
                .getColor(f),
            1f,
            glow);
    }

    /** A flat quad over [x0,z0]-[x1,z1] (1/16ths, low end +Z) at height h (1/16ths), rotated to the facing. */
    private void drawRect(double x, double y, double z, IIcon icon, int facing, float x0, float z0, float x1, float z1,
        float h, int color, float alpha, boolean glow) {
        if (icon == null) return;
        float[][] p = { { x0, z0 }, { x0, z1 }, { x1, z1 }, { x1, z0 } };
        bindTexture(TextureMap.locationBlocksTexture);
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glTranslated(x, y, z);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_LIGHTING);
        if (glow) net.minecraft.client.renderer.OpenGlHelper
            .setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, 240f, 240f);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f, alpha);
        for (float[] q : p) {
            float px = q[0], pz = q[1];
            for (int r = 0; r < facing; r++) { // same turn as BlockSluice.rotate
                float nx = 16 - pz;
                pz = px;
                px = nx;
            }
            float u = q[0], v = z0 >= 16f ? q[1] - 16f : q[1]; // the chute block uses its own 0..16
            t.addVertexWithUV(px / 16f, h / 16f, pz / 16f, icon.getInterpolatedU(u), icon.getInterpolatedV(v));
        }
        t.draw();
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    private void drawLayer(double x, double y, double z, IIcon icon, float inset, float h, int color, float alpha) {
        drawLayer(x, y, z, icon, inset, h, color, alpha, false);
    }

    private void drawLayer(double x, double y, double z, IIcon icon, float inset, float h, int color, float alpha,
        boolean glow) {
        if (icon == null) return;
        bindTexture(TextureMap.locationBlocksTexture);
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glTranslated(x, y, z);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_LIGHTING);
        if (glow) net.minecraft.client.renderer.OpenGlHelper
            .setLightmapTextureCoords(net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, 240f, 240f);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f, alpha);
        float a = inset, b = 1 - inset;
        double u0 = icon.getInterpolatedU(a * 16), u1 = icon.getInterpolatedU(b * 16);
        double v0 = icon.getInterpolatedV(a * 16), v1 = icon.getInterpolatedV(b * 16);
        t.addVertexWithUV(a, h, a, u0, v0);
        t.addVertexWithUV(a, h, b, u0, v1);
        t.addVertexWithUV(b, h, b, u1, v1);
        t.addVertexWithUV(b, h, a, u1, v0);
        t.draw();
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }
}
