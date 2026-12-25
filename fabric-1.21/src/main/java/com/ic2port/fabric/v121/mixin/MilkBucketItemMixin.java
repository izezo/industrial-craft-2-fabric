package com.ic2port.fabric.v121.mixin;

//? if <1.21.2 {
import com.ic2port.fabric.v121.radiation.RadiationStatusEffect1201;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MilkBucketItem;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Preserves IC2 Radiation when drinking vanilla Milk Buckets (must be cured by Iodine/Terra Wart/Quantum Helmet). */
@Mixin(MilkBucketItem.class)
public abstract class MilkBucketItemMixin {
    @Unique
    private static final ThreadLocal<StatusEffectInstance> SAVED_RADIATION = new ThreadLocal<>();

    @Inject(method = "finishUsing", at = @At("HEAD"))
    private void ic2port$captureRadiation(ItemStack stack, World world, LivingEntity user,
            CallbackInfoReturnable<ItemStack> cir) {
        if (!world.isClient && user != null) {
            StatusEffectInstance rad = user.getStatusEffect(RadiationStatusEffect1201.RADIATION);
            SAVED_RADIATION.set(rad != null ? new StatusEffectInstance(rad) : null);
        } else {
            SAVED_RADIATION.remove();
        }
    }

    @Inject(method = "finishUsing", at = @At("RETURN"))
    private void ic2port$restoreRadiation(ItemStack stack, World world, LivingEntity user,
            CallbackInfoReturnable<ItemStack> cir) {
        try {
            StatusEffectInstance saved = SAVED_RADIATION.get();
            if (!world.isClient && user != null && saved != null) {
                user.addStatusEffect(saved);
            }
        } finally {
            SAVED_RADIATION.remove();
        }
    }
}
//? } else {
/*import com.ic2port.fabric.v121.radiation.RadiationStatusEffect1201;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.ClearAllEffectsConsumeEffect;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClearAllEffectsConsumeEffect.class)
public abstract class MilkBucketItemMixin {
    @Unique
    private static final ThreadLocal<StatusEffectInstance> SAVED_RADIATION = new ThreadLocal<>();

    @Inject(method = "onConsume", at = @At("HEAD"))
    private void ic2port$captureRadiation(World world, ItemStack stack, LivingEntity user,
            CallbackInfoReturnable<Boolean> cir) {
        if (!world.isClient && user != null) {
            StatusEffectInstance rad = user.getStatusEffect(RadiationStatusEffect1201.RADIATION);
            SAVED_RADIATION.set(rad != null ? new StatusEffectInstance(rad) : null);
        } else {
            SAVED_RADIATION.remove();
        }
    }

    @Inject(method = "onConsume", at = @At("RETURN"))
    private void ic2port$restoreRadiation(World world, ItemStack stack, LivingEntity user,
            CallbackInfoReturnable<Boolean> cir) {
        try {
            StatusEffectInstance saved = SAVED_RADIATION.get();
            if (!world.isClient && user != null && saved != null) {
                user.addStatusEffect(saved);
            }
        } finally {
            SAVED_RADIATION.remove();
        }
    }
}*/
//? }
