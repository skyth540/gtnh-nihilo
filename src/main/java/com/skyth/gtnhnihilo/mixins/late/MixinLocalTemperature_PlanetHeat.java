package com.skyth.gtnhnihilo.mixins.late;

import java.util.Locale;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.MathHelper;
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
        EntityPlayer p = mc.thePlayer;
        if (w == null || p == null) return;
        // only where the machines differ from the biome: a set heat, or a planet's own added heat
        if (!PeltierHeat.overrides()
            .containsKey(w.provider.getDimensionName()) && PeltierHeat.planet(w.provider) == 0) return;
        int heat = PeltierHeat
            .at(w, MathHelper.floor_double(p.posX), MathHelper.floor_double(p.posY), MathHelper.floor_double(p.posZ));
        cir.setReturnValue(String.format(Locale.ENGLISH, "%d.00", heat));
    }
}
