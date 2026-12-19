package com.skyth.gtnhnihilo.mixins.late;

import net.minecraft.client.Minecraft;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.skyth.gtnhnihilo.peltier.PeltierHeat;

/**
 * InGameInfoXML's {localtemperature}: in a dimension with a set heat (config peltier.heatOverrides), or on a planet
 * that adds its own heat to the biome's, it shows the heat the Peltier machines use, so the two always agree.
 */
@Pseudo
@Mixin(targets = "com.github.lunatrius.ingameinfo.tag.TagWorld$LocalTemperature", remap = false)
public abstract class MixinLocalTemperature_PlanetHeat {

    @Inject(method = "getValue()Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    private void gtnhnihilo$planetHeat(CallbackInfoReturnable<String> cir) {
        Minecraft mc = Minecraft.getMinecraft();
        World w = mc.theWorld;
        if (w == null || mc.thePlayer == null) return;
        // only where the machines differ from the biome: a set heat, or a planet's own added heat
        if (!PeltierHeat.overrides()
            .containsKey(w.provider.getDimensionName()) && PeltierHeat.planet(w.provider) == 0) return;
        int x = net.minecraft.util.MathHelper.floor_double(mc.thePlayer.posX),
            y = net.minecraft.util.MathHelper.floor_double(mc.thePlayer.posY),
            z = net.minecraft.util.MathHelper.floor_double(mc.thePlayer.posZ);
        cir.setReturnValue(String.format(java.util.Locale.ENGLISH, "%.2f", (float) PeltierHeat.at(w, x, y, z)));
    }
}
