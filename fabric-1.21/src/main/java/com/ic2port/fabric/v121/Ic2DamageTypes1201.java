package com.ic2port.fabric.v121;

import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

import java.util.Optional;

/** Data-driven 1.20.1 {@link DamageType} keys and helper constructors for IC2 hazards. */
public final class Ic2DamageTypes1201 {
    public static final RegistryKey<DamageType> RADIATION = key("radiation");
    public static final RegistryKey<DamageType> ELECTRICITY = key("electricity");
    public static final RegistryKey<DamageType> MINING_LASER = key("mining_laser");
    public static final RegistryKey<DamageType> ALCOHOL = key("alcohol");
    public static final RegistryKey<DamageType> SCALDING = key("scalding");

    private Ic2DamageTypes1201() { }

    private static RegistryKey<DamageType> key(String path) {
        return RegistryKey.of(RegistryKeys.DAMAGE_TYPE, Identifier.of(Ic2PortFabric1201.MOD_ID, path));
    }

    public static DamageSource source(World world, RegistryKey<DamageType> key, DamageSource fallback) {
        if (world == null) return fallback;
        //? if <1.21.2 {
        Optional<RegistryEntry.Reference<DamageType>> entry =
                world.getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).getEntry(key);
        //? } else {
        /*Optional<RegistryEntry.Reference<DamageType>> entry =
                world.getRegistryManager().getOrThrow(RegistryKeys.DAMAGE_TYPE).getOptional(key);*/
        //? }
        return entry.<DamageSource>map(DamageSource::new).orElse(fallback);
    }

    public static DamageSource source(World world, RegistryKey<DamageType> key,
            Entity attacker, DamageSource fallback) {
        if (world == null) return fallback;
        //? if <1.21.2 {
        Optional<RegistryEntry.Reference<DamageType>> entry =
                world.getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).getEntry(key);
        //? } else {
        /*Optional<RegistryEntry.Reference<DamageType>> entry =
                world.getRegistryManager().getOrThrow(RegistryKeys.DAMAGE_TYPE).getOptional(key);*/
        //? }
        return entry.<DamageSource>map(e -> new DamageSource(e, attacker)).orElse(fallback);
    }
}
