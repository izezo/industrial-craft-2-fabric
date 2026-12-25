package com.ic2port.fabric.v1202.energy;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Small adapter helpers so block classes do not depend on the manager directly. */
public final class EnergyNetworkHooks1201 {
    private EnergyNetworkHooks1201() { }

    /** Marks the cached EU graph around {@code pos} stale; the next tick rebuilds it. */
    public static void invalidate(World world, BlockPos pos) {
        if (world == null || world.isClient) return;
        WorldEnergyNetworks1201.get(world).invalidate(pos);
    }
}
