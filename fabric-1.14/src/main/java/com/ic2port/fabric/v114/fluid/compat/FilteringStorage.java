package com.ic2port.fabric.v114.fluid.compat;

import java.util.Iterator;

/** Minimal 1.16.5 FilteringStorage matching Fabric Transfer API v1. */
public class FilteringStorage<T> implements Storage<T> {
    protected final Storage<T> backing;

    public FilteringStorage(Storage<T> backing) {
        this.backing = backing;
    }

    protected boolean canInsert(T resource) { return true; }
    protected boolean canExtract(T resource) { return true; }

    public static <T> Storage<T> extractOnlyOf(final Storage<T> backing) {
        return new FilteringStorage<T>(backing) {
            @Override public boolean supportsInsertion() { return false; }
            @Override protected boolean canInsert(T resource) { return false; }
            @Override public long insert(T r, long max, TransactionContext tx) { return 0L; }
        };
    }

    public static <T> Storage<T> insertOnlyOf(final Storage<T> backing) {
        return new FilteringStorage<T>(backing) {
            @Override public boolean supportsExtraction() { return false; }
            @Override protected boolean canExtract(T resource) { return false; }
            @Override public long extract(T r, long max, TransactionContext tx) { return 0L; }
        };
    }

    @Override public boolean supportsInsertion() { return backing.supportsInsertion(); }
    @Override public long insert(T r, long max, TransactionContext tx) {
        return canInsert(r) ? backing.insert(r, max, tx) : 0L;
    }
    @Override public boolean supportsExtraction() { return backing.supportsExtraction(); }
    @Override public long extract(T r, long max, TransactionContext tx) {
        return canExtract(r) ? backing.extract(r, max, tx) : 0L;
    }
    @Override public Iterator<StorageView<T>> iterator() {
        final Iterator<StorageView<T>> raw = backing.iterator();
        return new Iterator<StorageView<T>>() {
            @Override public boolean hasNext() { return raw.hasNext(); }
            @Override public StorageView<T> next() {
                final StorageView<T> inner = raw.next();
                return new StorageView<T>() {
                    @Override public long extract(T resource, long maxAmount, TransactionContext tx) {
                        return supportsExtraction() && canExtract(resource) ? inner.extract(resource, maxAmount, tx) : 0L;
                    }
                    @Override public boolean isResourceBlank() { return inner.isResourceBlank(); }
                    @Override public T getResource() { return inner.getResource(); }
                    @Override public long getAmount() { return inner.getAmount(); }
                    @Override public long getCapacity() { return inner.getCapacity(); }
                };
            }
        };
    }
}
