package com.ic2port.fabric.v114.mixin;

import com.ic2port.fabric.v114.item.CraftingToolItem1201;
import com.ic2port.fabric.v114.item.ElectricArmorItem1201;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RepairItemRecipe;
//? if >=1.19.4 {
/*import net.minecraft.registry.DynamicRegistryManager;
*///?}
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Prevents vanilla crafting-grid repair from wiping attached Jetpack or electric charge NBT. */
@Mixin(RepairItemRecipe.class)
public abstract class RepairItemRecipeMixin {
    @Unique
    private static boolean ic2port$hasProtectedItem(CraftingInventory inventory) {
        for (int i = 0; i < inventory.getInvSize(); i++) {
            ItemStack stack = inventory.getInvStack(i);
            if (ElectricArmorItem1201.hasProtectedCustomNbt(stack) || stack.getItem() instanceof CraftingToolItem1201) {
                return true;
            }
        }
        return false;
    }

    @Inject(method = "matches(Lnet/minecraft/inventory/CraftingInventory;Lnet/minecraft/world/World;)Z", at = @At("HEAD"), cancellable = true)
    private void ic2port$blockProtectedMatches(CraftingInventory inventory, World world,
            CallbackInfoReturnable<Boolean> cir) {
        if (ic2port$hasProtectedItem(inventory)) {
            cir.setReturnValue(false);
        }
    }

    //? if >=1.19.4 {
    /*@Inject(method = "craft(Lnet/minecraft/inventory/CraftingInventory;Lnet/minecraft/registry/DynamicRegistryManager;)Lnet/minecraft/item/ItemStack;", at = @At("HEAD"), cancellable = true)
    private void ic2port$blockProtectedCraft(CraftingInventory inventory, DynamicRegistryManager registryManager,
            CallbackInfoReturnable<ItemStack> cir) {
        if (ic2port$hasProtectedItem(inventory)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
    *///?} else {
    @Inject(method = "craft(Lnet/minecraft/inventory/CraftingInventory;)Lnet/minecraft/item/ItemStack;", at = @At("HEAD"), cancellable = true)
    private void ic2port$blockProtectedCraft(CraftingInventory inventory,
            CallbackInfoReturnable<ItemStack> cir) {
        if (ic2port$hasProtectedItem(inventory)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
    //?}
}
