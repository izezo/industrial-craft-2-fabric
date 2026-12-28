package com.ic2port.core.crop;

/** Crop genetics and growth contract. */
public final class CropSpec {
    private final String id;
    private final int growthGain;
    private final int gainGain;
    private final int resistanceGain;
    private final String[] drops;
    private final int maxGrowthStage;
    private final int tier;
    private final String[] attributes;

    public CropSpec(String id, int growthGain, int gainGain, int resistanceGain,
                    String[] drops, int maxGrowthStage) {
        this(id, growthGain, gainGain, resistanceGain, drops, maxGrowthStage,
                Math.max(1, Math.min(13, growthGain + gainGain + resistanceGain - 5)), new String[0]);
    }

    public CropSpec(String id, int growthGain, int gainGain, int resistanceGain,
                    String[] drops, int maxGrowthStage, int tier, String[] attributes) {
        this.id = id;
        this.growthGain = growthGain;
        this.gainGain = gainGain;
        this.resistanceGain = resistanceGain;
        this.drops = drops == null ? new String[0] : drops.clone();
        this.maxGrowthStage = maxGrowthStage;
        this.tier = tier;
        this.attributes = attributes == null ? new String[0] : attributes.clone();
    }

    public String id() { return id; }
    public int growthGain() { return growthGain; }
    public int gainGain() { return gainGain; }
    public int resistanceGain() { return resistanceGain; }
    public String[] drops() { return drops.clone(); }
    public int maxGrowthStage() { return maxGrowthStage; }
    public int tier() { return tier; }
    public String[] attributes() { return attributes.clone(); }
}
