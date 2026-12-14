package com.ic2port.core.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Multi-output recipe result. Used by Ore Washing Plant, Thermal Centrifuge, etc.
 * Example: Crushed Iron Ore → Purified Iron Ore + 2x Stone Dust + 1x Tiny Iron Dust
 */
public final class MultiMachineOutput {
    private final List<MachineOutput> outputs;

    public MultiMachineOutput(List<MachineOutput> outputs) {
        if (outputs == null || outputs.isEmpty()) {
            throw new IllegalArgumentException("multi-output must have at least one output");
        }
        this.outputs = Collections.unmodifiableList(new ArrayList<MachineOutput>(outputs));
    }

    public List<MachineOutput> outputs() { return outputs; }

    /** Primary output (first in list) */
    public MachineOutput primary() { return outputs.get(0); }

    /** Secondary outputs (all except first) */
    public List<MachineOutput> secondaries() {
        return outputs.size() > 1 ? outputs.subList(1, outputs.size()) : Collections.<MachineOutput>emptyList();
    }
}
