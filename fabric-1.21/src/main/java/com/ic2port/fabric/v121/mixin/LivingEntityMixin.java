package com.ic2port.fabric.v121.mixin;

import com.ic2port.fabric.v121.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v121.item.ElectricArmorItem1201;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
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
    //? if <1.21.2 {
    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void ic2port$electricBoatLavaProtection(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
    //? } else {
    /*@Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void ic2port$electricBoatLavaProtection(net.minecraft.server.world.ServerWorld world, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {*/
    //? }
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.getVehicle() instanceof Ic2BoatEntity1201 boat
                && boat.canFloatOnLava()
                && !boat.isSubmergedInWater()
                && !boat.isSubmergedIn(net.minecraft.registry.tag.FluidTags.LAVA)
                && (source.isOf(DamageTypes.LAVA)
                        || (boat.isInLava() && (source.isOf(DamageTypes.ON_FIRE) || source.isOf(DamageTypes.IN_FIRE))))) { /* BUG-54 */
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "applyArmorToDamage", at = @At("HEAD"), cancellable = true)
    private void ic2port$skipDoubleArmorMitigation(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof net.minecraft.entity.player.PlayerEntity && (ElectricArmorItem1201.isReducingElectricHit(self)
                || ElectricArmorItem1201.hasNanoOrQuantumEquipped(self))) {
            cir.setReturnValue(ElectricArmorItem1201.applyNonElectricArmor(self, source, amount));
        }
    }
}
