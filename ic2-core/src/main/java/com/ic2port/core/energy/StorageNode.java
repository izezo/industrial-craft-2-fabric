package com.ic2port.core.energy;

/** Storage node with an explicit capacity and voltage tier. */
public final class StorageNode implements EnergyNode {
    private final VoltageTier tier;
    private final EnergyBuffer buffer;

    public StorageNode(VoltageTier tier, long capacity) {
        if (tier == null) throw new NullPointerException("tier is required");
        this.tier = tier;
        this.buffer = new EnergyBuffer(capacity);
    }

    @Override
    public VoltageTier tier() { return tier; }

    @Override
    public long packetLimit() { return tier.packetLimit(); }

    @Override
    public long demand() { return Math.max(0L, buffer.capacity() - buffer.stored()); }

    @Override
    public long peekAvailable() { return Math.min(buffer.stored(), packetLimit()); }

    @Override
    public long offer(long requested) {
        if (requested < 0) throw new IllegalArgumentException("requested must not be negative");
        return buffer.extract(Math.min(requested, packetLimit()));
    }

    @Override
    public long accept(long offered) {
        if (offered < 0) throw new IllegalArgumentException("offered must not be negative");
        return buffer.insert(Math.min(offered, packetLimit()));
    }

    @Override
    public void refund(long amount) {
        if (amount < 0) throw new IllegalArgumentException("amount must not be negative");
        buffer.insert(amount);
    }

    public EnergyBuffer buffer() { return buffer; }
}
