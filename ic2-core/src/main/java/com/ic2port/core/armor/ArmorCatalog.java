package com.ic2port.core.armor;

import com.ic2port.core.energy.VoltageTier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Armor specifications for the expanded catalog. Protection values and energy
 * costs are local baselines.
 */
public final class ArmorCatalog {
    public enum ArmorType { HELMET, CHESTPLATE, LEGGINGS, BOOTS }

    public enum Effect {
        NIGHT_VISION,
        WATER_BREATHING,
        POISON_IMMUNITY,
        RADIATION_IMMUNITY,
        FIRE_IMMUNITY,
        FLIGHT,
        FUEL_FLIGHT,
        SPEED,
        JUMP_BOOST,
        FOOD_REGEN,
        FALL_DAMAGE_NEGATION,
        PACK_CHARGE,
        SOLAR_CHARGE,
        STATIC_CHARGE,
        CF_SUPPLY
    }

    public static final class ArmorSpec {
        private final String id;
        private final ArmorType type;
        private final int baseProtection;
        private final int baseToughness;
        private final long energyCapacity;
        private final long energyPerHit;
        private final VoltageTier tier;
        private final EnumSet<Effect> effects;

        public ArmorSpec(String id, ArmorType type, int baseProtection, int baseToughness,
                         long energyCapacity, long energyPerHit, VoltageTier tier, Effect... effects) {
            if (id == null || id.length() == 0) throw new IllegalArgumentException("id must not be empty");
            if (type == null || tier == null) throw new NullPointerException("type and tier are required");
            if (baseProtection < 0 || baseToughness < 0) {
                throw new IllegalArgumentException("protection values must not be negative");
            }
            if (energyCapacity < 0 || energyPerHit < 0) {
                throw new IllegalArgumentException("energy values must not be negative");
            }
            this.id = id;
            this.type = type;
            this.baseProtection = baseProtection;
            this.baseToughness = baseToughness;
            this.energyCapacity = energyCapacity;
            this.energyPerHit = energyPerHit;
            this.tier = tier;
            this.effects = effects.length == 0 ? EnumSet.noneOf(Effect.class) : EnumSet.of(effects[0], effects);
        }

        public String id() { return id; }
        public ArmorType type() { return type; }
        public int baseProtection() { return baseProtection; }
        public int baseToughness() { return baseToughness; }
        public long energyCapacity() { return energyCapacity; }
        public long energyPerHit() { return energyPerHit; }
        public VoltageTier tier() { return tier; }
        public EnumSet<Effect> effects() { return EnumSet.copyOf(effects); }

        public boolean hasEffect(Effect effect) { return effects.contains(effect); }
        public boolean isElectric() { return energyCapacity > 0; }
    }

    private static final Map<String, ArmorSpec> ARMOR = new LinkedHashMap<String, ArmorSpec>();

