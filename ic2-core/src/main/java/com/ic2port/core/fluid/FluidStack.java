package com.ic2port.core.fluid;

/** A validated amount of one fluid. */
public final class FluidStack {
    private final String fluidId;
    private final long amount;

    public FluidStack(String fluidId, long amount) {
        if (fluidId == null || fluidId.length() == 0) throw new IllegalArgumentException("fluidId must not be empty");
        if (amount <= 0) throw new IllegalArgumentException("amount must be positive");
        this.fluidId = fluidId;
        this.amount = amount;
    }

    public String fluidId() { return fluidId; }
    public long amount() { return amount; }
}
