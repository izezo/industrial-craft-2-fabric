package com.ic2port.fabric.v115.reactor;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v115.ModBlocks1201;
import com.ic2port.fabric.v115.energy.EnergyNodeProvider1201;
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

    public ReactorChamberBlockEntity1201() {
        super(ModBlocks1201.REACTOR_CHAMBER_ENTITY);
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

    @Override public int[] getInvAvailableSlots(Direction side) {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.getInvAvailableSlots(side) : new int[0];
    }

    @Override public boolean canInsertInvStack(int slot, ItemStack stack, Direction dir) {
        ReactorBlockEntity1201 r = delegate();
        return r != null && r.canInsertInvStack(slot, stack, dir);
    }

    @Override public boolean canExtractInvStack(int slot, ItemStack stack, Direction dir) {
        ReactorBlockEntity1201 r = delegate();
        return r != null && r.canExtractInvStack(slot, stack, dir);
    }

    @Override public int getInvSize() {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.getInvSize() : 0;
    }

    @Override public int getInvMaxStackAmount() {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.getInvMaxStackAmount() : 1;
    }

    @Override public boolean isInvEmpty() {
        ReactorBlockEntity1201 r = delegate();
        return r == null || r.isInvEmpty();
    }

    @Override public ItemStack getInvStack(int slot) {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.getInvStack(slot) : ItemStack.EMPTY;
    }

    @Override public ItemStack takeInvStack(int slot, int amount) {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.takeInvStack(slot, amount) : ItemStack.EMPTY;
    }

    @Override public ItemStack removeInvStack(int slot) {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.removeInvStack(slot) : ItemStack.EMPTY;
    }

    @Override public void setInvStack(int slot, ItemStack stack) {
        ReactorBlockEntity1201 r = delegate();
        if (r != null) r.setInvStack(slot, stack);
    }

    @Override public void markDirty() {
        super.markDirty();
        ReactorBlockEntity1201 r = delegate();
        if (r != null) r.markDirty();
    }

    @Override public boolean canPlayerUseInv(PlayerEntity player) {
        return world != null && player.world == world && world.getBlockEntity(pos) == this && delegate() != null
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    @Override public boolean isValidInvStack(int slot, ItemStack stack) {
        ReactorBlockEntity1201 r = delegate();
        return r != null && r.isValidInvStack(slot, stack);
    }

    @Override public void clear() { }
}
