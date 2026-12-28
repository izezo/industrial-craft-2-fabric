package com.ic2port.fabric.v119.util;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Hand;
//? if <1.19 {
/*import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;*/
//?}

/**
 * Compatibility helpers for Fabric Transfer API v1 across 1.18.2 (1.6.x) and 1.19.x (2.x+).
 */
public final class Fluid119 {
    private Fluid119() { }

    //? if <1.19 {
    /*public abstract static class SingleFluidStorage extends SingleVariantStorage<FluidVariant> {
        @Override
        protected FluidVariant getBlankVariant() {
            return FluidVariant.blank();
        }

        @Override
        protected long getCapacity(FluidVariant variant) {
            return getCapacity();
        }

        public abstract long getCapacity();

        public void writeNbt(NbtCompound nbt) {
            nbt.put("variant", variant.toNbt());
            nbt.putLong("amount", amount);
        }

        public void readNbt(NbtCompound nbt) {
            if (nbt == null) {
                variant = FluidVariant.blank();
                amount = 0L;
                return;
            }
            variant = FluidVariant.fromNbt(nbt.getCompound("variant"));
            amount = nbt.getLong("amount");
            if (amount <= 0L || variant.isBlank()) {
                variant = FluidVariant.blank();
                amount = 0L;
            }
        }

        public static SingleFluidStorage withFixedCapacity(long capacity, Runnable onChange) {
            return new SingleFluidStorage() {
                @Override
                public long getCapacity() {
                    return capacity;
                }

                @Override
                protected void onFinalCommit() {
                    if (onChange != null) onChange.run();
                }
            };
        }
    }

    public static boolean interactWithFluidStorage(Storage<FluidVariant> storage, PlayerEntity player, Hand hand) {
        if (storage == null || player == null) return false;
        ContainerItemContext ctx = player.getAbilities().creativeMode
                ? ContainerItemContext.withInitial(player.getStackInHand(hand).copy())
                : ContainerItemContext.ofPlayerHand(player, hand);
        Storage<FluidVariant> handStorage = FluidStorage.ITEM.find(player.getStackInHand(hand), ctx);
        if (handStorage == null) return false;
        if (StorageUtil.move(handStorage, storage, f -> true, Long.MAX_VALUE, null) > 0L) {
            return true;
        }
        return StorageUtil.move(storage, handStorage, f -> true, Long.MAX_VALUE, null) > 0L;
    }

    public static Iterable<StorageView<FluidVariant>> views(Storage<FluidVariant> storage, TransactionContext tx) {
        if (storage == null) return java.util.Collections.emptyList();
        if (tx != null) {
            java.util.List<StorageView<FluidVariant>> list = new java.util.ArrayList<>();
            for (StorageView<FluidVariant> v : storage.iterable(tx)) {
                list.add(v);
            }
            return list;
        }
        TransactionContext _outer = Transaction.getCurrentUnsafe();
        try (Transaction t = _outer != null ? _outer.openNested() : Transaction.openOuter()) { // BUG-24
            java.util.List<StorageView<FluidVariant>> list = new java.util.ArrayList<>();
            for (StorageView<FluidVariant> v : storage.iterable(t)) {
                final boolean blank = v.isResourceBlank();
                final FluidVariant res = v.getResource();
                final long amt = v.getAmount();
                final long cap = v.getCapacity();
                list.add(new StorageView<FluidVariant>() {
                    @Override public long extract(FluidVariant r, long max, TransactionContext tc) { return 0L; }
                    @Override public boolean isResourceBlank() { return blank; }
                    @Override public FluidVariant getResource() { return res; }
                    @Override public long getAmount() { return amt; }
                    @Override public long getCapacity() { return cap; }
                });
            }
            return list;
        }
    }*/
    //?} else {
    public static Iterable<StorageView<FluidVariant>> views(Storage<FluidVariant> storage, TransactionContext tx) {
        return storage == null ? java.util.Collections.emptyList() : storage;
    }
    //?}
}
