package com.ic2port.fabric.v116.mixin;

import com.ic2port.fabric.v116.util.Misc116;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeManager;
import net.minecraft.recipe.RecipeType;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {
    @Inject(method = "getRemainingStacks", at = @At("RETURN"))
    private <C extends Inventory, T extends Recipe<C>> void ic2port$craftingToolRemainders(
            RecipeType<T> type, C inventory, World world,
            CallbackInfoReturnable<DefaultedList<ItemStack>> cir) {
        if (type == RecipeType.CRAFTING) {
            Misc116.applyCraftingToolRemainders(inventory, cir.getReturnValue());
        }
    }
}
