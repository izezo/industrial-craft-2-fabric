package com.ic2port.core.energy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Transformer blocks convert between voltage tiers. The input tier is the
 * largest packet the transformer accepts; the output tier is the largest packet
 * it emits. Values are local baselines.
 */
public final class TransformerCatalog {
    public static final class TransformerSpec {
        private final String id;
        private final VoltageTier inputTier;
        private final VoltageTier outputTier;
        private final long buffer;

        public TransformerSpec(String id, VoltageTier inputTier, VoltageTier outputTier, long buffer) {
            if (id == null || id.length() == 0) throw new IllegalArgumentException("id must not be empty");
            if (inputTier == null || outputTier == null) throw new NullPointerException("tiers are required");
            if (buffer <= 0) throw new IllegalArgumentException("buffer must be positive");
            this.id = id;
            this.inputTier = inputTier;
            this.outputTier = outputTier;
            this.buffer = buffer;
        }

        public String id() { return id; }
        public VoltageTier inputTier() { return inputTier; }
        public VoltageTier outputTier() { return outputTier; }
        public long buffer() { return buffer; }
    }

    private static final Map<String, TransformerSpec> ALL = new LinkedHashMap<String, TransformerSpec>();

    static {
        add(new TransformerSpec("lv_transformer", VoltageTier.MV, VoltageTier.LV, 256));
        add(new TransformerSpec("mv_transformer", VoltageTier.HV, VoltageTier.MV, 1_024));
        add(new TransformerSpec("hv_transformer", VoltageTier.EV, VoltageTier.HV, 4_096));
        add(new TransformerSpec("ev_transformer", VoltageTier.IV, VoltageTier.EV, 16_384));
    }

    private TransformerCatalog() { }

    private static void add(TransformerSpec spec) { ALL.put(spec.id(), spec); }

    public static TransformerSpec find(String id) { return id == null ? null : ALL.get(id); }
    public static List<TransformerSpec> all() {
        return Collections.unmodifiableList(new ArrayList<TransformerSpec>(ALL.values()));
    }
}
