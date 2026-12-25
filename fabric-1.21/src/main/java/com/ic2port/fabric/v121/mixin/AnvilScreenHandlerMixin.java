package com.ic2port.fabric.v121.mixin;

import com.ic2port.fabric.v121.item.ElectricArmorItem1201;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.ForgingScreenHandler;
import net.minecraft.screen.Property;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.ScreenHandlerType;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents sacrificing a Jetpack-attached chestplate or electric item in the Anvil right slot and losing its NBT. */
@Mixin(AnvilScreenHandler.class)
public abstract class AnvilScreenHandlerMixin extends ForgingScreenHandler {
    @Shadow @Final private Property levelCost;

    //? if <1.21.2 {
    protected AnvilScreenHandlerMixin(@Nullable ScreenHandlerType<?> type, int syncId,
            PlayerInventory playerInventory, ScreenHandlerContext context) {
        super(type, syncId, playerInventory, context);
    }
    //? } else {
    /*protected AnvilScreenHandlerMixin(@Nullable ScreenHandlerType<?> type, int syncId,
            PlayerInventory playerInventory, ScreenHandlerContext context,
            net.minecraft.screen.slot.ForgingSlotsManager slotsManager) {
        super(type, syncId, playerInventory, context, slotsManager);
    }*/
    //? }

    @Inject(method = "updateResult", at = @At("TAIL"))
    private void ic2port$blockProtectedRightSlot(CallbackInfo ci) {
        ItemStack right = this.input.getStack(1);
        if (!right.isEmpty() && ElectricArmorItem1201.hasProtectedCustomNbt(right)) {
            this.output.setStack(0, ItemStack.EMPTY);
            this.levelCost.set(0);
        }
    }
}
