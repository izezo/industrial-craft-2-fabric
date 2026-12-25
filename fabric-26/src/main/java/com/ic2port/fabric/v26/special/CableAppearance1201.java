package com.ic2port.fabric.v26.special;

import com.ic2port.fabric.v26.ModBlocks1201;
import net.minecraft.world.level.block.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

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
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
    }

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {nbt.putInt("color", color);
        nbt.putInt("foamColor", foamColor);
        nbt.putBoolean("foamed", foamed);
        if (cover != null) nbt.put("cover", NbtUtils.writeBlockState(cover));
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {color = nbt.contains("color") ? com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "color") & 0xffffff : 0xffffff;
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {color = nbt.contains("color") ? com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "color") & 0xffffff : 0xffffff;*///? }
        foamColor = nbt.contains("foamColor") ? com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "foamColor") & 0xffffff : 0xffffff;
        foamed = com.ic2port.fabric.v26.util.Nbt121.getBoolean(nbt, "foamed");
        cover = nbt.contains("cover") ? NbtUtils.readBlockState(
                BuiltInRegistries.BLOCK, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "cover")) : null;
        if (cover != null && cover.isAir()) cover = null;
        if (level != null && level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }

    //? if <26.4 {
    @Override public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registryLookup) { return saveWithoutMetadata(registryLookup); }
    //? } else {
    /*@Override public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registryLookup) { return saveWithoutMetadata(registryLookup); }*///? }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
