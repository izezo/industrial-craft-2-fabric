package com.ic2port.fabric.v116.util;

import net.minecraft.item.ItemStack;

/** Small MC 1.16.5 item helpers. */
public final class Misc119 {
    private Misc119() { }

    public static ItemStack copyWithCount(ItemStack stack, int count) {
        if (stack == null || stack.isEmpty() || count <= 0) return ItemStack.EMPTY;
        ItemStack copy = stack.copy();
        copy.setCount(count);
        return copy;
    }
}
