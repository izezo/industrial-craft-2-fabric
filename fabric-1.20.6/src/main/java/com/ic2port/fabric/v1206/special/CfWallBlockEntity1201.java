package com.ic2port.fabric.v1206.special;

import com.ic2port.fabric.v1206.ModBlocks1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;

/** Stores Obscurator cover block state for hardened Construction Foam Walls. */
public final class CfWallBlockEntity1201 extends BlockEntity {
    public BlockState cover;

    public CfWallBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.CF_WALL_ENTITY, pos, state);
    }

    public void update() {
        markDirty();
        if (world != null) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_ALL);
    }

    @Override protected void writeNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        if (cover != null) nbt.put("cover", NbtHelper.fromBlockState(cover));
    }

    @Override public void readNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        cover = nbt.contains("cover") ? NbtHelper.toBlockState(
                Registries.BLOCK.getReadOnlyWrapper(), nbt.getCompound("cover")) : null;
        if (cover != null && cover.isAir()) cover = null;
        if (world != null && world.isClient) {
            world.updateListeners(pos, getCachedState(), getCachedState(), Block.REDRAW_ON_MAIN_THREAD);
        }
    }

    @Override public NbtCompound toInitialChunkDataNbt(net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) { return createNbt(registryLookup); }
    @Override public BlockEntityUpdateS2CPacket toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
