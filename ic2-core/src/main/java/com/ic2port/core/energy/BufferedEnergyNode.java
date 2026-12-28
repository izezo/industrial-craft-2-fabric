package com.ic2port.core.energy;

/** Simple node used by the first vertical slice and tests. */
public final class BufferedEnergyNode implements EnergyNode {
    private final VoltageTier tier;
    private final long baseCapacity;
    private final EnergyBuffer buffer;
    private int tierBonus;

    public BufferedEnergyNode(VoltageTier tier, long capacity) {
        if (tier == null) throw new NullPointerException("tier is required");
        this.tier = tier;
        this.baseCapacity = capacity;
        this.buffer = new EnergyBuffer(capacity);
    }

    @Override
    public VoltageTier tier() { return tier; }

    @Override
    public long packetLimit() {
        VoltageTier[] tiers = VoltageTier.values();
        int idx = Math.min(tiers.length - 1, tier.ordinal() + tierBonus);
        return tiers[idx].packetLimit();
    }

    public void setTierBonus(int bonus) {
        this.tierBonus = Math.max(0, Math.min(4, bonus));
    }

    public void setCapacityBonus(long bonus) {
        long clamped = Math.max(0L, bonus);
        long total = clamped > Long.MAX_VALUE - baseCapacity ? Long.MAX_VALUE : baseCapacity + clamped;
        this.buffer.setCapacity(total);
    }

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
