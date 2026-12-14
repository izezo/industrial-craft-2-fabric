package com.ic2port.core.reactor;

import com.ic2port.core.energy.VoltageTier;

/** Thermal and electrical constants for one independently measured reactor profile. */
public final class ReactorSpec {
    private final String id;
    private final VoltageTier tier;
    private final long euPerTick;
    private final long heatPerTick;
    private final long coolingPerTick;
    private final long maxHeat;
    private final int fuelTicks;

    public ReactorSpec(String id, VoltageTier tier, long euPerTick, long heatPerTick,
            long coolingPerTick, long maxHeat, int fuelTicks) {
        if (id == null || id.length() == 0 || tier == null) throw new IllegalArgumentException("invalid reactor identity");
        if (euPerTick < 0 || heatPerTick < 0 || coolingPerTick < 0 || maxHeat <= 0 || fuelTicks <= 0) {
            throw new IllegalArgumentException("reactor values are outside bounds");
        }
        this.id = id;
        this.tier = tier;
        this.euPerTick = euPerTick;
        this.heatPerTick = heatPerTick;
        this.coolingPerTick = coolingPerTick;
        this.maxHeat = maxHeat;
        this.fuelTicks = fuelTicks;
    }

    public String id() { return id; }
    public VoltageTier tier() { return tier; }
    public long euPerTick() { return euPerTick; }
    public long heatPerTick() { return heatPerTick; }
    public long coolingPerTick() { return coolingPerTick; }
    public long maxHeat() { return maxHeat; }
    public int fuelTicks() { return fuelTicks; }
}
