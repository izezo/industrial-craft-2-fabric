package com.ic2port.fabric.v26.mixin;

import com.ic2port.fabric.v26.item.ElectricToolItem1201;
import com.ic2port.fabric.v26.item.NanoSaberItem1201;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Compensates for vanilla's 5x underwater/airborne mining speed penalty on charged IC2 Electric Drills. */
@Mixin(Player.class)
public abstract class PlayerEntityMixin {
    @Inject(method = "getDestroySpeed", at = @At("RETURN"), cancellable = true)
    private void ic2port$drillFluidAndAirSpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
        Player self = (Player) (Object) this;
        ItemStack main = self.getMainHandItem();
        if (main.getItem() instanceof ElectricToolItem1201 tool && tool.isElectricDrill()
                && ElectricToolItem1201.charge(main) >= tool.spec().energyPerUse()) {
            float speed = cir.getReturnValueF();
            double subSpeed = self.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.SUBMERGED_MINING_SPEED);
            if (self.isEyeInFluid(FluidTags.WATER) && subSpeed > 0.0 && subSpeed < 1.0) {
                speed /= (float) subSpeed;
            }
            if (!self.onGround()) {
                speed *= 5.0f;
            }
            cir.setReturnValue(speed);
        }
    }

    @Inject(method = "attack", at = @At("HEAD"))
    private void ic2port$capturePreAttackCooldown(Entity target, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        NanoSaberItem1201.PRE_ATTACK_COOLDOWN.set(self.getAttackStrengthScale(0.5f));
    }

    @Inject(method = "attack", at = @At("RETURN"))
    private void ic2port$clearPreAttackCooldown(Entity target, CallbackInfo ci) {
        NanoSaberItem1201.PRE_ATTACK_COOLDOWN.remove();
    }
}
