package com.ic2port.core.energy;

/** Voltage tiers are gameplay data, not Minecraft data. */
public enum VoltageTier {
    LV(32),
    MV(128),
    HV(512),
    EV(2048),
    IV(8192);

    private final long packetLimit;

    VoltageTier(long packetLimit) {
        this.packetLimit = packetLimit;
    }

    public long packetLimit() {
        return packetLimit;
    }

    public int level() {
        return ordinal() + 1;
    }

    public String label() {
        return name();
    }
}
