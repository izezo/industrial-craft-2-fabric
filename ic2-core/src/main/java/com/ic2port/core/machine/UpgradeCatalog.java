package com.ic2port.core.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Machine upgrade items and the numeric effect of one installed upgrade.
 * Values are local baselines.
 */
public final class UpgradeCatalog {
    public enum Type {
        OVERCLOCKER,
        TRANSFORMER,
        ENERGY_STORAGE,
        REDSTONE_INVERTER,
        EJECTOR,
        PULLING,
        FLUID_EJECTOR,
        FLUID_PULLING,
        ADVANCED_EJECTOR,
        ADVANCED_PULLING,
        ADVANCED_FLUID_EJECTOR,
        ADVANCED_FLUID_PULLING
    }

    public static final class UpgradeSpec {
        private final String id;
        private final Type type;
        private final double speedMultiplier;
        private final double energyMultiplier;
        private final long extraEnergy;

        public UpgradeSpec(String id, Type type, double speedMultiplier,
                double energyMultiplier, long extraEnergy) {
            if (id == null || id.length() == 0) throw new IllegalArgumentException("id must not be empty");
            if (type == null) throw new NullPointerException("type is required");
            if (speedMultiplier <= 0 || energyMultiplier <= 0 || extraEnergy < 0) {
                throw new IllegalArgumentException("upgrade values are outside bounds");
            }
            this.id = id;
            this.type = type;
            this.speedMultiplier = speedMultiplier;
            this.energyMultiplier = energyMultiplier;
            this.extraEnergy = extraEnergy;
        }

        public String id() { return id; }
        public Type type() { return type; }
        public double speedMultiplier() { return speedMultiplier; }
        public double energyMultiplier() { return energyMultiplier; }
        public long extraEnergy() { return extraEnergy; }
    }

    private static final Map<String, UpgradeSpec> UPGRADES = new LinkedHashMap<String, UpgradeSpec>();

    static {
        add(new UpgradeSpec("overclocker_upgrade", Type.OVERCLOCKER, 0.7, 1.6, 0));
        add(new UpgradeSpec("transformer_upgrade", Type.TRANSFORMER, 1.0, 1.0, 0));
        add(new UpgradeSpec("energy_storage_upgrade", Type.ENERGY_STORAGE, 1.0, 1.0, 10_000));
        add(new UpgradeSpec("redstone_inverter", Type.REDSTONE_INVERTER, 1.0, 1.0, 0));
        add(new UpgradeSpec("redstone_signal_inverter_upgrade", Type.REDSTONE_INVERTER, 1.0, 1.0, 0));
        add(new UpgradeSpec("ejector_upgrade", Type.EJECTOR, 1.0, 1.0, 0));
        add(new UpgradeSpec("pulling_upgrade", Type.PULLING, 1.0, 1.0, 0));
        add(new UpgradeSpec("fluid_ejector_upgrade", Type.FLUID_EJECTOR, 1.0, 1.0, 0));
        add(new UpgradeSpec("fluid_pulling_upgrade", Type.FLUID_PULLING, 1.0, 1.0, 0));
        add(new UpgradeSpec("advanced_ejector_upgrade", Type.ADVANCED_EJECTOR, 1.0, 1.0, 0));
        add(new UpgradeSpec("advanced_pulling_upgrade", Type.ADVANCED_PULLING, 1.0, 1.0, 0));
        add(new UpgradeSpec("advanced_fluid_ejector_upgrade", Type.ADVANCED_FLUID_EJECTOR, 1.0, 1.0, 0));
        add(new UpgradeSpec("advanced_fluid_pulling_upgrade", Type.ADVANCED_FLUID_PULLING, 1.0, 1.0, 0));
    }

    private UpgradeCatalog() { }

    private static void add(UpgradeSpec spec) { UPGRADES.put(spec.id(), spec); }

    public static UpgradeSpec find(String id) { return id == null ? null : UPGRADES.get(id); }
    public static List<UpgradeSpec> all() {
        return Collections.unmodifiableList(new ArrayList<UpgradeSpec>(UPGRADES.values()));
    }
}
