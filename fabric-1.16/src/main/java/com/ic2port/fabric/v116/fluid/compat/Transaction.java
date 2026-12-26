package com.ic2port.fabric.v116.fluid.compat;

/** Drop-in 1.16.5 Transaction matching Fabric Transfer API v1. */
public interface Transaction extends TransactionContext, AutoCloseable {
    static Transaction openOuter() {
        return new Impl(null);
    }

    static Transaction openNested(TransactionContext parent) {
        return new Impl(parent instanceof Impl ? (Impl) parent : null);
    }

    static Transaction openNested() {
        return new Impl(Impl.current());
    }

    static TransactionContext getCurrentUnsafe() {
        return Impl.current();
    }

    void commit();
    void abort();

    @Override
    void close();
}
