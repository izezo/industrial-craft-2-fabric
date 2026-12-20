package com.ic2port.core.energy;

import java.util.LinkedHashMap;
import java.util.Map;

/** Rotor specifications for Wind, Water, and Steam Kinetic Generators. */
public final class RotorSpec {
    public enum Kind { WIND, WATER, STEAM }

    private final String id;
    private final Kind kind;
    private final int radius;
    private final double minWind;
    private final double maxWind;
    private final double efficiency;
    private final int maxDamage;

    public RotorSpec(String id, Kind kind, int radius, double minWind, double maxWind,
            double efficiency, int maxDamage) {
        this.id = id;
        this.kind = kind;
        this.radius = radius;
        this.minWind = minWind;
        this.maxWind = maxWind;
        this.efficiency = efficiency;
        this.maxDamage = maxDamage;
    }

    public String id() { return id; }
    public Kind kind() { return kind; }
    public int radius() { return radius; }
    public double minWind() { return minWind; }
    public double maxWind() { return maxWind; }
    public double efficiency() { return efficiency; }
    public int maxDamage() { return maxDamage; }

    private static final Map<String, RotorSpec> ROTORS = new LinkedHashMap<String, RotorSpec>();
    static {
        add(new RotorSpec("rotor_wood", Kind.WIND, 5, 10.0, 25.0, 0.25, 10_800));
        add(new RotorSpec("rotor_iron", Kind.WIND, 7, 14.0, 40.0, 0.5, 86_400));
        add(new RotorSpec("rotor_bronze", Kind.WIND, 7, 10.0, 40.0, 0.75, 86_400));
        add(new RotorSpec("rotor_steel", Kind.WIND, 9, 17.0, 60.0, 0.75, 172_800));
        add(new RotorSpec("rotor_carbon", Kind.WIND, 11, 20.0, 80.0, 1.0, 604_800));
        add(new RotorSpec("wind_kinetic_generator_rotor", Kind.WIND, 7, 12.0, 50.0, 0.8, 86_400));
        add(new RotorSpec("water_kinetic_generator_rotor", Kind.WATER, 7, 10.0, 40.0, 0.8, 86_400));
        add(new RotorSpec("steam_turbine", Kind.STEAM, 1, 0.0, 100.0, 1.0, 86_400));
    }

    private static void add(RotorSpec spec) { ROTORS.put(spec.id(), spec); }
    public static RotorSpec find(String id) { return id == null ? null : ROTORS.get(id); }
}
