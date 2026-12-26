package com.ic2port.fabric.v116.special;

import com.ic2port.fabric.v116.ModBlocks1201;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import com.ic2port.fabric.v116.util.Reg119;

/** Cosmetic cable data plus transient redstone activity state for detector cables. */
public final class CableAppearance1201 extends BlockEntity {
    public int color = 0xffffff;
    public int foamColor = 0xffffff;
    public BlockState cover;
    public boolean foamed = false;
    public transient int poweredTicks;
    public transient int lastSplitterPowered = -1;

    public CableAppearance1201() {
        super(ModBlocks1201.CABLE_APPEARANCE_ENTITY);
    }

    public void update() {
        markDirty();
        if (world != null) world.updateListeners(pos, getCachedState(), getCachedState(), 3);
    }

    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putInt("color", color);
        nbt.putInt("foamColor", foamColor);
        nbt.putBoolean("foamed", foamed);
        if (cover != null) nbt.put("cover", NbtHelper.fromBlockState(cover));
    

        return nbt;

    }

    @Override public void fromTag(net.minecraft.block.BlockState state, NbtCompound nbt) {
        super.fromTag(state, nbt);
        color = nbt.contains("color") ? nbt.getInt("color") & 0xffffff : 0xffffff;
        foamColor = nbt.contains("foamColor") ? nbt.getInt("foamColor") & 0xffffff : 0xffffff;
        foamed = nbt.getBoolean("foamed");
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

    @Override public NbtCompound toInitialChunkDataNbt() { return writeNbt(new NbtCompound()); }
    @Override public BlockEntityUpdateS2CPacket toUpdatePacket() { return new BlockEntityUpdateS2CPacket(this.pos, 0, this.toInitialChunkDataNbt()); }
}
