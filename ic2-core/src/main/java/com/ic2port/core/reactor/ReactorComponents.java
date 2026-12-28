package com.ic2port.core.reactor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reactor components and their thermal/electrical effect. Values are local
 * baselines, not measured IC2 values.
 */
public final class ReactorComponents {
    public enum Kind { FUEL, DEPLETED_FUEL, VENT, EXCHANGER, PLATING, REFLECTOR, CONDENSATOR, COOLANT, HEATER }

    public static final class Component {
        private final String id;
        private final Kind kind;
        private final long euPerTick;
        private final long heatPerTick;
        private final long coolingPerTick;
        private final long maxHeatBonus;
        private final int cells;
        private final int durability;
        private final int maxDamage;
        private final int reflectorBonus;

        Component(String id, Kind kind, long euPerTick, long heatPerTick,
                long coolingPerTick, long maxHeatBonus, int cells, int durability,
                int maxDamage, int reflectorBonus) {
            this.id = id;
            this.kind = kind;
            this.euPerTick = euPerTick;
            this.heatPerTick = heatPerTick;
            this.coolingPerTick = coolingPerTick;
            this.maxHeatBonus = maxHeatBonus;
            this.cells = cells;
            this.durability = durability;
            this.maxDamage = maxDamage;
            this.reflectorBonus = reflectorBonus;
        }

        public String id() { return id; }
        public Kind kind() { return kind; }
        public long euPerTick() { return euPerTick; }
        public long heatPerTick() { return heatPerTick; }
        public long coolingPerTick() { return coolingPerTick; }
        public long maxHeatBonus() { return maxHeatBonus; }
        public int cells() { return cells; }
        public int durability() { return durability; }
        public int maxDamage() { return maxDamage; }
        public int reflectorBonus() { return reflectorBonus; }
    }

    private static final Map<String, Component> COMPONENTS = new LinkedHashMap<String, Component>();

