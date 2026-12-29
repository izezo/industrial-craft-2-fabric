package com.ic2port.fabric.v115.reactor;

import com.ic2port.fabric.v115.ModBlocks1201;
import com.ic2port.fabric.v115.fluid.compat.FluidVariant;
import com.ic2port.fabric.v115.fluid.compat.Storage;
import com.ic2port.fabric.v115.fluid.compat.CombinedStorage;
import com.ic2port.fabric.v115.fluid.compat.FilteringStorage;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import com.ic2port.fabric.v115.util.Reg119;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

import java.util.List;
import com.ic2port.fabric.v115.recipe.TagRecipeResolver1201;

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
        return new CombinedStorage<>(com.ic2port.fabric.v115.util.Col116.listOf(in, out));
    }

    private ReactorBlockEntity1201 delegateReactor() {
        if (!hasWorld() || !(getCachedState().getBlock() instanceof ReactorPortBlock1201)
                || !"reactor_access_hatch".equals(((ReactorPortBlock1201) (getCachedState().getBlock())).portId())) {
            return null;
        } ReactorPortBlock1201 port = (ReactorPortBlock1201) (getCachedState().getBlock()); 
        return ReactorPortBlock1201.findCoreReactor(world, pos);
    }

    @Override public int[] getInvAvailableSlots(Direction side) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.getInvAvailableSlots(side) : new int[0];
    }

    @Override public boolean canInsertInvStack(int slot, ItemStack stack, Direction dir) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null && r.canInsertInvStack(slot, stack, dir);
    }

    @Override public boolean canExtractInvStack(int slot, ItemStack stack, Direction dir) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null && r.canExtractInvStack(slot, stack, dir);
    }

    @Override public int getInvSize() {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.getInvSize() : 0;
    }

    @Override public int getInvMaxStackAmount() {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.getInvMaxStackAmount() : 1;
    }

    @Override public boolean isInvEmpty() {
        ReactorBlockEntity1201 r = delegateReactor();
        return r == null || r.isInvEmpty();
    }

    @Override public ItemStack getInvStack(int slot) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.getInvStack(slot) : ItemStack.EMPTY;
    }

    @Override public ItemStack takeInvStack(int slot, int amount) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.takeInvStack(slot, amount) : ItemStack.EMPTY;
    }

    @Override public ItemStack removeInvStack(int slot) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null ? r.removeInvStack(slot) : ItemStack.EMPTY;
    }

    @Override public void setInvStack(int slot, ItemStack stack) {
        ReactorBlockEntity1201 r = delegateReactor();
        if (r != null) r.setInvStack(slot, stack);
    }

    @Override public void markDirty() {
        super.markDirty();
        ReactorBlockEntity1201 r = delegateReactor();
        if (r != null) r.markDirty();
    }

    @Override public boolean canPlayerUseInv(PlayerEntity player) {
        return world != null && player.world == world && world.getBlockEntity(pos) == this && delegateReactor() != null
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    @Override public boolean isValidInvStack(int slot, ItemStack stack) {
        ReactorBlockEntity1201 r = delegateReactor();
        return r != null && r.isValidInvStack(slot, stack);
    }

    @Override public void clear() { }
}
