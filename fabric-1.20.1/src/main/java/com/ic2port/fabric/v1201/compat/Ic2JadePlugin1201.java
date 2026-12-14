package com.ic2port.fabric.v1201.compat;

import com.ic2port.fabric.v1201.Ic2PortFabric1201;
import com.ic2port.fabric.v1201.crop.BarrelBlockEntity1201;
import com.ic2port.fabric.v1201.crop.CropBlockEntity1201;
import com.ic2port.fabric.v1201.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v1201.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v1201.fluid.TankBlockEntity1201;
import com.ic2port.fabric.v1201.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v1201.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v1201.reactor.ReactorBlockEntity1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Optional Jade WAILA plugin displaying live EU, tier, hU/kU, fluid mB, reactor heat, and crop stats. */
@WailaPlugin
public final class Ic2JadePlugin1201 implements IWailaPlugin {
    private static final Identifier UID = new Identifier(Ic2PortFabric1201.MOD_ID, "block_info");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(Provider.INSTANCE, BlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Provider.INSTANCE, Block.class);
    }

    private enum Provider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override public Identifier getUid() { return UID; }

        @Override
        public void appendServerData(NbtCompound data, BlockAccessor accessor) {
            BlockEntity be = accessor.getBlockEntity();
            if (be == null) return;
            if (be instanceof StorageBlockEntity1201 storage) {
                data.putLong("ic2_eu", storage.node().buffer().stored());
                data.putLong("ic2_maxEu", storage.node().buffer().capacity());
                data.putString("ic2_tier", storage.node().tier().name());
            } else if (be instanceof ProcessingMachineBlockEntity1201 proc) {
                data.putLong("ic2_eu", proc.machine().storedEnergy());
                data.putLong("ic2_maxEu", proc.machine().energyCapacity());
                data.putString("ic2_tier", proc.energyNode().tier().name());
                if (proc.heat() > 0) data.putInt("ic2_heat", proc.heat());
            } else if (be instanceof GeneratorBlockEntity1201 gen) {
                data.putLong("ic2_eu", gen.node().available());
                data.putString("ic2_tier", gen.energyNode().tier().name());
                if (gen.heatNode().buffer() > 0) data.putInt("ic2_hu", gen.heatNode().buffer());
                if (gen.kineticNode().buffer() > 0) data.putInt("ic2_ku", gen.kineticNode().buffer());
            } else if (be instanceof ReactorBlockEntity1201 reactor) {
                data.putLong("ic2_rHeat", reactor.state().heat());
                data.putLong("ic2_rMaxHeat", reactor.state().maxHeat());
                data.putLong("ic2_rOut", reactor.state().fluidMode() ? reactor.state().heatPerTick() * 2L : reactor.state().euPerTick());
                data.putBoolean("ic2_rFluid", reactor.state().fluidMode());
            } else if (be instanceof TankBlockEntity1201 tank) {
                data.putLong("ic2_mb", tank.tank.getAmount() * 1000L / FluidConstants.BUCKET);
                data.putLong("ic2_maxMb", tank.capacity() * 1000L / FluidConstants.BUCKET);
            } else if (be instanceof BarrelBlockEntity1201 barrel) {
                data.putString("ic2_barrel", barrel.statusSummary());
            } else if (be instanceof CropBlockEntity1201 crop && crop.hasCrop()) {
                data.putString("ic2_crop", crop.state().cropId() + " (" + crop.state().growthStage() + "/7)");
            } else if (be instanceof EnergyNodeProvider1201 provider) {
                data.putString("ic2_tier", provider.energyNode().tier().name());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            NbtCompound data = accessor.getServerData();
            if (data == null || data.isEmpty()) return;
            if (data.contains("ic2_maxEu")) {
                tooltip.add(Text.translatable("tooltip.ic2port.energy", data.getLong("ic2_eu"), data.getLong("ic2_maxEu"))
                        .append(" (" + data.getString("ic2_tier") + ")"));
            } else if (data.contains("ic2_eu")) {
                tooltip.add(Text.literal("EU: " + data.getLong("ic2_eu") + " (" + data.getString("ic2_tier") + ")"));
            } else if (data.contains("ic2_tier")) {
                tooltip.add(Text.translatable("tooltip.ic2port.jade_tier", data.getString("ic2_tier")));
            }
            if (data.contains("ic2_heat")) tooltip.add(Text.translatable("tooltip.ic2port.jade_heat", data.getInt("ic2_heat")));
            if (data.contains("ic2_hu")) tooltip.add(Text.translatable("tooltip.ic2port.jade_hu", data.getInt("ic2_hu")));
            if (data.contains("ic2_ku")) tooltip.add(Text.translatable("tooltip.ic2port.jade_ku", data.getInt("ic2_ku")));
            if (data.contains("ic2_rMaxHeat")) {
                tooltip.add(Text.translatable("tooltip.ic2port.jade_reactor_heat",
                        data.getLong("ic2_rHeat"), data.getLong("ic2_rMaxHeat")));
                tooltip.add(Text.translatable(data.getBoolean("ic2_rFluid")
                        ? "tooltip.ic2port.jade_output_hu" : "tooltip.ic2port.jade_output_eu",
                        data.getLong("ic2_rOut")));
            }
            if (data.contains("ic2_maxMb")) {
                tooltip.add(Text.translatable("tooltip.ic2port.fluid_amount",
                        data.getLong("ic2_mb"), data.getLong("ic2_maxMb")));
            }
            if (data.contains("ic2_barrel")) tooltip.add(Text.literal(data.getString("ic2_barrel")));
            if (data.contains("ic2_crop")) tooltip.add(Text.translatable("screen.ic2port.cropnalyzer.species", data.getString("ic2_crop")));
        }
    }
}
