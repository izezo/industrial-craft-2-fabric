package com.ic2port.fabric.v115.util;

import com.ic2port.fabric.v115.Ic2PortFabric1201;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.EntityDamageSource;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;

/** MC 1.16.5 damage sources and predicates. */
public final class Damage119 {
    public static final String RADIATION = "ic2port.radiation";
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
        switch (key) {
    case RADIATION:
return RADIATION_SRC;
    case ELECTRICITY:
return ELECTRICITY_SRC;
    case MINING_LASER:
return MINING_LASER_SRC;
    case ALCOHOL:
return ALCOHOL_SRC;
    case SCALDING:
return SCALDING_SRC;
    default:
return fallback;
}
    }

    public static DamageSource source(World world, String key, Entity attacker, DamageSource fallback) {
        if (attacker == null) return source(world, key, fallback);
        switch (key) {
            case RADIATION:
                return new Ic2EntityDamage(RADIATION, attacker, true, true, false);
            case ELECTRICITY:
                return new Ic2EntityDamage(ELECTRICITY, attacker, false, false, false);
            case MINING_LASER:
                return new Ic2EntityDamage(MINING_LASER, attacker, false, false, false);
            case ALCOHOL:
                return new Ic2EntityDamage(ALCOHOL, attacker, true, true, false);
            case SCALDING:
                return new Ic2EntityDamage(SCALDING, attacker, false, false, true);
            default:
                return fallback;
        }
    }

    public static boolean isBypassArmor(DamageSource s) { return s.bypassesArmor(); }
    public static boolean isBypassInvuln(DamageSource s) { return s.isOutOfWorld(); }
    public static boolean isBypassCooldown(DamageSource s) { return s.isOutOfWorld(); }
    public static boolean isFall(DamageSource s) { return s == DamageSource.FALL; }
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
        if (attacker instanceof net.minecraft.entity.LivingEntity) {
            net.minecraft.entity.LivingEntity le = (net.minecraft.entity.LivingEntity) attacker;
            if (source != null) {
                return new net.minecraft.entity.damage.ProjectileDamageSource("explosion.player", source, le)
                        .setScaledWithDifficulty().setExplosive();
            }
            return DamageSource.explosion(le);
        }
        if (source == null) { return DamageSource.explosion((net.minecraft.entity.LivingEntity) null); }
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
    }
}
