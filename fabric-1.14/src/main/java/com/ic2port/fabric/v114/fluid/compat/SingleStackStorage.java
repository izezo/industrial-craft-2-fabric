package com.ic2port.fabric.v114.fluid.compat;

import net.minecraft.item.ItemStack;

/** Minimal 1.16.5 SingleStackStorage helper for fluid item container tests. */
public abstract class SingleStackStorage {
    protected abstract ItemStack getStack();
    protected abstract void setStack(ItemStack stack);
}
