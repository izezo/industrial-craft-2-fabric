package com.ic2port.fabric.v26.mixin;

import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.item.JetpackSalvageGuard;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Salvages an attached Electric Jetpack if its host chestplate breaks from durability damage (1.20.5+ PlayerEntity.damageArmor). */
@Mixin(Player.class)
public abstract class PlayerInventoryMixin {
    @Unique
    private long ic2port$preBreakJetpackEu = -1L;
    @Unique
    private int ic2port$preBreakJetpackFuel = -1;
    @Unique
    private boolean ic2port$preBreakJetpackElectric = false;

    @Inject(method = "hurtArmor", at = @At("HEAD"))
    private void ic2port$captureAttachedJetpack(DamageSource damageSource, float amount, CallbackInfo ci) {
        ic2port$preBreakJetpackEu = -1L;
        ic2port$preBreakJetpackFuel = -1;
        ic2port$preBreakJetpackElectric = false;
        JetpackSalvageGuard.clear();
        Player player = (Player) (Object) this;
        if (com.ic2port.fabric.v26.util.World121.entityWorld(player).isClientSide()) return;
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!chest.isEmpty() && chest.isDamageableItem() && ElectricArmorItem1201.isJetpackAttached(chest)) {
            ic2port$preBreakJetpackElectric = ElectricArmorItem1201.isAttachedElectricJetpack(chest);
            if (ic2port$preBreakJetpackElectric) {
                ic2port$preBreakJetpackEu = ChargeableItem1201.charge(chest);
            } else {
                ic2port$preBreakJetpackFuel = ElectricArmorItem1201.getFuel(chest);
            }
        }
    }

    @Inject(method = "hurtArmor", at = @At("RETURN"))
    private void ic2port$dropSalvagedJetpack(DamageSource damageSource, float amount, CallbackInfo ci) {
        Player player = (Player) (Object) this;
        if ((ic2port$preBreakJetpackEu < 0L && ic2port$preBreakJetpackFuel < 0)
                || com.ic2port.fabric.v26.util.World121.entityWorld(player).isClientSide()) return;
        if (player.getItemBySlot(EquipmentSlot.CHEST).isEmpty() && !JetpackSalvageGuard.consumeSalvaged()) {
            Item jetpackItem = ModItems1201.byId(ic2port$preBreakJetpackElectric ? "electric_jetpack" : "jetpack");
            if (jetpackItem != null) {
                ItemStack salvaged = new ItemStack(jetpackItem);
                if (ic2port$preBreakJetpackElectric) {
                    ChargeableItem1201.setCharge(salvaged, ic2port$preBreakJetpackEu);
                } else {
                    ElectricArmorItem1201.addFuel(salvaged, ic2port$preBreakJetpackFuel);
                }
                if (!player.getInventory().add(salvaged)) {
                    com.ic2port.fabric.v26.util.World121.dropItem(player, salvaged, false);
                }
            }
        }
        ic2port$preBreakJetpackEu = -1L;
        ic2port$preBreakJetpackFuel = -1;
        ic2port$preBreakJetpackElectric = false;
    }
}
