package com.skyth.gtnhnihilo.client;

import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.world.World;

/** Client-only lightning bolt drawn in a colour by {@link ColouredBoltRenderer}. It flashes the sky like lightning. */
public class ColouredBolt extends EntityLightningBolt {

    public final int colour;

    /** False: no sky flash (the far ritual lightning flashes only now and then). */
    public boolean flash = true;

    public ColouredBolt(World w, double x, double y, double z, int colour) {
        super(w, x, y, z);
        this.colour = colour;
        ignoreFrustumCheck = true;
    }

    /** Drawn at any distance, out to the edge of the render distance. */
    @Override
    public boolean isInRangeToRenderDist(double d) {
        return true;
    }

    /** Ticks it stays lit after the strike; 0 = a normal bolt. */
    private int linger, lingerMax;

    public void linger(int ticks) {
        linger = lingerMax = Math.max(0, ticks);
    }

    /** How bright it is drawn: 1, fading out over the last 20 ticks of a lingering bolt. */
    public float alpha() {
        return lingerMax == 0 ? 1F : Math.min(1F, (linger + 1) / 20F);
    }

    @Override
    public void onUpdate() {
        int before = worldObj.lastLightningBolt;
        super.onUpdate();
        if (linger > 0 && isDead) {
            isDead = false;
            linger--;
            // crackles: a new path now and then, and the sky flashes with it while it is bright
            if (rand.nextInt(4) == 0) {
                boltVertex = rand.nextLong();
                if (flash && linger > 20) worldObj.lastLightningBolt = 2;
            }
            if (linger == 0) setDead();
        }
        if (!flash) worldObj.lastLightningBolt = before;
    }
}
