package com.ic2port.fabric.v114.fluid.compat;

/** Drop-in 1.16.5 StorageView matching Fabric Transfer API v1. */
public interface StorageView<T> {
    long extract(T resource, long maxAmount, TransactionContext transaction);
    boolean isResourceBlank();
    T getResource();
    long getAmount();
    long getCapacity();
}
