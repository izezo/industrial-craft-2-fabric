package com.ic2port.fabric.v26.mixin;

import com.ic2port.fabric.v26.item.CraftingToolItem1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Prevents vanilla crafting-grid repair from wiping attached Jetpack or electric charge NBT. */
@Mixin(RepairItemRecipe.class)
public abstract class RepairItemRecipeMixin {
    @Unique
    private static boolean ic2port$hasProtectedItem(CraftingInput inventory) {
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (ElectricArmorItem1201.hasProtectedCustomNbt(stack) || stack.getItem() instanceof CraftingToolItem1201) {
                return true;
            }
        }
        return false;
    }

    @Inject(method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z", at = @At("HEAD"), cancellable = true)
    private void ic2port$blockProtectedMatches(CraftingInput inventory, Level world,
            CallbackInfoReturnable<Boolean> cir) {
        if (ic2port$hasProtectedItem(inventory)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "assemble(Lnet/minecraft/world/item/crafting/CraftingInput;)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true)
    private void ic2port$blockProtectedCraft(CraftingInput inventory,
            CallbackInfoReturnable<ItemStack> cir) {
        if (ic2port$hasProtectedItem(inventory)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
