package com.ic2port.core.energy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Energy storage blocks and their IC2 Experimental tiers and capacities.
 */
public final class StorageCatalog {
    public static final class StorageSpec {
        private final String id;
        private final VoltageTier tier;
        private final long capacity;

        public StorageSpec(String id, VoltageTier tier, long capacity) {
            if (id == null || id.length() == 0) throw new IllegalArgumentException("id must not be empty");
            if (tier == null) throw new NullPointerException("tier is required");
            if (capacity <= 0) throw new IllegalArgumentException("capacity must be positive");
            this.id = id;
            this.tier = tier;
            this.capacity = capacity;
        }

        public String id() { return id; }
        public VoltageTier tier() { return tier; }
        public long capacity() { return capacity; }
    }

    private static final Map<String, StorageSpec> STORAGE = new LinkedHashMap<String, StorageSpec>();

    static {
        add(new StorageSpec("batbox", VoltageTier.LV, 40_000));
        add(new StorageSpec("cesu", VoltageTier.MV, 300_000));
        add(new StorageSpec("mfe", VoltageTier.HV, 4_000_000));
        add(new StorageSpec("mfsu", VoltageTier.EV, 40_000_000));
        add(new StorageSpec("storage", VoltageTier.LV, 40_000));
        add(new StorageSpec("chargepad_batbox", VoltageTier.LV, 40_000));
        add(new StorageSpec("chargepad_cesu", VoltageTier.MV, 300_000));
        add(new StorageSpec("chargepad_mfe", VoltageTier.HV, 4_000_000));
        add(new StorageSpec("chargepad_mfsu", VoltageTier.EV, 40_000_000));
    }

    private StorageCatalog() { }

    private static void add(StorageSpec spec) { STORAGE.put(spec.id(), spec); }

    public static StorageSpec find(String id) { return id == null ? null : STORAGE.get(id); }
    public static List<StorageSpec> all() {
        return Collections.unmodifiableList(new ArrayList<StorageSpec>(STORAGE.values()));
    }
}
