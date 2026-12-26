package com.ic2port.fabric.v116.fluid;

import com.ic2port.fabric.v116.ModBlocks1201;
import com.ic2port.fabric.v116.fluid.compat.FluidConstants;
import com.ic2port.fabric.v116.fluid.compat.FluidVariant;
import com.ic2port.fabric.v116.fluid.compat.SingleFluidStorage;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.block.Block;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;

/** Persistent tank exposed through Fabric's transactional fluid storage API. */
public final class TankBlockEntity1201 extends BlockEntity {
    private long capacity;
    public SingleFluidStorage tank;

    private void initFromState(BlockState state) {
        if (state == null) return;
        long nextCap = (state.getBlock() instanceof TankBlock1201 ? ((TankBlock1201) state.getBlock()).buckets() : 32L) * FluidConstants.BUCKET;
        if (tank != null && nextCap == capacity) return;
        capacity = nextCap;
        tank = SingleFluidStorage.withFixedCapacity(capacity, this::syncAndMarkDirty);
    }

    public TankBlockEntity1201() { this(ModBlocks1201.blockById("bronze_tank").getDefaultState()); }
    public TankBlockEntity1201(BlockState state) {
        super(ModBlocks1201.TANK_ENTITY);
        initFromState(state);
    }

    private void syncAndMarkDirty() {
        markDirty();
        if (world != null && !world.isClient) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 2);
        }
    }

    public long capacity() { return capacity; }

    @Override public NbtCompound toInitialChunkDataNbt() { return writeNbt(new NbtCompound()); }
    @Override public BlockEntityUpdateS2CPacket toUpdatePacket() {
        return new BlockEntityUpdateS2CPacket(this.pos, 0, this.toInitialChunkDataNbt());
    }

    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        NbtCompound contents = new NbtCompound();
        tank.writeNbt(contents);
        nbt.put("tank", contents);
    

        return nbt;

    }

    @Override public void fromTag(net.minecraft.block.BlockState state, NbtCompound nbt) {
        super.fromTag(state, nbt);
        initFromState(state);
        tank.readNbt(nbt.getCompound("tank"));
        tank.amount = Math.max(0, Math.min(capacity, tank.amount));
        if (tank.amount == 0 || tank.variant.isBlank()) {
            tank.amount = 0;
            tank.variant = FluidVariant.blank();
        }
    }
}
