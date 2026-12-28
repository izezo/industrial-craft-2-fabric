package com.ic2port.fabric.v121.util;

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

    public static java.util.Optional<net.minecraft.registry.entry.RegistryEntry.Reference<net.minecraft.enchantment.Enchantment>> enchantEntry(
            net.minecraft.registry.RegistryKey<net.minecraft.enchantment.Enchantment> key) {
        var r = activeRegistries;
        if (r == null) return java.util.Optional.empty();
        return r.getOptionalWrapper(net.minecraft.registry.RegistryKeys.ENCHANTMENT)
                .flatMap(w -> w.getOptional(key));
    }

    public static int enchantLevel(ItemStack stack,
            net.minecraft.registry.RegistryKey<net.minecraft.enchantment.Enchantment> key) {
        return enchantEntry(key)
                .map(e -> net.minecraft.enchantment.EnchantmentHelper.getLevel(e, stack))
                .orElse(0);
    }

    public static net.minecraft.registry.RegistryWrapper.WrapperLookup registries() {
        var r = activeRegistries;
        return r != null ? r : net.minecraft.registry.DynamicRegistryManager.of(net.minecraft.registry.Registries.REGISTRIES);
    }

    public static ItemStack decodeItem(NbtCompound tag) {
        if (tag == null || tag.isEmpty()) return ItemStack.EMPTY;
        return fromNbtOrEmpty(registries(), tag);
    }

    public static ItemStack fromNbtOrEmpty(net.minecraft.registry.RegistryWrapper.WrapperLookup lookup, NbtCompound tag) {
        if (tag == null || tag.isEmpty()) return ItemStack.EMPTY;
        //? if <1.21.5 {
        return ItemStack.fromNbtOrEmpty(lookup, tag);
        //? } else if <1.21.6 {
        /*return ItemStack.fromNbt(lookup, tag).orElse(ItemStack.EMPTY);*/
        //? } else {
        /*return ItemStack.CODEC.parse(lookup.getOps(net.minecraft.nbt.NbtOps.INSTANCE), tag)
                .resultOrPartial(err -> com.ic2port.fabric.v121.Ic2PortFabric1201.LOGGER.warn("Failed to decode ItemStack NBT {}: {}", tag, err))
                .orElse(ItemStack.EMPTY);*/
        //? }
    }

    public static net.minecraft.nbt.NbtElement toNbtAllowEmpty(ItemStack stack, net.minecraft.registry.RegistryWrapper.WrapperLookup lookup) {
        //? if <1.21.2 {
        return stack.encodeAllowEmpty(lookup);
        //? } else if <1.21.5 {
        /*return stack.toNbtAllowEmpty(lookup);*/
        //? } else if <1.21.6 {
        /*return stack.isEmpty() ? new NbtCompound() : stack.toNbt(lookup);*/
        //? } else {
        /*if (stack.isEmpty()) return new NbtCompound();
        return ItemStack.CODEC.encodeStart(lookup.getOps(net.minecraft.nbt.NbtOps.INSTANCE), stack)
                .resultOrPartial(err -> com.ic2port.fabric.v121.Ic2PortFabric1201.LOGGER.warn("Failed to encode ItemStack {}: {}", stack, err))
                .orElseGet(NbtCompound::new);*/
        //? }
    }

    public static NbtCompound encodeItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return new NbtCompound();
        //? if <1.21.2 {
        return (NbtCompound) stack.encode(registries());
        //? } else if <1.21.6 {
        /*return (NbtCompound) stack.toNbt(registries());*/
        //? } else {
        /*return (NbtCompound) ItemStack.CODEC.encodeStart(registries().getOps(net.minecraft.nbt.NbtOps.INSTANCE), stack)
                .resultOrPartial(err -> com.ic2port.fabric.v121.Ic2PortFabric1201.LOGGER.warn("Failed to encode ItemStack {}: {}", stack, err))
                .orElseGet(NbtCompound::new);*/
        //? }
    }

    public static NbtCompound encodeItemInto(ItemStack stack, NbtCompound target) {
        if (stack == null || stack.isEmpty()) return target;
        //? if <1.21.2 {
        NbtCompound encoded = (NbtCompound) stack.encode(registries());
        //? } else if <1.21.6 {
        /*NbtCompound encoded = (NbtCompound) stack.toNbt(registries());*/
        //? } else {
        /*NbtCompound encoded = (NbtCompound) ItemStack.CODEC.encodeStart(registries().getOps(net.minecraft.nbt.NbtOps.INSTANCE), stack)
                .resultOrPartial(err -> com.ic2port.fabric.v121.Ic2PortFabric1201.LOGGER.warn("Failed to encode ItemStack {}: {}", stack, err))
                .orElseGet(NbtCompound::new);*/
        //? }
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
        //? if <1.21.9 {
        return comp != null && comp.contains(key);
        //? } else {
        /*return comp != null && comp.copyNbt().contains(key);*/
        //? }
    }

    @SuppressWarnings("deprecation")
    public static boolean contains(ItemStack stack, String key, int type) {
        NbtComponent comp = stack == null || stack.isEmpty() ? null : stack.get(DataComponentTypes.CUSTOM_DATA);
        //? if <1.21.9 {
        return comp != null && com.ic2port.fabric.v121.util.Nbt121.containsType(comp.getNbt(), key, type);
        //? } else {
        /*return comp != null && com.ic2port.fabric.v121.util.Nbt121.containsType(comp.copyNbt(), key, type);*/
        //? }
    }

    public static long getLong(ItemStack stack, String key) {
        NbtCompound nbt = get(stack);
        return nbt != null ? com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, key) : 0L;
    }

    public static int getInt(ItemStack stack, String key) {
        NbtCompound nbt = get(stack);
        return nbt != null ? com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, key) : 0;
    }

    public static double getDouble(ItemStack stack, String key) {
        NbtCompound nbt = get(stack);
        return nbt != null ? com.ic2port.fabric.v121.util.Nbt121.getDouble(nbt, key) : 0.0;
    }

    public static boolean getBoolean(ItemStack stack, String key) {
        NbtCompound nbt = get(stack);
        return nbt != null && com.ic2port.fabric.v121.util.Nbt121.getBoolean(nbt, key);
    }

    public static String getString(ItemStack stack, String key) {
        NbtCompound nbt = get(stack);
        return nbt != null ? com.ic2port.fabric.v121.util.Nbt121.getString(nbt, key) : "";
    }

    public static NbtCompound getCompound(ItemStack stack, String key) {
        NbtCompound nbt = get(stack);
        return nbt != null ? com.ic2port.fabric.v121.util.Nbt121.getCompound(nbt, key) : new NbtCompound();
    }

    public static NbtList getList(ItemStack stack, String key, int type) {
        NbtCompound nbt = get(stack);
        return nbt != null ? com.ic2port.fabric.v121.util.Nbt121.getList(nbt, key, type) : new NbtList();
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
        //? if <1.21.9 {
        NbtComponent comp = stack.get(DataComponentTypes.BLOCK_ENTITY_DATA);
        return comp == null || comp.isEmpty() ? null : comp.copyNbt();
        //? } else {
        /*net.minecraft.entity.TypedEntityData<BlockEntityType<?>> comp = stack.get(DataComponentTypes.BLOCK_ENTITY_DATA);
        if (comp == null) return null;
        NbtCompound nbt = comp.copyNbtWithoutId();
        return nbt.isEmpty() ? null : nbt;*/
        //? }
    }

    public static void setBlockEntityNbt(ItemStack stack, BlockEntityType<?> type, @Nullable NbtCompound nbt) {
        if (stack == null || stack.isEmpty()) return;
        if (nbt == null || nbt.isEmpty()) {
            stack.remove(DataComponentTypes.BLOCK_ENTITY_DATA);
        } else {
            //? if <1.21.6 {
            BlockItem.setBlockEntityData(stack, type, nbt.copy());
            //? } else {
            /*net.minecraft.storage.NbtWriteView wv = net.minecraft.storage.NbtWriteView.create(net.minecraft.util.ErrorReporter.EMPTY, registries());
            View121.putAll(wv, nbt.copy());
            BlockItem.setBlockEntityData(stack, type, wv);*/
            //? }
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
