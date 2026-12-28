package com.ic2port.fabric.v114.screen;

import java.util.function.LongSupplier;
import net.minecraft.container.PropertyDelegate;

/** Screen properties travel as signed shorts; split EU values into 16-bit words. */
public final class EnergyProperties1201 implements PropertyDelegate {
    public static final int SIZE = 8;
    private final LongSupplier stored;
    private final LongSupplier capacity;

    public EnergyProperties1201(LongSupplier stored, LongSupplier capacity) {
        this.stored = stored;
        this.capacity = capacity;
    }

    @Override public int get(int index) {
        if (index < 0 || index >= SIZE) return 0;
        long value = index < 4 ? stored.getAsLong() : capacity.getAsLong();
        return (int) ((value >>> ((index % 4) * 16)) & 0xffffL);
    }

    @Override public void set(int index, int value) { }
    @Override public int size() { return SIZE; }

    public static long read(PropertyDelegate properties, int offset) {
        long value = 0;
        for (int word = 0; word < 4; word++) {
            value |= ((long) properties.get(offset + word) & 0xffffL) << (word * 16);
        }
        return value;
    }

    public static int low16(long value) {
        long clamped = Math.max(0L, Math.min(0xFFFFFFFFL, value));
        return (int) (clamped & 0xFFFFL);
    }

    public static int high16(long value) {
        long clamped = Math.max(0L, Math.min(0xFFFFFFFFL, value));
        return (int) ((clamped >>> 16) & 0xFFFFL);
    }

    public static long read32(PropertyDelegate properties, int lowIndex, int highIndex) {
        return ((long) properties.get(lowIndex) & 0xFFFFL)
                | (((long) properties.get(highIndex) & 0xFFFFL) << 16);
    }

    public static void write32(PropertyDelegate properties, int lowIndex, int highIndex, long value) {
        properties.set(lowIndex, low16(value));
        properties.set(highIndex, high16(value));
    }
}
