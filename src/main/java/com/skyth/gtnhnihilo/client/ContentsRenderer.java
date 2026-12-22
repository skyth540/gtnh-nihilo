package com.skyth.gtnhnihilo.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.opengl.GL11;

import com.skyth.gtnhnihilo.content.BlockSluice;
import com.skyth.gtnhnihilo.content.TileBarrel;
import com.skyth.gtnhnihilo.content.TileCrucible;
import com.skyth.gtnhnihilo.content.TileSluice;

/** Shows what's inside sieves, barrels and crucibles as a flat surface at the right height. */
public class ContentsRenderer extends TileEntitySpecialRenderer {

    /** The chute's steps down from the lip: from, to and height in 1/16ths (from 16 on it is the next block). */
    private static final float[][] CHUTE = { { 15, 16, 9.2f }, { 16, 20, 8.2f }, { 20, 24, 7.2f }, { 24, 28, 6.2f },
        { 28, 32, 5.2f } };

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        if (te instanceof TileSluice s) sluice(s, x, y, z, partial);
        else if (te instanceof TileBarrel b) barrel(b, x, y, z);
        else if (te instanceof TileCrucible c) crucible(c, x, y, z);
    }

    private void sluice(TileSluice s, double x, double y, double z, float partial) {
        if (s.contents != null) { // the block sitting on the mesh, sinking into it as it is washed
            float p = s.progress;
            if (s.working()) p = Math.min(1f, p + partial / s.ticksPerBatch());
            drawSinkingBlock(x, y, z, s.contents, p);
        }
        FluidStack fl = s.tank.getFluid();
        if (fl == null || fl.amount <= 0) return;
        Fluid fluid = fl.getFluid();
        IIcon still = stillIcon(fluid), flowing = fluid.getFlowingIcon();
        if (flowing == null) flowing = still;
        int facing = BlockSluice.facing(s.getBlockMetadata());
        begin(x, y, z, fluid.getColor(fl), 0.8f, fluid.getLuminosity(fl) > 0);
        // the box fills up to just under the rim
        rect(still, facing, 1, 15, 9.5f + 6f * Math.min(1f, fl.amount / (float) s.capacity()));
        // while it washes, it runs out under the lip and down every step of the chute
        if (s.working()) for (float[] step : CHUTE) rect(flowing, facing, step[0], step[1], step[2]);
        end();
    }

    private void barrel(TileBarrel b, double x, double y, double z) {
        float bottom = 1 / 16f, top = 15 / 16f, inset = 2 / 16f;
        if (b.output != null) {
            drawLayer(x, y, z, iconOf(b.output), inset, top, 0xFFFFFF, 1f, false);
        } else if (b.pending != null) {
            float done = 0.4f + 0.6f * b.timer / Math.max(1f, b.pendingTicks);
            drawLayer(x, y, z, iconOf(b.pending), inset, top, 0xFFFFFF, done, false);
            drawFluid(x, y, z, b.tank.getFluid(), 1000, inset, bottom, top);
        } else if (b.compost > 0) {
            // green leaves turning into dirt
            drawLayer(x, y, z, Blocks.dirt.getIcon(1, 0), inset, bottom + b.compost * 14 / 16f, 0x6a8a3a, 1f, false);
        } else drawFluid(x, y, z, b.tank.getFluid(), TileBarrel.CAPACITY, inset, bottom, top);
    }

    private void crucible(TileCrucible c, double x, double y, double z) {
        float bottom = 2 / 16f, top = 14 / 16f, inset = 3 / 16f;
        if (c.shown != null && c.solid > 0) {
            float h = bottom + Math.min(1f, (float) c.solid / TileCrucible.CAPACITY) * (top - bottom);
            drawLayer(x, y, z, iconOf(c.shown), inset, h, 0xFFFFFF, 1f, false);
        }
        drawFluid(x, y, z, c.tank.getFluid(), TileCrucible.CAPACITY, inset, bottom, top);
    }

    /** Starts drawing unlit, see-through quads from the block atlas in one colour; {@link #end} finishes. */
    private void begin(double x, double y, double z, int color, float alpha, boolean glow) {
        bindTexture(TextureMap.locationBlocksTexture);
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glTranslated(x, y, z);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_LIGHTING);
        if (glow) OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240f, 240f);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f, alpha);
    }

    private static void end() {
        Tessellator.instance.draw();
        GL11.glPopAttrib();
        GL11.glPopMatrix();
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

    private static IIcon stillIcon(Fluid f) {
        IIcon icon = f.getStillIcon();
        return icon != null ? icon : f.getIcon();
    }

    private void drawFluid(double x, double y, double z, FluidStack f, int cap, float inset, float bottom, float top) {
        if (f == null || f.amount <= 0) return;
        Fluid fluid = f.getFluid();
        float h = bottom + Math.min(1f, (float) f.amount / cap) * (top - bottom);
        drawLayer(x, y, z, stillIcon(fluid), inset, h, fluid.getColor(f), 1f, fluid.getLuminosity(f) > 0);
    }

    /** A flat quad across a sluice from z0 to z1 (low end +Z) at height h, all 1/16ths, turned to the facing. */
    private static void rect(IIcon icon, int facing, float z0, float z1, float h) {
        if (icon == null) return;
        float v0 = z0 >= 16f ? z0 - 16f : z0, v1 = z0 >= 16f ? z1 - 16f : z1; // the chute block uses its own 0..16
        corner(icon, facing, 1, z0, h, v0);
        corner(icon, facing, 1, z1, h, v1);
        corner(icon, facing, 15, z1, h, v1);
        corner(icon, facing, 15, z0, h, v0);
    }

    private static void corner(IIcon icon, int facing, float x, float z, float h, float v) {
        float px = x, pz = z;
        for (int r = 0; r < facing; r++) { // same turn as BlockSluice.rotate
            float nx = 16 - pz;
            pz = px;
            px = nx;
        }
        Tessellator.instance
            .addVertexWithUV(px / 16f, h / 16f, pz / 16f, icon.getInterpolatedU(x), icon.getInterpolatedV(v));
    }

    private void drawLayer(double x, double y, double z, IIcon icon, float inset, float h, int color, float alpha,
        boolean glow) {
        if (icon == null) return;
        begin(x, y, z, color, alpha, glow);
        float a = inset, b = 1 - inset;
        double u0 = icon.getInterpolatedU(a * 16), u1 = icon.getInterpolatedU(b * 16);
        double v0 = icon.getInterpolatedV(a * 16), v1 = icon.getInterpolatedV(b * 16);
        Tessellator t = Tessellator.instance;
        t.addVertexWithUV(a, h, a, u0, v0);
        t.addVertexWithUV(a, h, b, u0, v1);
        t.addVertexWithUV(b, h, b, u1, v1);
        t.addVertexWithUV(b, h, a, u1, v0);
        end();
    }
}
