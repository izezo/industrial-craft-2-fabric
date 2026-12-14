package com.ic2port.core.fuel;

/** Immutable, adapter-neutral fuel definition. */
public final class FuelValue {
    private final String fuelId;
    private final int burnTicks;
    private final long euPerTick;
    private final String remainderId;

    public FuelValue(String fuelId, int burnTicks, long euPerTick, String remainderId) {
        if (fuelId == null || fuelId.length() == 0) throw new IllegalArgumentException("fuelId must not be empty");
        if (burnTicks <= 0 || euPerTick < 0) throw new IllegalArgumentException("fuel values are outside bounds");
        if (remainderId != null && remainderId.length() == 0) throw new IllegalArgumentException("remainderId must not be empty");
        this.fuelId = fuelId;
        this.burnTicks = burnTicks;
        this.euPerTick = euPerTick;
        this.remainderId = remainderId;
    }

    public String fuelId() { return fuelId; }
    public int burnTicks() { return burnTicks; }
    public long euPerTick() { return euPerTick; }
    public String remainderId() { return remainderId; }
}
