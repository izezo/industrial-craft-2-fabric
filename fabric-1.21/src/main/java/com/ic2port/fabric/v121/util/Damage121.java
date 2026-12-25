package com.ic2port.fabric.v121.util;

import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

/** Cross-version Entity.damage helper (1.21.1 vs 1.21.2+ ServerWorld overload). */
public final class Damage121 {
    private Damage121() { }

    public static boolean damage(Entity target, World world, DamageSource source, float amount) {
        //? if <1.21.2 {
        return target.damage(source, amount);
        //? } else {
        /*return world instanceof ServerWorld sw && target.damage(sw, source, amount);*/
        //? }
    }
}
