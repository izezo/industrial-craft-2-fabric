package com.ic2port.fabric.v121.reactor;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.energy.EnergyNodeProvider1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** Delegates EnergyNode and SidedInventory access from a reactor chamber face to the adjacent Nuclear Reactor. */
public final class ReactorChamberBlockEntity1201 extends BlockEntity implements EnergyNodeProvider1201, SidedInventory {
    private static final EnergyNode DUMMY_NODE = new EnergyNode() {
        @Override public VoltageTier tier() { return VoltageTier.HV; }
        @Override public long packetLimit() { return 0; }
        @Override public long demand() { return 0; }
        @Override public long offer(long requested) { return 0; }
        @Override public long accept(long offered) { return 0; }
        @Override public void refund(long amount) { }
    };

    public ReactorChamberBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.REACTOR_CHAMBER_ENTITY, pos, state);
    }

    @Override public boolean canAcceptFrom(Direction side) { return false; }

    @Override public boolean canEmitTo(Direction side) { return delegate() != null; }

    @Override public EnergyNode energyNode() {
        ReactorBlockEntity1201 reactor = ReactorChamberBlock1201.findAdjacentReactor(world, pos);
        return reactor != null ? reactor.node() : DUMMY_NODE;
    }

    @Override public EnergyNetwork.Role energyRole() {
        ReactorBlockEntity1201 reactor = ReactorChamberBlock1201.findAdjacentReactor(world, pos);
        return reactor != null ? EnergyNetwork.Role.PRODUCER : EnergyNetwork.Role.CONSUMER;
    }

    private ReactorBlockEntity1201 delegate() {
        return ReactorChamberBlock1201.findAdjacentReactor(world, pos);
    }

    @Override public int[] getAvailableSlots(Direction side) {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.getAvailableSlots(side) : new int[0];
    }

    @Override public boolean canInsert(int slot, ItemStack stack, Direction dir) {
        ReactorBlockEntity1201 r = delegate();
        return r != null && r.canInsert(slot, stack, dir);
    }

    @Override public boolean canExtract(int slot, ItemStack stack, Direction dir) {
        ReactorBlockEntity1201 r = delegate();
        return r != null && r.canExtract(slot, stack, dir);
    }

    @Override public int size() {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.size() : 0;
    }

    @Override public int getMaxCountPerStack() {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.getMaxCountPerStack() : 1;
    }

    @Override public boolean isEmpty() {
        ReactorBlockEntity1201 r = delegate();
        return r == null || r.isEmpty();
    }

    @Override public ItemStack getStack(int slot) {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.getStack(slot) : ItemStack.EMPTY;
    }

    @Override public ItemStack removeStack(int slot, int amount) {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.removeStack(slot, amount) : ItemStack.EMPTY;
    }

    @Override public ItemStack removeStack(int slot) {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.removeStack(slot) : ItemStack.EMPTY;
    }

    @Override public void setStack(int slot, ItemStack stack) {
        ReactorBlockEntity1201 r = delegate();
        if (r != null) r.setStack(slot, stack);
    }

    @Override public void markDirty() {
        super.markDirty();
        ReactorBlockEntity1201 r = delegate();
        if (r != null) r.markDirty();
    }

    @Override public boolean canPlayerUse(PlayerEntity player) {
        return world != null && com.ic2port.fabric.v121.util.World121.entityWorld(player) == world && world.getBlockEntity(pos) == this && delegate() != null
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    @Override public boolean isValid(int slot, ItemStack stack) {
        ReactorBlockEntity1201 r = delegate();
        return r != null && r.isValid(slot, stack);
    }

    @Override public void clear() { }

    //? if >=1.21.5 {
    /*@Override public void onBlockReplaced(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState oldState) {
    }*/
    //? }
}
