package com.ic2port.fabric.v114.mixin;

import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.item.ChargeableItem1201;
import com.ic2port.fabric.v114.item.ElectricArmorItem1201;
import com.ic2port.fabric.v114.item.JetpackSalvageGuard;
import java.util.function.Consumer;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Salvages an attached jetpack when a chestplate breaks via Thorns or direct ItemStack.damage calls. */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Unique private long ic2port$eu = -1L;
    @Unique private int ic2port$fuel = -1;
    @Unique private boolean ic2port$electric = false;

    @Inject(method = "damage(ILnet/minecraft/entity/LivingEntity;Ljava/util/function/Consumer;)V", at = @At("HEAD"))
    private void ic2port$captureHead(int amount, LivingEntity entity, Consumer<LivingEntity> breakCallback, CallbackInfo ci) {
        ic2port$eu = -1L;
        ic2port$fuel = -1;
        ic2port$electric = false;
        if (!(entity instanceof PlayerEntity) || entity.world.isClient) return;
        ItemStack self = (ItemStack) (Object) this;
        if (self == entity.getEquippedStack(EquipmentSlot.CHEST) && !self.isEmpty() && ElectricArmorItem1201.isJetpackAttached(self)) {
            ic2port$electric = ElectricArmorItem1201.isAttachedElectricJetpack(self);
            if (ic2port$electric) ic2port$eu = ChargeableItem1201.charge(self);
            else ic2port$fuel = ElectricArmorItem1201.getFuel(self);
        }
    }

    @Inject(method = "damage(ILnet/minecraft/entity/LivingEntity;Ljava/util/function/Consumer;)V", at = @At("RETURN"))
    private void ic2port$salvageReturn(int amount, LivingEntity entity, Consumer<LivingEntity> breakCallback, CallbackInfo ci) {
        if (ic2port$eu < 0L && ic2port$fuel < 0) return;
        ItemStack self = (ItemStack) (Object) this;
        if (self.isEmpty() && entity instanceof PlayerEntity && !entity.world.isClient) {
            PlayerEntity player = (PlayerEntity) entity;
            Item jet = ModItems1201.byId(ic2port$electric ? "electric_jetpack" : "jetpack");
            if (jet != null) {
                ItemStack salvaged = new ItemStack(jet);
                if (ic2port$electric) ChargeableItem1201.setCharge(salvaged, ic2port$eu);
                else ElectricArmorItem1201.addFuel(salvaged, ic2port$fuel);
                if (!player.inventory.insertStack(salvaged)) {
                    player.dropItem(salvaged, false);
                }
                JetpackSalvageGuard.markSalvaged();
            }
        }
        ic2port$eu = -1L;
        ic2port$fuel = -1;
        ic2port$electric = false;
    }

    @Inject(method = "isEffectiveOn(Lnet/minecraft/block/BlockState;)Z", at = @At("HEAD"), cancellable = true)
    private void ic2port$effectiveOn(net.minecraft.block.BlockState state, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        ItemStack self = (ItemStack) (Object) this;
        Item item = self.getItem();
        if (item instanceof com.ic2port.fabric.v114.item.ElectricToolItem1201) {
            cir.setReturnValue(((com.ic2port.fabric.v114.item.ElectricToolItem1201) item).isEffectiveForStack(self, state));
        } else if (item instanceof com.ic2port.fabric.v114.item.ChainsawItem1201) {
            cir.setReturnValue(((com.ic2port.fabric.v114.item.ChainsawItem1201) item).isSuitableFor(self, state));
        } else if (item instanceof com.ic2port.fabric.v114.item.ElectricHoeItem1201) {
            cir.setReturnValue(((com.ic2port.fabric.v114.item.ElectricHoeItem1201) item).isSuitableFor(self, state));
        }
    }
}
