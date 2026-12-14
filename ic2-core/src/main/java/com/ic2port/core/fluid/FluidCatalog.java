package com.ic2port.core.fluid;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fluid definitions for the expanded catalog. Fluids exist in the core model as
 * plain identifiers; adapters map them to Minecraft fluid instances.
 *
 * <p>This is the inventory of the port, not a measured IC2 registry.</p>
 */
public final class FluidCatalog {
    public static final class FluidDef {
        private final String id;
        private final boolean source;

        FluidDef(String id, boolean source) {
            this.id = id;
            this.source = source;
        }

        public String id() { return id; }
        public boolean source() { return source; }
    }

    private static final Map<String, FluidDef> FLUIDS = new LinkedHashMap<String, FluidDef>();

    private static void addSource(String id) { FLUIDS.put(id, new FluidDef(id, true)); }
    private static void addFlowing(String id) { FLUIDS.put(id + "_flowing", new FluidDef(id + "_flowing", false)); }
    private static void addFluid(String id) { addSource(id); addFlowing(id); }

    static {
        addFluid("coolant");
        addFluid("hot_coolant");
        addFluid("pahoehoe_lava");
        addFluid("construction_foam");
        addFluid("uu_matter");
        addFluid("biogas");
        addFluid("distilled_water");
        addFluid("heavy_water");
        addFluid("steam");
        addFluid("superheated_steam");
        addFluid("hydrogen");
        addFluid("oxygen");
        addFluid("methane");
        addFluid("biomass");
        addFluid("air");
        addFluid("cryotheum");
        addFluid("creosote");
        addFluid("hot_water");
        addFluid("milk");
        addFluid("weed_ex");
    }

    private FluidCatalog() { }

    public static List<FluidDef> all() {
        return Collections.unmodifiableList(new ArrayList<FluidDef>(FLUIDS.values()));
    }
    public static FluidDef find(String id) { return FLUIDS.get(id); }
}
