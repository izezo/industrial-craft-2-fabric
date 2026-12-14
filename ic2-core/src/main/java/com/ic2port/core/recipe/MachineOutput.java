package com.ic2port.core.recipe;

/** Completed recipe output including its stack size. */
public final class MachineOutput {
    private final String itemId;
    private final int count;

    public MachineOutput(String itemId, int count) {
        if (itemId == null || itemId.isEmpty() || count <= 0) {
            throw new IllegalArgumentException("output must have an id and positive count");
        }
        this.itemId = itemId;
        this.count = count;
    }

    public String itemId() { return itemId; }
    public int count() { return count; }
}
