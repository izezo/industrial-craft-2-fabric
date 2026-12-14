package com.ic2port.core.content;

/** Stable, platform-neutral metadata for a registered object. */
public final class ContentDefinition {
    public enum Kind { BLOCK, ITEM, FLUID, ENTITY }

    private final String id;
    private final Kind kind;
    private final int maxStack;
    private final int durability;
    private final int miningLevel;
    private final int lightLevel;

    public ContentDefinition(String id, Kind kind, int maxStack, int durability,
            int miningLevel, int lightLevel) {
        if (id == null || id.length() == 0 || id.indexOf(':') < 1) {
            throw new IllegalArgumentException("content id must be a namespaced id");
        }
        if (kind == null) throw new NullPointerException("kind is required");
        if (maxStack <= 0 || maxStack > 64 || durability < 0 || miningLevel < 0
                || miningLevel > 10 || lightLevel < 0 || lightLevel > 15) {
            throw new IllegalArgumentException("content metadata is outside bounds");
        }
        this.id = id;
        this.kind = kind;
        this.maxStack = maxStack;
        this.durability = durability;
        this.miningLevel = miningLevel;
        this.lightLevel = lightLevel;
    }

    public String id() { return id; }
    public Kind kind() { return kind; }
    public int maxStack() { return maxStack; }
    public int durability() { return durability; }
    public int miningLevel() { return miningLevel; }
    public int lightLevel() { return lightLevel; }
}
