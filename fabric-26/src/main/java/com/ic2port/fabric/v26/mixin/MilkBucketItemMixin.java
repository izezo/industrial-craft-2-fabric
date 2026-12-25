package com.ic2port.fabric.v26.mixin;

import com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.consume_effects.ClearAllStatusEffectsConsumeEffect;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClearAllStatusEffectsConsumeEffect.class)
public abstract class MilkBucketItemMixin {
    @Unique
    private static final ThreadLocal<MobEffectInstance> SAVED_RADIATION = new ThreadLocal<>();

    @Inject(method = "apply", at = @At("HEAD"))
    private void ic2port$captureRadiation(Level world, ItemStack stack, LivingEntity user,
            CallbackInfoReturnable<Boolean> cir) {
        if (!world.isClientSide() && user != null) {
            MobEffectInstance rad = user.getEffect(RadiationStatusEffect1201.RADIATION);
            SAVED_RADIATION.set(rad != null ? new MobEffectInstance(rad) : null);
        } else {
            SAVED_RADIATION.remove();
        }
    }

    @Inject(method = "apply", at = @At("RETURN"))
    private void ic2port$restoreRadiation(Level world, ItemStack stack, LivingEntity user,
            CallbackInfoReturnable<Boolean> cir) {
        try {
            MobEffectInstance saved = SAVED_RADIATION.get();
            if (!world.isClientSide() && user != null && saved != null) {
                user.addEffect(saved);
            }
        } finally {
            SAVED_RADIATION.remove();
        }
    }
}
