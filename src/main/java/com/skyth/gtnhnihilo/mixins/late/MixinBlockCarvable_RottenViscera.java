package com.skyth.gtnhnihilo.mixins.late;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.skyth.gtnhnihilo.content.RottenViscera;
import com.skyth.gtnhnihilo.recipe.VisceraBoneMeal;

/** Mobs spawn on Chisel's Block of Rotten Flesh (a Viscera variant), and it spawns some itself. */
@Mixin(targets = "team.chisel.block.BlockCarvable", remap = false)
public abstract class MixinBlockCarvable_RottenViscera extends Block {

    private MixinBlockCarvable_RottenViscera(Material m) {
        super(m);
    }

    @Inject(method = "canCreatureSpawn", at = @At("HEAD"), cancellable = true)
    private void gtnhnihilo$rottenViscera(EnumCreatureType type, IBlockAccess w, int x, int y, int z,
        CallbackInfoReturnable<Boolean> cir) {
        if (this == VisceraBoneMeal.viscera() && RottenViscera.isRotten(this, w.getBlockMetadata(x, y, z)))
            cir.setReturnValue(true);
    }

    @Override
    public boolean getTickRandomly() {
        return this == VisceraBoneMeal.viscera() || super.getTickRandomly();
    }

    @Override
    public void updateTick(World w, int x, int y, int z, Random rand) {
        super.updateTick(w, x, y, z, rand);
        if (RottenViscera.isRotten(this, w.getBlockMetadata(x, y, z))) RottenViscera.randomTick(w, x, y, z, rand);
    }
}
