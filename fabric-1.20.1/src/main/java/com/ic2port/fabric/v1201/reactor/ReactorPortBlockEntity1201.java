package com.ic2port.fabric.v1201.reactor;

import com.ic2port.fabric.v1201.ModBlocks1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;

import java.util.List;
import com.ic2port.fabric.v1201.recipe.TagRecipeResolver1201;

/** Exposes fluid transfer on reactor_fluid_port (inserts coolant, extracts hot_coolant). */
public final class ReactorPortBlockEntity1201 extends BlockEntity {
    public ReactorPortBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.REACTOR_PORT_ENTITY, pos, state);
    }

    public Storage<FluidVariant> fluidStorage() {
        if (!(getCachedState().getBlock() instanceof ReactorPortBlock1201 port)
                || !"reactor_fluid_port".equals(port.portId())) {
            return Storage.empty();
        }
        ReactorBlockEntity1201 reactor = ReactorPortBlock1201.findCoreReactor(world, pos);
        if (reactor == null || (!reactor.isFluidReactor()
                && !ReactorBlockEntity1201.isFluidReactorComplete(world, reactor.getPos()))) {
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
}
