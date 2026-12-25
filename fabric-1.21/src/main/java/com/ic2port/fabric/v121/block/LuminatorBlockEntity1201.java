package com.ic2port.fabric.v121.block;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v121.energy.WorldEnergyNetworks1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** LV powered light source: 5 EU buffer, draws 0.25 EU/t while lit. */
public final class LuminatorBlockEntity1201 extends BlockEntity implements EnergyNodeProvider1201 {
    private final BufferedEnergyNode energy = new BufferedEnergyNode(VoltageTier.LV, 5L);
    private boolean manualOff;
    private int tickCounter;

    public LuminatorBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.LUMINATOR_ENTITY, pos, state);
    }

    public boolean manualOff() { return manualOff; }

    public void setManualOff(boolean manualOff) {
        this.manualOff = manualOff;
        markDirty();
    }

    public BufferedEnergyNode bufferNode() { return energy; }

    public static void tick(World world, BlockPos pos, BlockState state, LuminatorBlockEntity1201 lum) {
        if (world.isClient) return;
        WorldEnergyNetworks1201.get(world).networkFor(pos);
        boolean redstoneBlocked = world.isReceivingRedstonePower(pos);
        boolean wantsLit = !lum.manualOff && !redstoneBlocked;
        boolean shouldLight = false;
        if (wantsLit && lum.energy.buffer().stored() > 0L) {
            shouldLight = true;
            if ((++lum.tickCounter & 3) == 0) {
                lum.energy.buffer().extract(1L);
                lum.markDirty();
            }
        }
        if (state.contains(LuminatorBlock1201.LIT) && state.get(LuminatorBlock1201.LIT) != shouldLight) {
            world.setBlockState(pos, state.with(LuminatorBlock1201.LIT, shouldLight), Block.NOTIFY_LISTENERS);
        }
        if (state.contains(LuminatorBlock1201.POWERED) && state.get(LuminatorBlock1201.POWERED) != redstoneBlocked) {
            world.setBlockState(pos, world.getBlockState(pos).with(LuminatorBlock1201.POWERED, redstoneBlocked), Block.NOTIFY_LISTENERS);
        }
    }

    @Override public EnergyNode energyNode() { return energy; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean canEmitTo(Direction side) { return false; }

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
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {nbt.putLong("energy", energy.buffer().stored());
        nbt.putBoolean("manualOff", manualOff);
        nbt.putInt("tickCounter", tickCounter);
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
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {energy.buffer().setStored(Math.max(0L, Math.min(energy.buffer().capacity(), com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "energy"))));
        manualOff = com.ic2port.fabric.v121.util.Nbt121.getBoolean(nbt, "manualOff");
        tickCounter = Math.max(0, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "tickCounter") & 3);
    }
}
