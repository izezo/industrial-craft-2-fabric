package com.ic2port.fabric.v116.fluid.compat;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import java.util.Objects;

/** NBT-preserving 1.16.5 ItemVariant helper matching Fabric Transfer API v1 semantics. */
public final class ItemVariant {
    private static final ItemVariant BLANK = new ItemVariant(Items.AIR, null);
    private final Item item;
    private final NbtCompound nbt;

    private ItemVariant(Item item, NbtCompound nbt) {
        this.item = item == null ? Items.AIR : item;
        this.nbt = (nbt == null || nbt.isEmpty() || this.item == Items.AIR) ? null : nbt.copy();
    }

    public static ItemVariant blank() { return BLANK; }
    public static ItemVariant of(Item item) { return (item == null || item == Items.AIR) ? BLANK : new ItemVariant(item, null); }
    public static ItemVariant of(Item item, NbtCompound nbt) { return (item == null || item == Items.AIR) ? BLANK : new ItemVariant(item, nbt); }
    public static ItemVariant of(ItemStack stack) {
        return (stack == null || stack.isEmpty()) ? BLANK : new ItemVariant(stack.getItem(), stack.getTag());
    }

    public Item getItem() { return item; }
    public NbtCompound getNbt() { return nbt == null ? null : nbt.copy(); }
    public boolean isBlank() { return item == Items.AIR; }
    public ItemStack toStack() { return toStack(1); }
    public ItemStack toStack(int count) {
        if (isBlank() || count <= 0) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item, count);
        if (nbt != null) stack.setTag(nbt.copy());
        return stack;
    }

    @Override public boolean equals(Object o) {
        if (!(o instanceof ItemVariant)) return false;
        ItemVariant that = (ItemVariant) o;
        return this.item == that.item && Objects.equals(this.nbt, that.nbt);
    }

    @Override public int hashCode() { return Objects.hash(item, nbt); }
}
