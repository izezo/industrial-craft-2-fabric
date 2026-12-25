package com.ic2port.fabric.v26;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Data-driven 1.20.1 {@link DamageType} keys and helper constructors for IC2 hazards. */
public final class Ic2DamageTypes1201 {
    public static final ResourceKey<DamageType> RADIATION = key("radiation");
    public static final ResourceKey<DamageType> ELECTRICITY = key("electricity");
    public static final ResourceKey<DamageType> MINING_LASER = key("mining_laser");
    public static final ResourceKey<DamageType> ALCOHOL = key("alcohol");
    public static final ResourceKey<DamageType> SCALDING = key("scalding");

    private Ic2DamageTypes1201() { }

    private static ResourceKey<DamageType> key(String path) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, path));
    }

    public static DamageSource source(Level world, ResourceKey<DamageType> key, DamageSource fallback) {
        if (world == null) return fallback;
        Optional<Holder.Reference<DamageType>> entry =
                world.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).get(key);
        return entry.<DamageSource>map(DamageSource::new).orElse(fallback);
    }

    public static DamageSource source(Level world, ResourceKey<DamageType> key,
            Entity attacker, DamageSource fallback) {
        if (world == null) return fallback;
        Optional<Holder.Reference<DamageType>> entry =
                world.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).get(key);
        return entry.<DamageSource>map(e -> new DamageSource(e, attacker)).orElse(fallback);
    }
}
