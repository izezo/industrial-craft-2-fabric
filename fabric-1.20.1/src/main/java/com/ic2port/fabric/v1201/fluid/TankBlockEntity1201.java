package com.ic2port.fabric.v1201.fluid;

import com.ic2port.fabric.v1201.ModBlocks1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;

/** Persistent tank exposed through Fabric's transactional fluid storage API. */
public final class TankBlockEntity1201 extends BlockEntity {
    private final long capacity;
    public final SingleFluidStorage tank;

    public TankBlockEntity1201(net.minecraft.util.math.BlockPos pos, BlockState state) {
        super(ModBlocks1201.TANK_ENTITY, pos, state);
        capacity = ((TankBlock1201) state.getBlock()).buckets() * FluidConstants.BUCKET;
        tank = SingleFluidStorage.withFixedCapacity(capacity, this::syncAndMarkDirty);
    }

    private void syncAndMarkDirty() {
        markDirty();
        if (world != null && !world.isClient) {
            world.updateListeners(pos, getCachedState(), getCachedState(), net.minecraft.block.Block.NOTIFY_LISTENERS);
        }
    }

    public long capacity() { return capacity; }

    @Override public NbtCompound toInitialChunkDataNbt() { return createNbt(); }
    @Override public net.minecraft.network.packet.Packet<net.minecraft.network.listener.ClientPlayPacketListener> toUpdatePacket() {
        return net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket.create(this);
    }

    @Override protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        NbtCompound contents = new NbtCompound();
        tank.writeNbt(contents);
        nbt.put("tank", contents);
    }

    @Override public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        tank.readNbt(nbt.getCompound("tank"));
        tank.amount = Math.max(0, Math.min(capacity, tank.amount));
        if (tank.amount == 0 || tank.variant.isBlank()) {
            tank.amount = 0;
            tank.variant = FluidVariant.blank();
        }
    }
}
