package com.ic2port.core.energy;

/**
 * Deterministic kU (Kinetic Unit) transfer contract between kinetic generators
 * (Wind, Water, Steam, Electric, Stirling, Manual) and the Kinetic Generator.
 */
public final class KineticNode {
    private int buffer;
    private final int capacity;

    public KineticNode(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("capacity must be positive");
        this.capacity = capacity;
    }

    public int buffer() { return buffer; }
    public int capacity() { return capacity; }
    public int space() { return Math.max(0, capacity - buffer); }

    public int addKinetic(int amount) {
        if (amount <= 0) return 0;
        int added = Math.min(amount, space());
        buffer += added;
        return added;
    }

    public int extractKinetic(int requested) {
        if (requested <= 0) return 0;
        int extracted = Math.min(requested, buffer);
        buffer -= extracted;
        return extracted;
    }

    public void setBuffer(int amount) {
        this.buffer = Math.max(0, Math.min(capacity, amount));
    }
}
