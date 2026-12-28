package com.ic2port.fabric.v115.fluid.compat;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;

import java.util.function.Predicate;

/** Drop-in 1.16.5 StorageUtil matching Fabric Transfer API v1. */
public final class StorageUtil {
    private StorageUtil() { }

    public static <T> long move(Storage<T> from, Storage<T> to, Predicate<T> filter, long maxAmount, TransactionContext tx) {
        if (from == null || to == null || maxAmount <= 0L) return 0L;
        if (!from.supportsExtraction() || !to.supportsInsertion()) return 0L;
        long totalMoved = 0L;
        Transaction inner = tx == null ? Transaction.openOuter() : Transaction.openNested(tx);
        try {
            for (StorageView<T> view : from) {
                if (totalMoved >= maxAmount) break;
                if (view.isResourceBlank()) continue;
                T res = view.getResource();
                if (filter != null && !filter.test(res)) continue;
                long remaining = maxAmount - totalMoved;
                long canExtract = Math.min(view.getAmount(), remaining);
                if (canExtract <= 0L) continue;
                try (Transaction step = Transaction.openNested(inner)) {
                    long extracted = from.extract(res, canExtract, step);
                    if (extracted <= 0L) continue;
                    long inserted = to.insert(res, extracted, step);
                    if (inserted == extracted) {
                        step.commit();
                        totalMoved += inserted;
                    } else if (inserted > 0L) {
                        // Retry exact inserted amount
                        step.abort();
                        try (Transaction step2 = Transaction.openNested(inner)) {
                            long e2 = from.extract(res, inserted, step2);
                            long i2 = e2 > 0L ? to.insert(res, e2, step2) : 0L;
                            if (i2 == e2 && i2 > 0L) {
                                step2.commit();
                                totalMoved += i2;
                            }
                        }
                    }
                }
            }
            if (totalMoved > 0L) inner.commit();
        } finally {
            inner.close();
        }
        return totalMoved;
    }

    public static boolean interactWithFluidStorage(Storage<FluidVariant> storage, PlayerEntity player, Hand hand) {
        if (storage == null || player == null) return false;
        ContainerItemContext ctx = player.abilities.creativeMode
                ? ContainerItemContext.withInitial(player.getStackInHand(hand).copy())
                : ContainerItemContext.ofPlayerHand(player, hand);
        Storage<FluidVariant> handStorage = FluidStorage.ITEM.find(player.getStackInHand(hand), ctx);
        if (handStorage == null) return false;
        if (move(handStorage, storage, f -> true, Long.MAX_VALUE, null) > 0L) return true;
        return move(storage, handStorage, f -> true, Long.MAX_VALUE, null) > 0L;
    }

    public static <T> long simulateInsert(Storage<T> storage, T resource, long maxAmount, TransactionContext tx) {
        if (storage == null) return 0L;
        try (Transaction t = tx == null ? Transaction.openOuter() : Transaction.openNested(tx)) {
            return storage.insert(resource, maxAmount, t);
        }
    }

    public static <T> long simulateExtract(Storage<T> storage, T resource, long maxAmount, TransactionContext tx) {
        if (storage == null) return 0L;
        try (Transaction t = tx == null ? Transaction.openOuter() : Transaction.openNested(tx)) {
            return storage.extract(resource, maxAmount, t);
        }
    }
}
