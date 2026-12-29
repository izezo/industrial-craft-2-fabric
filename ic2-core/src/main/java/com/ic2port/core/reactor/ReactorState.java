package com.ic2port.core.reactor;

/**
 * Deterministic reactor state machine; adapters provide structure and block
 * updates.
 *
 * <p>When a {@link ReactorLayout} is supplied, the layout's fuel rods, vents and
 * plating drive heat and output. Without one, the fixed {@link ReactorSpec}
 * values are used, which keeps the simple contract testable.</p>
 */
public final class ReactorState {
    private final ReactorSpec spec;
    private final ReactorLayout layout;
    private long heat;
    private int fuelRemaining;
    private boolean melted;
    private boolean fluidMode;
    private long lastFluidHeat;

    public ReactorState(ReactorSpec spec) {
        this(spec, null);
    }

    public ReactorState(ReactorSpec spec, ReactorLayout layout) {
        if (spec == null) throw new NullPointerException("spec is required");
        this.spec = spec;
        this.layout = layout;
    }

    public ReactorSpec spec() { return spec; }
    public ReactorLayout layout() { return layout; }
    public long heat() { return heat; }
    public int fuelRemaining() { return fuelRemaining; }
    public boolean melted() { return melted; }
    public boolean fluidMode() { return fluidMode; }
    public void setFluidMode(boolean fluidMode) { this.fluidMode = fluidMode; }
    public long lastFluidHeat() { return lastFluidHeat; }
    public boolean active() { return !melted && (fuelRemaining > 0 || hasFuelRod() || hasHeater()); }

    private boolean hasFuelRod() { return layout != null && layout.fuelRodCount() > 0; }

    private boolean hasHeater() {
        if (layout == null) return false;
        for (int i = 0; i < ReactorLayout.SLOTS; i++) {
            if (!layout.isSlotActive(i)) continue;
            ReactorComponents.Component comp = ReactorComponents.find(layout.get(i));
            ComponentState cs = layout.getState(i);
            if (comp != null && comp.kind() == ReactorComponents.Kind.HEATER && (cs == null || !cs.broken())) {
                return true;
            }
        }
        return false;
    }

    private boolean hasHeatedComponent() {
        if (layout == null) return false;
        for (int i = 0; i < ReactorLayout.SLOTS; i++) {
            ComponentState cs = layout.getState(i);
            if (cs != null && !cs.broken() && cs.storedHeat() > 0) return true;
        }
        return false;
    }

    public long maxHeat() {
        long base = spec.maxHeat();
        long bonus = layout == null ? 0L : layout.maxHeatBonus();
        return bonus > 0L && base > Long.MAX_VALUE - bonus ? Long.MAX_VALUE : base + bonus;
    }

    public long euPerTick() {
        return layout == null ? spec.euPerTick() : layout.euPerTick(heat, maxHeat());
    }

    public long heatPerTick() {
        return layout == null ? spec.heatPerTick() : layout.heatPerTick(heat, maxHeat(), fluidMode);
    }

    public long coolingPerTick() {
        return layout == null ? spec.coolingPerTick() : layout.coolingPerTick();
    }

    public boolean addFuel() {
        if (melted || fuelRemaining > 0) return false;
        fuelRemaining = spec.fuelTicks();
        return true;
    }

    /** Advances one server tick and returns EU generated during that tick (0 in fluid mode). */
    public long tick(boolean coolingAvailable) {
        lastFluidHeat = 0;
        if (!active()) {
            if (!melted && layout != null && (heat > 0 || hasHeatedComponent())) {
                long emitted = HeatDistribution.distributeTwoPhase(layout, this, coolingAvailable);
                if (fluidMode && coolingAvailable) {
                    lastFluidHeat = emitted > Long.MAX_VALUE / 2L ? Long.MAX_VALUE : emitted * 2L;
                }
                layout.tickComponents();
            } else if (!melted && layout == null && heat > 0 && coolingAvailable) {
                cool(coolingPerTick());
            }
            return 0;
        }

        if (layout != null) {
            HeatDistribution.distributeFuelHeat(layout, this, fluidMode);
            long preCoolEu = fluidMode ? 0 : euPerTick();
            long emitted = HeatDistribution.distributeTwoPhase(layout, this, coolingAvailable);
            if (fluidMode && coolingAvailable) {
                lastFluidHeat = emitted > Long.MAX_VALUE / 2L ? Long.MAX_VALUE : emitted * 2L;
            }
            long max = maxHeat();
            if (fuelRemaining > 0) fuelRemaining--;
            if (heat >= max) {
                heat = max;
                melted = true;
                layout.tickComponents();
                return 0;
            }
            layout.tickComponents();
            return preCoolEu;
        } else {
            long cooling = coolingAvailable ? coolingPerTick() : 0;
            long production = heatPerTick() * (fluidMode ? 2 : 1);
            if (fluidMode && coolingAvailable) {
                lastFluidHeat = production;
                cooling += production;
            }
            long netHeat = production > cooling ? production - cooling : 0;
            long max = maxHeat();
            heat = heat >= max - netHeat ? max : heat + netHeat;
            if (fuelRemaining > 0) fuelRemaining--;
            if (heat >= max) {
                melted = true;
                return 0;
            }
            return fluidMode ? 0 : euPerTick();
        }
    }

    public long cool(long amount) {
        if (amount < 0) throw new IllegalArgumentException("amount must not be negative");
        long removed = Math.min(amount, heat);
        heat -= removed;
        return removed;
    }

    public long addHeat(long amount) {
        if (amount < 0) throw new IllegalArgumentException("amount must not be negative");
        long max = maxHeat();
        if (heat >= max) return 0;
        long added = Math.min(amount, max - heat);
        heat += added;
        return added;
    }

    /** Phase-1 fuel/heater heat addition: saturates at Long.MAX_VALUE so Phase-2 cooling cannot mask a hull breach. */
    long addFuelHeat(long amount) {
        if (amount < 0) throw new IllegalArgumentException("amount must not be negative");
        long room = Long.MAX_VALUE - heat;
        long added = Math.min(amount, room);
        heat += added;
        return added;
    }

    public void restore(long restoredHeat, int restoredFuel, boolean restoredMelted) {
        if (restoredHeat < 0 || restoredFuel < 0) {
            throw new IllegalArgumentException("reactor state outside bounds");
        }
        long max = maxHeat();
        heat = Math.min(restoredHeat, max);
        fuelRemaining = Math.min(restoredFuel, spec.fuelTicks());
        melted = restoredMelted;
    }
}
