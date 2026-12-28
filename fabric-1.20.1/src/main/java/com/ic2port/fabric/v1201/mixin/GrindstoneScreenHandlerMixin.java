package com.ic2port.fabric.v1201.mixin;

import com.ic2port.fabric.v1201.item.ElectricArmorItem1201;
import com.ic2port.fabric.v1201.item.ElectricToolItem1201;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GrindstoneScreenHandler;
import net.minecraft.screen.ScreenHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents stripping innate enchantments off IC2 electric drills or wiping custom jetpack/charge NBT on 2-item combines. */
@Mixin(GrindstoneScreenHandler.class)
public abstract class GrindstoneScreenHandlerMixin {
    @Shadow @Final Inventory input;
    @Shadow @Final private Inventory result;

    @Inject(method = "updateResult", at = @At("TAIL"))
    private void ic2port$blockElectricToolGrindstone(CallbackInfo ci) {
        ItemStack first = input.getStack(0);
        ItemStack second = input.getStack(1);
        for (int i = 0; i < input.size(); i++) {
            if (input.getStack(i).getItem() instanceof ElectricToolItem1201) {
                if (!result.getStack(0).isEmpty()) {
                    result.setStack(0, ItemStack.EMPTY);
                    ((ScreenHandler) (Object) this).sendContentUpdates();
                }
                return;
            }
        }
        if (!first.isEmpty() && !second.isEmpty()
                && (ElectricArmorItem1201.hasProtectedCustomNbt(first)
                || ElectricArmorItem1201.hasProtectedCustomNbt(second))) {
            if (!result.getStack(0).isEmpty()) {
                result.setStack(0, ItemStack.EMPTY);
                ((ScreenHandler) (Object) this).sendContentUpdates();
            }
        }
    }
}
