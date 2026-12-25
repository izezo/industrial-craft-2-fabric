package com.ic2port.fabric.v121.fluid;

import com.ic2port.fabric.v121.ModBlocks1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.block.Block;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;

/** Persistent tank exposed through Fabric's transactional fluid storage API. */
public final class TankBlockEntity1201 extends BlockEntity {
    private final long capacity;
    public final SingleFluidStorage tank;

    public TankBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.TANK_ENTITY, pos, state);
        capacity = (state.getBlock() instanceof TankBlock1201 tb ? tb.buckets() : 32L) * FluidConstants.BUCKET;
        tank = SingleFluidStorage.withFixedCapacity(capacity, this::syncAndMarkDirty);
    }

    private void syncAndMarkDirty() {
        markDirty();
        if (world != null && !world.isClient) {
            world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_LISTENERS);
        }
    }

    public long capacity() { return capacity; }

    @Override public NbtCompound toInitialChunkDataNbt(net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) { return createNbt(registryLookup); }
    @Override public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    //? if <1.21.6 {
    @Override protected void writeNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        writeIc2Nbt(nbt, registryLookup);
    }
    //? } else {
    /*@Override protected void writeData(net.minecraft.storage.WriteView view) {
        super.writeData(view);
        NbtCompound _ic2Nbt = new NbtCompound();
        writeIc2Nbt(_ic2Nbt, getWorld() != null ? getWorld().getRegistryManager() : com.ic2port.fabric.v121.util.ItemNbt1206.registries());
        com.ic2port.fabric.v121.util.View121.putAll(view, _ic2Nbt);
    }*/
    //? }
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {NbtCompound contents = new NbtCompound();
        com.ic2port.fabric.v121.util.View121.writeTank(tank, contents, registryLookup);
        nbt.put("tank", contents);
    }

    //? if <1.21.6 {
    @Override public void readNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        readIc2Nbt(nbt, registryLookup);
    }
    //? } else {
    /*@Override protected void readData(net.minecraft.storage.ReadView view) {
        super.readData(view);
        readIc2Nbt(com.ic2port.fabric.v121.util.View121.toNbt(view), view.getRegistries());
    }*/
    //? }
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {com.ic2port.fabric.v121.util.View121.readTank(tank, com.ic2port.fabric.v121.util.Nbt121.getCompound(nbt, "tank"), registryLookup);
        tank.amount = Math.max(0, Math.min(capacity, tank.amount));
        if (tank.amount == 0 || tank.variant.isBlank()) {
            tank.amount = 0;
            tank.variant = FluidVariant.blank();
        }
    }
}
