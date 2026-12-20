package com.ic2port.fabric.v1201.mixin;

import com.ic2port.fabric.v1201.entity.Ic2BoatEntity1201;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Prevents riders seated in a floating IC2 Electric Boat from being flagged as
 * inside lava or catching fire (including in Creative mode and on the client,
 * where {@code LivingEntity.damage} does not intercept {@code setOnFireFor(15)}).
 */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "isInLava", at = @At("HEAD"), cancellable = true)
    private void ic2port$electricBoatRiderNotInLava(CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (self.getVehicle() instanceof Ic2BoatEntity1201 boat
                && boat.canFloatOnLava()
                && !boat.isSubmergedInWater()
                && !boat.isSubmergedIn(net.minecraft.registry.tag.FluidTags.LAVA)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "setOnFireFromLava", at = @At("HEAD"), cancellable = true)
    private void ic2port$electricBoatRiderNoLavaFire(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.getVehicle() instanceof Ic2BoatEntity1201 boat
                && boat.canFloatOnLava()
                && !boat.isSubmergedInWater()
                && !boat.isSubmergedIn(net.minecraft.registry.tag.FluidTags.LAVA)) {
            self.extinguish();
            ci.cancel();
        }
    }
}
