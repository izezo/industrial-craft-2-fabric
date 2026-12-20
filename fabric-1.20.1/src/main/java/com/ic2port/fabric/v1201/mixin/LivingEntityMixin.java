package com.ic2port.fabric.v1201.mixin;

import com.ic2port.fabric.v1201.item.ElectricArmorItem1201;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents vanilla armor/toughness from double-reducing residual damage already mitigated by
 * powered Nano/Quantum armor EU absorption.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "applyArmorToDamage", at = @At("HEAD"), cancellable = true)
    private void ic2port$skipDoubleArmorMitigation(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        if (ElectricArmorItem1201.isReducingElectricHit((LivingEntity) (Object) this)) {
            cir.setReturnValue(amount);
        }
    }
}
