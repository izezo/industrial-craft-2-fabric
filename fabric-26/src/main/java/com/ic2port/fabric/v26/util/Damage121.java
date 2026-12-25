package com.ic2port.fabric.v26.util;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** Cross-version Entity.damage helper (1.21.1 vs 1.21.2+ ServerWorld overload). */
public final class Damage121 {
    private Damage121() { }

    public static boolean damage(Entity target, Level world, DamageSource source, float amount) {
        return world instanceof ServerLevel sw && target.hurtServer(sw, source, amount);
    }
}
