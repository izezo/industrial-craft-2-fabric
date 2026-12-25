package com.ic2port.fabric.v26.block;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v26.energy.WorldEnergyNetworks1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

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
        setChanged();
    }

    public BufferedEnergyNode bufferNode() { return energy; }

    public static void tick(Level world, BlockPos pos, BlockState state, LuminatorBlockEntity1201 lum) {
        if (world.isClientSide()) return;
        WorldEnergyNetworks1201.get(world).networkFor(pos);
        boolean redstoneBlocked = world.hasNeighborSignal(pos);
        boolean wantsLit = !lum.manualOff && !redstoneBlocked;
        boolean shouldLight = false;
        if (wantsLit && lum.energy.buffer().stored() > 0L) {
            shouldLight = true;
            if ((++lum.tickCounter & 3) == 0) {
                lum.energy.buffer().extract(1L);
                lum.setChanged();
            }
        }
        if (state.hasProperty(LuminatorBlock1201.LIT) && state.getValue(LuminatorBlock1201.LIT) != shouldLight) {
            world.setBlock(pos, state.setValue(LuminatorBlock1201.LIT, shouldLight), Block.UPDATE_CLIENTS);
        }
        if (state.hasProperty(LuminatorBlock1201.POWERED) && state.getValue(LuminatorBlock1201.POWERED) != redstoneBlocked) {
            world.setBlock(pos, world.getBlockState(pos).setValue(LuminatorBlock1201.POWERED, redstoneBlocked), Block.UPDATE_CLIENTS);
        }
    }

    @Override public EnergyNode energyNode() { return energy; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean canEmitTo(Direction side) { return false; }

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {nbt.putLong("energy", energy.buffer().stored());
        nbt.putBoolean("manualOff", manualOff);
        nbt.putInt("tickCounter", tickCounter);
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {energy.buffer().setStored(Math.max(0L, Math.min(energy.buffer().capacity(), com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "energy"))));
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {energy.buffer().setStored(Math.max(0L, Math.min(energy.buffer().capacity(), com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "energy"))));*///? }
        manualOff = com.ic2port.fabric.v26.util.Nbt121.getBoolean(nbt, "manualOff");
        tickCounter = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "tickCounter") & 3);
    }
}
