package com.ic2port.fabric.v114.mixin;

import com.ic2port.fabric.v114.item.ElectricArmorItem1201;
import net.minecraft.container.AnvilContainer;
import net.minecraft.container.Property;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents sacrificing a Jetpack-attached chestplate or electric item in the Anvil right slot and losing its NBT. */
@Mixin(AnvilContainer.class)
public abstract class AnvilContainerMixin {
    @Shadow @Final private Inventory inventory;
    @Shadow @Final private Inventory result;
    @Shadow @Final private Property levelCost;

    @Inject(method = "updateResult", at = @At("TAIL"))
    private void ic2port$blockProtectedRightSlot(CallbackInfo ci) {
        ItemStack right = this.inventory.getInvStack(1);
        if (!right.isEmpty() && ElectricArmorItem1201.hasProtectedCustomNbt(right)) {
            this.result.setInvStack(0, ItemStack.EMPTY);
            this.levelCost.set(0);
        }
    }
}
