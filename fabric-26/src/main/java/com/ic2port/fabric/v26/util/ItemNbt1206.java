package com.ic2port.fabric.v26.util;

import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Helper wrapping Minecraft 1.20.5+ DataComponentTypes.CUSTOM_DATA and
 * BLOCK_ENTITY_DATA so IC2 item metadata behaves cleanly without dropped writes.
 */
public final class ItemNbt1206 {
    private static volatile net.minecraft.core.HolderLookup.Provider activeRegistries;

    private ItemNbt1206() { }

    public static void setActiveRegistries(@Nullable net.minecraft.core.HolderLookup.Provider registries) {
        activeRegistries = registries;
    }

    public static java.util.Optional<net.minecraft.core.Holder.Reference<net.minecraft.world.item.enchantment.Enchantment>> enchantEntry(
            net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key) {
        var r = activeRegistries;
        if (r == null) return java.util.Optional.empty();
        return r.lookup(net.minecraft.core.registries.Registries.ENCHANTMENT)
                .flatMap(w -> w.get(key));
    }

    public static int enchantLevel(ItemStack stack,
            net.minecraft.resources.ResourceKey<net.minecraft.world.item.enchantment.Enchantment> key) {
        return enchantEntry(key)
                .map(e -> net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(e, stack))
                .orElse(0);
    }

    public static net.minecraft.core.HolderLookup.Provider registries() {
        var r = activeRegistries;
        return r != null ? r : net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
    }

    public static ItemStack decodeItem(CompoundTag tag) {
        if (tag == null || tag.isEmpty()) return ItemStack.EMPTY;
        return fromNbtOrEmpty(registries(), tag);
    }

