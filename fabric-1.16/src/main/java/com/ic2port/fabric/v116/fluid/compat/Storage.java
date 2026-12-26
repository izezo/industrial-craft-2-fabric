package com.ic2port.fabric.v116.fluid.compat;

import java.util.Collections;
import java.util.Iterator;

/** Drop-in 1.16.5 Storage matching Fabric Transfer API v1. */
public interface Storage<T> extends Iterable<StorageView<T>> {
    default boolean supportsInsertion() { return true; }
    long insert(T resource, long maxAmount, TransactionContext transaction);
    default boolean supportsExtraction() { return true; }
    long extract(T resource, long maxAmount, TransactionContext transaction);

    @Override
    Iterator<StorageView<T>> iterator();

    default Iterable<StorageView<T>> nonEmptyViews() {
        return this;
    }

    default long getVersion() { return 0L; }

    @SuppressWarnings("unchecked")
    static <T> Storage<T> empty() {
        return (Storage<T>) EMPTY;
    }

    @SuppressWarnings("rawtypes")
    Storage EMPTY = new Storage() {
        @Override public boolean supportsInsertion() { return false; }
        @Override public long insert(Object r, long max, TransactionContext tx) { return 0L; }
        @Override public boolean supportsExtraction() { return false; }
        @Override public long extract(Object r, long max, TransactionContext tx) { return 0L; }
        @Override public Iterator iterator() { return Collections.emptyIterator(); }
    };
}
