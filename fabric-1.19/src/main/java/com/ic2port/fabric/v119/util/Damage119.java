package com.ic2port.fabric.v119.util;

import com.ic2port.fabric.v119.Ic2PortFabric1201;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
//? if >=1.19.4 {
import java.util.Optional;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.DamageTypeTags;
//?} else {
/*import net.minecraft.entity.damage.EntityDamageSource;*/
//?}

/** Unified damage sources and predicates across 1.19.4 (DamageType) and 1.18.2-1.19.2 (DamageSource). */
public final class Damage119 {
    //? if >=1.19.4 {
    public static final RegistryKey<DamageType> RADIATION = key("radiation");
    public static final RegistryKey<DamageType> ELECTRICITY = key("electricity");
    public static final RegistryKey<DamageType> MINING_LASER = key("mining_laser");
    public static final RegistryKey<DamageType> ALCOHOL = key("alcohol");
    public static final RegistryKey<DamageType> SCALDING = key("scalding");

    private Damage119() { }

    private static RegistryKey<DamageType> key(String path) {
        return RegistryKey.of(RegistryKeys.DAMAGE_TYPE, new Identifier(Ic2PortFabric1201.MOD_ID, path));
    }

    public static DamageSource source(World world, RegistryKey<DamageType> key, DamageSource fallback) {
        if (world == null) return fallback;
        Optional<RegistryEntry.Reference<DamageType>> entry =
                world.getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).getEntry(key);
        return entry.<DamageSource>map(DamageSource::new).orElse(fallback);
    }

    public static DamageSource source(World world, RegistryKey<DamageType> key,
            Entity attacker, DamageSource fallback) {
        if (world == null) return fallback;
        Optional<RegistryEntry.Reference<DamageType>> entry =
                world.getRegistryManager().get(RegistryKeys.DAMAGE_TYPE).getEntry(key);
        return entry.<DamageSource>map(e -> new DamageSource(e, attacker)).orElse(fallback);
    }

    public static boolean isBypassArmor(DamageSource s) { return s.isIn(DamageTypeTags.BYPASSES_ARMOR); }
    public static boolean isBypassInvuln(DamageSource s) { return s.isIn(DamageTypeTags.BYPASSES_INVULNERABILITY); }
    public static boolean isBypassCooldown(DamageSource s) { return s.isIn(DamageTypeTags.BYPASSES_COOLDOWN); }
    public static boolean isFall(DamageSource s) { return s.isIn(DamageTypeTags.IS_FALL); }
    public static boolean isFire(DamageSource s) { return s.isIn(DamageTypeTags.IS_FIRE); }
    public static boolean isLava(DamageSource s) { return s.isOf(DamageTypes.LAVA); }
    public static boolean isOnFire(DamageSource s) { return s.isOf(DamageTypes.ON_FIRE); }
    public static boolean isInFire(DamageSource s) { return s.isOf(DamageTypes.IN_FIRE); }
    public static boolean isInWall(DamageSource s) { return s.isOf(DamageTypes.IN_WALL); }
    public static boolean isStarve(DamageSource s) { return s.isOf(DamageTypes.STARVE); }
    public static boolean isDrown(DamageSource s) { return s.isOf(DamageTypes.DROWN); }
    public static boolean isFlyIntoWall(DamageSource s) { return s.isOf(DamageTypes.FLY_INTO_WALL); }
    public static boolean isExactFall(DamageSource s) { return s.isOf(DamageTypes.FALL); }

    public static DamageSource fall(World w) { return w.getDamageSources().fall(); }
    public static DamageSource inFire(World w) { return w.getDamageSources().inFire(); }
    public static DamageSource lava(World w) { return w.getDamageSources().lava(); }
    public static DamageSource cactus(World w) { return w.getDamageSources().cactus(); }
    public static DamageSource magic(World w) { return w.getDamageSources().magic(); }
    public static DamageSource drown(World w) { return w.getDamageSources().drown(); }
    public static DamageSource inWall(World w) { return w.getDamageSources().inWall(); }
    public static DamageSource lightningBolt(World w) { return w.getDamageSources().lightningBolt(); }
    public static DamageSource mobAttack(World w, net.minecraft.entity.LivingEntity e) { return w.getDamageSources().mobAttack(e); }
    public static DamageSource playerAttack(World w, net.minecraft.entity.player.PlayerEntity p) { return w.getDamageSources().playerAttack(p); }
    public static DamageSource explosion(World w, Entity source, Entity attacker) {
        return w.getDamageSources().explosion(source, attacker);
    }
    //?} else {
    /*public static final String RADIATION = "ic2port.radiation";
    public static final String ELECTRICITY = "ic2port.electricity";
    public static final String MINING_LASER = "ic2port.mining_laser";
    public static final String ALCOHOL = "ic2port.alcohol";
    public static final String SCALDING = "ic2port.scalding";

    private static final DamageSource RADIATION_SRC = new Ic2SimpleDamage(RADIATION, true, true, false);
    private static final DamageSource ELECTRICITY_SRC = new Ic2SimpleDamage(ELECTRICITY, false, false, false);
    private static final DamageSource MINING_LASER_SRC = new Ic2SimpleDamage(MINING_LASER, false, false, false);
    private static final DamageSource ALCOHOL_SRC = new Ic2SimpleDamage(ALCOHOL, true, true, false);
    private static final DamageSource SCALDING_SRC = new Ic2SimpleDamage(SCALDING, false, false, true);

    private Damage119() { }

    public static DamageSource source(World world, String key, DamageSource fallback) {
        return switch (key) {
            case RADIATION -> RADIATION_SRC;
            case ELECTRICITY -> ELECTRICITY_SRC;
            case MINING_LASER -> MINING_LASER_SRC;
            case ALCOHOL -> ALCOHOL_SRC;
            case SCALDING -> SCALDING_SRC;
            default -> fallback;
        };
    }

    public static DamageSource source(World world, String key, Entity attacker, DamageSource fallback) {
        if (attacker == null) return source(world, key, fallback);
        return switch (key) {
            case RADIATION -> new Ic2EntityDamage(RADIATION, attacker, true, true, false);
            case ELECTRICITY -> new Ic2EntityDamage(ELECTRICITY, attacker, false, false, false);
            case MINING_LASER -> new Ic2EntityDamage(MINING_LASER, attacker, false, false, false);
            case ALCOHOL -> new Ic2EntityDamage(ALCOHOL, attacker, true, true, false);
            case SCALDING -> new Ic2EntityDamage(SCALDING, attacker, false, false, true);
            default -> fallback;
        };
    }

    public static boolean isBypassArmor(DamageSource s) { return s.bypassesArmor(); }
    public static boolean isBypassInvuln(DamageSource s) { return s.isOutOfWorld(); }
    public static boolean isBypassCooldown(DamageSource s) { return s.isOutOfWorld(); }
    public static boolean isFall(DamageSource s) { return s.isFallingBlock() ? false : s == DamageSource.FALL; }
    public static boolean isFire(DamageSource s) { return s.isFire(); }
    public static boolean isLava(DamageSource s) { return s == DamageSource.LAVA; }
    public static boolean isOnFire(DamageSource s) { return s == DamageSource.ON_FIRE; }
    public static boolean isInFire(DamageSource s) { return s == DamageSource.IN_FIRE; }
    public static boolean isInWall(DamageSource s) { return s == DamageSource.IN_WALL; }
    public static boolean isStarve(DamageSource s) { return s == DamageSource.STARVE; }
    public static boolean isDrown(DamageSource s) { return s == DamageSource.DROWN; }
    public static boolean isFlyIntoWall(DamageSource s) { return s == DamageSource.FLY_INTO_WALL; }
    public static boolean isExactFall(DamageSource s) { return s == DamageSource.FALL; }

    public static DamageSource fall(World w) { return DamageSource.FALL; }
    public static DamageSource inFire(World w) { return DamageSource.IN_FIRE; }
    public static DamageSource lava(World w) { return DamageSource.LAVA; }
    public static DamageSource cactus(World w) { return DamageSource.CACTUS; }
    public static DamageSource magic(World w) { return DamageSource.MAGIC; }
    public static DamageSource drown(World w) { return DamageSource.DROWN; }
    public static DamageSource inWall(World w) { return DamageSource.IN_WALL; }
    public static DamageSource lightningBolt(World w) { return DamageSource.LIGHTNING_BOLT; }
    public static DamageSource mobAttack(World w, net.minecraft.entity.LivingEntity e) { return DamageSource.mob(e); }
    public static DamageSource playerAttack(World w, net.minecraft.entity.player.PlayerEntity p) { return DamageSource.player(p); }
    public static DamageSource explosion(World w, Entity source, Entity attacker) {
        if (attacker instanceof net.minecraft.entity.LivingEntity le) {
            if (source != null) {
                return new net.minecraft.entity.damage.ProjectileDamageSource("explosion.player", source, le)
                        .setScaledWithDifficulty().setExplosive();
            }
            return DamageSource.explosion(le);
        }
        if (source == null) return DamageSource.explosion((net.minecraft.entity.LivingEntity) null);
        return new net.minecraft.entity.damage.EntityDamageSource("explosion", source).setScaledWithDifficulty().setExplosive();
    }

    private static final class Ic2SimpleDamage extends DamageSource {
        Ic2SimpleDamage(String name, boolean bypassArmor, boolean unblockable, boolean fire) {
            super(name);
            if (bypassArmor) setBypassesArmor();
            if (unblockable) setUnblockable();
            if (fire) setFire();
        }
    }

    private static final class Ic2EntityDamage extends EntityDamageSource {
        Ic2EntityDamage(String name, Entity source, boolean bypassArmor, boolean unblockable, boolean fire) {
            super(name, source);
            if (bypassArmor) setBypassesArmor();
            if (unblockable) setUnblockable();
            if (fire) setFire();
        }
    }*/
    //?}
}
