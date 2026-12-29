package com.ic2port.fabric.v116.reactor;

import com.ic2port.fabric.v116.ModBlocks1201;
import com.ic2port.fabric.v116.fluid.compat.FluidVariant;
import com.ic2port.fabric.v116.fluid.compat.Storage;
import com.ic2port.fabric.v116.fluid.compat.CombinedStorage;
import com.ic2port.fabric.v116.fluid.compat.FilteringStorage;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import com.ic2port.fabric.v116.util.Reg119;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import com.ic2port.fabric.v116.recipe.TagRecipeResolver1201;

/** Exposes fluid transfer on reactor_fluid_port (inserts coolant, extracts hot_coolant) and SidedInventory on reactor_access_hatch. */
public final class ReactorPortBlockEntity1201 extends BlockEntity implements SidedInventory {
    public ReactorPortBlockEntity1201() {
        super(ModBlocks1201.REACTOR_PORT_ENTITY);
    }

    public Storage<FluidVariant> fluidStorage() {
        if (!hasWorld() || !(getCachedState().getBlock() instanceof ReactorPortBlock1201)
                || !"reactor_fluid_port".equals(((ReactorPortBlock1201) (getCachedState().getBlock())).portId())) {
            return Storage.empty();
        } ReactorPortBlock1201 port = (ReactorPortBlock1201) (getCachedState().getBlock()); 
        ReactorBlockEntity1201 reactor = ReactorPortBlock1201.findCoreReactor(world, pos);
        if (reactor == null || (!reactor.isFluidReactor()
                && !ReactorBlockEntity1201.isFluidReactorComplete(world, reactor.getPos()))) {
            return Storage.empty();
        }
        Storage<FluidVariant> in = new FilteringStorage<FluidVariant>(reactor.coolantTank()) {
            @Override protected boolean canInsert(FluidVariant resource) {
                return TagRecipeResolver1201.isFluid(
                        resource, TagRecipeResolver1201.FLUID_COOLANT);
            }
            @Override protected boolean canExtract(FluidVariant resource) { return false; }
        };
        Storage<FluidVariant> out = FilteringStorage.extractOnlyOf(reactor.hotCoolantTank());
        return new CombinedStorage<>(com.ic2port.fabric.v116.util.Col116.listOf(in, out));
    }

    private ReactorBlockEntity1201 delegateReactor() {
        if (!hasWorld() || !(getCachedState().getBlock() instanceof ReactorPortBlock1201)
                || !"reactor_access_hatch".equals(((ReactorPortBlock1201) (getCachedState().getBlock())).portId())) {
            return null;
        } ReactorPortBlock1201 port = (ReactorPortBlock1201) (getCachedState().getBlock()); 
        return ReactorPortBlock1201.findCoreReactor(world, pos);
    }

    @Override public int[] getAvailableSlots(Direction side) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.getAvailableSlots(side) : new int[0];
    }

    @Override public boolean canInsert(int slot, ItemStack stack, Direction dir) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null && r.canInsert(slot, stack, dir);
    }

    @Override public boolean canExtract(int slot, ItemStack stack, Direction dir) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null && r.canExtract(slot, stack, dir);
    }

    @Override public int size() {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.size() : 0;
    }

    @Override public int getMaxCountPerStack() {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.getMaxCountPerStack() : 1;
    }

    @Override public boolean isEmpty() {
        ReactorBlockEntity1201 r = delegateReactor();
        return r == null || r.isEmpty();
    }

    @Override public ItemStack getStack(int slot) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.getStack(slot) : ItemStack.EMPTY;
    }

    @Override public ItemStack removeStack(int slot, int amount) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.removeStack(slot, amount) : ItemStack.EMPTY;
    }

    @Override public ItemStack removeStack(int slot) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.removeStack(slot) : ItemStack.EMPTY;
    }

    @Override public void setStack(int slot, ItemStack stack) {
        ReactorBlockEntity1201 r = delegateReactor();
        if (r != null) r.setStack(slot, stack);
    }

    @Override public void markDirty() {
        super.markDirty();
        ReactorBlockEntity1201 r = delegateReactor();
        if (r != null) r.markDirty();
    }

    @Override public boolean canPlayerUse(PlayerEntity player) {
        return world != null && player.world == world && world.getBlockEntity(pos) == this && delegateReactor() != null
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    @Override public boolean isValid(int slot, ItemStack stack) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null && r.isValid(slot, stack);
    }

    @Override public void clear() { }
}
