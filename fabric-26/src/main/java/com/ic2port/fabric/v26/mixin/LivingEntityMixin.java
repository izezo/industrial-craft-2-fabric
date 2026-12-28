package com.ic2port.fabric.v26.mixin;

import com.ic2port.fabric.v26.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents vanilla armor/toughness from double-reducing residual damage already mitigated by
 * powered Nano/Quantum armor EU absorption, and shields Electric Boat riders from lava/fire.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void ic2port$electricBoatLavaProtection(net.minecraft.server.level.ServerLevel world, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.getVehicle() instanceof Ic2BoatEntity1201 boat
                && boat.canFloatOnLava()
                && !boat.isUnderWater()
                && !boat.isEyeInFluid(net.minecraft.tags.FluidTags.LAVA)
                && (source.is(DamageTypes.LAVA)
                        || (boat.isInLava() && (source.is(DamageTypes.ON_FIRE) || source.is(DamageTypes.IN_FIRE))))) { /* BUG-54 */
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "getDamageAfterArmorAbsorb", at = @At("HEAD"), cancellable = true)
    private void ic2port$skipDoubleArmorMitigation(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof net.minecraft.world.entity.player.Player && (ElectricArmorItem1201.isReducingElectricHit(self)
                || ElectricArmorItem1201.hasNanoOrQuantumEquipped(self))) {
            cir.setReturnValue(ElectricArmorItem1201.applyNonElectricArmor(self, source, amount));
        }
    }
}
