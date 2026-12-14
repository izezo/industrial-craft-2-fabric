package com.ic2port.core.tool;

import com.ic2port.core.energy.EnergyBuffer;
import com.ic2port.core.energy.VoltageTier;

/** Server-authoritative charge and tier checks for portable electric tools. */
public final class ElectricToolState {
    private final VoltageTier tier;
    private final EnergyBuffer charge;

    public ElectricToolState(VoltageTier tier, long capacity) {
        if (tier == null) throw new NullPointerException("tier is required");
        charge = new EnergyBuffer(capacity);
        this.tier = tier;
    }

    public VoltageTier tier() { return tier; }
    public long charge() { return charge.stored(); }
    public long capacity() { return charge.capacity(); }
    public long insert(long amount) { return charge.insert(amount); }

    /** Uses energy only when the action packet fits this tool's voltage tier. */
    public boolean use(long cost, VoltageTier packetTier) {
        if (cost < 0 || packetTier == null) throw new IllegalArgumentException("invalid tool action");
        if (packetTier.packetLimit() > tier.packetLimit() || charge.stored() < cost) return false;
        charge.extract(cost);
        return true;
    }

    public void restore(long amount) {
        charge.setStored(Math.max(0, Math.min(charge.capacity(), amount)));
    }
}
