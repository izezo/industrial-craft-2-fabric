package com.ic2port.core.reactor;

/**
 * Per-component state: damage accumulation and stored heat.
 * Components with durability degrade over time and break when damage >= maxDamage.
 * Heat exchangers store heat internally for redistribution.
 */
public final class ComponentState {
    private final String componentId;
    private int damage;
    private long storedHeat;

    public ComponentState(String componentId) {
        this.componentId = componentId;
        this.damage = 0;
        this.storedHeat = 0;
    }

    public String componentId() { return componentId; }
    public int damage() { return damage; }
    public long storedHeat() { return storedHeat; }

    public void addDamage(int amount) {
        if (amount < 0) throw new IllegalArgumentException("damage must not be negative");
        damage = (int) Math.min(Integer.MAX_VALUE, (long) damage + amount);
    }

    public void addHeat(long amount) {
        storedHeat = Math.max(0, storedHeat + amount);
    }

    public void setHeat(long amount) {
        if (amount < 0) throw new IllegalArgumentException("heat must not be negative");
        storedHeat = amount;
    }

    public boolean broken() {
        ReactorComponents.Component component = ReactorComponents.find(componentId);
        if (component == null) return false;
        if (component.kind() == ReactorComponents.Kind.FUEL) {
            return component.durability() > 0 && damage >= component.durability();
        }
        return component.maxDamage() > 0 && ((long) damage + storedHeat) >= component.maxDamage();
    }

    public long maxStoredHeat() {
        ReactorComponents.Component component = ReactorComponents.find(componentId);
        if (component == null) return 0;
        ReactorComponents.Kind kind = component.kind();
        if (kind != ReactorComponents.Kind.VENT
                && kind != ReactorComponents.Kind.EXCHANGER
                && kind != ReactorComponents.Kind.COOLANT
                && kind != ReactorComponents.Kind.CONDENSATOR) {
            return 0;
        }
        return component.maxDamage();
    }

    public void restore(int restoredDamage, long restoredHeat) {
        if (restoredDamage < 0 || restoredHeat < 0) {
            throw new IllegalArgumentException("restored values must not be negative");
        }
        damage = restoredDamage;
        storedHeat = restoredHeat;
    }
}
