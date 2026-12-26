package com.ic2port.fabric.v116.block;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v116.ModBlocks1201;
import com.ic2port.fabric.v116.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v116.energy.WorldEnergyNetworks1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/** LV powered light source: 5 EU buffer, draws 0.25 EU/t while lit. */
public final class LuminatorBlockEntity1201 extends BlockEntity implements EnergyNodeProvider1201, net.minecraft.util.Tickable{
    @Override public void tick() {
        if (world == null || world.isClient) return;
        tick(world, pos, getCachedState(), this);
    }

    private final BufferedEnergyNode energy = new BufferedEnergyNode(VoltageTier.LV, 5L);
    private boolean manualOff;
    private int tickCounter;

    public LuminatorBlockEntity1201() {
        super(ModBlocks1201.LUMINATOR_ENTITY);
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
            world.setBlockState(pos, state.with(LuminatorBlock1201.LIT, shouldLight), 2);
        }
        if (state.contains(LuminatorBlock1201.POWERED) && state.get(LuminatorBlock1201.POWERED) != redstoneBlocked) {
            world.setBlockState(pos, world.getBlockState(pos).with(LuminatorBlock1201.POWERED, redstoneBlocked), 2);
        }
    }

    @Override public EnergyNode energyNode() { return energy; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean canEmitTo(Direction side) { return false; }

    @Override public NbtCompound writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putLong("energy", energy.buffer().stored());
        nbt.putBoolean("manualOff", manualOff);
        nbt.putInt("tickCounter", tickCounter);
    

        return nbt;

    }

    @Override public void fromTag(net.minecraft.block.BlockState state, NbtCompound nbt) {
        super.fromTag(state, nbt);
        energy.buffer().setStored(Math.max(0L, Math.min(energy.buffer().capacity(), nbt.getLong("energy"))));
        manualOff = nbt.getBoolean("manualOff");
        tickCounter = Math.max(0, nbt.getInt("tickCounter") & 3);
    }
}
