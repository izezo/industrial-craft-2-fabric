package com.ic2port.core.recipe;

/** A deterministic one-input/one-output machine recipe with optional IC2 metadata. */
public final class MachineRecipe {
    private final String input;
    private final int inputCount;
    private final String output;
    private final int outputCount;
    private final long energyCost;
    private final int duration;
    private final int minHeat;
    private final int hardness;
    private final int fluidRequired;

    public MachineRecipe(String input, String output, int outputCount, long energyCost, int duration) {
        this(input, 1, output, outputCount, energyCost, duration);
    }

    public MachineRecipe(String input, int inputCount, String output, int outputCount,
            long energyCost, int duration) {
        this(input, inputCount, output, outputCount, energyCost, duration, 0, 0, 0);
    }

    /** Creates a recipe with exact input count and optional heat, hardness, or fluid cost. */
    public MachineRecipe(String input, int inputCount, String output, int outputCount,
            long energyCost, int duration, int minHeat, int hardness, int fluidRequired) {
        if (input == null || input.isEmpty() || output == null || output.isEmpty()) {
            throw new IllegalArgumentException("recipe ids must not be empty");
        }
        if (inputCount <= 0 || outputCount <= 0 || energyCost < 0 || duration <= 0
                || minHeat < 0 || hardness < 0 || fluidRequired < 0) {
            throw new IllegalArgumentException("recipe values are outside bounds");
        }
        this.input = input;
        this.inputCount = inputCount;
        this.output = output;
        this.outputCount = outputCount;
        this.energyCost = energyCost;
        this.duration = duration;
        this.minHeat = minHeat;
        this.hardness = hardness;
        this.fluidRequired = fluidRequired;
    }

    public String input() { return input; }
    public int inputCount() { return inputCount; }
    public String output() { return output; }
    public int outputCount() { return outputCount; }
    public long energyCost() { return energyCost; }
    public int duration() { return duration; }
    public int minHeat() { return minHeat; }
    public int hardness() { return hardness; }
    public int fluidRequired() { return fluidRequired; }
}