    //? if <26.4 {
    public static ItemStack fromNbtOrEmpty(net.minecraft.core.HolderLookup.Provider lookup, CompoundTag tag) {
    //? } else {
    /*public static ItemStack fromNbtOrEmpty(net.minecraft.core.HolderGetter.Provider lookup, CompoundTag tag) {*///? }
        if (tag == null || tag.isEmpty()) return ItemStack.EMPTY;
        /*return ItemStack.fromNbt(lookup, tag).orElse(ItemStack.EMPTY);*/
        return ItemStack.CODEC.parse(lookup.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), tag)
                .resultOrPartial(err -> com.ic2port.fabric.v26.Ic2PortFabric1201.LOGGER.warn("Failed to decode ItemStack NBT {}: {}", tag, err))
                .orElse(ItemStack.EMPTY);
    }

    //? if <26.4 {
    public static net.minecraft.nbt.Tag toNbtAllowEmpty(ItemStack stack, net.minecraft.core.HolderLookup.Provider lookup) {
    //? } else {
    /*public static net.minecraft.nbt.Tag toNbtAllowEmpty(ItemStack stack, net.minecraft.core.HolderGetter.Provider lookup) {*///? }
        /*return stack.toNbtAllowEmpty(lookup);*/
        if (stack.isEmpty()) return new CompoundTag();
        return ItemStack.CODEC.encodeStart(lookup.createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), stack)
                .resultOrPartial(err -> com.ic2port.fabric.v26.Ic2PortFabric1201.LOGGER.warn("Failed to encode ItemStack {}: {}", stack, err))
                .orElseGet(CompoundTag::new);
    }

    public static CompoundTag encodeItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return new CompoundTag();
        /*return (NbtCompound) stack.toNbt(registries());*/
        return (CompoundTag) ItemStack.CODEC.encodeStart(registries().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), stack)
                .resultOrPartial(err -> com.ic2port.fabric.v26.Ic2PortFabric1201.LOGGER.warn("Failed to encode ItemStack {}: {}", stack, err))
                .orElseGet(CompoundTag::new);
    }

    public static CompoundTag encodeItemInto(ItemStack stack, CompoundTag target) {
        if (stack == null || stack.isEmpty()) return target;
        /*NbtCompound encoded = (NbtCompound) stack.toNbt(registries());*/
        CompoundTag encoded = (CompoundTag) ItemStack.CODEC.encodeStart(registries().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), stack)
                .resultOrPartial(err -> com.ic2port.fabric.v26.Ic2PortFabric1201.LOGGER.warn("Failed to encode ItemStack {}: {}", stack, err))
                .orElseGet(CompoundTag::new);
        target.merge(encoded);
        return target;
    }

    public static boolean hasNbt(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        CustomData comp = stack.get(DataComponents.CUSTOM_DATA);
        return comp != null && !comp.isEmpty();
    }

    /** Returns a mutable copy of the item's CUSTOM_DATA compound, or null if absent/empty. */
    @Nullable
    public static CompoundTag get(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        CustomData comp = stack.get(DataComponents.CUSTOM_DATA);
        if (comp == null || comp.isEmpty()) return null;
        return comp.copyTag();
    }

    /** Returns a mutable copy of CUSTOM_DATA, never null. Remember to call set(...) if modified. */
    public static CompoundTag getOrEmpty(ItemStack stack) {
        CompoundTag nbt = get(stack);
        return nbt != null ? nbt : new CompoundTag();
    }

    public static void set(ItemStack stack, @Nullable CompoundTag nbt) {
        if (stack == null || stack.isEmpty()) return;
        if (nbt == null || nbt.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(nbt.copy()));
        }
    }

    public static void update(ItemStack stack, Consumer<CompoundTag> mutator) {
        if (stack == null || stack.isEmpty()) return;
        CompoundTag nbt = getOrEmpty(stack);
        mutator.accept(nbt);
        set(stack, nbt);
    }

    public static boolean contains(ItemStack stack, String key) {
        CustomData comp = stack == null || stack.isEmpty() ? null : stack.get(DataComponents.CUSTOM_DATA);
        return comp != null && comp.copyTag().contains(key);
    }

    public static boolean contains(ItemStack stack, String key, int type) {
        CompoundTag nbt = get(stack);
        return nbt != null && com.ic2port.fabric.v26.util.Nbt121.containsType(nbt, key, type);
    }

    public static long getLong(ItemStack stack, String key) {
        CompoundTag nbt = get(stack);
        return nbt != null ? com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, key) : 0L;
    }

    public static int getInt(ItemStack stack, String key) {
        CompoundTag nbt = get(stack);
        return nbt != null ? com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, key) : 0;
    }

    public static double getDouble(ItemStack stack, String key) {
        CompoundTag nbt = get(stack);
        return nbt != null ? com.ic2port.fabric.v26.util.Nbt121.getDouble(nbt, key) : 0.0;
    }

    public static boolean getBoolean(ItemStack stack, String key) {
        CompoundTag nbt = get(stack);
        return nbt != null && com.ic2port.fabric.v26.util.Nbt121.getBoolean(nbt, key);
    }

    public static String getString(ItemStack stack, String key) {
        CompoundTag nbt = get(stack);
        return nbt != null ? com.ic2port.fabric.v26.util.Nbt121.getString(nbt, key) : "";
    }

    public static CompoundTag getCompound(ItemStack stack, String key) {
        CompoundTag nbt = get(stack);
        return nbt != null ? com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, key) : new CompoundTag();
    }

    public static ListTag getList(ItemStack stack, String key, int type) {
        CompoundTag nbt = get(stack);
        return nbt != null ? com.ic2port.fabric.v26.util.Nbt121.getList(nbt, key, type) : new ListTag();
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

    public static void put(ItemStack stack, String key, Tag value) {
        update(stack, n -> n.put(key, value));
    }

    public static void remove(ItemStack stack, String key) {
        if (!contains(stack, key)) return;
        update(stack, n -> n.remove(key));
    }

    @Nullable
    public static CompoundTag getBlockEntityNbt(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        net.minecraft.world.item.component.TypedEntityData<BlockEntityType<?>> comp = stack.get(DataComponents.BLOCK_ENTITY_DATA);
        if (comp == null) return null;
        CompoundTag nbt = comp.copyTagWithoutId();
        return nbt.isEmpty() ? null : nbt;
    }

    public static void setBlockEntityNbt(ItemStack stack, BlockEntityType<?> type, @Nullable CompoundTag nbt) {
        if (stack == null || stack.isEmpty()) return;
        if (nbt == null || nbt.isEmpty()) {
            stack.remove(DataComponents.BLOCK_ENTITY_DATA);
        } else {
            net.minecraft.world.level.storage.TagValueOutput wv = net.minecraft.world.level.storage.TagValueOutput.createWithContext(net.minecraft.util.ProblemReporter.DISCARDING, registries());
            View121.putAll(wv, nbt.copy());
            BlockItem.setBlockEntityData(stack, type, wv);
        }
    }

    public static boolean customDataEquals(ItemStack a, ItemStack b) {
        CustomData ca = a.get(DataComponents.CUSTOM_DATA);
        CustomData cb = b.get(DataComponents.CUSTOM_DATA);
        if (ca != null && ca.isEmpty()) ca = null;
        if (cb != null && cb.isEmpty()) cb = null;
        if (ca == null && cb == null) return true;
        if (ca == null || cb == null) return false;
        return ca.equals(cb);
    }
}
