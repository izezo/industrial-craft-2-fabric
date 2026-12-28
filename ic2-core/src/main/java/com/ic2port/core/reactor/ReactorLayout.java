package com.ic2port.core.reactor;

import java.util.ArrayList;
import java.util.List;

/**
 * A reactor grid: six rows by up to nine columns (3 base + 0..6 reactor chambers).
 * Each fuel rod gains a pulse bonus from adjacent fuel rods, so the same
 * components produce more heat and EU in a denser layout.
 */
public final class ReactorLayout {
    public static final int COLUMNS = 9;
    public static final int ROWS = 6;
    public static final int SLOTS = COLUMNS * ROWS;

    private final String[] components = new String[SLOTS];
    private final ComponentState[] states = new ComponentState[SLOTS];
    private int activeColumns = COLUMNS;

    public int activeColumns() { return activeColumns; }

    public void setChambers(int chambers) {
        this.activeColumns = Math.max(3, Math.min(COLUMNS, 3 + chambers));
    }

    public boolean isSlotActive(int slot) {
        return slot >= 0 && slot < SLOTS && (slot % COLUMNS) < activeColumns;
    }

    public void set(int slot, String componentId) {
        if (slot < 0 || slot >= SLOTS) throw new IllegalArgumentException("slot outside the grid");
        components[slot] = componentId;
        states[slot] = componentId == null ? null : new ComponentState(componentId);
    }

    public String get(int slot) {
        if (slot < 0 || slot >= SLOTS) return null;
        return components[slot];
    }

    public ComponentState getState(int slot) {
        if (slot < 0 || slot >= SLOTS) return null;
        return states[slot];
    }

    public void clear(int slot) { set(slot, null); }

    public void restoreComponentState(int slot, int damage, long heat) {
        ComponentState componentState = getState(slot);
        if (componentState != null) componentState.restore(damage, heat);
    }

