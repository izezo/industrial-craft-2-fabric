package com.ic2port.fabric.v1201.reactor;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v1201.ModBlocks1201;
import com.ic2port.fabric.v1201.energy.EnergyNodeProvider1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;

/** Delegates EnergyNode access from a reactor chamber face to the adjacent Nuclear Reactor. */
public final class ReactorChamberBlockEntity1201 extends BlockEntity implements EnergyNodeProvider1201 {
    private static final EnergyNode DUMMY_NODE = new EnergyNode() {
        @Override public VoltageTier tier() { return VoltageTier.HV; }
        @Override public long packetLimit() { return VoltageTier.HV.packetLimit(); }
        @Override public long offer(long requested) { return 0; }
        @Override public long accept(long offered) { return 0; }
        @Override public void refund(long amount) { }
    };

    public ReactorChamberBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.REACTOR_CHAMBER_ENTITY, pos, state);
    }

    @Override public EnergyNode energyNode() {
        ReactorBlockEntity1201 reactor = ReactorChamberBlock1201.findAdjacentReactor(world, pos);
        return reactor != null ? reactor.node() : DUMMY_NODE;
    }

    @Override public EnergyNetwork.Role energyRole() {
        ReactorBlockEntity1201 reactor = ReactorChamberBlock1201.findAdjacentReactor(world, pos);
        return reactor != null ? EnergyNetwork.Role.PRODUCER : EnergyNetwork.Role.CONSUMER;
    }
}
