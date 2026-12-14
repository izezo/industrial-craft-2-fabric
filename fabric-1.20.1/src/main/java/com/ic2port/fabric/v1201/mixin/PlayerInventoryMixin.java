package com.ic2port.fabric.v1201.mixin;

import com.ic2port.fabric.v1201.ModItems1201;
import com.ic2port.fabric.v1201.item.ChargeableItem1201;
import com.ic2port.fabric.v1201.item.ElectricArmorItem1201;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.collection.DefaultedList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Salvages an attached Electric Jetpack if its host chestplate breaks from durability damage. */
@Mixin(PlayerInventory.class)
public abstract class PlayerInventoryMixin {
    @Shadow @Final public DefaultedList<ItemStack> armor;
    @Shadow @Final public PlayerEntity player;

    @Unique
    private long ic2port$preBreakJetpackEu = -1L;

    @Inject(method = "damageArmor", at = @At("HEAD"))
    private void ic2port$captureAttachedJetpack(DamageSource damageSource, float amount, int[] slots, CallbackInfo ci) {
        ic2port$preBreakJetpackEu = -1L;
        if (player == null || player.getWorld().isClient) return;
        ItemStack chest = armor.get(2);
        if (!chest.isEmpty() && chest.isDamageable() && ElectricArmorItem1201.isAttachedElectricJetpack(chest)) {
            ic2port$preBreakJetpackEu = ChargeableItem1201.charge(chest);
        }
    }

    @Inject(method = "damageArmor", at = @At("RETURN"))
    private void ic2port$dropSalvagedJetpack(DamageSource damageSource, float amount, int[] slots, CallbackInfo ci) {
        if (ic2port$preBreakJetpackEu < 0L || player == null || player.getWorld().isClient) return;
        if (armor.get(2).isEmpty()) {
            Item jetpackItem = ModItems1201.byId("electric_jetpack");
            if (jetpackItem != null) {
                ItemStack salvaged = new ItemStack(jetpackItem);
                ChargeableItem1201.setCharge(salvaged, ic2port$preBreakJetpackEu);
                if (!player.getInventory().insertStack(salvaged)) {
                    player.dropItem(salvaged, false);
                }
            }
        }
        ic2port$preBreakJetpackEu = -1L;
    }
}
