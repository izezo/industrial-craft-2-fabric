package com.ic2port.core.fluid;

/** Bounded single-fluid tank with atomic fill and drain operations. */
public final class FluidTank {
    private final long capacity;
    private String fluidId;
    private long amount;

    public FluidTank(long capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("capacity must be positive");
        this.capacity = capacity;
    }

    public long capacity() { return capacity; }
    public long amount() { return amount; }
    public long space() { return capacity - amount; }
    public String fluidId() { return fluidId; }

    public long fill(FluidStack incoming) {
        if (incoming == null) throw new NullPointerException("incoming is required");
        if (fluidId != null && !fluidId.equals(incoming.fluidId())) return 0;
        long accepted = Math.min(space(), incoming.amount());
        if (accepted > 0) fluidId = incoming.fluidId();
        amount += accepted;
        return accepted;
    }

    public FluidStack drain(long requested) {
        if (requested < 0) throw new IllegalArgumentException("requested must not be negative");
        if (amount == 0 || requested == 0) return null;
        long drained = Math.min(requested, amount);
        String id = fluidId;
        amount -= drained;
        if (amount == 0) fluidId = null;
        return new FluidStack(id, drained);
    }

    public void restore(String restoredFluidId, long restoredAmount) {
        if (restoredAmount < 0 || restoredAmount > capacity) {
            throw new IllegalArgumentException("restored amount outside tank bounds");
        }
        if (restoredAmount > 0 && (restoredFluidId == null || restoredFluidId.length() == 0)) {
            throw new IllegalArgumentException("non-empty tank requires a fluid id");
        }
        fluidId = restoredAmount == 0 ? null : restoredFluidId;
        amount = restoredAmount;
    }
}
