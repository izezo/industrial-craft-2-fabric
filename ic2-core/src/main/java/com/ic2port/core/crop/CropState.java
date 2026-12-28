package com.ic2port.core.crop;

import java.util.Random;

/**
 * Crop state: species, stats, growth stage. Ticks growth and handles cross-breeding.
 */
public final class CropState {
    private String cropId;
    private int growthStage;    // 0 = seedling, maxGrowthStage = mature
    private int growth;         // 1-31 (affects growth speed)
    private int gain;           // 1-31 (affects drops)
    private int resistance;     // 1-31 (weed resistance)
    private int nutrients;      // 0-100 (consumed during growth)
    private int weedLevel;      // 0-100 (if >= 100, becomes weed)
    private int humidity;       // 0-100 (environment + hydration)
    private int airQuality;     // 0-100 (altitude + open neighbors)
    private int weedExTicks;    // remaining ticks of Weed-EX protection
    private int scanLevel;      // 0 = unscanned .. 4 = fully scanned (Cropnalyzer)
    private final Random random = new Random();

    public CropState(String cropId, int growth, int gain, int resistance) {
        this(cropId, 0, growth, gain, resistance, 100, 0);
    }

    public CropState(String cropId, int growthStage, int growth, int gain, int resistance, int nutrients, int weedLevel) {
        this.cropId = cropId == null ? "" : cropId;
        this.growthStage = Math.max(0, Math.min(16, growthStage));
        this.growth = Math.max(1, Math.min(31, growth));
        this.gain = Math.max(1, Math.min(31, gain));
        this.resistance = Math.max(1, Math.min(31, resistance));
        this.nutrients = Math.max(0, Math.min(100, nutrients));
        this.weedLevel = Math.max(0, Math.min(100, weedLevel));
        this.humidity = 50;
        this.airQuality = 50;
        this.weedExTicks = 0;
    }

    public String cropId() { return cropId; }
    public int growthStage() { return growthStage; }
    public int growth() { return growth; }
    public int gain() { return gain; }
    public int resistance() { return resistance; }
    public int nutrients() { return nutrients; }
    public int weedLevel() { return weedLevel; }
    public int humidity() { return humidity; }
    public int airQuality() { return airQuality; }
    public int weedExTicks() { return weedExTicks; }
    public int scanLevel() { return scanLevel; }
    public void setScanLevel(int level) { this.scanLevel = Math.max(0, Math.min(4, level)); }
    public boolean isWeed() { return weedLevel >= 100; }

    public void setEnvironment(int humidity, int nutrientsBonus, int airQuality) {
        this.humidity = Math.max(0, Math.min(100, humidity));
        this.airQuality = Math.max(0, Math.min(100, airQuality));
        if (nutrientsBonus > 0 && this.nutrients < nutrientsBonus) {
            this.nutrients = Math.min(100, this.nutrients + 1);
        }
    }

    public void applyWeedEx(int ticks) {
        this.weedExTicks = Math.max(this.weedExTicks, Math.max(0, ticks));
        if (!isWeed()) {
            this.weedLevel = Math.max(0, this.weedLevel - 40);
        }
    }

    public void addWeedLevel(int delta) {
        long next = (long) this.weedLevel + delta;
        this.weedLevel = (int) Math.max(0L, Math.min(100L, next));
    }

    public void restoreWeedExTicks(int ticks) {
        this.weedExTicks = Math.max(0, ticks);
    }

    public boolean canGrow() {
        CropSpec spec = CropRegistry.find(cropId);
        return spec != null && growthStage < spec.maxGrowthStage() && nutrients > 10 && !isWeed();
    }

    public boolean isMature() {
        CropSpec spec = CropRegistry.find(cropId);
        return spec != null && !isWeed() && growthStage >= spec.maxGrowthStage();
    }

    /**
     * Ticks growth. Returns true if growth advanced.
     */
    public boolean tick(boolean fertilized, int lightLevel) {
        return tick(fertilized, lightLevel, humidity, airQuality, true);
    }

