package com.skyth.gtnhnihilo.client;

import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import com.skyth.gtnhnihilo.living.BiomeShrine;
import com.skyth.gtnhnihilo.living.TileBiomeShrine;

/**
 * The Token of Travel sits between the Biome Shrine's arms. The catalysts orbit it like a gyroscope: up to five on an
 * inner ring tilted one way, the others on a wider ring tilted the other way and turning the opposite direction, each
 * bobbing on its own beat. While a ritual runs the rings spin much faster and pull in closer.
 */
public class BiomeShrineRenderer extends TileEntitySpecialRenderer {

    private static final int INNER = 5;

    /** Draws every item here; it has a world only while it is drawn. */
    private EntityItem shown;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        if (!(te instanceof TileBiomeShrine t) || (t.catalysts == null && t.token == null)) return;
        World w = te.getWorldObj();
        float time = w.getTotalWorldTime() + partial;
        boolean ritual = t.clientRitual;
        float speed = ritual ? 4.0F : 1.0F;
        if (shown == null) shown = new EntityItem(w);
        shown.hoverStart = 0;
        shown.worldObj = w;
        boolean frame = RenderItem.renderInFrame;
        RenderItem.renderInFrame = true;

        // the token, held between the arms
        if (t.token != null) {
            shown.setEntityItemStack(t.token);
            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5, y + 0.84 + Math.sin(time / 10.0) * 0.02, z + 0.5);
            GL11.glRotatef(time * 3 * speed % 360, 0, 1, 0);
            RenderManager.instance.renderEntityWithPosYaw(shown, 0, 0, 0, 0, 0);
            GL11.glPopMatrix();
        }
        if (t.catalysts != null) {
            ItemStack one = t.catalysts.copy();
            one.stackSize = 1;
            shown.setEntityItemStack(one);
            int count = Math.min(t.count(), BiomeShrine.MAX_CATALYSTS), inner = Math.min(INNER, count);
            double pull = ritual ? 0.75 : 1.0;
            ring(shown, x, y, z, time, inner, 0.62 * pull, 1.25, 22F, 2.2F * speed, 0F);
            ring(shown, x, y, z, time, count - inner, 0.95 * pull, 1.45, -16F, -1.4F * speed, 90F);
        }
        RenderItem.renderInFrame = frame;
        shown.worldObj = null;
    }

    /** n catalysts on a ring of the given radius and height, tilted, turning at the given degrees per tick. */
    private static void ring(EntityItem e, double x, double y, double z, float time, int n, double radius, double h,
        float tilt, float degPerTick, float tiltYaw) {
        if (n <= 0) return;
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y + h, z + 0.5);
        // the tilt's direction slowly wanders, so the two rings keep crossing each other
        GL11.glRotatef(tiltYaw + time * 0.4F, 0, 1, 0);
        GL11.glRotatef(tilt, 1, 0, 0);
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(time * degPerTick + i * 360.0 / n);
            double bob = Math.sin(time / 8.0 + i * 1.7) * 0.05;
            GL11.glPushMatrix();
            GL11.glTranslated(Math.cos(a) * radius, bob, Math.sin(a) * radius);
            GL11.glRotatef(-(tiltYaw + time * 0.4F), 0, 1, 0); // undo the ring's turn so each faces about the same
            GL11.glRotatef(time * 4 + i * 40, 0, 1, 0);
            GL11.glScalef(0.6F, 0.6F, 0.6F);
            RenderManager.instance.renderEntityWithPosYaw(e, 0, 0, 0, 0, 0);
            GL11.glPopMatrix();
        }
        GL11.glPopMatrix();
    }
}
