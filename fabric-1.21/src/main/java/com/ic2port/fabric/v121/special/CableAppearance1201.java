package com.ic2port.fabric.v121.special;

import com.ic2port.fabric.v121.ModBlocks1201;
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
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {nbt.putInt("color", color);
        nbt.putInt("foamColor", foamColor);
        nbt.putBoolean("foamed", foamed);
        if (cover != null) nbt.put("cover", NbtHelper.fromBlockState(cover));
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
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {color = nbt.contains("color") ? com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "color") & 0xffffff : 0xffffff;
        foamColor = nbt.contains("foamColor") ? com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "foamColor") & 0xffffff : 0xffffff;
        foamed = com.ic2port.fabric.v121.util.Nbt121.getBoolean(nbt, "foamed");
        cover = nbt.contains("cover") ? NbtHelper.toBlockState(
                Registries.BLOCK.getReadOnlyWrapper(), com.ic2port.fabric.v121.util.Nbt121.getCompound(nbt, "cover")) : null;
        if (cover != null && cover.isAir()) cover = null;
        if (world != null && world.isClient) {
            world.updateListeners(pos, getCachedState(), getCachedState(), Block.REDRAW_ON_MAIN_THREAD);
        }
    }

    @Override public NbtCompound toInitialChunkDataNbt(net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) { return createNbt(registryLookup); }
    @Override public BlockEntityUpdateS2CPacket toUpdatePacket() { return BlockEntityUpdateS2CPacket.create(this); }
}
