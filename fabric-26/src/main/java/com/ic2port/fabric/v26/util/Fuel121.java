package com.ic2port.fabric.v26.util;

import java.util.LinkedHashMap;
import java.util.Map;
//? if <26.3 {
import net.fabricmc.fabric.api.registry.FuelValueEvents;
//? } else {
/*import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;*///? }
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Cross-version furnace fuel registration & lookup helper (1.21.1 vs 1.21.2+). */
public final class Fuel121 {
    private static final Map<Item, Integer> REGISTERED = new LinkedHashMap<>();
    private static boolean hooked = false;
    //? if <26.3 {
    private static volatile net.minecraft.world.level.block.entity.FuelValues activeRegistry;
    //? } else {
    /*private static volatile net.minecraft.server.MinecraftServer activeServer;
    private static final Map<Item, Integer> RESOLVED_CACHE = new java.util.concurrent.ConcurrentHashMap<>();*///? }

    private Fuel121() { }

    public static void add(Item item, int ticks) {
        if (item == null || ticks <= 0) return;
        REGISTERED.put(item, ticks);
        if (!hooked) {
            hooked = true;
            //? if <26.3 {
            FuelValueEvents.BUILD.register((builder, context) -> {
                REGISTERED.forEach(builder::add);
            });
            //? } else {
            /*DefaultItemComponentEvents.MODIFY.register(ctx -> {
                REGISTERED.forEach((it, t) -> ctx.modify(it, b -> b.set(
                        DataComponents.COOKING_FUEL,
                        new CookingFuel(new ResolvableInt.Constant(t), new ResolvableFloat.Constant(1.0f)))));
            });*///? }
        }
    }

    //? if <26.3 {
    public static void setActive(net.minecraft.world.level.block.entity.FuelValues registry) {
        activeRegistry = registry;
    }
    //? } else {
    /*public static void setActiveServer(net.minecraft.server.MinecraftServer server) {
        activeServer = server;
        RESOLVED_CACHE.clear();
    }*///? }

    public static Integer get(Item item) {
        if (item == null) return null;
        Integer reg = REGISTERED.get(item);
        if (reg != null) return reg;
        //? if <26.3 {
        net.minecraft.world.level.block.entity.FuelValues r = activeRegistry;
        if (r != null) {
            int t = r.burnDuration(new ItemStack(item));
            if (t > 0) return t;
        }
        //? } else {
        /*Integer cached = RESOLVED_CACHE.get(item);
        if (cached != null) return cached > 0 ? cached : null;
        CookingFuel cf = item.components().get(DataComponents.COOKING_FUEL);
        if (cf != null) {
            int t = 0;
            if (cf.burnTime() instanceof ResolvableInt.Constant c) {
                t = c.value();
            } else {
                var srv = activeServer;
                if (srv != null) {
                    var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(srv.overworld())
                            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.EMPTY);
                    var ctx = new net.minecraft.world.level.storage.loot.LootContext.Builder(params)
                            .create(java.util.Optional.empty());
                    t = cf.burnTime().get(ctx, 0);
                }
            }
            if (activeServer != null || cf.burnTime() instanceof ResolvableInt.Constant) {
                RESOLVED_CACHE.put(item, Math.max(0, t));
            }
            if (t > 0) return t;
        }*///? }
        return null;
    }
}
