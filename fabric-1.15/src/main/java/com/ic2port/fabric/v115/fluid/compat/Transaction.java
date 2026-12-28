package com.ic2port.fabric.v115.fluid.compat;

/** Drop-in 1.16.5 Transaction matching Fabric Transfer API v1. */
public interface Transaction extends TransactionContext, AutoCloseable {
    static Transaction openOuter() {
        if (Impl.current() != null) {
            throw new IllegalStateException("Cannot open outer transaction while another transaction is active on this thread");
        }
        return new Impl(null);
    }

    static Transaction openNested(TransactionContext parent) {
        Impl cur = Impl.current();
        if (parent == null) {
            return new Impl(cur);
        }
        if (!(parent instanceof Impl) || parent != cur) {
            throw new IllegalStateException("Parent transaction must be the currently active transaction");
        }
        return new Impl((Impl) parent);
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
