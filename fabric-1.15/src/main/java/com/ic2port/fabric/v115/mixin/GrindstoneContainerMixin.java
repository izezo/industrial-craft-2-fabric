package com.ic2port.fabric.v115.mixin;

import com.ic2port.fabric.v115.item.ElectricArmorItem1201;
import com.ic2port.fabric.v115.item.ElectricToolItem1201;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.container.GrindstoneContainer;
import net.minecraft.container.Container;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents stripping innate enchantments off IC2 electric drills or wiping custom jetpack/charge NBT on 2-item combines. */
@Mixin(GrindstoneContainer.class)
public abstract class GrindstoneContainerMixin {
    @Shadow @Final private Inventory craftingInventory;
    @Shadow @Final private Inventory resultInventory;

    @Inject(method = "updateResult", at = @At("TAIL"))
    private void ic2port$blockElectricToolGrindstone(CallbackInfo ci) {
        ItemStack first = craftingInventory.getInvStack(0);
        ItemStack second = craftingInventory.getInvStack(1);
        for (int i = 0; i < craftingInventory.getInvSize(); i++) {
            if (craftingInventory.getInvStack(i).getItem() instanceof ElectricToolItem1201) {
                if (!resultInventory.getInvStack(0).isEmpty()) {
                    resultInventory.setInvStack(0, ItemStack.EMPTY);
                    ((Container) (Object) this).sendContentUpdates();
                }
                return;
            }
        }
        if (!first.isEmpty() && !second.isEmpty()
                && (ElectricArmorItem1201.hasProtectedCustomNbt(first)
                || ElectricArmorItem1201.hasProtectedCustomNbt(second))) {
            if (!resultInventory.getInvStack(0).isEmpty()) {
                resultInventory.setInvStack(0, ItemStack.EMPTY);
                ((Container) (Object) this).sendContentUpdates();
            }
        }
    }
}
