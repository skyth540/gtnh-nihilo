package com.skyth.gtnhnihilo.mixins.late;

import java.lang.reflect.Field;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import com.skyth.gtnhnihilo.recipe.RockBreakerStones;

import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.common.tileentities.machines.basic.MTERockBreaker;

/** The Rock Breaker makes a planet's stone only on that planet (RockBreakerStones). */
@Mixin(value = MTERockBreaker.class, remap = false)
public abstract class MixinMTERockBreaker_PlanetStone {

    private static Field gtnhnihilo$output;

    @Redirect(
        method = "checkRecipe",
        at = @At(
            value = "INVOKE",
            target = "Lgregtech/common/tileentities/machines/basic/MTERockBreaker$RockBreakerRecipe;testInWorld([Lnet/minecraft/block/Block;Lnet/minecraft/block/Block;Lnet/minecraft/block/Block;)Z"))
    private boolean gtnhnihilo$onItsPlanet(MTERockBreaker.RockBreakerRecipe r, Block[] sides, Block top, Block bottom) {
        if (!r.testInWorld(sides, top, bottom)) return false;
        ItemStack out = gtnhnihilo$output(r);
        return out == null || RockBreakerStones.allowed(
            out,
            ((MetaTileEntity) (Object) this).getBaseMetaTileEntity()
                .getWorld());
    }

    private static ItemStack gtnhnihilo$output(MTERockBreaker.RockBreakerRecipe r) {
        try {
            if (gtnhnihilo$output == null) {
                gtnhnihilo$output = MTERockBreaker.RockBreakerRecipe.class.getDeclaredField("outputItem");
                gtnhnihilo$output.setAccessible(true);
            }
            return (ItemStack) gtnhnihilo$output.get(r);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
