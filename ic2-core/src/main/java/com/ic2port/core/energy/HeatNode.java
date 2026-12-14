package com.ic2port.core.energy;

/**
 * Deterministic hU (Heat Unit) transfer contract between heat producers and
 * heat-consuming machines (Stirling, Steam Generator, Blast Furnace, Fermenter).
 */
public final class HeatNode {
    private int buffer;
    private final int capacity;

    public HeatNode(int capacity) {
        if (capacity <= 0) throw new IllegalArgumentException("capacity must be positive");
        this.capacity = capacity;
    }

    public int buffer() { return buffer; }
    public int capacity() { return capacity; }

    public int addHeat(int amount) {
        if (amount <= 0) return 0;
        int added = Math.min(amount, capacity - buffer);
        buffer += added;
        return added;
    }

    public int extractHeat(int requested) {
        if (requested <= 0) return 0;
        int extracted = Math.min(requested, buffer);
        buffer -= extracted;
        return extracted;
    }

    public void setBuffer(int amount) {
        this.buffer = Math.max(0, Math.min(capacity, amount));
    }
}
