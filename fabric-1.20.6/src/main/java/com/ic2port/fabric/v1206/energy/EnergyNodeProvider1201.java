package com.ic2port.fabric.v1206.energy;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import net.minecraft.util.math.Direction;

/**
 * A block entity that participates in the EU network.
 */
public interface EnergyNodeProvider1201 {
    EnergyNode energyNode();

    EnergyNetwork.Role energyRole();

    default boolean canEmitTo(Direction side) { return true; }

    default boolean canAcceptFrom(Direction side) { return true; }

    default boolean isDirectional() { return false; }

    default int maxPacketsPerTick() { return 1; }
}
