package com.ic2port.fabric.v116.fluid.compat;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;

/** Drop-in 1.16.5 ContainerItemContext for hand / single-stack fluid item transfers. */
public interface ContainerItemContext {
    ItemStack getItemStack();
    long exchange(ItemStack newStack, long maxAmount, TransactionContext tx);
    default ItemVariant getItemVariant() { return ItemVariant.of(getItemStack()); }
    default long getAmount() { return getItemStack() == null || getItemStack().isEmpty() ? 0L : getItemStack().getCount(); }
    default long exchange(ItemVariant newVariant, long maxAmount, TransactionContext tx) {
        if (maxAmount <= 0L) return 0L;
        return exchange(newVariant == null ? ItemStack.EMPTY : newVariant.toStack((int) Math.min(Integer.MAX_VALUE, maxAmount)), maxAmount, tx);
    }

    static ContainerItemContext ofPlayerHand(final PlayerEntity player, final Hand hand) {
        return new ContainerItemContext() {
            @Override public ItemStack getItemStack() { return player.getStackInHand(hand); }
            @Override public long exchange(ItemStack newStack, long maxAmount, TransactionContext tx) {
                if (maxAmount <= 0L) return 0L;
                final ItemStack prev = player.getStackInHand(hand).copy();
                if (tx != null) {
                    tx.addCloseCallback((t, r) -> {
                        if (r.wasAborted()) player.setStackInHand(hand, prev);
                    });
                    tx.addOuterCloseCallback(r -> {
                        if (r.wasCommitted()) player.inventory.markDirty();
                    });
                }
                player.setStackInHand(hand, newStack);
                if (tx == null) {
                    player.inventory.markDirty();
                }
                return maxAmount;
            }
        };
    }

    static ContainerItemContext withInitial(final ItemStack initial) {
        final ItemStack[] holder = new ItemStack[] { initial };
        return new ContainerItemContext() {
            @Override public ItemStack getItemStack() { return holder[0]; }
            @Override public long exchange(ItemStack newStack, long maxAmount, TransactionContext tx) {
                if (maxAmount <= 0L) return 0L;
                final ItemStack prev = holder[0].copy();
                if (tx != null) {
                    tx.addCloseCallback((t, r) -> {
                        if (r.wasAborted()) holder[0] = prev;
                    });
                }
                holder[0] = newStack;
                return maxAmount;
            }
        };
    }

    static ContainerItemContext withConstant(ItemStack stack) {
        return withInitial(stack);
    }

    static ContainerItemContext ofSingleSlot(final SingleStackStorage slot) {
        return new ContainerItemContext() {
            @Override public ItemStack getItemStack() { return slot.getStack(); }
            @Override public long exchange(ItemStack newStack, long maxAmount, TransactionContext tx) {
                if (maxAmount <= 0L) return 0L;
                final ItemStack prev = slot.getStack().copy();
                if (tx != null) {
                    tx.addCloseCallback((t, r) -> {
                        if (r.wasAborted()) slot.setStack(prev);
                    });
                }
                slot.setStack(newStack);
                return maxAmount;
            }
        };
    }

    static ContainerItemContext ofSingleSlot(final net.minecraft.inventory.Inventory inv, final int slot) {
        return new ContainerItemContext() {
            @Override public ItemStack getItemStack() { return inv.getStack(slot); }
            @Override public long exchange(ItemStack newStack, long maxAmount, TransactionContext tx) {
                if (maxAmount <= 0L) return 0L;
                final ItemStack prev = inv.getStack(slot).copy();
                if (tx != null) {
                    tx.addCloseCallback((t, r) -> {
                        if (r.wasAborted()) inv.setStack(slot, prev);
                    });
                    tx.addOuterCloseCallback(r -> {
                        if (r.wasCommitted()) inv.markDirty();
                    });
                }
                inv.setStack(slot, newStack);
                if (tx == null) {
                    inv.markDirty();
                }
                return maxAmount;
            }
        };
    }
}
