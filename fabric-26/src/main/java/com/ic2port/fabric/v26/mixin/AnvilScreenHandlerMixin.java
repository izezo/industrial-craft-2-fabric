package com.ic2port.fabric.v26.mixin;

import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents sacrificing a Jetpack-attached chestplate or electric item in the Anvil right slot and losing its NBT. */
@Mixin(AnvilMenu.class)
public abstract class AnvilScreenHandlerMixin extends ItemCombinerMenu {
    @Shadow @Final private DataSlot cost;

    protected AnvilScreenHandlerMixin(@Nullable MenuType<?> type, int syncId,
            Inventory playerInventory, ContainerLevelAccess context,
            net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition slotsManager) {
        super(type, syncId, playerInventory, context, slotsManager);
    }

    @Inject(method = "createResult", at = @At("TAIL"))
    private void ic2port$blockProtectedRightSlot(CallbackInfo ci) {
        ItemStack right = this.inputSlots.getItem(1);
        if (!right.isEmpty() && ElectricArmorItem1201.hasProtectedCustomNbt(right)) {
            this.resultSlots.setItem(0, ItemStack.EMPTY);
            this.cost.set(0);
        }
    }
}
