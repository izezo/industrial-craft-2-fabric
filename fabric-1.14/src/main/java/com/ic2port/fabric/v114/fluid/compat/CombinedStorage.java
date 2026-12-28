package com.ic2port.fabric.v114.fluid.compat;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Minimal 1.16.5 CombinedStorage matching Fabric Transfer API v1. */
public class CombinedStorage<T, S extends Storage<T>> implements Storage<T> {
    public final List<S> parts;

    public CombinedStorage(List<S> parts) {
        this.parts = parts;
    }

    @Override
    public long insert(T resource, long maxAmount, TransactionContext tx) {
        long total = 0L;
        for (S p : parts) {
            if (total >= maxAmount) break;
            total += p.insert(resource, maxAmount - total, tx);
        }
        return total;
    }

    @Override
    public long extract(T resource, long maxAmount, TransactionContext tx) {
        long total = 0L;
        for (S p : parts) {
            if (total >= maxAmount) break;
            total += p.extract(resource, maxAmount - total, tx);
        }
        return total;
    }

    @Override
    public Iterator<StorageView<T>> iterator() {
        List<StorageView<T>> views = new ArrayList<StorageView<T>>();
        for (S p : parts) {
            for (StorageView<T> v : p) views.add(v);
        }
        return views.iterator();
    }

    @Override public boolean supportsInsertion() {
        for (S p : parts) if (p.supportsInsertion()) return true;
        return false;
    }
    @Override public boolean supportsExtraction() {
        for (S p : parts) if (p.supportsExtraction()) return true;
        return false;
    }
}
