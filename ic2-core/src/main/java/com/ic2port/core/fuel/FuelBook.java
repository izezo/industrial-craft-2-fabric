package com.ic2port.core.fuel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Immutable registry used by adapters instead of embedding fuel rules in GUI code. */
public final class FuelBook {
    private final Map<String, FuelValue> values;

    public FuelBook(List<FuelValue> entries) {
        if (entries == null) throw new NullPointerException("entries are required");
        Map<String, FuelValue> copy = new LinkedHashMap<String, FuelValue>();
        for (FuelValue value : entries) {
            if (value == null) throw new IllegalArgumentException("entries must not contain null");
            if (copy.put(value.fuelId(), value) != null) {
                throw new IllegalArgumentException("duplicate fuel id: " + value.fuelId());
            }
        }
        values = Collections.unmodifiableMap(copy);
    }

    public FuelValue find(String fuelId) { return fuelId == null ? null : values.get(fuelId); }
    public List<FuelValue> all() { return Collections.unmodifiableList(new ArrayList<FuelValue>(values.values())); }
}
