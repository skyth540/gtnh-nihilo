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

    @Override
    public void onUpdate() {
        int before = worldObj.lastLightningBolt;
        super.onUpdate();
        if (!flash) worldObj.lastLightningBolt = before;
    }
}
