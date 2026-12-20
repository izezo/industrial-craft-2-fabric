package com.ic2port.core.energy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Generator blocks. Production rates and buffers are local baselines.
 */
public final class GeneratorCatalog {
    public enum Source { FUEL, LAVA, SOLAR, WATER, WIND, PASSIVE, CREATIVE }

    public static final class GeneratorSpec {
        private final String id;
        private final VoltageTier tier;
        private final long euPerTick;
        private final long buffer;
        private final Source source;

        public GeneratorSpec(String id, VoltageTier tier, long euPerTick, long buffer, Source source) {
            if (id == null || id.length() == 0) throw new IllegalArgumentException("id must not be empty");
            if (tier == null || source == null) throw new NullPointerException("tier and source are required");
            if (euPerTick < 0 || buffer <= 0) throw new IllegalArgumentException("generator values are outside bounds");
            this.id = id;
            this.tier = tier;
            this.euPerTick = euPerTick;
            this.buffer = buffer;
            this.source = source;
        }

        public String id() { return id; }
        public VoltageTier tier() { return tier; }
        public long euPerTick() { return euPerTick; }
        public long buffer() { return buffer; }
        public Source source() { return source; }
    }

    private static final Map<String, GeneratorSpec> GENERATORS = new LinkedHashMap<String, GeneratorSpec>();

    /** Height bonus used by the legacy wind generator, expressed as a percentage. */
    public static int windProductionMultiplier(int y, boolean skyVisible) {
        if (!skyVisible || y <= 64) return 100;
        return 100 + Math.min(150, (y - 64) * 15 / 20);
    }

    static {
        add(new GeneratorSpec("generator", VoltageTier.LV, 10, 4_000, Source.FUEL));
        add(new GeneratorSpec("geothermal_generator", VoltageTier.LV, 20, 24_000, Source.LAVA));
        add(new GeneratorSpec("solar_generator", VoltageTier.LV, 1, 4_000, Source.SOLAR));
        add(new GeneratorSpec("water_generator", VoltageTier.LV, 1, 4_000, Source.WATER));
        add(new GeneratorSpec("wind_generator", VoltageTier.LV, 2, 4_000, Source.WIND));
        add(new GeneratorSpec("semifluid_generator", VoltageTier.LV, 16, 32_000, Source.FUEL));
        add(new GeneratorSpec("stirling_generator", VoltageTier.LV, 10, 4_000, Source.FUEL));
        add(new GeneratorSpec("rt_generator", VoltageTier.LV, 1, 4_000, Source.PASSIVE));
        add(new GeneratorSpec("creative_generator", VoltageTier.LV, 32, 1_000_000_000L, Source.CREATIVE));
        add(new GeneratorSpec("kinetic_generator", VoltageTier.HV, 500, 200_000, Source.PASSIVE));
        add(new GeneratorSpec("manual_kinetic_generator", VoltageTier.LV, 5, 4_000, Source.PASSIVE));
        add(new GeneratorSpec("steam_generator", VoltageTier.LV, 10, 4_000, Source.FUEL));
        add(new GeneratorSpec("steam_kinetic_generator", VoltageTier.LV, 10, 4_000, Source.PASSIVE));
        add(new GeneratorSpec("electric_kinetic_generator", VoltageTier.LV, 10, 4_000, Source.PASSIVE));
        add(new GeneratorSpec("stirling_kinetic_generator", VoltageTier.LV, 10, 4_000, Source.PASSIVE));
        add(new GeneratorSpec("water_kinetic_generator", VoltageTier.LV, 1, 4_000, Source.WATER));
        add(new GeneratorSpec("wind_kinetic_generator", VoltageTier.LV, 2, 4_000, Source.WIND));
        add(new GeneratorSpec("solid_heat_generator", VoltageTier.LV, 20, 4_000, Source.FUEL));
        add(new GeneratorSpec("fluid_heat_generator", VoltageTier.LV, 20, 4_000, Source.FUEL));
        add(new GeneratorSpec("electric_heat_generator", VoltageTier.LV, 20, 4_000, Source.PASSIVE));
        add(new GeneratorSpec("rt_heat_generator", VoltageTier.LV, 1, 4_000, Source.PASSIVE));
        add(new GeneratorSpec("steam_engine", VoltageTier.LV, 10, 4_000, Source.FUEL));
        add(new GeneratorSpec("steam_repressurizer", VoltageTier.LV, 0, 4_000, Source.PASSIVE));
        // The reactor is not a catalog generator: it has its own block, block
        // entity and heat simulation, registered separately by the adapters.
    }

    private GeneratorCatalog() { }

    private static void add(GeneratorSpec spec) { GENERATORS.put(spec.id(), spec); }

    public static GeneratorSpec find(String id) { return id == null ? null : GENERATORS.get(id); }
    public static List<GeneratorSpec> all() {
        return Collections.unmodifiableList(new ArrayList<GeneratorSpec>(GENERATORS.values()));
    }
}
