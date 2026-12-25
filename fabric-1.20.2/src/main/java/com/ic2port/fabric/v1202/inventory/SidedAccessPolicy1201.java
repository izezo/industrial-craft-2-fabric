package com.ic2port.fabric.v1202.inventory;

/**
 * Side access policy shared by the machine inventories, written without
 * Minecraft types so it can be unit-tested on a plain JVM.
 *
 * <p>Top and horizontal faces insert into the input slot; the bottom face only
 * extracts. Output and container slots are never insertion targets. This is a
 * local baseline, not a measured reference rule.</p>
 */
public final class SidedAccessPolicy1201 {
    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;

    private SidedAccessPolicy1201() { }

    /** Side ordinals follow Minecraft: DOWN=0, UP=1, NORTH=2, SOUTH=3, WEST=4, EAST=5. */
    public static boolean isBottom(int sideOrdinal) { return sideOrdinal == 0; }
    public static boolean isTop(int sideOrdinal) { return sideOrdinal == 1; }

    public static boolean canInsert(int sideOrdinal, int slot) {
        return sideOrdinal >= 0 && !isBottom(sideOrdinal) && slot == INPUT_SLOT;
    }

    public static boolean canExtract(int sideOrdinal, int slot) {
        return sideOrdinal >= 0 && slot == OUTPUT_SLOT;
    }

    public static int[] slotsFor(int sideOrdinal) {
        if (sideOrdinal < 0) return new int[0];
        return isBottom(sideOrdinal) ? new int[]{OUTPUT_SLOT} : new int[]{INPUT_SLOT, OUTPUT_SLOT};
    }
}
