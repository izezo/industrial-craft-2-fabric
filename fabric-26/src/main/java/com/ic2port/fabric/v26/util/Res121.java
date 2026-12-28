package com.ic2port.fabric.v26.util;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;

/** Cross-version Item.use() result helper for MC 1.21.1 vs 1.21.2+. */
public final class Res121 {
    private Res121() { }

    public static InteractionResult success(ItemStack stack, boolean swing) {
        return stack == null ? InteractionResult.SUCCESS : InteractionResult.SUCCESS.heldItemTransformedTo(stack);
    }
    public static InteractionResult success(ItemStack stack) {
        return stack == null ? InteractionResult.SUCCESS : InteractionResult.SUCCESS.heldItemTransformedTo(stack);
    }
    public static InteractionResult pass(ItemStack stack) {
        return InteractionResult.PASS;
    }
    public static InteractionResult fail(ItemStack stack) {
        return InteractionResult.FAIL;
    }
    public static InteractionResult consume(ItemStack stack) {
        return InteractionResult.CONSUME;
    }
    public static InteractionResult actionResult(InteractionResult res) {
        return res;
    }
    public static boolean isAccepted(InteractionResult res) {
        return res.consumesAction();
    }

    public static void tickItem(ItemStack stack, net.minecraft.server.level.ServerLevel world,
            net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
        stack.getItem().inventoryTick(stack, world, entity, selected ? net.minecraft.world.entity.EquipmentSlot.MAINHAND : null);
    }
}
