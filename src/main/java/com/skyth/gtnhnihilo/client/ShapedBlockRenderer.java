package com.skyth.gtnhnihilo.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import com.skyth.gtnhnihilo.content.BlockShaped;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/** Draws a {@link BlockShaped} as its list of boxes, in the world and as an item. */
public class ShapedBlockRenderer implements ISimpleBlockRenderingHandler {

    private final int id;

    public ShapedBlockRenderer(int id) {
        this.id = id;
    }

    @Override
    public void renderInventoryBlock(Block block, int meta, int modelId, RenderBlocks rb) {
        if (!(block instanceof BlockShaped shaped)) return;
        Tessellator t = Tessellator.instance;
        int[][] boxes = shaped.itemBoxes(meta);
        int[] lo = { 16, 16, 16 }, hi = { 0, 0, 0 };
        for (int[] b : boxes) for (int i = 0; i < 3; i++) {
            lo[i] = Math.min(lo[i], b[i]);
            hi[i] = Math.max(hi[i], b[i + 3]);
        }
        int size = Math.max(hi[0] - lo[0], Math.max(hi[1] - lo[1], hi[2] - lo[2]));
        GL11.glPushMatrix();
        if (size > 16) {
            // bigger than a block: shrink it and centre it so the slot (or hand) shows all of it
            float s = Math.min(1f, 19.2f / size);
            GL11.glScalef(s, s, s);
            GL11.glTranslatef(-(lo[0] + hi[0]) / 32f, -(lo[1] + hi[1]) / 32f, -(lo[2] + hi[2]) / 32f);
        } else GL11.glTranslatef(-0.5f, -0.5f, -0.5f);
        for (int[] b : boxes) {
            IIcon icon = shaped.boxIcon(meta, b);
            rb.setRenderBounds(b[0] / 16.0, b[1] / 16.0, b[2] / 16.0, b[3] / 16.0, b[4] / 16.0, b[5] / 16.0);
            t.startDrawingQuads();
            t.setNormal(0, -1, 0);
            rb.renderFaceYNeg(block, 0, 0, 0, icon);
            t.setNormal(0, 1, 0);
            rb.renderFaceYPos(block, 0, 0, 0, icon);
            t.setNormal(0, 0, -1);
            rb.renderFaceZNeg(block, 0, 0, 0, icon);
            t.setNormal(0, 0, 1);
            rb.renderFaceZPos(block, 0, 0, 0, icon);
            t.setNormal(-1, 0, 0);
            rb.renderFaceXNeg(block, 0, 0, 0, icon);
            t.setNormal(1, 0, 0);
            rb.renderFaceXPos(block, 0, 0, 0, icon);
            t.draw();
        }
        GL11.glPopMatrix();
        rb.setRenderBounds(0, 0, 0, 1, 1, 1);
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks rb) {
        if (!(block instanceof BlockShaped shaped)) return false;
        int meta = world.getBlockMetadata(x, y, z);
        // Vanilla culls a face when the neighbour on that side is solid, judged by the block's overall bounds (a full
        // cube here), which also hid the inner faces of the walls: draw every box face.
        boolean all = rb.renderAllFaces;
        rb.renderAllFaces = true;
        for (int[] b : shaped.boxes(meta)) {
            int c = shaped.boxColor(world, x, y, z, b);
            if (c < 0) continue;
            rb.setOverrideBlockTexture(shaped.boxIcon(meta, b));
            rb.setRenderBounds(b[0] / 16.0, b[1] / 16.0, b[2] / 16.0, b[3] / 16.0, b[4] / 16.0, b[5] / 16.0);
            rb.renderStandardBlockWithColorMultiplier(
                block,
                x,
                y,
                z,
                ((c >> 16) & 255) / 255f,
                ((c >> 8) & 255) / 255f,
                (c & 255) / 255f);
        }
        rb.renderAllFaces = all;
        rb.clearOverrideBlockTexture();
        rb.setRenderBounds(0, 0, 0, 1, 1, 1);
        return true;
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public int getRenderId() {
        return id;
    }
}
