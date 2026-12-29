package com.ic2port.core.energy;

/**
 * IC2 Experimental steam boiler state machine (temperature, pressure valve,
 * calcification, normal vs superheated steam, and dry-boiler explosion hazard).
 */
public final class SteamBoilerState {
    public static final int MAX_CALCIFICATION = 100_000;
    public static final int MAX_PRESSURE = 300;
    public static final double MAX_TEMP = 500.0;

    private double temperature = 20.0;
    private int pressureSetting = 0; // bar (0..300)
    private int inputRateMb = 10;    // 1..1000 mB/t
    private int calcification = 0;
    private double heatBuffer = 0.0;
    private boolean wasDry = false;

    public SteamBoilerState() { }

    public SteamBoilerState(SteamBoilerState other) {
        if (other != null) restoreFrom(other);
    }

    public SteamBoilerState snapshot() {
        return new SteamBoilerState(this);
    }

    public void restoreFrom(SteamBoilerState snapshot) {
        if (snapshot == null) return;
        this.temperature = snapshot.temperature;
        this.pressureSetting = snapshot.pressureSetting;
        this.inputRateMb = snapshot.inputRateMb;
        this.calcification = snapshot.calcification;
        this.heatBuffer = snapshot.heatBuffer;
        this.wasDry = snapshot.wasDry;
    }

    /** Cools the boiler when idle without jumping sub-20C temperatures upward. */
    public void coolIdle() {
        if (temperature > 20.0) {
            temperature = Math.max(20.0, temperature - 0.1);
        }
    }

    public double temperature() { return temperature; }
    public int pressureSetting() { return pressureSetting; }
    public int inputRateMb() { return inputRateMb; }
    public int calcification() { return calcification; }
    public double heatBuffer() { return heatBuffer; }
    public boolean wasDry() { return wasDry; }

    public void setPressureSetting(int bar) {
        this.pressureSetting = Math.max(0, Math.min(MAX_PRESSURE, bar));
    }

    public void setInputRateMb(int rate) {
        this.inputRateMb = Math.max(1, Math.min(1000, rate));
    }

    public void setWasDry(boolean wasDry) {
        this.wasDry = wasDry;
    }

    public void restore(double temperature, int pressureSetting, int inputRateMb, int calcification) {
        restore(temperature, pressureSetting, inputRateMb, calcification, 0.0, false);
    }

    public void restore(double temperature, int pressureSetting, int inputRateMb, int calcification,
                        double heatBuffer, boolean wasDry) {
        this.temperature = Double.isFinite(temperature) ? Math.max(0.0, Math.min(1000.0, temperature)) : 20.0;
        setPressureSetting(pressureSetting);
        setInputRateMb(inputRateMb);
        this.calcification = Math.max(0, Math.min(MAX_CALCIFICATION, calcification));
        this.heatBuffer = Double.isFinite(heatBuffer) ? Math.max(0.0, Math.min(100_000.0, heatBuffer)) : 0.0;
        this.wasDry = wasDry;
    }

    public boolean isSuperheated() {
        return pressureSetting >= 220 && temperature >= 374.0;
    }

    public double boilingPoint() {
        // Boiling point rises with configured pressure (100C at 0 bar up to 374C at 220+ bar)
        return 100.0 + Math.min(274.0, pressureSetting * 274.0 / 220.0);
    }

    /** Caps heat pulled from adjacent sources when wet/calcified or when heatBuffer is near full. */
    public int maxUsefulHeatInputHu(long waterAvailableMb) {
        if (waterAvailableMb <= 0) return 1200;
        if (calcification >= MAX_CALCIFICATION) return 0;
        if (temperature < boilingPoint()) return 1200;
        double huPerMb = 100.0 + (Math.min(220, pressureSetting) / 220.0) * 100.0;
        long maxWater = Math.min(waterAvailableMb, inputRateMb);
        int capRoom = (int) Math.ceil(Math.max(0.0, 2000.0 - heatBuffer));
        if (capRoom <= 0) return 0;
        int waterNeed = (int) Math.ceil(Math.max(1.0, maxWater * huPerMb - heatBuffer));
        return Math.max(1, Math.min(1200, Math.min(capRoom, waterNeed)));
    }

