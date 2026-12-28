package com.ic2port.fabric.v115.fluid.compat;

import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Pure-Java ItemApiLookup replacement for MC 1.14/1.15 (fabric-api-lookup-api-v1 absent in FAPI 0.28.5). */
public final class SimpleItemApiLookup<A, C> {
    @FunctionalInterface
    public interface ItemApiProvider<A, C> {
        A find(ItemStack itemStack, C context);
    }

    private final Map<Item, ItemApiProvider<A, C>> itemProviders =
            new IdentityHashMap<Item, ItemApiProvider<A, C>>();
    private final List<ItemApiProvider<A, C>> fallbacks = new ArrayList<ItemApiProvider<A, C>>();

    public void registerForItems(ItemApiProvider<A, C> provider, ItemConvertible... items) {
        if (provider == null || items == null) return;
        for (ItemConvertible ic : items) {
            if (ic != null && ic.asItem() != null) {
                itemProviders.put(ic.asItem(), provider);
            }
        }
    }

    public void registerFallback(ItemApiProvider<A, C> provider) {
        if (provider != null) fallbacks.add(provider);
    }

    public A find(ItemStack stack, C context) {
        if (stack == null || stack.isEmpty()) return null;
        ItemApiProvider<A, C> p = itemProviders.get(stack.getItem());
        if (p != null) {
            A res = p.find(stack, context);
            if (res != null) return res;
        }
        for (ItemApiProvider<A, C> fb : fallbacks) {
            A res = fb.find(stack, context);
            if (res != null) return res;
        }
        return null;
    }
}
