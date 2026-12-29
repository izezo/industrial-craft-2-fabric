package com.ic2port.fabric.v26.reactor;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.energy.EnergyNodeProvider1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Delegates EnergyNode and SidedInventory access from a reactor chamber face to the adjacent Nuclear Reactor. */
public final class ReactorChamberBlockEntity1201 extends BlockEntity implements EnergyNodeProvider1201, WorldlyContainer {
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
        ReactorBlockEntity1201 reactor = ReactorChamberBlock1201.findAdjacentReactor(level, worldPosition);
        return reactor != null ? reactor.node() : DUMMY_NODE;
    }

    @Override public EnergyNetwork.Role energyRole() {
        ReactorBlockEntity1201 reactor = ReactorChamberBlock1201.findAdjacentReactor(level, worldPosition);
        return reactor != null ? EnergyNetwork.Role.PRODUCER : EnergyNetwork.Role.CONSUMER;
    }

    private ReactorBlockEntity1201 delegate() {
        return ReactorChamberBlock1201.findAdjacentReactor(level, worldPosition);
    }

    @Override public int[] getSlotsForFace(Direction side) {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.getSlotsForFace(side) : new int[0];
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
        ReactorBlockEntity1201 r = delegate();
        return r != null && r.canPlaceItemThroughFace(slot, stack, dir);
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        ReactorBlockEntity1201 r = delegate();
        return r != null && r.canTakeItemThroughFace(slot, stack, dir);
    }

    @Override public int getContainerSize() {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.getContainerSize() : 0;
    }

    @Override public int getMaxStackSize() {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.getMaxStackSize() : 1;
    }

    @Override public boolean isEmpty() {
        ReactorBlockEntity1201 r = delegate();
        return r == null || r.isEmpty();
    }

    @Override public ItemStack getItem(int slot) {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.getItem(slot) : ItemStack.EMPTY;
    }

    @Override public ItemStack removeItem(int slot, int amount) {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.removeItem(slot, amount) : ItemStack.EMPTY;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) {
        ReactorBlockEntity1201 r = delegate();
        return r != null ? r.removeItemNoUpdate(slot) : ItemStack.EMPTY;
    }

    @Override public void setItem(int slot, ItemStack stack) {
        ReactorBlockEntity1201 r = delegate();
        if (r != null) r.setItem(slot, stack);
    }

    @Override public void setChanged() {
        super.setChanged();
        ReactorBlockEntity1201 r = delegate();
        if (r != null) r.setChanged();
    }

    @Override public boolean stillValid(Player player) {
        return level != null && player.level() == level && level.getBlockEntity(worldPosition) == this && delegate() != null
                && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        ReactorBlockEntity1201 r = delegate();
        return r != null && r.canPlaceItem(slot, stack);
    }

    @Override public void clearContent() { }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        // Proxy container: do not drop adjacent core reactor contents when breaking a chamber.
    }
}