    public static final class StepResult {
        private final long waterConsumed;
        private final long steamProduced;
        private final boolean superheated;
        private final boolean explosion;

        public StepResult(long waterConsumed, long steamProduced, boolean superheated, boolean explosion) {
            this.waterConsumed = waterConsumed;
            this.steamProduced = steamProduced;
            this.superheated = superheated;
            this.explosion = explosion;
        }

        public long waterConsumed() { return waterConsumed; }
        public long steamProduced() { return steamProduced; }
        public boolean superheated() { return superheated; }
        public boolean explosion() { return explosion; }
    }

    /**
     * Advances one server tick given incoming hU and available water in tank.
     */
    public StepResult tick(int heatInputHu, long waterAvailableMb, boolean distilledWater) {
        int effectiveHeat = Math.max(0, heatInputHu);
        if (calcification >= MAX_CALCIFICATION) {
            if (waterAvailableMb <= 0) {
                wasDry = true;
                if (effectiveHeat > 0) {
                    temperature = Math.min(1000.0, temperature + effectiveHeat * 0.0005);
                } else {
                    coolIdle();
                }
                boolean explode = effectiveHeat > 0 && temperature > MAX_TEMP;
                return new StepResult(0, 0, false, explode);
            }
            if (wasDry && temperature >= 150.0) {
                wasDry = false;
                return new StepResult(0, 0, false, true);
            }
            wasDry = false;
            if (effectiveHeat <= 0) {
                coolIdle();
            }
            return new StepResult(0, 0, false, false);
        }
        if (waterAvailableMb <= 0) {
            wasDry = true;
            if (effectiveHeat > 0) {
                temperature = Math.min(1000.0, temperature + effectiveHeat * 0.0005);
            } else {
                coolIdle();
            }
            boolean explode = effectiveHeat > 0 && temperature > MAX_TEMP;
            return new StepResult(0, 0, false, explode);
        }

        if (wasDry && temperature >= 150.0) {
            wasDry = false;
            return new StepResult(0, 0, false, true);
        }
        wasDry = false;

        if (effectiveHeat > 0) {
            double targetMax = Math.min(MAX_TEMP - 10.0, boilingPoint() + 10.0);
            if (temperature > targetMax) {
                temperature = Math.max(targetMax, temperature - 0.5);
            } else {
                temperature = Math.min(targetMax, temperature + effectiveHeat * 0.05);
            }
        } else {
            coolIdle();
        }

        double boil = boilingPoint();
        double huPerMb = 100.0 + (Math.min(220, pressureSetting) / 220.0) * 100.0;
        if (temperature < boil || (effectiveHeat <= 0 && heatBuffer < huPerMb)) {
            return new StepResult(0, 0, false, false);
        }

        heatBuffer = Math.min(2000.0, heatBuffer + Math.max(0.0, (double) effectiveHeat));
        long maxByWater = Math.min(waterAvailableMb, inputRateMb);
        long maxByHeat = (long) (heatBuffer / huPerMb);
        long consumed = Math.min(maxByWater, maxByHeat);
        if (consumed <= 0) {
            return new StepResult(0, 0, false, false);
        }
        heatBuffer = Math.max(0.0, heatBuffer - consumed * huPerMb);
        if (!distilledWater) {
            calcification = (int) Math.min(MAX_CALCIFICATION, calcification + consumed);
        }
        boolean superheated = isSuperheated();
        long steam = consumed * 100L;
        // Boiling cools the boiler slightly
        if (temperature > 20.0) {
            temperature = Math.max(20.0, temperature - consumed * 0.02);
        }
        return new StepResult(consumed, steam, superheated, false);
    }
}
