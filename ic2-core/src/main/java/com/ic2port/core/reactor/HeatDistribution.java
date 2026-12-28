package com.ic2port.core.reactor;

import java.util.ArrayList;
import java.util.List;

/**
 * Exact 2-phase IC2 Experimental heat distribution between fuel rods, components, and reactor hull.
 *
 * <p>Phase 1 scans left-to-right, top-to-bottom and splits each fuel rod's heat evenly across
 * adjacent heat-accepting components (overflowing to hull only if none exist or acceptors saturate).
 * Phase 2 scans left-to-right, top-to-bottom for exchangers (percentage equalization across
 * neighbors and hull), vents (component/self/hull dissipation), and condensators/coolant.</p>
 */
public final class HeatDistribution {
    private static final int[][] CARDINAL_OFFSETS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private HeatDistribution() { }

    /** Phase 1: Distribute fuel rod heat in row-major order into adjacent acceptors (or hull). */
    public static void distributeFuelHeat(ReactorLayout layout, ReactorState state, boolean fluidMode) {
        if (layout == null || state == null) return;
        long maxHeat = state.maxHeat();
        boolean moxOverheated = fluidMode && maxHeat > 0 && state.heat() >= (maxHeat - maxHeat / 2L);
        for (int row = 0; row < ReactorLayout.ROWS; row++) {
            for (int col = 0; col < layout.activeColumns(); col++) {
                int slot = row * ReactorLayout.COLUMNS + col;
                String id = layout.get(slot);
                ReactorComponents.Component component = ReactorComponents.find(id);
                if (component == null || (component.kind() != ReactorComponents.Kind.FUEL
                        && component.kind() != ReactorComponents.Kind.HEATER)) continue;
                ComponentState rodState = layout.getState(slot);
                if (rodState != null && rodState.broken()) {
                    clearIfMelted(layout, slot, component, rodState);
                    continue;
                }

                long rodHeat;
                if (component.kind() == ReactorComponents.Kind.HEATER) {
                    rodHeat = Math.max(0L, component.heatPerTick());
                    if (rodState != null && component.maxDamage() > 0) {
                        rodState.addDamage(1);
                    }
                } else {
                    int p = layout.pulseCount(slot, component);
                    long moxFactor = (moxOverheated && id.contains("mox_fuel_rod")) ? 2L : 1L;
                    rodHeat = 2L * Math.max(1, component.cells()) * p * (p + 1L) * moxFactor;
                }
                if (rodHeat <= 0) continue;

                List<ComponentState> acceptors = new ArrayList<ComponentState>(4);
                List<ReactorComponents.Component> acceptorComps = new ArrayList<ReactorComponents.Component>(4);
                List<Integer> acceptorSlots = new ArrayList<Integer>(4);
                for (int[] offset : CARDINAL_OFFSETS) {
                    int nc = col + offset[0];
                    int nr = row + offset[1];
                    if (nc < 0 || nc >= layout.activeColumns() || nr < 0 || nr >= ReactorLayout.ROWS) continue;
                    int adjSlot = nr * ReactorLayout.COLUMNS + nc;
                    String adjId = layout.get(adjSlot);
                    ReactorComponents.Component adjComp = ReactorComponents.find(adjId);
                    ComponentState adjState = layout.getState(adjSlot);
                    if (adjComp != null && adjState != null && !adjState.broken() && acceptsRodHeat(adjComp, adjState)) {
                        acceptors.add(adjState);
                        acceptorComps.add(adjComp);
                        acceptorSlots.add(adjSlot);
                    }
                }

                if (acceptors.isEmpty()) {
                    state.addFuelHeat(rodHeat);
                    continue;
                }

                long remaining = rodHeat;
                boolean[] saturated = new boolean[acceptors.size()];
                while (remaining > 0) {
                    int activeCount = 0;
                    for (int i = 0; i < acceptors.size(); i++) {
                        if (!saturated[i]) activeCount++;
                    }
                    if (activeCount == 0) break;
                    long baseShare = remaining / activeCount;
                    long rem = remaining % activeCount;
                    long absorbedThisPass = 0L;
                    int seen = 0;
                    for (int i = 0; i < acceptors.size(); i++) {
                        if (saturated[i]) continue;
                        ComponentState target = acceptors.get(i);
                        long share = baseShare + (seen < rem ? 1L : 0L);
                        seen++;
                        if (share <= 0L) continue;
                        long cap = target.maxStoredHeat();
                        long room = cap <= 0L || target.damage() >= cap
                                ? 0L
                                : Math.max(0L, (cap - target.damage()) - target.storedHeat());
                        long absorbed = Math.min(share, room);
                        if (absorbed > 0) {
                            target.addHeat(absorbed);
                            absorbedThisPass += absorbed;
                            remaining -= absorbed;
                            if (absorbed >= room || target.broken()) {
                                saturated[i] = true;
                                clearIfMelted(layout, acceptorSlots.get(i), acceptorComps.get(i), target);
                            }
                        } else {
                            saturated[i] = true;
                        }
                    }
                    if (absorbedThisPass <= 0L) break;
                }
                if (remaining > 0) {
                    state.addFuelHeat(remaining);
                }
            }
        }
    }

