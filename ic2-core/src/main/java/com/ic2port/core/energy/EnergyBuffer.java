package com.ic2port.core.energy;

/**
 * A bounded EU buffer. It has no Minecraft dependencies and is safe to use from
 * a server tick, a data migration, or a unit test.
 */
public final class EnergyBuffer {
    private long capacity;
    private long stored;

    public EnergyBuffer(long capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.capacity = capacity;
    }

    public long capacity() {
        return capacity;
    }

    public long stored() {
        return stored;
    }

    public long space() {
        return capacity - stored;
    }

    public long insert(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must not be negative");
        }
        long accepted = Math.min(amount, space());
        stored += accepted;
        return accepted;
    }

    public long extract(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must not be negative");
        }
        long extracted = Math.min(amount, stored);
        stored -= extracted;
        return extracted;
    }

    public void setStored(long amount) {
        if (amount < 0 || amount > capacity) {
            throw new IllegalArgumentException("stored amount outside buffer bounds");
        }
        stored = amount;
    }

    /** Grows the buffer, for example when an energy-storage upgrade is installed. */
    public void expandTo(long newCapacity) {
        if (newCapacity < capacity) {
            throw new IllegalArgumentException("capacity must not shrink");
        }
        capacity = newCapacity;
    }

    /** Ensures the buffer capacity is at least {@code minCapacity} without shrinking. */
    public void ensureCapacity(long minCapacity) {
        if (minCapacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        if (minCapacity > capacity) capacity = minCapacity;
    }

    /** Sets the buffer capacity and clamps stored energy when shrinking. */
    public void setCapacity(long newCapacity) {
        if (newCapacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        capacity = newCapacity;
        if (stored > capacity) stored = capacity;
    }
}
