package com.ic2port.fabric.v115.fluid.compat;


import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import java.util.Iterator;
import java.util.NoSuchElementException;

/** Minimal 1.16.5 ItemStorage backed directly by vanilla SidedInventory / Inventory. */
public final class ItemStorage {
    @SuppressWarnings("unchecked")
    public static final SimpleBlockApiLookup<Storage<ItemVariant>, Direction> SIDED =
            new SimpleBlockApiLookup<Storage<ItemVariant>, Direction>();

    static {
        SIDED.registerFallback((world, pos, state, be, side) -> {
            if (be instanceof SidedInventory) {
                if (side == null) return null;
                int[] available = ((SidedInventory) be).getInvAvailableSlots(side);
                if (available == null || available.length == 0) {
                    return null;
                }
                return new InvStorage((Inventory) be, (SidedInventory) be, side);
            }
            if (be instanceof Inventory) {
                return new InvStorage((Inventory) be, null, side);
            }
            return null;
        });
    }

    private static final class InvStorage implements Storage<ItemVariant> {
        private final Inventory inv;
        private final SidedInventory sided;
        private final Direction side;

        InvStorage(Inventory inv, SidedInventory sided, Direction side) {
            this.inv = inv; this.sided = sided; this.side = side;
        }

        private int[] slots() {
            if (sided != null && side != null) return sided.getInvAvailableSlots(side);
            int[] arr = new int[inv.getInvSize()];
            for (int i = 0; i < arr.length; i++) arr[i] = i;
            return arr;
        }

        @Override
        public boolean supportsInsertion() {
            return slots().length > 0;
        }

        @Override
        public boolean supportsExtraction() {
            return slots().length > 0;
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext tx) {
            if (resource == null || resource.isBlank() || maxAmount <= 0L) return 0L;
            long remaining = maxAmount;
            for (int slot : slots()) {
                if (remaining <= 0L) break;
                ItemStack probe = resource.toStack(1);
                if (!inv.isValidInvStack(slot, probe)) continue;
                if (sided != null && !sided.canInsertInvStack(slot, probe, side)) continue;
                ItemStack cur = inv.getInvStack(slot);
                int maxStack = Math.min(inv.getInvMaxStackAmount(), probe.getMaxCount());
                int canAdd = cur.isEmpty() ? maxStack : (com.ic2port.fabric.v115.util.Misc116.canCombine(cur, probe) && cur.getCount() < maxStack ? maxStack - cur.getCount() : 0);
                if (canAdd <= 0) continue;
                int add = (int) Math.min(canAdd, remaining);
                final ItemStack prev = cur.copy();
                if (tx != null) tx.addCloseCallback((t, r) -> { if (r.wasAborted()) inv.setInvStack(slot, prev); });
                if (cur.isEmpty()) inv.setInvStack(slot, resource.toStack(add));
                else { ItemStack ns = cur.copy(); ns.increment(add); inv.setInvStack(slot, ns); }
                remaining -= add;
            }
            long transferred = maxAmount - remaining;
            if (transferred > 0L) {
                if (tx == null) {
                    inv.markDirty();
                } else {
                    tx.addOuterCloseCallback(r -> {
                        if (r.wasCommitted()) inv.markDirty();
                    });
                }
            }
            return transferred;
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext tx) {
            if (resource == null || resource.isBlank() || maxAmount <= 0L) return 0L;
            ItemStack probe = resource.toStack(1);
            long remaining = maxAmount;
            for (int slot : slots()) {
                if (remaining <= 0L) break;
                ItemStack cur = inv.getInvStack(slot);
                if (cur.isEmpty() || !com.ic2port.fabric.v115.util.Misc116.canCombine(cur, probe)) continue;
                if (sided != null && !sided.canExtractInvStack(slot, cur, side)) continue;
                int take = (int) Math.min(cur.getCount(), remaining);
                final ItemStack prev = cur.copy();
                if (tx != null) tx.addCloseCallback((t, r) -> { if (r.wasAborted()) inv.setInvStack(slot, prev); });
                ItemStack ns = cur.copy();
                ns.decrement(take);
                inv.setInvStack(slot, ns.isEmpty() ? ItemStack.EMPTY : ns);
                remaining -= take;
            }
            long transferred = maxAmount - remaining;
            if (transferred > 0L) {
                if (tx == null) {
                    inv.markDirty();
                } else {
                    tx.addOuterCloseCallback(r -> {
                        if (r.wasCommitted()) inv.markDirty();
                    });
                }
            }
            return transferred;
        }

        @Override
        public Iterator<StorageView<ItemVariant>> iterator() {
            final int[] slotIds = slots();
            return new Iterator<StorageView<ItemVariant>>() {
                private int index = 0;

                @Override
                public boolean hasNext() {
                    return index < slotIds.length;
                }

                @Override
                public StorageView<ItemVariant> next() {
                    if (index >= slotIds.length) throw new NoSuchElementException();
                    final int slot = slotIds[index++];
                    return new StorageView<ItemVariant>() {
                        @Override
                        public long extract(ItemVariant resource, long maxAmount, TransactionContext tx) {
                            if (resource == null || resource.isBlank() || maxAmount <= 0L) return 0L;
                            ItemStack cur = inv.getInvStack(slot);
                            if (cur.isEmpty() || !com.ic2port.fabric.v115.util.Misc116.canCombine(cur, resource.toStack(1))) return 0L;
                            if (sided != null && !sided.canExtractInvStack(slot, cur, side)) return 0L;
                            int take = (int) Math.min(cur.getCount(), maxAmount);
                            if (take <= 0) return 0L;
                            final ItemStack prev = cur.copy();
                            if (tx != null) tx.addCloseCallback((t, r) -> { if (r.wasAborted()) inv.setInvStack(slot, prev); });
                            ItemStack ns = cur.copy();
                            ns.decrement(take);
                            inv.setInvStack(slot, ns.isEmpty() ? ItemStack.EMPTY : ns);
                            if (tx == null) {
                                inv.markDirty();
                            } else {
                                tx.addOuterCloseCallback(r -> { if (r.wasCommitted()) inv.markDirty(); });
                            }
                            return take;
                        }

                        @Override
                        public boolean isResourceBlank() {
                            return inv.getInvStack(slot).isEmpty();
                        }

                        @Override
                        public ItemVariant getResource() {
                            return ItemVariant.of(inv.getInvStack(slot));
                        }

                        @Override
                        public long getAmount() {
                            ItemStack cur = inv.getInvStack(slot);
                            return cur.isEmpty() ? 0L : cur.getCount();
                        }

                        @Override
                        public long getCapacity() {
                            ItemStack cur = inv.getInvStack(slot);
                            int max = inv.getInvMaxStackAmount();
                            return cur.isEmpty() ? max : Math.min(max, cur.getMaxCount());
                        }
                    };
                }
            };
        }
    }

    public static Storage<ItemVariant> of(Inventory inv, Direction side) {
        if (inv == null) return Storage.empty();
        if (inv instanceof SidedInventory) {
            if (side == null) return Storage.empty();
            int[] available = ((SidedInventory) inv).getInvAvailableSlots(side);
            if (available == null || available.length == 0) return Storage.empty();
            return new InvStorage(inv, (SidedInventory) inv, side);
        }
        return new InvStorage(inv, null, side);
    }

    private ItemStorage() { }
}
