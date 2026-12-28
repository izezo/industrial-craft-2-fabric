package com.ic2port.fabric.v121.mixin;

import com.ic2port.fabric.v121.item.CraftingToolItem1201;
import com.ic2port.fabric.v121.item.ElectricArmorItem1201;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RepairItemRecipe;
import net.minecraft.registry.RegistryWrapper;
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
    private static boolean ic2port$hasProtectedItem(CraftingRecipeInput inventory) {
        for (int i = 0; i < inventory.getSize(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (ElectricArmorItem1201.hasProtectedCustomNbt(stack) || stack.getItem() instanceof CraftingToolItem1201) {
                return true;
            }
        }
        return false;
    }

    @Inject(method = "matches(Lnet/minecraft/recipe/input/CraftingRecipeInput;Lnet/minecraft/world/World;)Z", at = @At("HEAD"), cancellable = true)
    private void ic2port$blockProtectedMatches(CraftingRecipeInput inventory, World world,
            CallbackInfoReturnable<Boolean> cir) {
        if (ic2port$hasProtectedItem(inventory)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "craft(Lnet/minecraft/recipe/input/CraftingRecipeInput;Lnet/minecraft/registry/RegistryWrapper$WrapperLookup;)Lnet/minecraft/item/ItemStack;", at = @At("HEAD"), cancellable = true)
    private void ic2port$blockProtectedCraft(CraftingRecipeInput inventory, RegistryWrapper.WrapperLookup registryManager,
            CallbackInfoReturnable<ItemStack> cir) {
        if (ic2port$hasProtectedItem(inventory)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
