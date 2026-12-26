package com.ic2port.fabric.v119.util;

import net.minecraft.item.ItemStack;

/** Small version-neutral helpers shared across 1.18.2, 1.19.2, and 1.19.4. */
public final class Misc119 {
    private Misc119() { }

    public static ItemStack copyWithCount(ItemStack stack, int count) {
        if (stack == null || stack.isEmpty() || count <= 0) return ItemStack.EMPTY;
        ItemStack copy = stack.copy();
        copy.setCount(count);
        return copy;
    }
}