    static {
        // Fuel rods: id, kind, eu/tick, heat/tick, cooling, maxHeatBonus, cells, durability, maxDamage, reflectorBonus
        add(new Component("uranium_fuel_rod", Kind.FUEL, 5, 4, 0, 0, 1, 20000, 0, 0));
        add(new Component("re_enriched_uranium_fuel_rod", Kind.FUEL, 5, 4, 0, 0, 1, 20000, 0, 0));
        add(new Component("dual_uranium_fuel_rod", Kind.FUEL, 20, 24, 0, 0, 2, 20000, 0, 0));
        add(new Component("quad_uranium_fuel_rod", Kind.FUEL, 60, 96, 0, 0, 4, 20000, 0, 0));
        add(new Component("mox_fuel_rod", Kind.FUEL, 5, 4, 0, 0, 1, 10000, 0, 0));
        add(new Component("dual_mox_fuel_rod", Kind.FUEL, 20, 24, 0, 0, 2, 10000, 0, 0));
        add(new Component("quad_mox_fuel_rod", Kind.FUEL, 60, 96, 0, 0, 4, 10000, 0, 0));
        add(new Component("depleted_uranium_fuel_rod", Kind.DEPLETED_FUEL, 0, 0, 0, 0, 0, 0, 0, 0));
        add(new Component("depleted_dual_uranium_fuel_rod", Kind.DEPLETED_FUEL, 0, 0, 0, 0, 0, 0, 0, 0));
        add(new Component("depleted_quad_uranium_fuel_rod", Kind.DEPLETED_FUEL, 0, 0, 0, 0, 0, 0, 0, 0));
        add(new Component("depleted_mox_fuel_rod", Kind.DEPLETED_FUEL, 0, 0, 0, 0, 0, 0, 0, 0));
        add(new Component("depleted_dual_mox_fuel_rod", Kind.DEPLETED_FUEL, 0, 0, 0, 0, 0, 0, 0, 0));
        add(new Component("depleted_quad_mox_fuel_rod", Kind.DEPLETED_FUEL, 0, 0, 0, 0, 0, 0, 0, 0));
        add(new Component("tritium_fuel_rod", Kind.DEPLETED_FUEL, 0, 0, 0, 0, 0, 0, 0, 0));
        add(new Component("depleted_isotope_fuel_rod", Kind.DEPLETED_FUEL, 0, 0, 0, 0, 0, 0, 0, 0));

        // Vents: passive cooling components
        add(new Component("heat_vent", Kind.VENT, 0, 0, 6, 0, 0, 0, 1000, 0));
        add(new Component("advanced_heat_vent", Kind.VENT, 0, 0, 12, 0, 0, 0, 1000, 0));
        add(new Component("reactor_heat_vent", Kind.VENT, 0, 0, 5, 0, 0, 0, 1000, 0));
        add(new Component("overclocked_heat_vent", Kind.VENT, 0, 0, 20, 0, 0, 0, 1000, 0));
        add(new Component("component_heat_vent", Kind.VENT, 0, 0, 4, 0, 0, 0, 0, 0));

        // Heat exchangers: redistribute heat between components and reactor (0 passive dissipation)
        add(new Component("heat_exchanger", Kind.EXCHANGER, 0, 0, 0, 0, 0, 0, 2500, 0));
        add(new Component("advanced_heat_exchanger", Kind.EXCHANGER, 0, 0, 0, 0, 0, 0, 10000, 0));
        add(new Component("reactor_heat_exchanger", Kind.EXCHANGER, 0, 0, 0, 0, 0, 0, 5000, 0));
        add(new Component("component_heat_exchanger", Kind.EXCHANGER, 0, 0, 0, 0, 0, 0, 5000, 0));

        // Plating: increases max heat capacity
        add(new Component("reactor_plating", Kind.PLATING, 0, 0, 0, 1000, 0, 0, 0, 0));
        add(new Component("plating", Kind.PLATING, 0, 0, 0, 1000, 0, 0, 0, 0));
        add(new Component("component_reactor_plating", Kind.PLATING, 0, 0, 0, 1000, 0, 0, 0, 0));
        add(new Component("heat_capacity_reactor_plating", Kind.PLATING, 0, 0, 0, 2000, 0, 0, 0, 0));
        add(new Component("heat_plating", Kind.PLATING, 0, 0, 0, 2000, 0, 0, 0, 0));
        add(new Component("containment_reactor_plating", Kind.PLATING, 0, 0, 0, 500, 0, 0, 0, 0));
        add(new Component("heatpack", Kind.HEATER, 0, 1, 0, 0, 0, 0, 1000, 0));

        // Reflectors: multiply adjacent fuel rod output (+1 pulse per adjacent reflector)
        add(new Component("neutron_reflector", Kind.REFLECTOR, 0, 0, 0, 0, 0, 0, 30000, 1));
        add(new Component("thick_neutron_reflector", Kind.REFLECTOR, 0, 0, 0, 0, 0, 0, 120000, 1));
        add(new Component("iridium_neutron_reflector", Kind.REFLECTOR, 0, 0, 0, 0, 0, 0, 0, 1));
        add(new Component("iridium_reflector", Kind.REFLECTOR, 0, 0, 0, 0, 0, 0, 0, 1));

        // Plating aliases
        add(new Component("containment_plating", Kind.PLATING, 0, 0, 0, 500, 0, 0, 0, 0));
        add(new Component("component_containment_plating", Kind.PLATING, 0, 0, 0, 1000, 0, 0, 0, 0));

        // Coolant cells: absorb reactor/component heat until depleted
        add(new Component("heat_storage", Kind.COOLANT, 0, 0, 0, 0, 0, 0, 10000, 0));
        add(new Component("tri_heat_storage", Kind.COOLANT, 0, 0, 0, 0, 0, 0, 30000, 0));
        add(new Component("hex_heat_storage", Kind.COOLANT, 0, 0, 0, 0, 0, 0, 60000, 0));
        add(new Component("coolant_cell", Kind.COOLANT, 0, 0, 0, 0, 0, 0, 10000, 0));
        add(new Component("coolant_10k", Kind.COOLANT, 0, 0, 0, 0, 0, 0, 10000, 0));
        add(new Component("coolant_30k", Kind.COOLANT, 0, 0, 0, 0, 0, 0, 30000, 0));
        add(new Component("coolant_60k", Kind.COOLANT, 0, 0, 0, 0, 0, 0, 60000, 0));
        add(new Component("coolant_simple", Kind.COOLANT, 0, 0, 0, 0, 0, 0, 10000, 0));
        add(new Component("reactor_coolant_simple", Kind.COOLANT, 0, 0, 0, 0, 0, 0, 10000, 0));
        add(new Component("reactor_coolant_six", Kind.COOLANT, 0, 0, 0, 0, 0, 0, 60000, 0));

        // Condensators: absorb heat but require replacement
        add(new Component("rsh_condensator", Kind.CONDENSATOR, 0, 0, 0, 0, 0, 0, 20000, 0));
        add(new Component("lzh_condensator", Kind.CONDENSATOR, 0, 0, 0, 0, 0, 0, 100000, 0));
    }

    private ReactorComponents() { }

    private static void add(Component component) { COMPONENTS.put(component.id(), component); }

    public static Component find(String id) { return id == null ? null : COMPONENTS.get(id); }
    public static List<Component> all() {
        return Collections.unmodifiableList(new ArrayList<Component>(COMPONENTS.values()));
    }
}
