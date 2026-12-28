package com.ic2port.fabric.v115.mixin;

import com.ic2port.fabric.v115.entity.Ic2BoatEntity1201;
import com.ic2port.fabric.v115.item.ElectricArmorItem1201;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import com.ic2port.fabric.v115.util.Damage119;
//? if >=1.19.4 {
/*import net.minecraft.entity.damage.DamageTypes;
*///?}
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
    @org.spongepowered.asm.mixin.Shadow private boolean blockedByShield(DamageSource source) { throw new AssertionError(); }

    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void ic2port$electricBoatLavaProtection(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.getVehicle() instanceof Ic2BoatEntity1201) { Ic2BoatEntity1201 boat = (Ic2BoatEntity1201) self.getVehicle(); if (boat.canFloatOnLava()
                && !boat.isSubmergedInWater()
                && !boat.isSubmergedIn(net.minecraft.tag.FluidTags.LAVA, true)
                && (Damage119.isLava(source)
                        || (boat.isInLava() && (Damage119.isOnFire(source) || Damage119.isInFire(source))))) {
            /* BUG-54 */
            cir.setReturnValue(false);
            return;
        } }
    }

    //? if <1.19 {
    @Inject(method = "damage", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;isSleeping()Z"), cancellable = true)
    private void ic2port$absorbAfterVanillaChecks(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.world.isClient && !(amount > 0.0f && this.blockedByShield(source))) {
            if (!com.ic2port.fabric.v115.block.Ic2SheetBlock1201.onAllowDamage(self, source, amount)
                    || !ElectricArmorItem1201.absorbHit(self, source, amount)) {
                cir.setReturnValue(false);
            }
        }
    }
    //?}

    //? if <1.19 {
    @Inject(method = "onDeath", at = @At("TAIL"))
    private void ic2port$onDeathAdvancements(DamageSource source, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.world.isClient) {
            com.ic2port.fabric.v115.Ic2Advancements1201.onEntityDeath(self, source);
        }
    }
    //?}

    @Inject(method = "applyArmorToDamage", at = @At("HEAD"), cancellable = true)
    private void ic2port$skipDoubleArmorMitigation(DamageSource source, float amount, CallbackInfoReturnable<Float> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof net.minecraft.entity.player.PlayerEntity && (ElectricArmorItem1201.isReducingElectricHit(self)
                || ElectricArmorItem1201.hasNanoOrQuantumEquipped(self))) {
            cir.setReturnValue(ElectricArmorItem1201.applyNonElectricArmor(self, source, amount));
        }
    }
}
