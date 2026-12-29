package com.ic2port.fabric.v114.mixin;

import com.ic2port.fabric.v114.util.BossImmuneBlocks;
import net.minecraft.block.BlockState;
import net.minecraft.entity.boss.WitherEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Matches 1.16+ wither_immune / dragon_immune block tags on MC 1.14.4. */
@Mixin(WitherEntity.class)
public abstract class WitherEntityMixin {
    @Inject(method = "canDestroy", at = @At("HEAD"), cancellable = true)
    private static void ic2port$protectBlocks(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (state != null && BossImmuneBlocks.isBossImmune(state.getBlock())) {
            cir.setReturnValue(false);
        }
    }
}
