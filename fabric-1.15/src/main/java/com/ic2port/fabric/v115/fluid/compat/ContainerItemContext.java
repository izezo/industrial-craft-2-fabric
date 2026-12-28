package com.ic2port.fabric.v115.fluid.compat;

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
                final ItemStack cur = player.getStackInHand(hand);
                if (cur.isEmpty() || cur.getCount() < maxAmount) return 0L;
                final ItemStack prev = cur.copy();
                if (cur.getCount() == maxAmount) {
                    if (tx != null) {
                        tx.addCloseCallback((t, r) -> {
                            if (r.wasAborted()) player.setStackInHand(hand, prev);
                        });
                        tx.addOuterCloseCallback(r -> {
                            if (r.wasCommitted()) player.inventory.markDirty();
                        });
                    }
                    player.setStackInHand(hand, newStack == null ? ItemStack.EMPTY : newStack);
                    if (tx == null) {
                        player.inventory.markDirty();
                    }
                    return maxAmount;
                }
                final ItemStack rem = cur.copy();
                rem.decrement((int) maxAmount);
                final ItemStack toGive = newStack == null ? ItemStack.EMPTY : newStack.copy();
                if (tx != null) {
                    tx.addCloseCallback((t, r) -> {
                        if (r.wasAborted()) player.setStackInHand(hand, prev);
                    });
                    tx.addOuterCloseCallback(r -> {
                        if (r.wasCommitted()) {
                            if (!toGive.isEmpty()) {
                                com.ic2port.fabric.v115.util.Misc116.offerOrDrop(player.inventory, toGive);
                            }
                            player.inventory.markDirty();
                        }
                    });
                }
                player.setStackInHand(hand, rem);
                if (tx == null) {
                    if (!toGive.isEmpty()) {
                        com.ic2port.fabric.v115.util.Misc116.offerOrDrop(player.inventory, toGive);
                    }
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
                final ItemStack cur = holder[0];
                if (cur.isEmpty() || cur.getCount() != maxAmount) return 0L;
                final ItemStack prev = cur.copy();
                if (tx != null) {
                    tx.addCloseCallback((t, r) -> {
                        if (r.wasAborted()) holder[0] = prev;
                    });
                }
                holder[0] = newStack == null ? ItemStack.EMPTY : newStack;
                return maxAmount;
            }
        };
    }

    static ContainerItemContext withConstant(final ItemStack stack) {
        return new ContainerItemContext() {
            @Override public ItemStack getItemStack() { return stack == null ? ItemStack.EMPTY : stack.copy(); }
            @Override public long exchange(ItemStack newStack, long maxAmount, TransactionContext tx) { return 0L; }
        };
    }

    static ContainerItemContext ofSingleSlot(final SingleStackStorage slot) {
        return new ContainerItemContext() {
            @Override public ItemStack getItemStack() { return slot.getStack(); }
            @Override public long exchange(ItemStack newStack, long maxAmount, TransactionContext tx) {
                if (maxAmount <= 0L) return 0L;
                final ItemStack cur = slot.getStack();
                if (cur.isEmpty() || cur.getCount() != maxAmount) return 0L;
                final ItemStack prev = cur.copy();
                if (tx != null) {
                    tx.addCloseCallback((t, r) -> {
                        if (r.wasAborted()) slot.setStack(prev);
                    });
                }
                slot.setStack(newStack == null ? ItemStack.EMPTY : newStack);
                return maxAmount;
            }
        };
    }

    static ContainerItemContext ofSingleSlot(final net.minecraft.inventory.Inventory inv, final int slot) {
        return new ContainerItemContext() {
            @Override public ItemStack getItemStack() { return inv.getInvStack(slot); }
            @Override public long exchange(ItemStack newStack, long maxAmount, TransactionContext tx) {
                if (maxAmount <= 0L) return 0L;
                final ItemStack cur = inv.getInvStack(slot);
                if (cur.isEmpty() || cur.getCount() != maxAmount) return 0L;
                final ItemStack prev = cur.copy();
                if (tx != null) {
                    tx.addCloseCallback((t, r) -> {
                        if (r.wasAborted()) inv.setInvStack(slot, prev);
                    });
                    tx.addOuterCloseCallback(r -> {
                        if (r.wasCommitted()) inv.markDirty();
                    });
                }
                inv.setInvStack(slot, newStack == null ? ItemStack.EMPTY : newStack);
                if (tx == null) {
                    inv.markDirty();
                }
                return maxAmount;
            }
        };
    }
}
