package com.ic2port.core.world;

/** Data-only world-generation parameters; adapters apply them to their API. */
public final class OreGenerationSpec {
    private final String oreId;
    private final int minY;
    private final int maxY;
    private final int veinSize;
    private final int veinsPerChunk;

    public OreGenerationSpec(String oreId, int minY, int maxY, int veinSize, int veinsPerChunk) {
        if (oreId == null || oreId.length() == 0) throw new IllegalArgumentException("oreId must not be empty");
        if (minY < -64 || maxY > 512 || minY > maxY || veinSize <= 0 || veinsPerChunk < 0) {
            throw new IllegalArgumentException("ore generation values are outside bounds");
        }
        this.oreId = oreId;
        this.minY = minY;
        this.maxY = maxY;
        this.veinSize = veinSize;
        this.veinsPerChunk = veinsPerChunk;
    }

    public String oreId() { return oreId; }
    public int minY() { return minY; }
    public int maxY() { return maxY; }
    public int veinSize() { return veinSize; }
    public int veinsPerChunk() { return veinsPerChunk; }
}
