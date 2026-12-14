package com.ic2port.core.energy;

/**
 * Immutable, Minecraft-independent description of one cable type.
 */
public final class CableSpec {
    private final String id;
    private final VoltageTier tier;
    private final long packetSize;
    private final long lossPerBlockMilliEu;
    private final boolean insulated;

    public CableSpec(String id, VoltageTier tier, long packetSize, long lossPerBlockMilliEu) {
        this(id, tier, packetSize, lossPerBlockMilliEu, true);
    }

    public CableSpec(String id, VoltageTier tier, long packetSize, long lossPerBlockMilliEu, boolean insulated) {
        if (id == null || id.length() == 0) throw new IllegalArgumentException("id must not be empty");
        if (tier == null) throw new NullPointerException("tier is required");
        if (packetSize <= 0) throw new IllegalArgumentException("packetSize must be positive");
        if (lossPerBlockMilliEu < 0) throw new IllegalArgumentException("loss must not be negative");
        this.id = id;
        this.tier = tier;
        this.packetSize = packetSize;
        this.lossPerBlockMilliEu = lossPerBlockMilliEu;
        this.insulated = insulated;
    }

    public String id() { return id; }
    public VoltageTier tier() { return tier; }
    public long packetSize() { return packetSize; }
    public long lossPerBlockMilliEu() { return lossPerBlockMilliEu; }
    public boolean insulated() { return insulated; }
    public boolean uninsulated() { return !insulated; }
}
