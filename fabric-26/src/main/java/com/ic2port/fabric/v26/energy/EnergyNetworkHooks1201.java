package com.ic2port.fabric.v26.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Small adapter helpers so block classes do not depend on the manager directly. */
public final class EnergyNetworkHooks1201 {
    private EnergyNetworkHooks1201() { }

    /** Marks the cached EU graph around {@code pos} stale; the next tick rebuilds it. */
    public static void invalidate(Level world, BlockPos pos) {
        if (world == null || world.isClientSide()) return;
        WorldEnergyNetworks1201.get(world).invalidate(pos);
    }
}
