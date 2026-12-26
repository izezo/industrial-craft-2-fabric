package com.ic2port.core.recipe;

import com.ic2port.core.energy.EnergyBuffer;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;

/** Server-authoritative machine state independent of Minecraft inventories. */
public final class ProcessingMachineNode implements EnergyNode {
    private final EnergyBuffer energy;
    private RecipeBook recipes;
    private final VoltageTier tier;
    private final long baseCapacity;
    private MachineRecipe activeRecipe;
    private int progress;
    private int overclockLevel;
    private int tierBonus;
    private long capacityBonus;

    public ProcessingMachineNode(VoltageTier tier, long energyCapacity, RecipeBook recipes) {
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
        MachineRecipe recipe = recipes.find(input);
        return recipe == null ? 0 : recipe.inputCount();
    }
    public int activeInputCount() { return activeRecipe == null ? 0 : activeRecipe.inputCount(); }
    public int activeDuration() {
        return activeRecipe == null ? 0 : effectiveDuration(activeRecipe.duration(), overclockLevel);
    }
    public boolean canStart(String input) {
        MachineRecipe recipe = recipes.find(input);
        if (activeRecipe != null || recipe == null) return false;
        return energy.stored() >= scaledEnergy(energyForTick(recipe, 0, overclockLevel));
    }

    /** Consumes internal stored EU without packetLimit clamping. */
    public boolean consumeEnergy(long amount) {
        if (amount <= 0L) return true;
        if (energy.stored() < amount) return false;
        energy.setStored(energy.stored() - amount);
        return true;
    }

    @Override public VoltageTier tier() { return tier; }
    public VoltageTier effectiveTier() {
        return effectiveTier(tier, tierBonus);
    }
    public static VoltageTier effectiveTier(VoltageTier baseTier, int tierBonus) {
        VoltageTier[] tiers = VoltageTier.values();
        int index = Math.min(tiers.length - 1, baseTier.ordinal() + tierBonus);
        return tiers[index];
    }
    @Override public long packetLimit() {
        return effectiveTier().packetLimit();
    }
    @Override public long offer(long requested) { return energy.extract(Math.min(requested, packetLimit())); }
    @Override public long accept(long offered) { return energy.insert(Math.min(offered, packetLimit())); }
    @Override public void refund(long amount) { energy.insert(amount); }
    @Override public long demand() { return Math.max(0L, energy.capacity() - energy.stored()); }

    public int overclockLevel() { return overclockLevel; }
    public int tierBonus() { return tierBonus; }
    public long capacityBonus() { return capacityBonus; }

    /** Applies overclocker upgrades: exponentially shorter duration (0.7^N) and higher power (1.6^N). */
    public void setOverclockLevel(int level) {
        if (level < 0 || level > 16) throw new IllegalArgumentException("overclock level outside bounds");
        overclockLevel = level;
    }

    /** Applies transformer upgrades, letting the machine accept a higher packet tier. */
    public void setTierBonus(int bonus) {
        if (bonus < 0 || bonus > 4) throw new IllegalArgumentException("tier bonus outside bounds");
        tierBonus = bonus;
    }

    /** Applies energy-storage upgrades by growing or shrinking the internal buffer. */
    public void setCapacityBonus(long bonus) {
        if (bonus < 0) throw new IllegalArgumentException("capacity bonus must not be negative");
        capacityBonus = bonus;
        long cap = bonus > Long.MAX_VALUE - baseCapacity ? Long.MAX_VALUE : baseCapacity + bonus;
        energy.setCapacity(cap);
    }

    public void restoreEnergy(long amount) {
        energy.setStored(Math.max(0, Math.min(energy.capacity(), amount)));
    }

    /** Restores an in-flight recipe after loading its input id and saved tick count. */
    public void restoreProgress(String input, int savedProgress) {
        if (input == null) {
            if (savedProgress != 0) throw new IllegalArgumentException("progress without active recipe");
            activeRecipe = null;
            progress = 0;
            return;
        }
        MachineRecipe recipe = recipes.find(input);
        if (recipe == null || savedProgress < 0) {
            activeRecipe = null;
            progress = 0;
            return;
        }
        int dur = effectiveDuration(recipe.duration(), overclockLevel);
        activeRecipe = recipe;
        progress = Math.min(savedProgress, Math.max(0, dur - 1));
    }

    /**
     * Advances one server tick using IC2 exponential overclocker scaling:
     * duration = max(1, round(baseDuration * 0.7^N)), euPerTick = max(1, round(baseEuPerTick * 1.6^N)).
     */
    public MachineOutput tick(String input) {
        return tickWithEnergy(input, -1L);
    }

    /** Advances one tick charging a fixed base EU/t (used by induction furnace symmetric dual lanes). */
    public MachineOutput tickWithFixedBaseEu(String input, long fixedBaseEuPerTick) {
        return tickWithEnergy(input, Math.max(0L, fixedBaseEuPerTick));
    }

    private MachineOutput tickWithEnergy(String input, long overrideBaseEu) {
        if (activeRecipe == null) {
            MachineRecipe candidate = recipes.find(input);
            if (candidate == null) return null;
            activeRecipe = candidate;
            progress = 0;
        }
        if (!activeRecipe.input().equals(input)) {
            activeRecipe = null;
            progress = 0;
            return null;
        }
        int targetDuration = effectiveDuration(activeRecipe.duration(), overclockLevel);
        long basePerTick = overrideBaseEu >= 0L ? overrideBaseEu : energyForTick(activeRecipe, progress, overclockLevel);
        long perTick = scaledEnergy(basePerTick);
        if (energy.stored() < perTick) return null;
        energy.extract(perTick);
        progress++;
        if (progress < targetDuration) return null;
        MachineOutput output = new MachineOutput(activeRecipe.output(), activeRecipe.outputCount());
        activeRecipe = null;
        progress = 0;
        return output;
    }

    public static int effectiveDuration(int baseDuration, int overclockLevel) {
        if (baseDuration <= 1 || overclockLevel <= 0) return Math.max(1, baseDuration);
        return Math.max(1, (int) Math.round(baseDuration * Math.pow(0.7, overclockLevel)));
    }

    public static long scaledCost(long basePerTick, int overclockLevel) {
        if (basePerTick <= 0L) return 0L;
        if (overclockLevel <= 0) return basePerTick;
        return Math.max(1L, Math.round(basePerTick * Math.pow(1.6, overclockLevel)));
    }

    private long scaledEnergy(long basePerTick) {
        return scaledCost(basePerTick, overclockLevel);
    }

    public RecipeBook recipes() { return recipes; }
    public MachineRecipe activeRecipe() { return activeRecipe; }
    public MachineRecipe findRecipe(String input) { return input == null ? null : recipes.find(input); }
    public void setRecipes(RecipeBook next) {
        if (next == null) throw new NullPointerException("recipes required");
        if (this.recipes == next) return;
        this.recipes = next;
        this.activeRecipe = null;
        this.progress = 0;
    }

    private static long energyForTick(MachineRecipe recipe, int tick, int overclockLevel) {
        return energyForTick(recipe.energyCost(), recipe.duration(), tick, overclockLevel);
    }

    public static long energyForTick(long energyCost, int duration, int tick, int overclockLevel) {
        long basePerTick = energyCost / duration;
        if (overclockLevel > 0) {
            return energyCost > 0L ? Math.max(1L, basePerTick) : 0L;
        }
        long extraTicks = energyCost % duration;
        return basePerTick + (tick < extraTicks ? 1 : 0);
    }
}
