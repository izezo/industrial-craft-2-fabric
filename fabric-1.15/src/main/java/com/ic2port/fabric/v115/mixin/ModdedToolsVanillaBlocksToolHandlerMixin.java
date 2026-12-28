package com.ic2port.fabric.v115.mixin;

import net.fabricmc.fabric.impl.tool.attribute.handlers.ModdedToolsVanillaBlocksToolHandler;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tag.Tag;
import net.minecraft.util.TypedActionResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Workaround for Fabric API 0.42.0+1.16 returning null when DynamicAttributeTool.getMiningLevel < 0. */
@Mixin(value = ModdedToolsVanillaBlocksToolHandler.class, remap = false)
public abstract class ModdedToolsVanillaBlocksToolHandlerMixin {
    @Inject(method = "getMiningSpeedMultiplier", at = @At("RETURN"), cancellable = true, remap = false, require = 0)
    private void ic2port$avoidNullMiningSpeed(Tag<Item> tag, BlockState state, ItemStack stack, LivingEntity user,
            CallbackInfoReturnable<TypedActionResult<Float>> cir) {
        if (cir.getReturnValue() == null) {
            cir.setReturnValue(TypedActionResult.pass(1.0F));
        }
    }
}
