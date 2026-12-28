package com.ic2port.fabric.v1206.util;

import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Helper wrapping Minecraft 1.20.5+ DataComponentTypes.CUSTOM_DATA and
 * BLOCK_ENTITY_DATA so IC2 item metadata behaves cleanly without dropped writes.
 */
public final class ItemNbt1206 {
    private static volatile net.minecraft.registry.RegistryWrapper.WrapperLookup activeRegistries;

    private ItemNbt1206() { }

    public static void setActiveRegistries(@Nullable net.minecraft.registry.RegistryWrapper.WrapperLookup registries) {
        activeRegistries = registries;
    }

    public static net.minecraft.registry.RegistryWrapper.WrapperLookup registries() {
        var r = activeRegistries;
        return r != null ? r : net.minecraft.registry.DynamicRegistryManager.of(net.minecraft.registry.Registries.REGISTRIES);
    }

    public static ItemStack decodeItem(NbtCompound tag) {
        if (tag == null || tag.isEmpty()) return ItemStack.EMPTY;
        return ItemStack.fromNbtOrEmpty(registries(), tag);
    }

    public static NbtCompound encodeItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return new NbtCompound();
        return (NbtCompound) stack.encode(registries());
    }

    public static NbtCompound encodeItemInto(ItemStack stack, NbtCompound target) {
        if (stack == null || stack.isEmpty()) return target;
        NbtCompound encoded = (NbtCompound) stack.encode(registries());
        target.copyFrom(encoded);
        return target;
    }

    public static boolean hasNbt(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        NbtComponent comp = stack.get(DataComponentTypes.CUSTOM_DATA);
        return comp != null && !comp.isEmpty();
    }

    /** Returns a mutable copy of the item's CUSTOM_DATA compound, or null if absent/empty. */
    @Nullable
    public static NbtCompound get(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        NbtComponent comp = stack.get(DataComponentTypes.CUSTOM_DATA);
        if (comp == null || comp.isEmpty()) return null;
        return comp.copyNbt();
    }

    /** Returns a mutable copy of CUSTOM_DATA, never null. Remember to call set(...) if modified. */
    public static NbtCompound getOrEmpty(ItemStack stack) {
        NbtCompound nbt = get(stack);
        return nbt != null ? nbt : new NbtCompound();
    }

    public static void set(ItemStack stack, @Nullable NbtCompound nbt) {
        if (stack == null || stack.isEmpty()) return;
        if (nbt == null || nbt.isEmpty()) {
            stack.remove(DataComponentTypes.CUSTOM_DATA);
        } else {
            stack.set(DataComponentTypes.CUSTOM_DATA, NbtComponent.of(nbt.copy()));
        }
    }

    public static void update(ItemStack stack, Consumer<NbtCompound> mutator) {
        if (stack == null || stack.isEmpty()) return;
        NbtCompound nbt = getOrEmpty(stack);
        mutator.accept(nbt);
        set(stack, nbt);
    }

    public static boolean contains(ItemStack stack, String key) {
        NbtComponent comp = stack == null || stack.isEmpty() ? null : stack.get(DataComponentTypes.CUSTOM_DATA);
        return comp != null && comp.contains(key);
    }

    @SuppressWarnings("deprecation")
    public static boolean contains(ItemStack stack, String key, int type) {
        NbtComponent comp = stack == null || stack.isEmpty() ? null : stack.get(DataComponentTypes.CUSTOM_DATA);
        return comp != null && comp.getNbt().contains(key, type);
    }

    public static long getLong(ItemStack stack, String key) {
        NbtCompound nbt = get(stack);
        return nbt != null ? nbt.getLong(key) : 0L;
    }

    public static int getInt(ItemStack stack, String key) {
        NbtCompound nbt = get(stack);
        return nbt != null ? nbt.getInt(key) : 0;
    }

    public static double getDouble(ItemStack stack, String key) {
        NbtCompound nbt = get(stack);
        return nbt != null ? nbt.getDouble(key) : 0.0;
    }

    public static boolean getBoolean(ItemStack stack, String key) {
        NbtCompound nbt = get(stack);
        return nbt != null && nbt.getBoolean(key);
    }

    public static String getString(ItemStack stack, String key) {
        NbtCompound nbt = get(stack);
        return nbt != null ? nbt.getString(key) : "";
    }

    public static NbtCompound getCompound(ItemStack stack, String key) {
        NbtCompound nbt = get(stack);
        return nbt != null ? nbt.getCompound(key) : new NbtCompound();
    }

    public static NbtList getList(ItemStack stack, String key, int type) {
        NbtCompound nbt = get(stack);
        return nbt != null ? nbt.getList(key, type) : new NbtList();
    }

    public static void putLong(ItemStack stack, String key, long value) {
        update(stack, n -> n.putLong(key, value));
    }

    public static void putInt(ItemStack stack, String key, int value) {
        update(stack, n -> n.putInt(key, value));
    }

    public static void putDouble(ItemStack stack, String key, double value) {
        update(stack, n -> n.putDouble(key, value));
    }

    public static void putBoolean(ItemStack stack, String key, boolean value) {
        update(stack, n -> n.putBoolean(key, value));
    }

    public static void putString(ItemStack stack, String key, String value) {
        update(stack, n -> n.putString(key, value));
    }

    public static void put(ItemStack stack, String key, NbtElement value) {
        update(stack, n -> n.put(key, value));
    }

    public static void remove(ItemStack stack, String key) {
        if (!contains(stack, key)) return;
        update(stack, n -> n.remove(key));
    }

    @Nullable
    public static NbtCompound getBlockEntityNbt(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        NbtComponent comp = stack.get(DataComponentTypes.BLOCK_ENTITY_DATA);
        return comp == null || comp.isEmpty() ? null : comp.copyNbt();
    }

    public static void setBlockEntityNbt(ItemStack stack, BlockEntityType<?> type, @Nullable NbtCompound nbt) {
        if (stack == null || stack.isEmpty()) return;
        if (nbt == null || nbt.isEmpty()) {
            stack.remove(DataComponentTypes.BLOCK_ENTITY_DATA);
        } else {
            BlockItem.setBlockEntityData(stack, type, nbt.copy());
        }
    }

    public static boolean customDataEquals(ItemStack a, ItemStack b) {
        NbtComponent ca = a.get(DataComponentTypes.CUSTOM_DATA);
        NbtComponent cb = b.get(DataComponentTypes.CUSTOM_DATA);
        if (ca != null && ca.isEmpty()) ca = null;
        if (cb != null && cb.isEmpty()) cb = null;
        if (ca == null && cb == null) return true;
        if (ca == null || cb == null) return false;
        return ca.equals(cb);
    }
}
