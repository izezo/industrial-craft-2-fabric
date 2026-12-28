package com.ic2port.fabric.v115.fluid.compat;

import java.util.ArrayList;
import java.util.List;

/** Drop-in 1.16.5 TransactionContext matching Fabric Transfer API v1. */
public interface TransactionContext {
    void addCloseCallback(CloseCallback callback);
    void addOuterCloseCallback(OuterCloseCallback callback);
    int nestingDepth();

    enum Result {
        ABORTED,
        COMMITTED;

        public boolean wasCommitted() { return this == COMMITTED; }
        public boolean wasAborted() { return this == ABORTED; }
    }

    @FunctionalInterface
    interface CloseCallback {
        void onClose(TransactionContext transaction, Result result);
    }

    @FunctionalInterface
    interface OuterCloseCallback {
        void afterOuterClose(Result result);
    }

    /** Minimal nesting-safe Transaction implementation. */
    final class Impl implements TransactionContext, Transaction {
        private static final ThreadLocal<Impl> CURRENT = new ThreadLocal<Impl>();
        private final Impl parent;
        private final int depth;
        private final List<CloseCallback> closeCallbacks = new ArrayList<CloseCallback>();
        private final List<OuterCloseCallback> outerCallbacks = new ArrayList<OuterCloseCallback>();
        private boolean committed = false;
        private boolean closed = false;

        Impl(Impl parent) {
            this.parent = parent;
            this.depth = parent == null ? 0 : parent.depth + 1;
            CURRENT.set(this);
        }

        static Impl current() { return CURRENT.get(); }

        @Override public void addCloseCallback(CloseCallback cb) { closeCallbacks.add(cb); }
        @Override public void addOuterCloseCallback(OuterCloseCallback cb) { outerCallbacks.add(cb); }
        @Override public int nestingDepth() { return depth; }

        @Override
        public void commit() {
            if (closed) throw new IllegalStateException("Transaction already closed");
            committed = true;
            close();
        }

        @Override
        public void abort() {
            if (closed) throw new IllegalStateException("Transaction already closed");
            committed = false;
            close();
        }

        @Override
        public void close() {
            if (closed) return;
            closed = true;
            Result res = committed ? Result.COMMITTED : Result.ABORTED;
            try {
                if (parent != null && committed) {
                    parent.closeCallbacks.addAll(closeCallbacks);
                    parent.outerCallbacks.addAll(outerCallbacks);
                } else {
                    for (int i = closeCallbacks.size() - 1; i >= 0; i--) {
                        closeCallbacks.get(i).onClose(this, res);
                    }
                    if (parent == null) {
                        for (int i = outerCallbacks.size() - 1; i >= 0; i--) {
                            outerCallbacks.get(i).afterOuterClose(res);
                        }
                    }
                }
            } finally {
                closeCallbacks.clear();
                outerCallbacks.clear();
                if (parent == null) {
                    CURRENT.remove();
                } else {
                    CURRENT.set(parent);
                }
            }
        }
    }
}
