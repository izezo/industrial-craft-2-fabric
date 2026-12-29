package com.ic2port.core.energy;

/**
 * A minimal deterministic generator. Fuel and recipes will be added as separate
 * core services; this class only models EU production and output limits.
 */
public final class GeneratorNode implements EnergyNode {
    private final VoltageTier tier;
    private final long productionPerTick;
    private final long capacity;
    private long available;
    private int productionMultiplier = 100; // percentage: 100 = normal, 150 = +50% bonus
    private long packetLimitOverride;
    private double fractionalEu;

    public GeneratorNode(VoltageTier tier, long productionPerTick) {
        this(tier, productionPerTick, tier == null ? 0 : tier.packetLimit());
    }

    /**
     * Creates a generator with a packet limit and an independent internal
     * buffer. A larger buffer lets a machine build charge while disconnected
     * without changing the amount emitted in one network transfer.
     */
    public GeneratorNode(VoltageTier tier, long productionPerTick, long capacity) {
        if (tier == null) throw new NullPointerException("tier is required");
        if (productionPerTick < 0) {
            throw new IllegalArgumentException("productionPerTick must not be negative");
        }
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.tier = tier;
        this.productionPerTick = productionPerTick;
        this.capacity = capacity;
    }

    public void tick() { tick(true); }

    /** Produces one tick of energy only when the platform fuel handler is active. */
    public void tick(boolean enabled) {
        if (enabled) {
            long production;
            if (productionMultiplier == 0) {
                production = 0;
            } else if (productionMultiplier == 100) {
                production = productionPerTick;
            } else {
                long q = productionPerTick / 100L;
                long r = productionPerTick % 100L;
                long scaledQ = q > Long.MAX_VALUE / productionMultiplier
                        ? Long.MAX_VALUE
                        : q * productionMultiplier;
                long scaledRProd = r * productionMultiplier;
                long scaledR = scaledRProd / 100L;
                double rem = (scaledRProd % 100L) / 100.0;
                fractionalEu += rem;
                if (fractionalEu >= 1.0) {
                    long extra = (long) Math.floor(fractionalEu);
                    fractionalEu -= extra;
                    scaledR = scaledR > Long.MAX_VALUE - extra ? Long.MAX_VALUE : scaledR + extra;
                }
                production = scaledQ > Long.MAX_VALUE - scaledR ? Long.MAX_VALUE : scaledQ + scaledR;
            }
            available = production >= capacity - available ? capacity : available + production;
        }
    }

    public long available() { return available; }
    public long capacity() { return capacity; }

    public void restoreAvailable(long amount) {
        available = Math.max(0, Math.min(capacity, amount));
    }

    public void setProductionMultiplier(int percentage) {
        this.productionMultiplier = Math.max(0, Math.min(500_000, percentage));
    }

    public void produce(long amount) {
        if (amount <= 0) return;
        available = amount >= capacity - available ? capacity : available + amount;
    }

    public void setPacketLimitOverride(long limit) {
        this.packetLimitOverride = Math.max(0L, limit);
    }

    @Override
    public VoltageTier tier() { return tier; }

    @Override
    public long packetLimit() { return packetLimitOverride > 0L ? packetLimitOverride : tier.packetLimit(); }

    @Override
    public long peekAvailable() { return Math.min(available, packetLimit()); }

    @Override
    public long offer(long requested) {
        if (requested < 0) throw new IllegalArgumentException("requested must not be negative");
        long result = Math.min(available, Math.min(requested, packetLimit()));
        available -= result;
        return result;
    }

    @Override
    public long accept(long offered) { return 0; }

    @Override
    public void refund(long amount) {
        if (amount < 0) throw new IllegalArgumentException("amount must not be negative");
        available = amount >= capacity - available ? capacity : available + amount;
    }
}
