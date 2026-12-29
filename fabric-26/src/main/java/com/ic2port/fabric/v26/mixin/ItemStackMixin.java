package com.ic2port.fabric.v26.mixin;

import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.item.JetpackSalvageGuard;
import com.ic2port.fabric.v26.util.World121;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Salvages an attached jetpack when a chestplate breaks via Thorns or direct hurtAndBreak calls. */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Unique private long ic2port$eu = -1L;
    @Unique private int ic2port$fuel = -1;
    @Unique private boolean ic2port$electric = false;

    @Inject(method = "hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V", at = @At("HEAD"))
    private void ic2port$captureHead(int amount, LivingEntity entity, EquipmentSlot slot, CallbackInfo ci) {
        ic2port$eu = -1L;
        ic2port$fuel = -1;
        ic2port$electric = false;
        if (slot != EquipmentSlot.CHEST || !(entity instanceof Player player) || entity.level().isClientSide()) return;
        ItemStack self = (ItemStack) (Object) this;
        if (self == player.getItemBySlot(EquipmentSlot.CHEST) && !self.isEmpty() && ElectricArmorItem1201.isJetpackAttached(self)) {
            ic2port$electric = ElectricArmorItem1201.isAttachedElectricJetpack(self);
            if (ic2port$electric) ic2port$eu = ChargeableItem1201.charge(self);
            else ic2port$fuel = ElectricArmorItem1201.getFuel(self);
        }
    }

    @Inject(method = "hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V", at = @At("RETURN"))
    private void ic2port$salvageReturn(int amount, LivingEntity entity, EquipmentSlot slot, CallbackInfo ci) {
        if (ic2port$eu < 0L && ic2port$fuel < 0) return;
        ItemStack self = (ItemStack) (Object) this;
        if (self.isEmpty() && entity instanceof Player player && !entity.level().isClientSide()) {
            Item jet = ModItems1201.byId(ic2port$electric ? "electric_jetpack" : "jetpack");
            if (jet != null) {
                ItemStack salvaged = new ItemStack(jet);
                if (ic2port$electric) ChargeableItem1201.setCharge(salvaged, ic2port$eu);
                else ElectricArmorItem1201.addFuel(salvaged, ic2port$fuel);
                if (!player.getInventory().add(salvaged)) {
                    World121.dropItem(player, salvaged, false);
                }
                JetpackSalvageGuard.markSalvaged();
            }
        }
        ic2port$eu = -1L;
        ic2port$fuel = -1;
        ic2port$electric = false;
    }
}