    /** Phase 2: Exchangers, vents, and condensators/coolant process component and hull heat. */
    public static void distribute(ReactorLayout layout, ReactorState state) {
        if (layout == null || state == null) return;
        distributeTwoPhase(layout, state, true);
    }

    public static long distributeTwoPhase(ReactorLayout layout, ReactorState state, boolean coolingAvailable) {
        if (layout == null || state == null) return 0L;
        long maxHullHeat = Math.max(1L, state.maxHeat());
        long emittedHeat = 0L;

        // Exchangers equalize heat percentages with adjacent components and the reactor hull.
        java.util.Set<Integer> exchangedPairs = new java.util.HashSet<Integer>();
        for (int row = 0; row < ReactorLayout.ROWS; row++) {
            for (int col = 0; col < layout.activeColumns(); col++) {
                int slot = row * ReactorLayout.COLUMNS + col;
                String id = layout.get(slot);
                ReactorComponents.Component component = ReactorComponents.find(id);
                if (component == null || component.kind() != ReactorComponents.Kind.EXCHANGER) continue;
                ComponentState exchangerState = layout.getState(slot);
                if (exchangerState == null) continue;
                if (exchangerState.broken()) {
                    layout.clear(slot);
                    continue;
                }

                long selfCap = Math.max(1L, exchangerState.maxStoredHeat());
                long sideRate = exchangerSideRate(id);
                long hullRate = exchangerHullRate(id);

                if (sideRate > 0) {
                    for (int[] offset : CARDINAL_OFFSETS) {
                        int nc = col + offset[0];
                        int nr = row + offset[1];
                        if (nc < 0 || nc >= layout.activeColumns() || nr < 0 || nr >= ReactorLayout.ROWS) continue;
                        int adjSlot = nr * ReactorLayout.COLUMNS + nc;
                        ReactorComponents.Component adjComp = ReactorComponents.find(layout.get(adjSlot));
                        ComponentState adjState = layout.getState(adjSlot);
                        if (adjComp == null || adjState == null || adjState.maxStoredHeat() <= 0
                                || (adjComp.kind() != ReactorComponents.Kind.VENT
                                        && adjComp.kind() != ReactorComponents.Kind.EXCHANGER
                                        && adjComp.kind() != ReactorComponents.Kind.COOLANT)) continue;
                        if (adjState.broken()) {
                            clearIfMelted(layout, adjSlot, adjComp, adjState);
                            continue;
                        }

                        long adjCap = adjState.maxStoredHeat();
                        long adjRate = adjComp.kind() == ReactorComponents.Kind.EXCHANGER
                                ? exchangerSideRate(adjComp.id()) : 0L;
                        long effectiveSideRate = Math.max(sideRate, adjRate);
                        int pairKey = Math.min(slot, adjSlot) * 64 + Math.max(slot, adjSlot);
                        if (!exchangedPairs.add(pairKey)) continue;
                        double selfPct = (double) exchangerState.storedHeat() / (double) selfCap;
                        double adjPct = (double) adjState.storedHeat() / (double) adjCap;
                        double targetPct = ((double) exchangerState.storedHeat() + (double) adjState.storedHeat())
                                / ((double) selfCap + (double) adjCap);
                        if (Math.abs(selfPct - adjPct) < 1e-6) continue;

                        long delta = Math.round(Math.abs(targetPct - selfPct) * selfCap);
                        delta = Math.min(effectiveSideRate, delta);
                        if (delta <= 0L) continue;
                        if (adjPct > selfPct) {
                            long selfRoom = exchangerState.damage() >= selfCap
                                    ? 0L
                                    : Math.max(0L, (selfCap - exchangerState.damage()) - exchangerState.storedHeat());
                            delta = Math.min(delta, Math.min(adjState.storedHeat(), selfRoom));
                            if (delta > 0) {
                                adjState.addHeat(-delta);
                                exchangerState.addHeat(delta);
                            }
                        } else {
                            long adjRoom = adjState.damage() >= adjCap
                                    ? 0L
                                    : Math.max(0L, (adjCap - adjState.damage()) - adjState.storedHeat());
                            delta = Math.min(delta, Math.min(exchangerState.storedHeat(), adjRoom));
                            if (delta > 0) {
                                exchangerState.addHeat(-delta);
                                adjState.addHeat(delta);
                                clearIfMelted(layout, adjSlot, adjComp, adjState);
                            }
                        }
                        if (exchangerState.broken()) break;
                    }
                }

                if (!exchangerState.broken() && hullRate > 0) {
                    double selfPct = (double) exchangerState.storedHeat() / (double) selfCap;
                    double hullPct = Math.min(1.0, (double) state.heat() / (double) maxHullHeat);
                    double targetPct = Math.min(1.0, ((double) exchangerState.storedHeat() + (double) state.heat())
                            / ((double) selfCap + (double) maxHullHeat));
                    if (Math.abs(selfPct - hullPct) >= 1e-6) {
                        if (selfPct > hullPct && exchangerState.storedHeat() > 0) {
                            long delta = Math.round((selfPct - targetPct) * selfCap);
                            delta = Math.min(hullRate, Math.min(delta, exchangerState.storedHeat()));
                            if (delta > 0) {
                                long applied = state.addHeat(delta);
                                if (applied > 0) {
                                    exchangerState.addHeat(-applied);
                                }
                            }
                        } else if (hullPct > selfPct && state.heat() > 0) {
                            long selfRoom = exchangerState.damage() >= selfCap
                                    ? 0L
                                    : Math.max(0L, (selfCap - exchangerState.damage()) - exchangerState.storedHeat());
                            long delta = Math.round((targetPct - selfPct) * selfCap);
                            delta = Math.min(hullRate, Math.min(delta, Math.min(state.heat(), selfRoom)));
                            if (delta > 0) {
                                long cooled = state.cool(delta);
                                if (cooled > 0) {
                                    exchangerState.addHeat(cooled);
                                }
                            }
                        }
                    }
                }
                if (exchangerState.broken()) {
                    layout.clear(slot);
                }
            }
        }

        // Vents dissipate component heat and reactor hull vents pull from the reactor hull.
        if (coolingAvailable) {
            for (int row = 0; row < ReactorLayout.ROWS; row++) {
                for (int col = 0; col < layout.activeColumns(); col++) {
                    int slot = row * ReactorLayout.COLUMNS + col;
                    String id = layout.get(slot);
                    ReactorComponents.Component component = ReactorComponents.find(id);
                    if (component == null || component.kind() != ReactorComponents.Kind.VENT) continue;
                    ComponentState ventState = layout.getState(slot);
                    if (ventState == null) continue;
                    if (ventState.broken()) {
                        layout.clear(slot);
                        continue;
                    }

                    if ("component_heat_vent".equals(id)) {
                        for (int[] offset : CARDINAL_OFFSETS) {
                            int nc = col + offset[0];
                            int nr = row + offset[1];
                            if (nc < 0 || nc >= layout.activeColumns() || nr < 0 || nr >= ReactorLayout.ROWS) continue;
                            int adjSlot = nr * ReactorLayout.COLUMNS + nc;
                            ReactorComponents.Component adjComp = ReactorComponents.find(layout.get(adjSlot));
                            if (adjComp == null || adjComp.kind() == ReactorComponents.Kind.CONDENSATOR) continue;
                            ComponentState adj = layout.getState(adjSlot);
                            if (adj != null && !adj.broken() && adj.storedHeat() > 0) {
                                long cooled = Math.min(4L, adj.storedHeat());
                                adj.addHeat(-cooled);
                                emittedHeat += cooled;
                            }
                        }
                        continue;
                    }

                    long ventCool = component.coolingPerTick();
                    if ("reactor_heat_vent".equals(id) || "overclocked_heat_vent".equals(id)) {
                        long pull = "overclocked_heat_vent".equals(id) ? 36L : 5L;
                        long pulled = state.cool(Math.min(pull, state.heat()));
                        ventState.addHeat(pulled);
                        if (ventState.broken()) {
                            layout.clear(slot);
                            continue;
                        }
                    }

                    long selfRemoved = Math.min(ventCool, ventState.storedHeat());
                    if (selfRemoved > 0) {
                        ventState.addHeat(-selfRemoved);
                        emittedHeat += selfRemoved;
                    }
                    if (ventState.broken()) {
                        layout.clear(slot);
                    }
                }
            }
        }
        return emittedHeat;
    }

