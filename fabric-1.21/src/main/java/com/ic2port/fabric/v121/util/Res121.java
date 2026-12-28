package com.ic2port.fabric.v121.util;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
//? if <1.21.2 {
import net.minecraft.util.TypedActionResult;
//? }

/** Cross-version Item.use() result helper for MC 1.21.1 vs 1.21.2+. */
public final class Res121 {
    private Res121() { }

    //? if <1.21.2 {
    public static TypedActionResult<ItemStack> success(ItemStack stack, boolean swing) {
        return TypedActionResult.success(stack, swing);
    }
    public static TypedActionResult<ItemStack> success(ItemStack stack) {
        return TypedActionResult.success(stack);
    }
    public static TypedActionResult<ItemStack> pass(ItemStack stack) {
        return TypedActionResult.pass(stack);
    }
    public static TypedActionResult<ItemStack> fail(ItemStack stack) {
        return TypedActionResult.fail(stack);
    }
    public static TypedActionResult<ItemStack> consume(ItemStack stack) {
        return TypedActionResult.consume(stack);
    }
    public static ActionResult actionResult(TypedActionResult<ItemStack> res) {
        return res.getResult();
    }
    public static boolean isAccepted(TypedActionResult<ItemStack> res) {
        return res.getResult().isAccepted();
    }
    //? } else {
    /*public static ActionResult success(ItemStack stack, boolean swing) {
        return stack == null ? ActionResult.SUCCESS : ActionResult.SUCCESS.withNewHandStack(stack);
    }
    public static ActionResult success(ItemStack stack) {
        return stack == null ? ActionResult.SUCCESS : ActionResult.SUCCESS.withNewHandStack(stack);
    }
    public static ActionResult pass(ItemStack stack) {
        return ActionResult.PASS;
    }
    public static ActionResult fail(ItemStack stack) {
        return ActionResult.FAIL;
    }
    public static ActionResult consume(ItemStack stack) {
        return ActionResult.CONSUME;
    }
    public static ActionResult actionResult(ActionResult res) {
        return res;
    }
    public static boolean isAccepted(ActionResult res) {
        return res.isAccepted();
    }*/
    //? }

    public static void tickItem(ItemStack stack, net.minecraft.server.world.ServerWorld world,
            net.minecraft.entity.Entity entity, int slot, boolean selected) {
        //? if <1.21.5 {
        stack.getItem().inventoryTick(stack, world, entity, slot, selected);
        //? } else {
        /*stack.getItem().inventoryTick(stack, world, entity, selected ? net.minecraft.entity.EquipmentSlot.MAINHAND : null);*/
        //? }
    }
}
