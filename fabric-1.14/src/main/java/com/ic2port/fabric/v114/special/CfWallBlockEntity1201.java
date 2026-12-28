package com.ic2port.fabric.v114.special;

import com.ic2port.fabric.v114.ModBlocks1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.util.math.BlockPos;

/** Stores Obscurator cover block state for hardened Construction Foam Walls. */
public final class CfWallBlockEntity1201 extends BlockEntity {
    public BlockState cover;

    public CfWallBlockEntity1201() {
        super(ModBlocks1201.CF_WALL_ENTITY);
    }

    public void update() {
        markDirty();
        if (world != null) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
    }

    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt);
        if (cover != null) nbt.put("cover", NbtHelper.fromBlockState(cover));
    

        return nbt;

    }

    @Override public void fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        //? if >=1.19.3 {
        /*cover = nbt.contains("cover") ? NbtHelper.toBlockState(
                Reg119.BLOCK.getReadOnlyWrapper(), nbt.getCompound("cover")) : null;
        *///?} else {
        cover = nbt.contains("cover") ? NbtHelper.toBlockState(nbt.getCompound("cover")) : null;
        //?}
        if (cover != null && cover.isAir()) cover = null;
        if (world != null && world.isClient) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 8);
        }
    }

    @Override public CompoundTag toInitialChunkDataTag() { return toTag(new CompoundTag()); }
    @Override public BlockEntityUpdateS2CPacket toUpdatePacket() { return new BlockEntityUpdateS2CPacket(this.pos, 0, this.toInitialChunkDataTag()); }
}
