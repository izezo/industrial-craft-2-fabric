package com.ic2port.fabric.v121.util;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import java.util.LinkedHashMap;
import java.util.Map;
//? if <1.21.2 {
import net.fabricmc.fabric.api.registry.FuelRegistry;
//? } else {
/*import net.fabricmc.fabric.api.registry.FuelRegistryEvents;*/
//? }

/** Cross-version furnace fuel registration & lookup helper (1.21.1 vs 1.21.2+). */
public final class Fuel121 {
    private static final Map<Item, Integer> REGISTERED = new LinkedHashMap<>();
    //? if >=1.21.2 {
    /*private static boolean hooked = false;
    private static volatile net.minecraft.item.FuelRegistry activeRegistry;*/
    //? }

    private Fuel121() { }

    public static void add(Item item, int ticks) {
        if (item == null || ticks <= 0) return;
        REGISTERED.put(item, ticks);
        //? if <1.21.2 {
        FuelRegistry.INSTANCE.add(item, ticks);
        //? } else {
        /*if (!hooked) {
            hooked = true;
            FuelRegistryEvents.BUILD.register((builder, context) -> {
                REGISTERED.forEach(builder::add);
            });
        }*/
        //? }
    }

    //? if >=1.21.2 {
    /*public static void setActive(net.minecraft.item.FuelRegistry registry) {
        activeRegistry = registry;
    }*/
    //? }

    public static Integer get(Item item) {
        if (item == null) return null;
        //? if <1.21.2 {
        return FuelRegistry.INSTANCE.get(item);
        //? } else {
        /*Integer reg = REGISTERED.get(item);
        if (reg != null) return reg;
        net.minecraft.item.FuelRegistry r = activeRegistry;
        if (r != null) {
            int t = r.getFuelTicks(new ItemStack(item));
            if (t > 0) return t;
        }
        return null;*/
        //? }
    }
}