    static {
        // Bronze Armor (no charge, iron-tier 2/5/6/2 = 15)
        add(new ArmorSpec("bronze_helmet", ArmorType.HELMET, 2, 0, 0, 0, VoltageTier.LV));
        add(new ArmorSpec("bronze_chestplate", ArmorType.CHESTPLATE, 6, 0, 0, 0, VoltageTier.LV));
        add(new ArmorSpec("bronze_leggings", ArmorType.LEGGINGS, 5, 0, 0, 0, VoltageTier.LV));
        add(new ArmorSpec("bronze_boots", ArmorType.BOOTS, 2, 0, 0, 0, VoltageTier.LV));

        // Composite Vest & Alloy Chestplate (basic ballistic protection, no charge)
        add(new ArmorSpec("composite_vest", ArmorType.CHESTPLATE, 9, 2, 0, 0, VoltageTier.LV));
        add(new ArmorSpec("alloy_chestplate", ArmorType.CHESTPLATE, 9, 2, 0, 0, VoltageTier.LV));

        // Hazmat Suit (non-electric chemical/radiation protection; full set required for poison immunity)
        add(new ArmorSpec("hazmat_helmet", ArmorType.HELMET, 2, 0, 0, 0, VoltageTier.LV,
                Effect.RADIATION_IMMUNITY, Effect.FIRE_IMMUNITY));
        add(new ArmorSpec("scuba_helmet", ArmorType.HELMET, 2, 0, 0, 0, VoltageTier.LV,
                Effect.WATER_BREATHING, Effect.RADIATION_IMMUNITY));
        add(new ArmorSpec("hazmat_chestplate", ArmorType.CHESTPLATE, 4, 0, 0, 0, VoltageTier.LV,
                Effect.RADIATION_IMMUNITY, Effect.FIRE_IMMUNITY));
        add(new ArmorSpec("hazmat_leggings", ArmorType.LEGGINGS, 3, 0, 0, 0, VoltageTier.LV,
                Effect.RADIATION_IMMUNITY, Effect.FIRE_IMMUNITY));
        add(new ArmorSpec("hazmat_boots", ArmorType.BOOTS, 2, 0, 0, 0, VoltageTier.LV,
                Effect.RADIATION_IMMUNITY, Effect.FALL_DAMAGE_NEGATION));
        add(new ArmorSpec("rubber_boots", ArmorType.BOOTS, 0, 0, 0, 0, VoltageTier.LV,
                Effect.FALL_DAMAGE_NEGATION));

        // Nano Suit (1,000,000 EU HV, 90% absorption; actual protection applied dynamically when charged)
        add(new ArmorSpec("nano_helmet", ArmorType.HELMET, 3, 2, 1_000_000, 5_000, VoltageTier.HV,
                Effect.NIGHT_VISION));
        add(new ArmorSpec("nano_chestplate", ArmorType.CHESTPLATE, 8, 2, 1_000_000, 5_000, VoltageTier.HV));
        add(new ArmorSpec("nano_leggings", ArmorType.LEGGINGS, 6, 2, 1_000_000, 5_000, VoltageTier.HV));
        add(new ArmorSpec("nano_boots", ArmorType.BOOTS, 3, 2, 1_000_000, 5_000, VoltageTier.HV,
                Effect.FALL_DAMAGE_NEGATION));

        // Quantum Suit (10,000,000 EU EV, 100% absorption; actual protection applied dynamically when charged)
        add(new ArmorSpec("quantum_helmet", ArmorType.HELMET, 3, 3, 10_000_000, 5_000, VoltageTier.EV,
                Effect.NIGHT_VISION, Effect.WATER_BREATHING, Effect.FOOD_REGEN,
                Effect.POISON_IMMUNITY, Effect.RADIATION_IMMUNITY));
        add(new ArmorSpec("quantum_chestplate", ArmorType.CHESTPLATE, 8, 3, 10_000_000, 5_000, VoltageTier.EV,
                Effect.FLIGHT, Effect.FIRE_IMMUNITY));
        add(new ArmorSpec("quantum_leggings", ArmorType.LEGGINGS, 6, 3, 10_000_000, 5_000, VoltageTier.EV,
                Effect.SPEED));
        add(new ArmorSpec("quantum_boots", ArmorType.BOOTS, 3, 3, 10_000_000, 5_000, VoltageTier.EV,
                Effect.JUMP_BOOST, Effect.FALL_DAMAGE_NEGATION));

        // Packs and specialized wearable gear
        add(new ArmorSpec("batpack", ArmorType.CHESTPLATE, 0, 0, 60_000, 0, VoltageTier.LV,
                Effect.PACK_CHARGE));
        add(new ArmorSpec("advanced_batpack", ArmorType.CHESTPLATE, 0, 0, 600_000, 0, VoltageTier.MV,
                Effect.PACK_CHARGE));
        add(new ArmorSpec("batpack_advanced", ArmorType.CHESTPLATE, 0, 0, 600_000, 0, VoltageTier.MV,
                Effect.PACK_CHARGE));
        add(new ArmorSpec("lappack", ArmorType.CHESTPLATE, 0, 0, 20_000_000, 0, VoltageTier.EV,
                Effect.PACK_CHARGE));
        add(new ArmorSpec("lappack_advanced", ArmorType.CHESTPLATE, 0, 0, 20_000_000, 0, VoltageTier.EV,
                Effect.PACK_CHARGE));
        add(new ArmorSpec("energy_pack", ArmorType.CHESTPLATE, 0, 0, 2_000_000, 0, VoltageTier.HV,
                Effect.PACK_CHARGE));
        add(new ArmorSpec("jetpack", ArmorType.CHESTPLATE, 0, 0, 0, 0, VoltageTier.LV,
                Effect.FUEL_FLIGHT));
        add(new ArmorSpec("electric_jetpack", ArmorType.CHESTPLATE, 0, 0, 30_000, 0, VoltageTier.LV,
                Effect.FLIGHT));
        add(new ArmorSpec("advanced_electric_jetpack", ArmorType.CHESTPLATE, 0, 0, 60_000, 0, VoltageTier.MV,
                Effect.FLIGHT, Effect.PACK_CHARGE));
        add(new ArmorSpec("jetpack_electric_advanced", ArmorType.CHESTPLATE, 0, 0, 60_000, 0, VoltageTier.MV,
                Effect.FLIGHT, Effect.PACK_CHARGE));
        add(new ArmorSpec("cf_pack", ArmorType.CHESTPLATE, 0, 0, 0, 0, VoltageTier.LV,
                Effect.CF_SUPPLY));
        add(new ArmorSpec("solar_helmet", ArmorType.HELMET, 0, 0, 0, 0, VoltageTier.LV,
                Effect.SOLAR_CHARGE));
        add(new ArmorSpec("static_boots", ArmorType.BOOTS, 0, 0, 0, 0, VoltageTier.LV,
                Effect.STATIC_CHARGE));
        add(new ArmorSpec("nightvision_goggles", ArmorType.HELMET, 0, 0, 200_000, 0, VoltageTier.LV,
                Effect.NIGHT_VISION));
    }

    private ArmorCatalog() { }

    private static void add(ArmorSpec spec) { ARMOR.put(spec.id(), spec); }

    public static ArmorSpec find(String id) { return id == null ? null : ARMOR.get(id); }
    public static List<ArmorSpec> all() {
        return Collections.unmodifiableList(new ArrayList<ArmorSpec>(ARMOR.values()));
    }
}
