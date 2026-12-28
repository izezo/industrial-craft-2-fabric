package com.ic2port.fabric.v114.mixin;

import com.ic2port.fabric.v114.item.ElectricToolItem1201;
import com.ic2port.fabric.v114.item.NanoSaberItem1201;
import net.minecraft.block.BlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.tag.FluidTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Compensates for vanilla's 5x underwater/airborne mining speed penalty on charged IC2 Electric Drills and gates 1.14.4 tool harvestability. */
@Mixin(value = PlayerEntity.class, priority = 900)
public abstract class PlayerEntityMixin {
    @Inject(method = "isUsingEffectiveTool", at = @At("HEAD"), cancellable = true)
    private void ic2port$electricToolHarvest(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        ItemStack main = self.getMainHandStack();
        if (main.isEmpty()) return;
        net.minecraft.item.Item item = main.getItem();
        if (item instanceof ElectricToolItem1201) {
            if (((ElectricToolItem1201) item).isEffectiveForStack(main, state)) {
                cir.setReturnValue(true);
            } else if (!state.getMaterial().canBreakByHand()) {
                cir.setReturnValue(false);
            }
        } else if (item instanceof com.ic2port.fabric.v114.item.ChainsawItem1201) {
            if (((com.ic2port.fabric.v114.item.ChainsawItem1201) item).isEffectiveForStack(main, state)) {
                cir.setReturnValue(true);
            }
        }
    }

    @Inject(method = "getBlockBreakingSpeed", at = @At("RETURN"), cancellable = true)
    private void ic2port$drillFluidAndAirSpeed(BlockState state, CallbackInfoReturnable<Float> cir) {
        PlayerEntity self = (PlayerEntity) (Object) this;
        ItemStack main = self.getMainHandStack();
        if (main.getItem() instanceof ElectricToolItem1201 && ((ElectricToolItem1201) (main.getItem())).isElectricDrill()
                && ElectricToolItem1201.charge(main) >= ((ElectricToolItem1201) (main.getItem())).spec().energyPerUse()) { ElectricToolItem1201 tool = (ElectricToolItem1201) (main.getItem()); 
            float speed = cir.getReturnValueF();
            if (self.isSubmergedIn(FluidTags.WATER, true) && !EnchantmentHelper.hasAquaAffinity(self)) {
                speed *= 5.0f;
            }
            if (!self.onGround) {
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
