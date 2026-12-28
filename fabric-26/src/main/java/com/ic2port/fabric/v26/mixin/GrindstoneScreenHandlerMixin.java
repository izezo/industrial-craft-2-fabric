package com.ic2port.fabric.v26.mixin;

import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.item.ElectricToolItem1201;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents stripping innate enchantments off IC2 electric drills or wiping custom jetpack/charge NBT on 2-item combines. */
@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneScreenHandlerMixin {
    @Shadow @Final Container repairSlots;
    @Shadow @Final private Container resultSlots;

    @Inject(method = "createResult", at = @At("TAIL"))
    private void ic2port$blockElectricToolGrindstone(CallbackInfo ci) {
        ItemStack first = repairSlots.getItem(0);
        ItemStack second = repairSlots.getItem(1);
        for (int i = 0; i < repairSlots.getContainerSize(); i++) {
            if (repairSlots.getItem(i).getItem() instanceof ElectricToolItem1201) {
                if (!resultSlots.getItem(0).isEmpty()) {
                    resultSlots.setItem(0, ItemStack.EMPTY);
                    ((AbstractContainerMenu) (Object) this).broadcastChanges();
                }
                return;
            }
        }
        if (!first.isEmpty() && !second.isEmpty()
                && (ElectricArmorItem1201.hasProtectedCustomNbt(first)
                || ElectricArmorItem1201.hasProtectedCustomNbt(second))) {
            if (!resultSlots.getItem(0).isEmpty()) {
                resultSlots.setItem(0, ItemStack.EMPTY);
                ((AbstractContainerMenu) (Object) this).broadcastChanges();
            }
        }
    }
}
