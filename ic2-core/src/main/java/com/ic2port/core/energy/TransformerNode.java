package com.ic2port.core.energy;

/**
 * A transformer node: accepts packets on one voltage tier, buffers them, and
 * emits packets on the opposite tier. Supports both step-down (default) and
 * step-up modes. Never creates energy.
 */
public final class TransformerNode implements EnergyNode {
    private final TransformerCatalog.TransformerSpec spec;
    private final EnergyBuffer buffer;
    private boolean stepUp;

    public TransformerNode(TransformerCatalog.TransformerSpec spec) {
        if (spec == null) throw new NullPointerException("spec is required");
        this.spec = spec;
        this.buffer = new EnergyBuffer(spec.buffer());
    }

    public TransformerCatalog.TransformerSpec spec() { return spec; }
    public EnergyBuffer buffer() { return buffer; }
    public boolean stepUp() { return stepUp; }
    public void setStepUp(boolean stepUp) { this.stepUp = stepUp; }

    @Override public VoltageTier tier() { return stepUp ? spec.inputTier() : spec.outputTier(); }

    @Override public long packetLimit() { return tier().packetLimit(); }

    @Override public long inputPacketLimit() {
        return (stepUp ? spec.outputTier() : spec.inputTier()).packetLimit();
    }

    @Override public long demand() { return Math.max(0L, buffer.capacity() - buffer.stored()); }

    @Override public long peekAvailable() {
        if (stepUp && buffer.stored() < packetLimit()) return 0L;
        return Math.min(buffer.stored(), packetLimit());
    }

    @Override public long offer(long requested) {
        if (requested < 0) throw new IllegalArgumentException("requested must not be negative");
        if (stepUp && (buffer.stored() < packetLimit() || requested < packetLimit())) return 0L;
        return buffer.extract(Math.min(requested, packetLimit()));
    }

    @Override public long accept(long offered) {
        if (offered < 0) throw new IllegalArgumentException("offered must not be negative");
        return buffer.insert(Math.min(offered, inputPacketLimit()));
    }

    @Override public void refund(long amount) {
        if (amount < 0) throw new IllegalArgumentException("amount must not be negative");
        buffer.insert(amount);
    }
}