    public boolean tick(boolean fertilized, int lightLevel, int envHumidity, int envAirQuality, boolean soilRequirementMet) {
        this.humidity = Math.max(0, Math.min(100, envHumidity));
        this.airQuality = Math.max(0, Math.min(100, envAirQuality));
        if (weedExTicks > 0) {
            weedExTicks = Math.max(0, weedExTicks - 20);
            if (!isWeed() && weedLevel > 0) {
                weedLevel = Math.max(0, weedLevel - 4);
            }
        }
        if (isWeed()) {
            return false;
        }

        // Weed accumulation (suppressed while Weed-EX is active)
        int weedChance = Math.max(5, Math.min(200, 100 - resistance * 2 + (humidity > 70 ? 15 : 0)));
        if (weedExTicks <= 0 && random.nextInt(1000) < weedChance) {
            weedLevel = Math.min(100, weedLevel + 1 + random.nextInt(2));
        }
        // High-Growth crops remain vulnerable to +5 weed pressure even when mature or paused
        if (growth >= 24 && weedExTicks <= 0 && random.nextInt(1000) < (growth - 20) * 2) {
            weedLevel = Math.min(100, weedLevel + 5);
        }

        boolean allowsDarkness = "brown_mushroom".equals(cropId)
                || "red_mushroom".equals(cropId)
                || "nether_wart".equals(cropId);
        if (!canGrow() || !soilRequirementMet || (lightLevel <= 0 && !allowsDarkness)) return false;

        // Growth chance based on stats, light, environment, fertilizer, and crop tier
        int envBonus = (humidity >= 40 ? 2 : 0) + (airQuality >= 40 ? 2 : 0);
        int rawChance = growth + envBonus + (fertilized ? 10 : 0) + (lightLevel >= 9 ? 5 : 0);
        CropSpec spec = CropRegistry.find(cropId);
        int tier = spec != null ? Math.max(1, spec.tier()) : 1;
        int growthChance = Math.max(1, rawChance * 2 / (tier + 1));
        if (random.nextInt(100) < growthChance) {
            growthStage++;
            nutrients = Math.max(0, nutrients - 2);
            return true;
        }

        return false;
    }

    /**
     * Fertilize the crop, restoring nutrients.
     */
    public void fertilize(int amount) {
        long next = (long) nutrients + amount;
        nutrients = (int) Math.max(0L, Math.min(100L, next));
    }

    /**
     * Hydrate the crop, reducing weed level.
     */
    public void hydrate() {
        if (!isWeed()) {
            weedLevel = Math.max(0, weedLevel - 10);
        }
    }

    public void removeWeeds() { weedLevel = 0; }

    /**
     * Harvest the crop. Returns drop multiplier based on gain stat.
     */
    public int harvest() {
        if (!isMature()) return 0;
        growthStage = "stickreed".equals(cropId) ? 1 : 2;
        return 1 + gain / 10;  // 1-4 drops depending on gain
    }

    /**
     * Cross-breed with another crop. Returns a new CropState with inherited stats.
     */
    public static CropState crossBreed(CropState parent1, CropState parent2, Random random) {
        if (parent1 == null || parent2 == null) return null;

        // Average stats with small mutation
        int newGrowth = averageStat(parent1.growth, parent2.growth, random);
        int newGain = averageStat(parent1.gain, parent2.gain, random);
        int newResistance = averageStat(parent1.resistance, parent2.resistance, random);

        // Select crop species (favor higher-tier crops)
        CropSpec spec1 = CropRegistry.find(parent1.cropId);
        CropSpec spec2 = CropRegistry.find(parent2.cropId);
        String newCropId = selectCrop(spec1, spec2, random);

        return new CropState(newCropId, 0, newGrowth, newGain, newResistance, 100, 0);
    }

    private static int averageStat(int stat1, int stat2, Random random) {
        int avg = (stat1 + stat2) / 2;
        int mutation = random.nextInt(5) - 2;  // -2 to +2
        return Math.max(1, Math.min(31, avg + mutation));
    }

    private static String selectCrop(CropSpec spec1, CropSpec spec2, Random random) {
        if (spec1 == null && spec2 == null) return "wheat";
        if (spec1 == null) return spec2.id();
        if (spec2 == null) return spec1.id();

        // Authentic IC2 tier-ladder discovery: prefer species near parents' average tier (+0..+1)
        int avgTier = (spec1.tier() + spec2.tier()) / 2;
        if (random.nextInt(100) < 75) {
            if (spec1.tier() == spec2.tier()) return random.nextBoolean() ? spec1.id() : spec2.id();
            return spec1.tier() > spec2.tier() ? spec1.id() : spec2.id();
        } else {
            return CropRegistry.randomCropNearTier(avgTier + (random.nextInt(3) == 0 ? 1 : 0), random);
        }
    }

    public CropState copy() {
        CropState copy = new CropState(cropId, growthStage, growth, gain, resistance, nutrients, weedLevel);
        copy.humidity = this.humidity;
        copy.airQuality = this.airQuality;
        copy.weedExTicks = this.weedExTicks;
        copy.scanLevel = this.scanLevel;
        return copy;
    }
}
