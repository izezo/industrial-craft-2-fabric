package com.ic2port.fabric.v116;

import com.ic2port.fabric.v116.util.Damage119;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.world.World;
//? if >=1.19.4 {
/*import net.minecraft.entity.damage.DamageType;
import net.minecraft.util.registry.RegistryKey;
*///?}

/** Data-driven 1.19.4+ {@code DamageType} keys or 1.18.2-1.19.2 {@link DamageSource} fallback. */
public final class Ic2DamageTypes1201 {
    //? if >=1.19.4 {
    /*public static final RegistryKey<DamageType> RADIATION = Damage119.RADIATION;
    public static final RegistryKey<DamageType> ELECTRICITY = Damage119.ELECTRICITY;
    public static final RegistryKey<DamageType> MINING_LASER = Damage119.MINING_LASER;
    public static final RegistryKey<DamageType> ALCOHOL = Damage119.ALCOHOL;
    public static final RegistryKey<DamageType> SCALDING = Damage119.SCALDING;

    private Ic2DamageTypes1201() { }

    public static DamageSource source(World world, RegistryKey<DamageType> key, DamageSource fallback) {
        return Damage119.source(world, key, fallback);
    }

    public static DamageSource source(World world, RegistryKey<DamageType> key,
            Entity attacker, DamageSource fallback) {
        return Damage119.source(world, key, attacker, fallback);
    }
    *///?} else {
    public static final String RADIATION = Damage119.RADIATION;
    public static final String ELECTRICITY = Damage119.ELECTRICITY;
    public static final String MINING_LASER = Damage119.MINING_LASER;
    public static final String ALCOHOL = Damage119.ALCOHOL;
    public static final String SCALDING = Damage119.SCALDING;

    private Ic2DamageTypes1201() { }

    public static DamageSource source(World world, String key, DamageSource fallback) {
        return Damage119.source(world, key, fallback);
    }

    public static DamageSource source(World world, String key,
            Entity attacker, DamageSource fallback) {
        return Damage119.source(world, key, attacker, fallback);
    }
    //?}
}
