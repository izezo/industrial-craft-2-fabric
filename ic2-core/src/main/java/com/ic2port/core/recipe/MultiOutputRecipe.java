package com.ic2port.core.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Multi-output machine recipe with optional heat, hardness, and fluid requirements.
 */
public final class MultiOutputRecipe {
    private final String input;
    private final int inputCount;
    private final List<MachineOutput> outputs;
    private final long energyCost;
    private final int duration;
    private final int minHeat;
    private final int hardness;
    private final int fluidRequired;

    public MultiOutputRecipe(String input, int inputCount, List<MachineOutput> outputs,
            long energyCost, int duration) {
        this(input, inputCount, outputs, energyCost, duration, 0, 0, 0);
    }

    public MultiOutputRecipe(String input, int inputCount, List<MachineOutput> outputs,
            long energyCost, int duration, int minHeat, int hardness, int fluidRequired) {
        if (input == null || input.isEmpty()) {
            throw new IllegalArgumentException("recipe input must not be empty");
        }
        if (outputs == null || outputs.isEmpty()) {
            throw new IllegalArgumentException("multi-output recipe must have at least one output");
        }
        if (inputCount <= 0 || energyCost < 0 || duration <= 0
                || minHeat < 0 || hardness < 0 || fluidRequired < 0) {
            throw new IllegalArgumentException("recipe values are outside bounds");
        }
        this.input = input;
        this.inputCount = inputCount;
        this.outputs = Collections.unmodifiableList(new ArrayList<MachineOutput>(outputs));
        this.energyCost = energyCost;
        this.duration = duration;
        this.minHeat = minHeat;
        this.hardness = hardness;
        this.fluidRequired = fluidRequired;
    }

    public MultiOutputRecipe(String input, List<MachineOutput> outputs, long energyCost, int duration) {
        this(input, 1, outputs, energyCost, duration);
    }

    public String input() { return input; }
    public int inputCount() { return inputCount; }
    public List<MachineOutput> outputs() { return outputs; }
    public long energyCost() { return energyCost; }
    public int duration() { return duration; }
    public int minHeat() { return minHeat; }
    public int hardness() { return hardness; }
    public int fluidRequired() { return fluidRequired; }

    /** Primary output (first in list) */
    public MachineOutput primary() { return outputs.get(0); }
}
