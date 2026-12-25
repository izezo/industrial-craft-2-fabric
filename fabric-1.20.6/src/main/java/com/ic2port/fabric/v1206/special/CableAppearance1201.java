package com.ic2port.fabric.v1206.special;

import com.ic2port.fabric.v1206.ModBlocks1201;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.registry.Registries;

/** Cosmetic cable data plus transient redstone activity state for detector cables. */
public final class CableAppearance1201 extends BlockEntity {
    public int color = 0xffffff;
    public int foamColor = 0xffffff;
    public BlockState cover;
    public boolean foamed = false;
    public transient int poweredTicks;
    public transient int lastSplitterPowered = -1;

    public CableAppearance1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.CABLE_APPEARANCE_ENTITY, pos, state);
    }

    public void update() {
        markDirty();
        if (world != null) world.updateListeners(pos, getCachedState(), getCachedState(), Block.NOTIFY_ALL);
    }

    @Override protected void writeNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        nbt.putInt("color", color);
        nbt.putInt("foamColor", foamColor);
        nbt.putBoolean("foamed", foamed);
        if (cover != null) nbt.put("cover", NbtHelper.fromBlockState(cover));
    }

    @Override public void readNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        color = nbt.contains("color") ? nbt.getInt("color") & 0xffffff : 0xffffff;
        foamColor = nbt.contains("foamColor") ? nbt.getInt("foamColor") & 0xffffff : 0xffffff;
        foamed = nbt.getBoolean("foamed");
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
