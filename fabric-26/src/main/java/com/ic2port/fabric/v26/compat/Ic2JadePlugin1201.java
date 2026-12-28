package com.ic2port.fabric.v26.compat;

import com.ic2port.core.crop.CropState;
import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.block.LuminatorBlockEntity1201;
import com.ic2port.fabric.v26.crop.BarrelBlockEntity1201;
import com.ic2port.fabric.v26.crop.CropBlockEntity1201;
import com.ic2port.fabric.v26.crop.CropMachineBlockEntity1201;
import com.ic2port.fabric.v26.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v26.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v26.energy.TransformerBlockEntity1201;
import com.ic2port.fabric.v26.fluid.FluidPipeBlockEntity1201;
import com.ic2port.fabric.v26.fluid.TankBlockEntity1201;
import com.ic2port.fabric.v26.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v26.machine.IronFurnaceBlockEntity1201;
import com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v26.machine.MatterMachineBlockEntity1201;
import com.ic2port.fabric.v26.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v26.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v26.machine.PatternStorageBlockEntity1201;
import com.ic2port.fabric.v26.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v26.machine.PumpBlockEntity1201;
import com.ic2port.fabric.v26.machine.TurningTableBlockEntity1201;
import com.ic2port.fabric.v26.reactor.CondensatorInjectorBlockEntity1201;
import com.ic2port.fabric.v26.reactor.ReactorBlockEntity1201;
import com.ic2port.fabric.v26.reactor.ReactorChamberBlock1201;
import com.ic2port.fabric.v26.reactor.ReactorChamberBlockEntity1201;
import com.ic2port.fabric.v26.reactor.ReactorPortBlock1201;
import com.ic2port.fabric.v26.reactor.ReactorPortBlockEntity1201;
import com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Optional Jade WAILA plugin displaying live EU, tier, hU/kU, fluid mB, reactor, machine progress, and crop stats. */
@WailaPlugin
public final class Ic2JadePlugin1201 implements IWailaPlugin {
    private static final Identifier UID = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "block_info");

    @Override
    @SuppressWarnings("unchecked")
    public void register(IWailaCommonRegistration registration) {
        Class<? extends BlockEntity>[] entityTypes = new Class[]{
                ReactorChamberBlockEntity1201.class, ReactorPortBlockEntity1201.class,
                ReactorBlockEntity1201.class, StorageBlockEntity1201.class,
                TransformerBlockEntity1201.class, ProcessingMachineBlockEntity1201.class,
                MultiOutputMachineBlockEntity1201.class, GeneratorBlockEntity1201.class,
                MatterMachineBlockEntity1201.class, MinerBlockEntity1201.class,
                PumpBlockEntity1201.class, CropMachineBlockEntity1201.class,
                IronFurnaceBlockEntity1201.class, LogisticsBlockEntity1201.class,
                SpecialMachineBlockEntity1201.class, TurningTableBlockEntity1201.class,
                CondensatorInjectorBlockEntity1201.class, TankBlockEntity1201.class,
                FluidPipeBlockEntity1201.class, BarrelBlockEntity1201.class,
                CropBlockEntity1201.class, PatternStorageBlockEntity1201.class,
                com.ic2port.fabric.v26.special.CableAppearance1201.class,
                LuminatorBlockEntity1201.class
        };
        for (Class<? extends BlockEntity> cls : entityTypes) {
            registration.registerBlockDataProvider(ServerProvider.INSTANCE, cls);
        }
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(ClientProvider.INSTANCE, Block.class);
    }

    private enum ServerProvider implements IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override public Identifier getUid() { return UID; }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            BlockEntity be = accessor.getBlockEntity();
            if (be == null) return;
            if (be instanceof ReactorChamberBlockEntity1201) {
                ReactorBlockEntity1201 reactor = ReactorChamberBlock1201.findAdjacentReactor(be.getLevel(), be.getBlockPos());
                if (reactor != null) writeReactorData(data, reactor);
                return;
            }
            if (be instanceof ReactorPortBlockEntity1201) {
                ReactorBlockEntity1201 reactor = ReactorPortBlock1201.findCoreReactor(be.getLevel(), be.getBlockPos());
                if (reactor != null) writeReactorData(data, reactor);
                return;
            }
            if (be instanceof ReactorBlockEntity1201 reactor) {
                writeReactorData(data, reactor);
            } else if (be instanceof StorageBlockEntity1201 storage) {
                data.putLong("ic2_eu", storage.node().buffer().stored());
                data.putLong("ic2_maxEu", storage.node().buffer().capacity());
                data.putString("ic2_tier", storage.node().tier().name());
            } else if (be instanceof TransformerBlockEntity1201 xf) {
                data.putLong("ic2_eu", xf.node().buffer().stored());
                data.putLong("ic2_maxEu", xf.spec().buffer());
                data.putString("ic2_xf_in", xf.spec().inputTier().name());
                data.putString("ic2_xf_out", xf.spec().outputTier().name());
                data.putBoolean("ic2_xf_up", xf.node().stepUp());
                data.putInt("ic2_xf_mode", xf.mode().ordinal());
            } else if (be instanceof ProcessingMachineBlockEntity1201 proc) {
                if (!proc.isNonEuMachine()) {
                    data.putLong("ic2_eu", proc.machine().storedEnergy());
                    data.putLong("ic2_maxEu", proc.machine().energyCapacity());
                    data.putString("ic2_tier", proc.machine().effectiveTier().name());
                }
                if (proc.heat() > 0) data.putInt("ic2_heat", proc.heat());
                if (proc.duration() > 0 && proc.progress() > 0) {
                    data.putInt("ic2_prog", Math.min(100, proc.progress() * 100 / proc.duration()));
                }
                if (proc.fluidTank().getAmount() > 0) {
                    putFluid(data, proc.fluidTank());
                    if (proc.fluidOutputTank().getAmount() > 0) putOutFluid(data, proc.fluidOutputTank());
                } else if (proc.fluidOutputTank().getAmount() > 0) {
                    putFluid(data, proc.fluidOutputTank());
                }
            } else if (be instanceof MultiOutputMachineBlockEntity1201 multi) {
                data.putLong("ic2_eu", multi.machine().storedEnergy());
                data.putLong("ic2_maxEu", multi.machine().energyCapacity());
                data.putString("ic2_tier", multi.machine().effectiveTier().name());
                if (multi.heat() > 0) data.putInt("ic2_heat", multi.heat());
                int dur = multi.machine().activeDuration();
                int prog = multi.machine().progress();
                if (dur > 0 && prog > 0) {
                    data.putInt("ic2_prog", Math.min(100, prog * 100 / dur));
                }
                if ("ore_washer".equals(multi.machineId())) {
                    putFluid(data, multi.waterTank());
                }
            } else if (be instanceof GeneratorBlockEntity1201 gen) {
                if (!gen.isNonEuBlock()) {
                    data.putLong("ic2_eu", gen.storedEnergy());
                    if (gen.energyCapacity() > 0) data.putLong("ic2_maxEu", gen.energyCapacity());
                    data.putString("ic2_tier", effectiveTierName(gen.energyNode()));
                }
                if (gen.heatNode().buffer() > 0) data.putInt("ic2_hu", gen.heatNode().buffer());
                if (gen.kineticNode().buffer() > 0) data.putInt("ic2_ku", gen.kineticNode().buffer());
                if (gen.usesFluids()) {
                    if (gen.fluidTank().getAmount() > 0) {
                        putFluid(data, gen.fluidTank());
                        if (gen.fluidOutputTank().getAmount() > 0) putOutFluid(data, gen.fluidOutputTank());
                    } else if (gen.fluidOutputTank().getAmount() > 0) {
                        putFluid(data, gen.fluidOutputTank());
                    }
                }
            } else if (be instanceof MatterMachineBlockEntity1201 matter) {
                data.putLong("ic2_eu", matter.storedEnergy());
                data.putLong("ic2_maxEu", matter.energyCapacity());
                data.putString("ic2_tier", effectiveTierName(matter.energyNode()));
                int dur = matter.currentDuration();
                if (dur > 0 && matter.progress() > 0) {
                    data.putInt("ic2_prog", Math.min(100, matter.progress() * 100 / dur));
                }
                if (matter.currentMatter() > 0 && matter.currentKind() != 1) {
                    data.putInt("ic2_uu_mb", matter.currentMatter());
                }
            } else if (be instanceof MinerBlockEntity1201 miner) {
                data.putLong("ic2_eu", miner.energyNode().stored());
                data.putLong("ic2_maxEu", miner.energyNode().capacity());
                data.putString("ic2_tier", effectiveTierName(miner.energyNode()));
                data.putInt("ic2_miner_y", miner.currentY());
            } else if (be instanceof PumpBlockEntity1201 pump) {
                data.putLong("ic2_eu", pump.energyNode().stored());
                data.putLong("ic2_maxEu", pump.energyNode().capacity());
                data.putString("ic2_tier", effectiveTierName(pump.energyNode()));
                putFluid(data, pump.tank());
            } else if (be instanceof CropMachineBlockEntity1201 cropMachine) {
                data.putLong("ic2_eu", cropMachine.storedEnergy());
                data.putLong("ic2_maxEu", cropMachine.energyCapacity());
                data.putString("ic2_tier", effectiveTierName(cropMachine.energyNode()));
                if (cropMachine.isCropMatron()) {
                    putFluid(data, cropMachine.waterTank());
                }
            } else if (be instanceof IronFurnaceBlockEntity1201 furnace) {
                int pct = furnace.cookProgressPercent();
                if (pct > 0) data.putInt("ic2_prog", pct);
            } else if (be instanceof LogisticsBlockEntity1201 log) {
                if (log.usesEu()) {
                    data.putLong("ic2_eu", log.energyNode().stored());
                    data.putLong("ic2_maxEu", log.energyNode().capacity());
                    data.putString("ic2_tier", effectiveTierName(log.energyNode()));
                }
                if ("energy_o_mat".equals(log.machineId())) {
                    data.putLong("ic2_eom_price", log.euPerTrade());
                    data.putLong("ic2_eom_credit", log.creditedEu());
                }
                if (log.tank().getAmount() > 0) {
                    putFluid(data, log.tank());
                }
                if ("chunk_loader".equals(log.machineId())) {
                    data.putInt("ic2_chunk_r", log.chunkRadius());
                    data.putBoolean("ic2_chunk_on", log.isChunksForced());
                }
            } else if (be instanceof SpecialMachineBlockEntity1201 special) {
                String kind = special.kind();
                if ("teleporter".equals(kind) || "terraformer".equals(kind)) {
                    data.putLong("ic2_eu", special.energy.buffer().stored());
                    data.putLong("ic2_maxEu", special.energy.buffer().capacity());
                    data.putString("ic2_tier", effectiveTierName(special.energy));
                    if ("teleporter".equals(kind)) {
                        data.putBoolean("ic2_linked", special.target() != null);
                    }
                } else if (special.isSafe() || special.isTrade() || special.isWirelessTrade()) {
                    data.putBoolean("ic2_protected", special.ownerUuid() != null);
                }
            } else if (be instanceof TurningTableBlockEntity1201 lathe) {
                if (lathe.kineticBuffer() > 0) data.putInt("ic2_ku", lathe.kineticBuffer());
            } else if (be instanceof CondensatorInjectorBlockEntity1201 rci) {
                if (rci.energyNode() instanceof com.ic2port.core.energy.BufferedEnergyNode buf) {
                    data.putLong("ic2_eu", buf.buffer().stored());
                    data.putLong("ic2_maxEu", buf.buffer().capacity());
                    data.putString("ic2_tier", effectiveTierName(buf));
                }
                data.putInt("ic2_rci_repaired", rci.repairedTotal());
            } else if (be instanceof TankBlockEntity1201 tank) {
                putFluid(data, tank.tank);
            } else if (be instanceof FluidPipeBlockEntity1201 pipe) {
                putFluid(data, pipe.buffer);
                data.putInt("ic2_pipe_rate", pipe.pipeRateMb());
                int covers = 0;
                for (Direction d : Direction.values()) {
                    if (pipe.pumpCover(d) != null) covers++;
                }
                if (covers > 0) data.putInt("ic2_pipe_covers", covers);
            } else if (be instanceof BarrelBlockEntity1201 barrel) {
                data.putString("ic2_barrel_brew", barrel.brewType());
                if (!barrel.brewType().isEmpty()) {
                    data.putString("ic2_barrel_item", barrel.resolveBoozeItemId());
                }
                data.putInt("ic2_barrel_water", barrel.waterMb());
                data.putInt("ic2_barrel_age", barrel.ageTicks());
                data.putInt("ic2_barrel_servings", barrel.servings());
            } else if (be instanceof PatternStorageBlockEntity1201 ps) {
                data.putInt("ic2_pat_count", ps.patternCount());
                String sel = ps.selectedPattern();
                if (sel != null && !sel.isEmpty()) data.putString("ic2_pat_sel", sel);
            } else if (be instanceof CropBlockEntity1201 crop && crop.hasCrop()) {
                CropState cs = crop.state();
                int scan = cs.isWeed() ? 4 : cs.scanLevel();
                data.putInt("ic2_crop_scan", scan);
                data.putInt("ic2_crop_stage", cs.growthStage());
                if (scan >= 1) data.putString("ic2_crop_id", cs.isWeed() ? "weed" : cs.cropId());
                if (scan >= 2) data.putInt("ic2_crop_g", cs.growth());
                if (scan >= 3) data.putInt("ic2_crop_ga", cs.gain());
                if (scan >= 4) data.putInt("ic2_crop_r", cs.resistance());
            } else if (be instanceof com.ic2port.fabric.v26.special.CableAppearance1201) {
                var cableSpec = com.ic2port.fabric.v26.ModBlocks1201.cableSpec(be.getBlockState());
                if (cableSpec != null) {
                    data.putString("ic2_tier", cableSpec.tier().name());
                }
            } else if (be instanceof EnergyNodeProvider1201 provider) {
                if (provider.energyNode() instanceof com.ic2port.core.energy.BufferedEnergyNode buf) {
                    data.putLong("ic2_eu", buf.buffer().stored());
                    data.putLong("ic2_maxEu", buf.buffer().capacity());
                }
                data.putString("ic2_tier", effectiveTierName(provider.energyNode()));
            }
        }

        private static String effectiveTierName(com.ic2port.core.energy.EnergyNode node) {
            long limit = node.packetLimit();
            com.ic2port.core.energy.VoltageTier[] tiers = com.ic2port.core.energy.VoltageTier.values();
            for (int i = tiers.length - 1; i >= 0; i--) {
                if (limit >= tiers[i].packetLimit()) return tiers[i].name();
            }
            return node.tier().name();
        }

        private static void writeReactorData(CompoundTag data, ReactorBlockEntity1201 reactor) {
            boolean active = ReactorBlockEntity1201.isReactorPowered(reactor.getLevel(), reactor.getBlockPos(), reactor.isFluidReactor())
                    && !reactor.state().melted();
            long out = 0L;
            if (active) {
                out = reactor.state().fluidMode()
                        ? reactor.state().lastFluidHeat()
                        : Math.round(reactor.state().euPerTick()
                                * com.ic2port.fabric.v26.config.Ic2Config1201.get().nuclearFactor()
                                * com.ic2port.fabric.v26.config.Ic2Config1201.get().globalEuGenerationFactor());
            }
            data.putLong("ic2_rHeat", reactor.state().heat());
            data.putLong("ic2_rMaxHeat", reactor.state().maxHeat());
            data.putLong("ic2_rOut", out);
            data.putBoolean("ic2_rFluid", reactor.state().fluidMode());
            data.putBoolean("ic2_rActive", active);
            data.putInt("ic2_rChambers", reactor.chambers());
            if (reactor.state().fluidMode()) {
                data.putLong("ic2_rCool", reactor.coolantTank().getAmount() * 1000L / FluidConstants.BUCKET);
                data.putLong("ic2_rHot", reactor.hotCoolantTank().getAmount() * 1000L / FluidConstants.BUCKET);
            }
        }

        private static void putFluid(CompoundTag data, SingleFluidStorage tank) {
            long mb = tank.getAmount() * 1000L / FluidConstants.BUCKET;
            long maxMb = tank.getCapacity() * 1000L / FluidConstants.BUCKET;
            data.putLong("ic2_mb", mb);
            data.putLong("ic2_maxMb", maxMb);
            if (!tank.isResourceBlank()) {
                data.putString("ic2_fluid_id", BuiltInRegistries.FLUID.getKey(tank.variant.getFluid()).toString());
            }
        }
        private static void putOutFluid(CompoundTag data, SingleFluidStorage tank) {
            long mb = tank.getAmount() * 1000L / FluidConstants.BUCKET;
            long maxMb = tank.getCapacity() * 1000L / FluidConstants.BUCKET;
            data.putLong("ic2_out_mb", mb);
            data.putLong("ic2_out_maxMb", maxMb);
            if (!tank.isResourceBlank()) {
                data.putString("ic2_out_fluid_id", BuiltInRegistries.FLUID.getKey(tank.variant.getFluid()).toString());
            }
        }
    }

    private enum ClientProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override public Identifier getUid() { return UID; }

        private static Component fluidAmountTooltip(Fluid fluid, int mb, int maxMb) {
            if (fluid == null || fluid == Fluids.EMPTY || mb <= 0) {
                return Component.translatable("tooltip.ic2port.fluid_amount", mb, maxMb);
            }
            return Component.translatable("tooltip.ic2port.fluid_named_amount",
                    fluid.defaultFluidState().createLegacyBlock().getBlock().getName(), mb, maxMb);
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (data == null || data.isEmpty()) return;

            if (data.contains("ic2_xf_in")) {
                tooltip.add(Component.translatable("tooltip.ic2port.energy",
                        com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_eu"), com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_maxEu")));
                String high = com.ic2port.fabric.v26.util.Nbt121.getString(data, "ic2_xf_in");
                String low = com.ic2port.fabric.v26.util.Nbt121.getString(data, "ic2_xf_out");
                String from = com.ic2port.fabric.v26.util.Nbt121.getBoolean(data, "ic2_xf_up") ? low : high;
                String to = com.ic2port.fabric.v26.util.Nbt121.getBoolean(data, "ic2_xf_up") ? high : low;
                tooltip.add(Component.translatable("tooltip.ic2port.jade_transformer_io", from, to));
                int mode = Math.max(0, Math.min(2, com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_xf_mode")));
                tooltip.add(Component.translatable("screen.ic2port.transformer_mode_full." + mode));
            } else if (data.contains("ic2_maxEu")) {
                tooltip.add(Component.translatable("tooltip.ic2port.jade_eu_cap",
                        com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_eu"), com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_maxEu"), com.ic2port.fabric.v26.util.Nbt121.getString(data, "ic2_tier")));
            } else if (data.contains("ic2_eu")) {
                tooltip.add(Component.translatable("tooltip.ic2port.jade_eu",
                        com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_eu"), com.ic2port.fabric.v26.util.Nbt121.getString(data, "ic2_tier")));
            } else if (data.contains("ic2_tier")) {
                tooltip.add(Component.translatable("tooltip.ic2port.jade_tier", com.ic2port.fabric.v26.util.Nbt121.getString(data, "ic2_tier")));
            }

            if (data.contains("ic2_prog")) {
                tooltip.add(Component.translatable("tooltip.ic2port.progress", com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_prog")));
            }
            if (data.contains("ic2_heat")) tooltip.add(Component.translatable("tooltip.ic2port.jade_heat", com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_heat") + " hU"));
            if (data.contains("ic2_hu")) tooltip.add(Component.translatable("tooltip.ic2port.jade_hu", com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_hu")));
            if (data.contains("ic2_ku")) tooltip.add(Component.translatable("tooltip.ic2port.jade_ku", com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_ku")));
            if (data.contains("ic2_uu_mb")) {
                tooltip.add(Component.translatable("tooltip.ic2port.jade_uu_matter", com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_uu_mb")));
            }
            if (data.contains("ic2_miner_y")) {
                tooltip.add(Component.translatable("tooltip.ic2port.jade_miner_y", com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_miner_y")));
            }
            if (data.contains("ic2_eom_price")) {
                tooltip.add(Component.translatable("tooltip.ic2port.jade_eom",
                        com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_eom_price"), com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_eom_credit")));
            }
            if (data.contains("ic2_chunk_r")) {
                tooltip.add(Component.translatable(
                        com.ic2port.fabric.v26.util.Nbt121.getBoolean(data, "ic2_chunk_on")
                                ? "tooltip.ic2port.jade_chunk_active"
                                : "tooltip.ic2port.jade_chunk_idle",
                        com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_chunk_r")));
            }
            if (data.contains("ic2_linked")) {
                tooltip.add(Component.translatable(com.ic2port.fabric.v26.util.Nbt121.getBoolean(data, "ic2_linked")
                        ? "tooltip.ic2port.jade_linked"
                        : "tooltip.ic2port.jade_unlinked"));
            }
            if (data.contains("ic2_protected")) {
                tooltip.add(Component.translatable(com.ic2port.fabric.v26.util.Nbt121.getBoolean(data, "ic2_protected")
                        ? "tooltip.ic2port.jade_protected"
                        : "tooltip.ic2port.jade_unclaimed"));
            }
            if (data.contains("ic2_rci_repaired")) {
                tooltip.add(Component.translatable("screen.ic2port.rci_repaired", com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_rci_repaired")));
            }
            if (data.contains("ic2_rMaxHeat")) {
                tooltip.add(Component.translatable(com.ic2port.fabric.v26.util.Nbt121.getBoolean(data, "ic2_rActive")
                        ? "tooltip.ic2port.jade_reactor_active"
                        : "tooltip.ic2port.jade_reactor_idle",
                        com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_rChambers")));
                tooltip.add(Component.translatable("tooltip.ic2port.jade_reactor_heat",
                        com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_rHeat"), com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_rMaxHeat")));
                tooltip.add(Component.translatable(com.ic2port.fabric.v26.util.Nbt121.getBoolean(data, "ic2_rFluid")
                        ? "tooltip.ic2port.jade_output_hu" : "tooltip.ic2port.jade_output_eu",
                        com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_rOut")));
                if (data.contains("ic2_rCool")) {
                    tooltip.add(Component.translatable("tooltip.ic2port.jade_reactor_coolant",
                            com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_rCool"), com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_rHot")));
                }
            }
            if (data.contains("ic2_maxMb")) {
                Fluid fluid = Fluids.EMPTY;
                if (data.contains("ic2_fluid_id")) {
                    Identifier parsed = Identifier.tryParse(com.ic2port.fabric.v26.util.Nbt121.getString(data, "ic2_fluid_id"));
                    if (parsed != null) fluid = BuiltInRegistries.FLUID.getValue(parsed);
                }
                tooltip.add(fluidAmountTooltip(fluid,
                        (int) com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_mb"), (int) com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_maxMb")));
            }
            if (data.contains("ic2_out_maxMb")) {
                Fluid fluid = Fluids.EMPTY;
                if (data.contains("ic2_out_fluid_id")) {
                    Identifier parsed = Identifier.tryParse(com.ic2port.fabric.v26.util.Nbt121.getString(data, "ic2_out_fluid_id"));
                    if (parsed != null) fluid = BuiltInRegistries.FLUID.getValue(parsed);
                }
                tooltip.add(fluidAmountTooltip(fluid,
                        (int) com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_out_mb"), (int) com.ic2port.fabric.v26.util.Nbt121.getLong(data, "ic2_out_maxMb")));
            }
            if (data.contains("ic2_pipe_rate")) {
                tooltip.add(Component.translatable("tooltip.ic2port.jade_pipe_rate",
                        com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_pipe_rate")));
                if (data.contains("ic2_pipe_covers")) {
                    tooltip.add(Component.translatable("tooltip.ic2port.jade_pipe_covers",
                            com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_pipe_covers")));
                }
            }
            if (data.contains("ic2_barrel_brew")) {
                String brewItem = com.ic2port.fabric.v26.util.Nbt121.getString(data, "ic2_barrel_item");
                Component brewText = !brewItem.isEmpty()
                        ? Component.translatable("item.ic2port." + brewItem)
                        : Component.translatable("tooltip.ic2port.jade_barrel_idle");
                tooltip.add(Component.translatable("tooltip.ic2port.jade_barrel",
                        brewText,
                        com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_barrel_water"),
                        com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_barrel_age"),
                        BarrelBlockEntity1201.MATURE_TICKS,
                        com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_barrel_servings")));
            }
            if (data.contains("ic2_pat_count")) {
                int patCount = com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_pat_count");
                String sel = com.ic2port.fabric.v26.util.Nbt121.getString(data, "ic2_pat_sel");
                tooltip.add(Component.translatable("jade.ic2port.patterns", patCount + (sel != null && !sel.isEmpty() ? " (" + sel + ")" : "")));
            }
            if (data.contains("ic2_crop_scan")) {
                int scan = com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_crop_scan");
                int stage = com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_crop_stage");
                if (scan >= 1 && data.contains("ic2_crop_id")) {
                    String cropId = com.ic2port.fabric.v26.util.Nbt121.getString(data, "ic2_crop_id");
                    tooltip.add(Component.translatable("tooltip.ic2port.jade_crop_species",
                            Component.translatable("crop.ic2port." + cropId), stage));
                    String g = scan >= 2 ? String.valueOf(com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_crop_g")) : "?";
                    String ga = scan >= 3 ? String.valueOf(com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_crop_ga")) : "?";
                    String r = scan >= 4 ? String.valueOf(com.ic2port.fabric.v26.util.Nbt121.getInt(data, "ic2_crop_r")) : "?";
                    tooltip.add(Component.translatable("tooltip.ic2port.jade_crop_stats", g, ga, r));
                } else {
                    tooltip.add(Component.translatable("tooltip.ic2port.jade_crop_species",
                            Component.translatable("screen.ic2port.unknown"), stage));
                }
            }
        }
    }
}
