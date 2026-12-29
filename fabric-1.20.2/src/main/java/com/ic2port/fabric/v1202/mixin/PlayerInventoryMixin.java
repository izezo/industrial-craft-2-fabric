package com.ic2port.fabric.v1202.mixin;

import com.ic2port.fabric.v1202.ModItems1201;
import com.ic2port.fabric.v1202.item.ChargeableItem1201;
import com.ic2port.fabric.v1202.item.ElectricArmorItem1201;
import com.ic2port.fabric.v1202.item.JetpackSalvageGuard;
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
    @Unique
    private int ic2port$preBreakJetpackFuel = -1;
    @Unique
    private boolean ic2port$preBreakJetpackElectric = false;

    @Inject(method = "damageArmor", at = @At("HEAD"))
    private void ic2port$captureAttachedJetpack(DamageSource damageSource, float amount, int[] slots, CallbackInfo ci) {
        ic2port$preBreakJetpackEu = -1L;
        ic2port$preBreakJetpackFuel = -1;
        ic2port$preBreakJetpackElectric = false;
        JetpackSalvageGuard.clear();
        if (player == null || player.getWorld().isClient) return;
        ItemStack chest = armor.get(2);
        if (!chest.isEmpty() && chest.isDamageable() && ElectricArmorItem1201.isJetpackAttached(chest)) {
            ic2port$preBreakJetpackElectric = ElectricArmorItem1201.isAttachedElectricJetpack(chest);
            if (ic2port$preBreakJetpackElectric) {
                ic2port$preBreakJetpackEu = ChargeableItem1201.charge(chest);
            } else {
                ic2port$preBreakJetpackFuel = ElectricArmorItem1201.getFuel(chest);
            }
        }
    }

    @Inject(method = "damageArmor", at = @At("RETURN"))
    private void ic2port$dropSalvagedJetpack(DamageSource damageSource, float amount, int[] slots, CallbackInfo ci) {
        if ((ic2port$preBreakJetpackEu < 0L && ic2port$preBreakJetpackFuel < 0)
                || player == null || player.getWorld().isClient) return;
        if (armor.get(2).isEmpty() && !JetpackSalvageGuard.consumeSalvaged()) {
            Item jetpackItem = ModItems1201.byId(ic2port$preBreakJetpackElectric ? "electric_jetpack" : "jetpack");
            if (jetpackItem != null) {
                ItemStack salvaged = new ItemStack(jetpackItem);
                if (ic2port$preBreakJetpackElectric) {
                    ChargeableItem1201.setCharge(salvaged, ic2port$preBreakJetpackEu);
                } else {
                    ElectricArmorItem1201.addFuel(salvaged, ic2port$preBreakJetpackFuel);
                }
                if (!player.getInventory().insertStack(salvaged)) {
                    player.dropItem(salvaged, false);
                }
            }
        }
        ic2port$preBreakJetpackEu = -1L;
        ic2port$preBreakJetpackFuel = -1;
        ic2port$preBreakJetpackElectric = false;
    }
}