    private static void clearIfMelted(ReactorLayout layout, int slot, ReactorComponents.Component comp, ComponentState state) {
        if (comp == null || state == null || !state.broken()) return;
        ReactorComponents.Kind kind = comp.kind();
        if (kind == ReactorComponents.Kind.VENT
                || kind == ReactorComponents.Kind.EXCHANGER
                || kind == ReactorComponents.Kind.COOLANT
                || kind == ReactorComponents.Kind.HEATER) {
            layout.clear(slot);
        }
    }

    private static boolean acceptsRodHeat(ReactorComponents.Component comp, ComponentState state) {
        if (state.maxStoredHeat() <= 0) return false;
        ReactorComponents.Kind kind = comp.kind();
        return kind == ReactorComponents.Kind.COOLANT
                || kind == ReactorComponents.Kind.VENT
                || kind == ReactorComponents.Kind.EXCHANGER
                || kind == ReactorComponents.Kind.CONDENSATOR;
    }

    private static long exchangerSideRate(String id) {
        if ("component_heat_exchanger".equals(id)) return 36L;
        if ("advanced_heat_exchanger".equals(id)) return 24L;
        if ("reactor_heat_exchanger".equals(id)) return 0L;
        return 12L;
    }

    private static long exchangerHullRate(String id) {
        if ("reactor_heat_exchanger".equals(id)) return 72L;
        if ("advanced_heat_exchanger".equals(id)) return 8L;
        if ("component_heat_exchanger".equals(id)) return 0L;
        return 4L;
    }
}