    /** Adjacent fuel-rod count for one slot, in the 3x9 grid. */
    public int adjacentFuelRods(int slot) {
        int column = slot % COLUMNS;
        int row = slot / COLUMNS;
        int count = 0;
        int[][] offsets = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] offset : offsets) {
            int nextColumn = column + offset[0];
            int nextRow = row + offset[1];
            if (nextColumn < 0 || nextColumn >= activeColumns || nextRow < 0 || nextRow >= ROWS) continue;
            int nextSlot = nextRow * COLUMNS + nextColumn;
            if (isFuel(components[nextSlot]) && (states[nextSlot] == null || !states[nextSlot].broken())) count++;
        }
        return count;
    }

    /** Adjacent reflector count for one slot. */
    public int adjacentReflectors(int slot) {
        int column = slot % COLUMNS;
        int row = slot / COLUMNS;
        int count = 0;
        int[][] offsets = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] offset : offsets) {
            int nextColumn = column + offset[0];
            int nextRow = row + offset[1];
            if (nextColumn < 0 || nextColumn >= activeColumns || nextRow < 0 || nextRow >= ROWS) continue;
            if (isReflector(components[nextRow * COLUMNS + nextColumn])
                    && (states[nextRow * COLUMNS + nextColumn] == null || !states[nextRow * COLUMNS + nextColumn].broken())) count++;
        }
        return count;
    }

    private static boolean isFuel(String id) {
        ReactorComponents.Component component = ReactorComponents.find(id);
        return component != null && component.kind() == ReactorComponents.Kind.FUEL;
    }

    private static boolean isReflector(String id) {
        ReactorComponents.Component component = ReactorComponents.find(id);
        return component != null && component.kind() == ReactorComponents.Kind.REFLECTOR;
    }

    /** EU produced in one tick by every installed fuel rod. */
    public long euPerTick() {
        return euPerTick(0, 1);
    }

    /** MOX output scales with reactor heat: 1 + 4 * (heat / maxHeat), reaching 5x base at max heat. */
    public long euPerTick(long heat, long maxHeat) {
        long total = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!isSlotActive(slot)) continue;
            ReactorComponents.Component component = ReactorComponents.find(components[slot]);
            if (component == null || component.kind() != ReactorComponents.Kind.FUEL) continue;
            if (states[slot] != null && states[slot].broken()) continue;
            int pulses = pulseCount(slot, component);
            double moxMult = component.id().contains("mox_fuel_rod")
                    ? 1.0 + 4.0 * Math.min(1.0, maxHeat <= 0 ? 0.0 : (double) heat / (double) maxHeat)
                    : 1.0;
            total += Math.round(5.0 * component.cells() * pulses * moxMult);
        }
        return total;
    }

    /** Heat produced in one tick, before cooling. */
    public long heatPerTick() {
        return heatPerTick(0, 1, false);
    }

    /** Heat produced in one tick, accounting for 2x MOX heat in fluid mode above 50% hull heat. */
    public long heatPerTick(long heat, long maxHeat, boolean fluidMode) {
        long total = 0;
        boolean moxOverheated = fluidMode && maxHeat > 0 && heat >= (maxHeat - maxHeat / 2L);
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!isSlotActive(slot)) continue;
            ReactorComponents.Component component = ReactorComponents.find(components[slot]);
            if (component == null || component.kind() != ReactorComponents.Kind.FUEL) continue;
            if (states[slot] != null && states[slot].broken()) continue;
            int pulses = pulseCount(slot, component);
            long moxHeatFactor = (moxOverheated && component.id().contains("mox_fuel_rod")) ? 2L : 1L;
            long added = 2L * component.cells() * pulses * (pulses + 1L) * moxHeatFactor;
            total = added > 0 && total > Long.MAX_VALUE - added ? Long.MAX_VALUE : total + added;
        }
        return total;
    }

    /** Heat removed in one tick by vents and exchangers. */
    public long coolingPerTick() {
        long total = 0;
        for (int slot = 0; slot < components.length; slot++) {
            if (!isSlotActive(slot)) continue;
            ComponentState selfState = states[slot];
            if (selfState != null && selfState.broken()) continue;
            String id = components[slot];
            ReactorComponents.Component component = ReactorComponents.find(id);
            if (component == null) continue;
            if (id.equals("component_heat_vent")) {
                int adjCool = 0;
                int col = slot % COLUMNS;
                int row = slot / COLUMNS;
                int[][] offs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                for (int[] off : offs) {
                    int nc = col + off[0];
                    int nr = row + off[1];
                    if (nc < 0 || nc >= activeColumns || nr < 0 || nr >= ROWS) continue;
                    int adjSlot = nr * COLUMNS + nc;
                    ReactorComponents.Component adjComp = ReactorComponents.find(components[adjSlot]);
                    ComponentState adjSt = states[adjSlot];
                    if (adjComp != null && adjComp.kind() != ReactorComponents.Kind.CONDENSATOR
                            && adjSt != null && !adjSt.broken() && adjSt.maxStoredHeat() > 0) adjCool++;
                }
                total += adjCool * 4L;
                continue;
            }
            total += component.coolingPerTick();
        }
        return total;
    }

    /** Extra heat capacity granted by plating components. */
    public long maxHeatBonus() {
        long total = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!isSlotActive(slot)) continue;
            ReactorComponents.Component component = ReactorComponents.find(components[slot]);
            if (component != null) {
                long bonus = component.maxHeatBonus();
                total = bonus > 0 && total > Long.MAX_VALUE - bonus ? Long.MAX_VALUE : total + bonus;
            }
        }
        return total;
    }

    public int fuelRodCount() {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isSlotActive(slot) && isFuel(components[slot]) && (states[slot] == null || !states[slot].broken())) count++;
        }
        return count;
    }

    public int containmentPlatingCount() {
        int count = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!isSlotActive(slot) || components[slot] == null) continue;
            if (components[slot].contains("containment")) count++;
        }
        return count;
    }

    /** Explosion modifier (hem): 0.90 containment, 0.95 regular plating, 0.99 heat-capacity plating. */
    public double explosionMultiplier() {
        double hem = 1.0;
        for (int slot = 0; slot < SLOTS; slot++) {
            String id = components[slot];
            if (!isSlotActive(slot) || id == null) continue;
            ReactorComponents.Component component = ReactorComponents.find(id);
            if (component == null || component.kind() != ReactorComponents.Kind.PLATING) continue;
            if (id.contains("containment")) hem *= 0.90;
            else if (id.contains("heat_capacity") || "heat_plating".equals(id)) hem *= 0.99;
            else hem *= 0.95;
        }
        return hem;
    }

    /** Installed component ids, for persistence. */
    public List<String> snapshot() {
        List<String> copy = new ArrayList<String>(SLOTS);
        for (String id : components) copy.add(id);
        return copy;
    }

    public void restore(List<String> snapshot) {
        if (snapshot == null) throw new NullPointerException("snapshot is required");
        if (snapshot.size() != SLOTS) throw new IllegalArgumentException("snapshot size mismatch");
        for (int slot = 0; slot < SLOTS; slot++) {
            components[slot] = snapshot.get(slot);
            states[slot] = components[slot] == null ? null : new ComponentState(components[slot]);
        }
    }

    /** Tick all components: damage reflectors first against active adjacent rods, then deplete fuel rods. */
    public void tickComponents() {
        int[][] offsets = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!isSlotActive(slot) || components[slot] == null || states[slot] == null) continue;
            ReactorComponents.Component component = ReactorComponents.find(components[slot]);
            if (component != null && component.kind() == ReactorComponents.Kind.REFLECTOR && component.maxDamage() > 0) {
                int column = slot % COLUMNS;
                int row = slot / COLUMNS;
                int damage = 0;
                for (int[] offset : offsets) {
                    int nc = column + offset[0];
                    int nr = row + offset[1];
                    if (nc < 0 || nc >= activeColumns || nr < 0 || nr >= ROWS) continue;
                    int adjSlot = nr * COLUMNS + nc;
                    ReactorComponents.Component adjComp = ReactorComponents.find(components[adjSlot]);
                    if (adjComp != null && adjComp.kind() == ReactorComponents.Kind.FUEL
                            && (states[adjSlot] == null || !states[adjSlot].broken())) {
                        damage += Math.max(1, adjComp.cells());
                    }
                }
                states[slot].addDamage(damage);
                if (states[slot].broken()) {
                    components[slot] = null; // Broken reflector disappears
                    states[slot] = null;
                }
            }
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!isSlotActive(slot) || components[slot] == null || states[slot] == null) continue;
            ReactorComponents.Component component = ReactorComponents.find(components[slot]);
            if (component != null && component.kind() == ReactorComponents.Kind.HEATER && states[slot].broken()) {
                components[slot] = null;
                states[slot] = null;
            }
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!isSlotActive(slot) || components[slot] == null || states[slot] == null) continue;
            ReactorComponents.Component component = ReactorComponents.find(components[slot]);
            if (component != null && component.kind() == ReactorComponents.Kind.FUEL && component.durability() > 0) {
                states[slot].addDamage(1);
                if (states[slot].broken()) {
                    String depleted = depletedId(components[slot]);
                    components[slot] = depleted;
                    states[slot] = depleted == null ? null : new ComponentState(depleted);
                }
            }
        }
    }

    private static String depletedId(String id) {
        if ("uranium_fuel_rod".equals(id) || "re_enriched_uranium_fuel_rod".equals(id)) return "depleted_uranium_fuel_rod";
        if ("dual_uranium_fuel_rod".equals(id)) return "depleted_dual_uranium_fuel_rod";
        if ("quad_uranium_fuel_rod".equals(id)) return "depleted_quad_uranium_fuel_rod";
        if ("mox_fuel_rod".equals(id)) return "depleted_mox_fuel_rod";
        if ("dual_mox_fuel_rod".equals(id)) return "depleted_dual_mox_fuel_rod";
        if ("quad_mox_fuel_rod".equals(id)) return "depleted_quad_mox_fuel_rod";
        return null;
    }

    public int pulseCount(int slot, ReactorComponents.Component component) {
        int cells = Math.max(1, component.cells());
        int internalPulses = cells == 4 ? 3 : (cells == 2 ? 2 : 1);
        return internalPulses + adjacentFuelRods(slot) + adjacentReflectors(slot);
    }
}
