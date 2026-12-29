package com.ic2port.core.recipe;

import com.ic2port.core.energy.EnergyBuffer;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;

/** Server-authoritative machine state for multi-output processing machines. */
public final class MultiOutputMachineNode implements EnergyNode {
    private final EnergyBuffer energy;
    private final MultiOutputRecipeBook recipes;
    private final VoltageTier tier;
    private final long baseCapacity;
    private MultiOutputRecipe activeRecipe;
    private int progress;
    private int overclockLevel;
    private int tierBonus;
    private long capacityBonus;
    private long lastMinOverclockCapacity;

    public MultiOutputMachineNode(VoltageTier tier, long energyCapacity, MultiOutputRecipeBook recipes) {
        if (tier == null || recipes == null) throw new NullPointerException("tier and recipes are required");
        this.tier = tier;
        this.energy = new EnergyBuffer(energyCapacity);
        this.baseCapacity = energyCapacity;
        this.recipes = recipes;
    }

    public long insertEnergy(long amount) { return energy.insert(amount); }
    public long storedEnergy() { return energy.stored(); }
    public long energyCapacity() { return energy.capacity(); }
    public int progress() { return progress; }
    public boolean active() { return activeRecipe != null; }
    public String activeInput() { return activeRecipe == null ? null : activeRecipe.input(); }
    public int requiredInputCount(String input) {
        MultiOutputRecipe recipe = recipes.find(input);
        return recipe == null ? 0 : recipe.inputCount();
    }
    public int activeInputCount() { return activeRecipe == null ? 0 : activeRecipe.inputCount(); }
    public int activeDuration() {
        return activeRecipe == null ? 0 : ProcessingMachineNode.effectiveDuration(activeRecipe.duration(), overclockLevel);
    }
    public boolean canStart(String input) {
        MultiOutputRecipe recipe = recipes.find(input);
        if (activeRecipe != null || recipe == null) return false;
        long needed = scaledEnergy(energyForTick(recipe, 0, overclockLevel));
        ensureOverclockCapacity(needed);
        return energy.stored() >= needed;
    }

    /** Consumes internal stored EU without packetLimit clamping. */
    public boolean consumeEnergy(long amount) {
        if (amount <= 0L) return true;
        if (amount > energy.capacity()) {
            energy.ensureCapacity(amount);
        }
        if (energy.stored() < amount) return false;
        energy.setStored(energy.stored() - amount);
        return true;
    }

    @Override public VoltageTier tier() { return tier; }
    public VoltageTier effectiveTier() {
        return ProcessingMachineNode.effectiveTier(tier, tierBonus);
    }
    @Override public long packetLimit() {
        return effectiveTier().packetLimit();
    }
    @Override public long offer(long requested) { return energy.extract(Math.min(requested, packetLimit())); }
    @Override public long accept(long offered) { return energy.insert(Math.min(offered, packetLimit())); }
    @Override public void refund(long amount) { energy.insert(amount); }
    @Override public long demand() { return Math.max(0L, energy.capacity() - energy.stored()); }
    @Override public long peekAvailable() { return Math.min(energy.stored(), packetLimit()); }

    public int overclockLevel() { return overclockLevel; }
    public int tierBonus() { return tierBonus; }
    public long capacityBonus() { return capacityBonus; }

    public void setOverclockLevel(int level) {
        if (level < 0 || level > 16) throw new IllegalArgumentException("overclock level outside bounds");
        if (level == overclockLevel) return;
        if (activeRecipe != null && progress > 0) {
            int oldDur = ProcessingMachineNode.effectiveDuration(activeRecipe.duration(), overclockLevel);
            int newDur = ProcessingMachineNode.effectiveDuration(activeRecipe.duration(), level);
            progress = Math.max(0, Math.min(newDur - 1, (int) ((long) progress * newDur / oldDur)));
        }
        overclockLevel = level;
        lastMinOverclockCapacity = 0L;
        recalculateCapacity();
    }

    public void setTierBonus(int bonus) {
        if (bonus < 0 || bonus > 4) throw new IllegalArgumentException("tier bonus outside bounds");
        tierBonus = bonus;
    }

    public void setCapacityBonus(long bonus) {
        if (bonus < 0) throw new IllegalArgumentException("capacity bonus must not be negative");
        capacityBonus = bonus;
        recalculateCapacity();
    }

    private void ensureOverclockCapacity(long needed) {
        if (needed > lastMinOverclockCapacity) {
            lastMinOverclockCapacity = needed;
        }
        if (needed > energy.capacity()) {
            energy.ensureCapacity(needed);
        }
    }

    private long requiredCapacity() {
        long minCap = Math.max(baseCapacity, lastMinOverclockCapacity);
        if (activeRecipe != null) {
            long firstTick = scaledEnergy(energyForTick(activeRecipe, 0, overclockLevel));
            long activeTick = scaledEnergy(energyForTick(activeRecipe, progress, overclockLevel));
            if (firstTick > minCap) minCap = firstTick;
            if (activeTick > minCap) minCap = activeTick;
        }
        return minCap;
    }

    private void recalculateCapacity() {
        long bonusCap = capacityBonus > Long.MAX_VALUE - baseCapacity ? Long.MAX_VALUE : baseCapacity + capacityBonus;
        energy.setCapacity(Math.max(bonusCap, requiredCapacity()));
    }

    public void restoreEnergy(long amount) {
        energy.setStored(Math.max(0, Math.min(energy.capacity(), amount)));
    }

    public void restoreProgress(String input, int savedProgress) {
        if (input == null) {
            if (savedProgress != 0) throw new IllegalArgumentException("progress without active recipe");
            activeRecipe = null;
            progress = 0;
            return;
        }
        MultiOutputRecipe recipe = recipes.find(input);
        if (recipe == null || savedProgress < 0) {
            activeRecipe = null;
            progress = 0;
            return;
        }
        int dur = ProcessingMachineNode.effectiveDuration(recipe.duration(), overclockLevel);
        activeRecipe = recipe;
        progress = Math.min(savedProgress, Math.max(0, dur - 1));
        recalculateCapacity();
    }

    /**
     * Advances one server tick using IC2 exponential overclocker scaling.
     */
    public MultiMachineOutput tick(String input) {
        if (activeRecipe == null) {
            MultiOutputRecipe candidate = recipes.find(input);
            if (candidate == null) return null;
            activeRecipe = candidate;
            progress = 0;
        }
        if (!activeRecipe.input().equals(input)) {
            activeRecipe = null;
            progress = 0;
            return null;
        }
        int targetDuration = ProcessingMachineNode.effectiveDuration(activeRecipe.duration(), overclockLevel);
        long perTick = scaledEnergy(energyForTick(activeRecipe, progress, overclockLevel));
        ensureOverclockCapacity(perTick);
        if (energy.stored() < perTick) return null;
        energy.extract(perTick);
        progress++;
        if (progress < targetDuration) return null;
        MultiMachineOutput output = new MultiMachineOutput(activeRecipe.outputs());
        activeRecipe = null;
        progress = 0;
        return output;
    }

    private long scaledEnergy(long basePerTick) {
        return ProcessingMachineNode.scaledCost(basePerTick, overclockLevel);
    }

    public MultiOutputRecipeBook recipes() { return recipes; }
    public MultiOutputRecipe activeRecipe() { return activeRecipe; }

    private static long energyForTick(MultiOutputRecipe recipe, int tick, int overclockLevel) {
        return ProcessingMachineNode.energyForTick(recipe.energyCost(), recipe.duration(), tick, overclockLevel);
    }
}
