package com.ic2port.core.tool;

import com.ic2port.core.energy.VoltageTier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Portable electric tools. Capacity and per-use cost are local baselines.
 */
public final class ToolCatalog {
    public static final class ToolSpec {
        private final String id;
        private final VoltageTier tier;
        private final long capacity;
        private final long energyPerUse;
        private final int durability;

        public ToolSpec(String id, VoltageTier tier, long capacity, long energyPerUse, int durability) {
            if (id == null || id.length() == 0) throw new IllegalArgumentException("id must not be empty");
            if (tier == null) throw new NullPointerException("tier is required");
            if (capacity <= 0 || energyPerUse < 0 || durability < 0) {
                throw new IllegalArgumentException("tool values are outside bounds");
            }
            this.id = id;
            this.tier = tier;
            this.capacity = capacity;
            this.energyPerUse = energyPerUse;
            this.durability = durability;
        }

        public String id() { return id; }
        public VoltageTier tier() { return tier; }
        public long capacity() { return capacity; }
        public long energyPerUse() { return energyPerUse; }
        public int durability() { return durability; }
    }

    private static final Map<String, ToolSpec> TOOLS = new LinkedHashMap<String, ToolSpec>();

    static {
        add(new ToolSpec("electric_wrench", VoltageTier.LV, 10_000, 100, 0));
        add(new ToolSpec("drill", VoltageTier.LV, 30_000, 50, 0));
        add(new ToolSpec("diamond_drill", VoltageTier.LV, 30_000, 80, 0));
        add(new ToolSpec("iridium_drill", VoltageTier.HV, 1_000_000, 800, 0));
        add(new ToolSpec("chainsaw", VoltageTier.LV, 30_000, 100, 0));
        add(new ToolSpec("diamond_chainsaw", VoltageTier.MV, 100_000, 120, 0));
        add(new ToolSpec("iridium_chainsaw", VoltageTier.HV, 1_000_000, 250, 0));
        add(new ToolSpec("mining_laser", VoltageTier.HV, 300_000, 1_000, 0));
        add(new ToolSpec("electric_hoe", VoltageTier.LV, 10_000, 50, 0));
    }

    private ToolCatalog() { }

    private static void add(ToolSpec spec) { TOOLS.put(spec.id(), spec); }

    public static ToolSpec find(String id) { return id == null ? null : TOOLS.get(id); }
    public static List<ToolSpec> all() {
        return Collections.unmodifiableList(new ArrayList<ToolSpec>(TOOLS.values()));
    }
}
