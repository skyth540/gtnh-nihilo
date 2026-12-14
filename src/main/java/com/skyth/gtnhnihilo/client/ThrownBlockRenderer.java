package com.skyth.gtnhnihilo.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.skyth.gtnhnihilo.living.ThrownBlock;

/**
 * Draws a block the shrine throws into the sky the way a held block is drawn, so leaves and grass keep their green
 * (the falling-block renderer leaves them grey).
 */
public class ThrownBlockRenderer extends Render {

    private final RenderBlocks blocks = new RenderBlocks();

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
        if (!(e instanceof ThrownBlock t)) return;
        Block b = t.func_145805_f();
        if (b == null) return;
        bindEntityTexture(e);
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glDisable(GL11.GL_LIGHTING);
        blocks.useInventoryTint = true;
        blocks.renderBlockAsItem(b, t.field_145814_a, 1.0F);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TextureMap.locationBlocksTexture;
    }
}
