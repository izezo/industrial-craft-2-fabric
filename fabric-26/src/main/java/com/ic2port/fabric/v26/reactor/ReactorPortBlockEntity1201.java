package com.ic2port.fabric.v26.reactor;

import com.ic2port.fabric.v26.ModBlocks1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;
import com.ic2port.fabric.v26.recipe.TagRecipeResolver1201;

/** Exposes fluid transfer on reactor_fluid_port (inserts coolant, extracts hot_coolant) and SidedInventory on reactor_access_hatch. */
public final class ReactorPortBlockEntity1201 extends BlockEntity implements WorldlyContainer {
    public ReactorPortBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.REACTOR_PORT_ENTITY, pos, state);
    }

    public Storage<FluidVariant> fluidStorage() {
        if (!(getBlockState().getBlock() instanceof ReactorPortBlock1201 port)
                || !"reactor_fluid_port".equals(port.portId())) {
            return Storage.empty();
        }
        ReactorBlockEntity1201 reactor = ReactorPortBlock1201.findCoreReactor(level, worldPosition);
        if (reactor == null || (!reactor.isFluidReactor()
                && !ReactorBlockEntity1201.isFluidReactorComplete(level, reactor.getBlockPos()))) {
            return Storage.empty();
        }
        Storage<FluidVariant> in = new FilteringStorage<>(reactor.coolantTank()) {
            @Override protected boolean canInsert(FluidVariant resource) {
                return TagRecipeResolver1201.isFluid(
                        resource, TagRecipeResolver1201.FLUID_COOLANT);
            }
            @Override protected boolean canExtract(FluidVariant resource) { return false; }
        };
        Storage<FluidVariant> out = FilteringStorage.extractOnlyOf(reactor.hotCoolantTank());
        return new CombinedStorage<>(List.of(in, out));
    }

    private ReactorBlockEntity1201 delegateReactor() {
        if (!(getBlockState().getBlock() instanceof ReactorPortBlock1201 port)
                || !"reactor_access_hatch".equals(port.portId())) {
            return null;
        }
        return ReactorPortBlock1201.findCoreReactor(level, worldPosition);
    }

    @Override public int[] getSlotsForFace(Direction side) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.getSlotsForFace(side) : new int[0];
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction dir) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null && r.canPlaceItemThroughFace(slot, stack, dir);
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction dir) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null && r.canTakeItemThroughFace(slot, stack, dir);
    }

    @Override public int getContainerSize() {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.getContainerSize() : 0;
    }

    @Override public int getMaxStackSize() {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.getMaxStackSize() : 1;
    }

    @Override public boolean isEmpty() {
        ReactorBlockEntity1201 r = delegateReactor();
        return r == null || r.isEmpty();
    }

    @Override public ItemStack getItem(int slot) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.getItem(slot) : ItemStack.EMPTY;
    }

    @Override public ItemStack removeItem(int slot, int amount) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.removeItem(slot, amount) : ItemStack.EMPTY;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.removeItemNoUpdate(slot) : ItemStack.EMPTY;
    }

    @Override public void setItem(int slot, ItemStack stack) {
        ReactorBlockEntity1201 r = delegateReactor();
        if (r != null) r.setItem(slot, stack);
    }

    @Override public void setChanged() {
        super.setChanged();
        ReactorBlockEntity1201 r = delegateReactor();
        if (r != null) r.setChanged();
    }

    @Override public boolean stillValid(Player player) {
        return level != null && player.level() == level && level.getBlockEntity(worldPosition) == this && delegateReactor() != null
                && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null && r.canPlaceItem(slot, stack);
    }

    @Override public void clearContent() { }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        // Proxy container: do not drop core reactor contents when breaking a port/hatch.
    }
}
