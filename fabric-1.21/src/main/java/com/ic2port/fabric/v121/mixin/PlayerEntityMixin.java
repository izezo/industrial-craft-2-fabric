package com.ic2port.fabric.v121.mixin;

import com.ic2port.fabric.v121.item.ElectricToolItem1201;
import com.ic2port.fabric.v121.item.NanoSaberItem1201;
import net.minecraft.block.BlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.FluidTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Compensates for vanilla's 5x underwater/airborne mining speed penalty on charged IC2 Electric Drills. */
@Mixin(PlayerEntity.class)
public abstract class PlayerEntityMixin {
    @Inject(method = "getBlockBreakingSpeed", at = @At("RETURN"), cancellable = true)
    private void ic2port$drillFluidAndAirSpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        ItemStack main = self.getMainHandStack();
        if (main.getItem() instanceof ElectricToolItem1201 tool && tool.isElectricDrill()
                && ElectricToolItem1201.charge(main) >= tool.spec().energyPerUse()) {
            float speed = cir.getReturnValueF();
            double subSpeed = self.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.PLAYER_SUBMERGED_MINING_SPEED);
            if (self.isSubmergedIn(FluidTags.WATER) && subSpeed > 0.0 && subSpeed < 1.0) {
                speed /= (float) subSpeed;
            }
            if (!self.isOnGround()) {
                speed *= 5.0f;
            }
            cir.setReturnValue(speed);
        }
    }

    @Inject(method = "attack", at = @At("HEAD"))
    private void ic2port$capturePreAttackCooldown(Entity target, CallbackInfo ci) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        NanoSaberItem1201.PRE_ATTACK_COOLDOWN.set(self.getAttackCooldownProgress(0.5f));
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void ic2port$clearPreAttackCooldown(Entity target, CallbackInfo ci) {
        NanoSaberItem1201.PRE_ATTACK_COOLDOWN.remove();
    }
}
