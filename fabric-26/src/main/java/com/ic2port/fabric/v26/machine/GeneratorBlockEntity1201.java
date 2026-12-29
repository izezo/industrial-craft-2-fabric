package com.ic2port.fabric.v26.machine;

import com.ic2port.core.energy.BufferedEnergyNode;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.GeneratorCatalog;
import com.ic2port.core.energy.GeneratorNode;
import com.ic2port.core.energy.HeatNode;
import com.ic2port.core.energy.KineticNode;
import com.ic2port.core.energy.RotorSpec;
import com.ic2port.core.energy.SteamBoilerState;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.config.Ic2Config1201;
import com.ic2port.fabric.v26.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v26.energy.HeatSourceProvider1201;
import com.ic2port.fabric.v26.energy.KineticSourceProvider1201;
import com.ic2port.fabric.v26.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v26.inventory.SidedAccessPolicy1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.item.FluidCellItem1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import com.ic2port.fabric.v26.recipe.TagRecipeResolver1201;
import com.ic2port.fabric.v26.util.Fuel121;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import java.util.Arrays;
import com.ic2port.fabric.v26.screen.EnergyProperties1201;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;

/**
 * Specialized server-authoritative block entity backing all 23 IC2 Experimental
 * EU, Heat (hU), Kinetic (kU), and Steam generators.
 */
public final class GeneratorBlockEntity1201 extends BlockEntity
        implements WorldlyContainer, EnergyNodeProvider1201, HeatSourceProvider1201,
        KineticSourceProvider1201, Ic2Packets1201.MachineActionHandler {
    public static final int ACTION_PRESSURE_DOWN = 1;
    public static final int ACTION_PRESSURE_UP = 2;
    public static final int ACTION_RATE_DOWN = 3;
    public static final int ACTION_RATE_UP = 4;
    public static final int FUEL_SLOT = 0;
    public static final int CONTAINER_SLOT = 1;
    public static final int EXTRA_SLOT_START = 2;
    public static final int SIZE = 12;
    private static final int[] NO_SLOTS = new int[0];
    private static final int[] OUTPUT_SLOTS = {CONTAINER_SLOT};
    private static final int[] INPUT_OUTPUT_SLOTS = {FUEL_SLOT, CONTAINER_SLOT};

    private final String generatorId;
    private final GeneratorCatalog.GeneratorSpec spec;
    private final GeneratorNode node;
    private final BufferedEnergyNode consumerNode;
    private final HeatNode heatNode = new HeatNode(1_000);
    private final KineticNode kineticNode = new KineticNode(4_000);
    private final SteamBoilerState boiler = new SteamBoilerState();

    private final SingleFluidStorage fluidTank = new SingleFluidStorage() {
        @Override protected long getCapacity(FluidVariant variant) { return fluidTankCapacityDrops(); }
        @Override protected boolean canInsert(FluidVariant variant) { return acceptsFluidVariant(variant); }
        @Override protected void onFinalCommit() { setChanged(); }
    };
    private final SingleFluidStorage fluidOutputTank = new SingleFluidStorage() {
        @Override protected long getCapacity(FluidVariant variant) { return fluidTankCapacityDrops(); }
        @Override protected void onFinalCommit() { setChanged(); }
    };
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000L;

    private final ItemStack[] slots = new ItemStack[SIZE];
    private int burnTicks;
    private int totalBurnTicks;
    private boolean pendingAshes;
    private int fluidHeatRate;
    private int semifluidRate = 16;
    private int manualCrankTicks;
    private int lastSyncedKinetic = -1;
    private int kineticOutputRate;
    private int lastSyncedRate = -1;
    private int windStrengthInt;
    private int requiredWindInt;
    private int kineticStatusCode;
    private int lastSteamHeatInput;
    private int lastStirlingHeatInput;
    private int lastKineticInput;
    private long kineticPacketLimit = 32L;
    private int cachedWindObstructions;
    private long lastWindScanTime = Long.MIN_VALUE;
    private java.util.UUID ownerUuid;
    private long prevMarkEnergy = -1;
    private int prevMarkBurn = -1;
    private int prevMarkHeat = -1;
    private int prevMarkKinetic = -1;
    private long prevMarkInFluid = -1;
    private long prevMarkOutFluid = -1;
    private double prevMarkBoilerTemp = Double.NaN;
    private int prevMarkBoilerCalc = -1;
    private double prevMarkBoilerHeat = Double.NaN;
    private boolean prevMarkBoilerDry;
    private double prevMarkStirlingCoolant = Double.NaN;
    private double prevMarkWaterEu = Double.NaN;
    private double prevMarkStirlingEu = Double.NaN;
    private double prevMarkKineticEu = Double.NaN;
    private boolean exploded;
    private double waterEuAccum;
    private double stirlingEuAccum;
    private double kineticEuAccum;
    private double stirlingCoolantAccum;
    public float clientRotorAngle;
    private double lastClientRenderTick = Double.NaN;

    private final ContainerData properties = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> burnTicks;
                case 1 -> totalBurnTicks;
                case 2 -> EnergyProperties1201.low16(storedEnergy());
                case 3 -> "steam_generator".equals(generatorId) ? lastSteamHeatInput
                        : ("stirling_generator".equals(generatorId) ? lastStirlingHeatInput : heatNode.buffer());
                case 4 -> "kinetic_generator".equals(generatorId) ? lastKineticInput : kineticNode.buffer();
                case 5 -> (int) Math.round(boiler.temperature());
                case 6 -> (int) (fluidTank.getAmount() * 1000L / FluidConstants.BUCKET);
                case 7 -> (int) (fluidOutputTank.getAmount() * 1000L / FluidConstants.BUCKET);
                case 8 -> EnergyProperties1201.high16(storedEnergy());
                case 9 -> EnergyProperties1201.low16(energyCapacity());
                case 10 -> EnergyProperties1201.high16(energyCapacity());
                case 11 -> boiler.pressureSetting();
                case 12 -> boiler.inputRateMb();
                case 13 -> (getBlockState().hasProperty(GeneratorBlock1201.LIT)
                        && getBlockState().getValue(GeneratorBlock1201.LIT)) ? 1 : 0;
                case 14 -> kineticOutputRate;
                case 15 -> windStrengthInt;
                case 16 -> kineticStatusCode;
                case 17 -> requiredWindInt;
                case 18 -> boiler.calcification() * 100 / SteamBoilerState.MAX_CALCIFICATION;
                case 19 -> fluidTank.isResourceBlank() ? 0 : BuiltInRegistries.FLUID.getId(fluidTank.getResource().getFluid());
                case 20 -> fluidOutputTank.isResourceBlank() ? 0 : BuiltInRegistries.FLUID.getId(fluidOutputTank.getResource().getFluid());
                case 21 -> slotMask();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 22; }
    };

    public int slotMask() {
        return switch (generatorId) {
            case "geothermal_generator", "semifluid_generator", "water_generator" -> 7;
            case "solid_heat_generator", "fluid_heat_generator" -> 3;
            case "solar_generator", "wind_generator", "stirling_generator", "kinetic_generator", "creative_generator" -> 4;
            case "generator", "rt_generator", "electric_heat_generator", "electric_kinetic_generator" -> 5;
            case "rt_heat_generator", "wind_kinetic_generator", "water_kinetic_generator", "steam_kinetic_generator" -> 1;
            case "steam_generator", "stirling_kinetic_generator", "steam_repressurizer", "manual_kinetic_generator", "steam_engine" -> 0;
            default -> 7;
        };
    }

    private int ratedKineticPerTick() {
        return switch (generatorId) {
            case "manual_kinetic_generator" -> 100;
            case "steam_kinetic_generator", "stirling_kinetic_generator" -> 200;
            case "electric_kinetic_generator" -> Math.max(100, Math.min(10, countItem("electric_motor")) * 100);
            case "wind_kinetic_generator", "water_kinetic_generator" -> Math.max(100, kineticOutputRate);
            default -> 200;
        };
    }

    @Override
    public void handleMachineAction(ServerPlayer player, int actionId, int arg) {
        if (!"steam_generator".equals(generatorId)) return;
        int step = Math.max(1, Math.min(100, arg));
        switch (actionId) {
            case ACTION_PRESSURE_DOWN -> boiler.setPressureSetting(boiler.pressureSetting() - 10 * step);
            case ACTION_PRESSURE_UP -> boiler.setPressureSetting(boiler.pressureSetting() + 10 * step);
            case ACTION_RATE_DOWN -> boiler.setInputRateMb(boiler.inputRateMb() - step);
            case ACTION_RATE_UP -> boiler.setInputRateMb(boiler.inputRateMb() + step);
            default -> { return; }
        }
        setChanged();
    }

    public GeneratorBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.GENERATOR_ENTITY, pos, state);
        this.generatorId = ModBlocks1201.generatorId(state);
        this.spec = GeneratorCatalog.find(generatorId);
        if (spec == null) throw new IllegalStateException("unknown generator block: " + generatorId);
        this.node = new GeneratorNode(spec.tier(), spec.euPerTick(), spec.buffer());
        if ("kinetic_generator".equals(generatorId)) {
            this.node.setPacketLimitOverride(32L);
        }
        this.consumerNode = new BufferedEnergyNode(VoltageTier.HV, 16_000);
        for (int i = 0; i < SIZE; i++) slots[i] = ItemStack.EMPTY;
    }

    public String generatorId() { return generatorId; }
    public GeneratorCatalog.GeneratorSpec spec() { return spec; }
    public HeatNode heatNode() { return heatNode; }
    public KineticNode kineticNode() { return kineticNode; }
    public SteamBoilerState boiler() { return boiler; }
    public SingleFluidStorage fluidTank() { return fluidTank; }
    public SingleFluidStorage fluidOutputTank() { return fluidOutputTank; }

    public Storage<FluidVariant> fluidStorage(Direction side) {
        if (!usesFluids()) return null;
        Storage<FluidVariant> filteredInput = new FilteringStorage<>(fluidTank) {
            @Override protected boolean canInsert(FluidVariant resource) {
                return acceptsFluidVariant(resource);
            }
            @Override protected boolean canExtract(FluidVariant resource) {
                return false;
            }
            @Override public boolean supportsExtraction() {
                return false;
            }
        };
        return new CombinedStorage<>(Arrays.asList(
                filteredInput,
                FilteringStorage.extractOnlyOf(fluidOutputTank)));
    }

    private long fluidTankCapacityDrops() {
        return "stirling_kinetic_generator".equals(generatorId)
                ? FluidConstants.BUCKET * 2
                : FluidConstants.BUCKET * 8;
    }

    public boolean usesFluids() {
        return switch (generatorId) {
            case "geothermal_generator", "semifluid_generator", "fluid_heat_generator",
                    "steam_generator", "steam_kinetic_generator", "steam_engine", "steam_repressurizer",
                    "stirling_kinetic_generator" -> true;
            default -> false;
        };
    }

    private boolean isHeatProducer() {
        return switch (generatorId) {
            case "solid_heat_generator", "fluid_heat_generator", "electric_heat_generator", "rt_heat_generator" -> true;
            default -> false;
        };
    }

    private boolean isKineticProducer() {
        return switch (generatorId) {
            case "wind_kinetic_generator", "water_kinetic_generator", "steam_kinetic_generator",
                    "electric_kinetic_generator", "stirling_kinetic_generator", "manual_kinetic_generator",
                    "steam_engine" -> true;
            default -> false;
        };
    }

    private boolean isEuConsumer() {
        return switch (generatorId) {
            case "electric_heat_generator", "electric_kinetic_generator" -> true;
            default -> false;
        };
    }

    public boolean isNonEuBlock() {
        return "steam_generator".equals(generatorId)
                || "steam_engine".equals(generatorId)
                || "steam_repressurizer".equals(generatorId)
                || "solid_heat_generator".equals(generatorId) || "fluid_heat_generator".equals(generatorId)
                || "rt_heat_generator".equals(generatorId)
                || "wind_kinetic_generator".equals(generatorId) || "water_kinetic_generator".equals(generatorId)
                || "steam_kinetic_generator".equals(generatorId) || "stirling_kinetic_generator".equals(generatorId)
                || "manual_kinetic_generator".equals(generatorId);
    }

    public Direction facing() {
        BlockState state = getBlockState();
        return state.hasProperty(GeneratorBlock1201.FACING) ? state.getValue(GeneratorBlock1201.FACING) : Direction.NORTH;
    }

    @Override public int requestHeat(Direction onSideOfSource, int maxHu) {
        if (!isHeatProducer() || onSideOfSource != facing()) return 0;
        int taken = heatNode.extractHeat(maxHu);
        if (taken > 0) setChanged();
        return taken;
    }

    private boolean acceptsFluidVariant(FluidVariant variant) {
        if (variant == null || variant.isBlank()) return false;
        return switch (generatorId) {
            case "geothermal_generator" -> TagRecipeResolver1201.isLava(variant);
            case "semifluid_generator" -> TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_BIOGAS)
                    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_BIOMASS)
                    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_CREOSOTE)
                    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_BIOFUEL)
                    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_DIESEL)
                    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_CRUDE_OIL);
            case "fluid_heat_generator" -> TagRecipeResolver1201.isLava(variant)
                    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_BIOGAS)
                    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_BIOMASS)
                    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_CREOSOTE)
                    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_BIOFUEL)
                    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_DIESEL)
                    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_CRUDE_OIL);
            case "steam_generator" -> TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_DISTILLED_WATER)
                    || TagRecipeResolver1201.isWater(variant);
            case "steam_kinetic_generator", "steam_engine" -> TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_STEAM)
                    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_SUPERHEATED_STEAM);
            case "steam_repressurizer" -> TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_STEAM);
            case "stirling_kinetic_generator" -> TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_COOLANT);
            default -> false;
        };
    }

    @Override public int requestKinetic(Direction onSideOfSource, int maxKu) {
        if (!isKineticProducer() || onSideOfSource == null) return 0;
        boolean sideOk;
        if ("manual_kinetic_generator".equals(generatorId)) {
            sideOk = true;
        } else if ("stirling_kinetic_generator".equals(generatorId)) {
            sideOk = onSideOfSource != facing();
        } else if ("wind_kinetic_generator".equals(generatorId) || "water_kinetic_generator".equals(generatorId)) {
            sideOk = onSideOfSource == facing().getOpposite();
        } else {
            sideOk = onSideOfSource == facing();
        }
        if (!sideOk) return 0;
        int taken = kineticNode.extractKinetic(Math.min(maxKu, ratedKineticPerTick()));
        if (taken > 0) setChanged();
        return taken;
    }

    public void setOwnerUuid(java.util.UUID uuid) {
        this.ownerUuid = uuid;
        setChanged();
    }

    public java.util.UUID ownerUuid() { return ownerUuid; }

    public void manualCrank() {
        tryManualCrank();
    }

    public boolean tryManualCrank() {
        if (!"manual_kinetic_generator".equals(generatorId)) return false;
        if (manualCrankTicks > 10 || kineticNode.space() <= 0) return false;
        manualCrankTicks = 20;
        kineticNode.addKinetic(400);
        setChanged();
        return true;
    }

    public static void tick(Level world, BlockPos pos, BlockState state, GeneratorBlockEntity1201 entity) {
        if (world.isClientSide() || entity.exploded) return;
        entity.drainFluidInputItem();

        boolean active = switch (entity.generatorId) {
            case "generator" -> entity.tickCoalGenerator();
            case "geothermal_generator" -> entity.tickGeothermalGenerator();
            case "semifluid_generator" -> entity.tickSemifluidGenerator();
            case "solar_generator" -> entity.tickSolarGenerator(world, pos);
            case "water_generator" -> entity.tickWaterGenerator(world, pos);
            case "wind_generator" -> entity.tickWindGenerator(world, pos);
            case "rt_generator" -> entity.tickRtGenerator();
            case "stirling_generator" -> entity.tickStirlingGenerator(world, pos);
            case "kinetic_generator" -> entity.tickKineticGenerator(world, pos);
            case "creative_generator" -> { entity.node.setProductionMultiplier(1000); entity.node.tick(true); yield true; }
            case "solid_heat_generator" -> entity.tickSolidHeatGenerator();
            case "fluid_heat_generator" -> entity.tickFluidHeatGenerator();
            case "electric_heat_generator" -> entity.tickElectricHeatGenerator();
            case "rt_heat_generator" -> entity.tickRtHeatGenerator();
            case "wind_kinetic_generator" -> entity.tickWindKineticGenerator(world, pos);
            case "water_kinetic_generator" -> entity.tickWaterKineticGenerator(world, pos);
            case "steam_kinetic_generator" -> entity.tickSteamKineticGenerator();
            case "electric_kinetic_generator" -> entity.tickElectricKineticGenerator();
            case "stirling_kinetic_generator" -> entity.tickStirlingKineticGenerator(world, pos);
            case "manual_kinetic_generator" -> entity.tickManualKineticGenerator();
            case "steam_generator" -> entity.tickSteamGenerator(world, pos);
            case "steam_engine" -> entity.tickSteamEngine();
            case "steam_repressurizer" -> entity.tickSteamRepressurizer(world, pos);
            default -> false;
        };

        if (!entity.isNonEuBlock() && !entity.isEuConsumer()) {
            entity.chargeSlotBattery();
        } else if (entity.isEuConsumer()) {
            entity.dischargeSlotBattery();
        }
        if (entity.usesFluids()) {
            entity.pushOutputFluid(world, pos);
        }
        if (state.hasProperty(GeneratorBlock1201.LIT) && state.getValue(GeneratorBlock1201.LIT) != active) {
            world.setBlock(pos, state.setValue(GeneratorBlock1201.LIT, active), Block.UPDATE_CLIENTS);
        }
        if (("wind_kinetic_generator".equals(entity.generatorId) || "water_kinetic_generator".equals(entity.generatorId))
                && world.getGameTime() % 20 == 0 && entity.hasInstalledRotor()) {
            if (Math.abs(entity.kineticOutputRate - entity.lastSyncedRate) >= 5) {
                entity.lastSyncedRate = entity.kineticOutputRate;
                world.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
            }
        }
        if (!entity.isNonEuBlock()) {
            WorldEnergyNetworks1201.get(world).networkFor(pos);
        }
        long curEnergy = entity.storedEnergy();
        int curHeat = entity.heatNode.buffer();
        int curKin = entity.kineticNode.buffer();
        long curIn = entity.fluidTank.getAmount();
        long curOut = entity.fluidOutputTank.getAmount();
        double curBoilerTemp = entity.boiler.temperature();
        int curBoilerCalc = entity.boiler.calcification();
        double curBoilerHeat = entity.boiler.heatBuffer();
        boolean curBoilerDry = entity.boiler.wasDry();
        if (active || curEnergy != entity.prevMarkEnergy || entity.burnTicks != entity.prevMarkBurn
                || curHeat != entity.prevMarkHeat || curKin != entity.prevMarkKinetic
                || curIn != entity.prevMarkInFluid || curOut != entity.prevMarkOutFluid
                || Double.compare(curBoilerTemp, entity.prevMarkBoilerTemp) != 0
                || curBoilerCalc != entity.prevMarkBoilerCalc
                || Double.compare(curBoilerHeat, entity.prevMarkBoilerHeat) != 0
                || curBoilerDry != entity.prevMarkBoilerDry
                || Double.compare(entity.stirlingCoolantAccum, entity.prevMarkStirlingCoolant) != 0
                || Double.compare(entity.waterEuAccum, entity.prevMarkWaterEu) != 0
                || Double.compare(entity.stirlingEuAccum, entity.prevMarkStirlingEu) != 0
                || Double.compare(entity.kineticEuAccum, entity.prevMarkKineticEu) != 0) {
            entity.prevMarkEnergy = curEnergy;
            entity.prevMarkBurn = entity.burnTicks;
            entity.prevMarkHeat = curHeat;
            entity.prevMarkKinetic = curKin;
            entity.prevMarkInFluid = curIn;
            entity.prevMarkOutFluid = curOut;
            entity.prevMarkBoilerTemp = curBoilerTemp;
            entity.prevMarkBoilerCalc = curBoilerCalc;
            entity.prevMarkBoilerHeat = curBoilerHeat;
            entity.prevMarkBoilerDry = curBoilerDry;
            entity.prevMarkStirlingCoolant = entity.stirlingCoolantAccum;
            entity.prevMarkWaterEu = entity.waterEuAccum;
            entity.prevMarkStirlingEu = entity.stirlingEuAccum;
            entity.prevMarkKineticEu = entity.kineticEuAccum;
            entity.setChanged();
        }
    }

    private boolean tickCoalGenerator() {
        if (burnTicks <= 0 && node.available() < spec.buffer()) startFuel();
        boolean producing = burnTicks > 0;
        if (producing) burnTicks--;
        node.setProductionMultiplier(scalePercent(
                Ic2Config1201.get().coalFactor() * Ic2Config1201.get().globalEuGenerationFactor()));
        node.tick(producing);
        return producing;
    }

    private boolean tickGeothermalGenerator() {
        long availMb = TagRecipeResolver1201.isLava(fluidTank.getResource())
                ? fluidTank.getAmount() / DROPLETS_PER_MB : 0L;
        if (burnTicks <= 0 && node.available() < spec.buffer()) {
            long batchMb = Math.min(20L, availMb);
            if (batchMb >= 1L) {
                long extractDrops = batchMb * DROPLETS_PER_MB;
                try (Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.extract(fluidTank.getResource(), extractDrops, tx) == extractDrops) {
                        tx.commit();
                        int ticks = (int) batchMb;
                        burnTicks = ticks;
                        totalBurnTicks = ticks;
                    }
                }
            } else {
                startLava();
            }
        }
        boolean producing = burnTicks > 0;
        if (producing) burnTicks--;
        node.setProductionMultiplier(scalePercent(
                Ic2Config1201.get().geothermalFactor() * Ic2Config1201.get().globalEuGenerationFactor()));
        node.tick(producing);
        return producing;
    }

    private boolean tickSemifluidGenerator() {
        int euRate = 0;
        long fluidPer20t = 10L * DROPLETS_PER_MB;
        if (burnTicks <= 0 && node.available() < spec.buffer()
                && !fluidTank.getResource().isBlank() && fluidTank.getAmount() >= fluidPer20t) {
            FluidVariant res = fluidTank.getResource();
            int rate = TagRecipeResolver1201.isFluid(res, TagRecipeResolver1201.FLUID_BIOGAS)
                    || TagRecipeResolver1201.isFluid(res, TagRecipeResolver1201.FLUID_BIOFUEL)
                    || TagRecipeResolver1201.isFluid(res, TagRecipeResolver1201.FLUID_DIESEL) ? 16
                    : (TagRecipeResolver1201.isFluid(res, TagRecipeResolver1201.FLUID_BIOMASS)
                    || TagRecipeResolver1201.isFluid(res, TagRecipeResolver1201.FLUID_CREOSOTE)
                    || TagRecipeResolver1201.isFluid(res, TagRecipeResolver1201.FLUID_CRUDE_OIL) ? 8 : 0);
            if (rate > 0) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.extract(fluidTank.getResource(), fluidPer20t, tx) == fluidPer20t) {
                        tx.commit();
                        burnTicks = 20;
                        totalBurnTicks = 20;
                        semifluidRate = rate;
                    }
                }
            }
        }
        boolean producing = burnTicks > 0;
        if (producing) {
            burnTicks--;
            euRate = semifluidRate > 0 ? semifluidRate : 16;
            node.setProductionMultiplier(clampMultiplier((euRate * 100.0 / Math.max(1L, spec.euPerTick()))
                    * Ic2Config1201.get().semifluidFactor() * Ic2Config1201.get().globalEuGenerationFactor()));
        }
        node.tick(producing);
        return producing;
    }

    private boolean tickSolarGenerator(Level world, BlockPos pos) {
        boolean noPrecip = world.getBiome(pos).value().getPrecipitationAt(pos.above(), 63) == Biome.Precipitation.NONE;
        boolean precipBlocked = world.isRaining() && !noPrecip;
        long tod = world.getOverworldClockTime() % 24000L;
        boolean daylight = world.isBrightOutside() || (noPrecip && world.isThundering() && (tod < 12542L || tod >= 23460L));
        boolean producing = world.dimensionType().hasSkyLight()
                && daylight && !precipBlocked && world.canSeeSky(pos.above());
        node.setProductionMultiplier(scalePercent(
                Ic2Config1201.get().solarFactor() * Ic2Config1201.get().globalEuGenerationFactor()));
        node.tick(producing);
        return producing;
    }

    private boolean tickWaterGenerator(Level world, BlockPos pos) {
        if (burnTicks <= 0 && node.available() < spec.buffer()) {
            ItemStack fuel = slots[FUEL_SLOT];
            if (!fuel.isEmpty()) {
                if (fuel.is(Items.WATER_BUCKET) && storeContainer(Items.BUCKET)) {
                    fuel.shrink(1);
                    if (fuel.isEmpty()) slots[FUEL_SLOT] = ItemStack.EMPTY;
                    burnTicks = 500;
                    totalBurnTicks = 500;
                } else if (fuel.getItem() instanceof FluidCellItem1201
                        && FluidCellItem1201.fluid(fuel).isOf(Fluids.WATER)) {
                    int mb = FluidCellItem1201.amountMb(fuel);
                    int ticks = mb / 2;
                    if (ticks > 0) {
                        Item ret = fuel.is(ModItems1201.byId("universal_fluid_cell"))
                                ? ModItems1201.byId("universal_fluid_cell")
                                : (fuel.is(ModItems1201.byId("fluid_cell"))
                                ? ModItems1201.byId("fluid_cell") : ModItems1201.byId("empty_cell"));
                        if (ret != null && storeContainer(ret)) {
                            fuel.shrink(1);
                            if (fuel.isEmpty()) slots[FUEL_SLOT] = ItemStack.EMPTY;
                            burnTicks = ticks;
                            totalBurnTicks = ticks;
                        }
                    }
                }
            }
        }
        if (burnTicks > 0) {
            burnTicks--;
            node.setProductionMultiplier(scalePercent(
                    2.0 * Ic2Config1201.get().waterFactor() * Ic2Config1201.get().globalEuGenerationFactor()));
            node.tick(true);
            return true;
        }
        int waterBlocks = countWaterBlocks(world, pos);
        if (waterBlocks > 0) {
            if (node.available() < spec.buffer()) {
                waterEuAccum += Math.min(0.25, 0.01 * waterBlocks)
                        * Ic2Config1201.get().waterFactor() * Ic2Config1201.get().globalEuGenerationFactor();
                long whole = (long) waterEuAccum;
                if (whole > 0L) {
                    node.produce(whole);
                    waterEuAccum -= whole;
                }
            }
            node.tick(false);
            return true;
        }
        node.tick(false);
        return false;
    }

    private boolean tickWindGenerator(Level world, BlockPos pos) {
        if (!world.dimensionType().hasSkyLight() || pos.getY() <= 64 || !world.canSeeSky(pos.above())) {
            windStrengthInt = 0;
            node.tick(false);
            return false;
        }
        long now = world.getGameTime();
        if (lastWindScanTime == Long.MIN_VALUE || now < lastWindScanTime || now - lastWindScanTime >= 20L) {
            cachedWindObstructions = countWindObstructions(world, pos);
            lastWindScanTime = now;
        }
        double clearFactor = Math.max(0.0, 1.0 - (cachedWindObstructions / 150.0));
        int mult = GeneratorCatalog.windProductionMultiplier(pos.getY(), true);
        double weatherBonus = world.isThundering() ? 1.5 : (world.isRaining() ? 1.2 : 1.0);
        double scaledMult = mult * clearFactor * weatherBonus;
        windStrengthInt = (int) Math.round(scaledMult);
        int pct = clampMultiplier(
                scaledMult * Ic2Config1201.get().windFactor() * Ic2Config1201.get().globalEuGenerationFactor());
        boolean producing = pct >= 50;
        node.setProductionMultiplier(pct);
        node.tick(producing);
        return producing;
    }

    private boolean tickRtGenerator() {
        int pellets = countItem("radioisotope_heat_generator_pellet");
        if (pellets <= 0) {
            node.tick(false);
            return false;
        }
        int capped = Math.min(6, pellets);
        long euPerTick = (1L << (capped - 1));
        int pct = clampMultiplier(euPerTick * 100.0
                * Ic2Config1201.get().rtgFactor() * Ic2Config1201.get().globalEuGenerationFactor());
        node.setProductionMultiplier(pct);
        node.tick(true);
        return true;
    }

    private boolean tickStirlingGenerator(Level world, BlockPos pos) {
        if (node.available() >= spec.buffer()) {
            lastStirlingHeatInput = 0;
            node.tick(false);
            return false;
        }
        int reqHu = (int) Math.min(100L, Math.max(0L, (spec.buffer() - node.available()) * 2L));
        if (reqHu <= 0) {
            lastStirlingHeatInput = 0;
            node.tick(false);
            return false;
        }
        int hu = HeatSourceProvider1201.pullFromSide(world, pos, facing(), reqHu);
        lastStirlingHeatInput = hu;
        if (hu <= 0) {
            node.tick(false);
            return false;
        }
        double eu = (hu / 2.0)
                * Ic2Config1201.get().stirlingFactor() * Ic2Config1201.get().globalEuGenerationFactor();
        stirlingEuAccum += eu;
        long whole = (long) stirlingEuAccum;
        if (whole > 0L) {
            node.produce(whole);
            stirlingEuAccum -= whole;
        }
        node.tick(false);
        return eu > 0.0;
    }

    private boolean tickKineticGenerator(Level world, BlockPos pos) {
        if (node.available() >= spec.buffer()) {
            lastKineticInput = 0;
            node.tick(false);
            return false;
        }
        int needKu = (int) Math.min(1000L, Math.max(4L, (spec.buffer() - node.available()) * 4L));
        int ku = KineticSourceProvider1201.pullFromSide(world, pos, facing(), needKu);
        lastKineticInput = ku;
        if (ku <= 0) {
            if (node.available() <= 32L) {
                kineticPacketLimit = 32L;
                node.setPacketLimitOverride(32L);
            }
            node.tick(false);
            return false;
        }
        double euExact = (ku / 4.0)
                * Ic2Config1201.get().kineticFactor() * Ic2Config1201.get().globalEuGenerationFactor();
        kineticEuAccum += euExact;
        long whole = (long) kineticEuAccum;
        if (whole <= 0L) {
            node.tick(false);
            return euExact > 0.0;
        }
        kineticEuAccum -= whole;
        long pktTier = whole <= 32L ? 32L : (whole <= 128L ? 128L : 512L);
        kineticPacketLimit = pktTier;
        node.setPacketLimitOverride(pktTier);
        node.produce(whole);
        return true;
    }

    private boolean tickSolidHeatGenerator() {
        if (burnTicks <= 0 && heatNode.buffer() < heatNode.capacity() && canStoreAshes()) {
            int before = burnTicks;
            startFuel();
            if (burnTicks > before && burnTicks > 0) {
                pendingAshes = true;
            }
        }
        boolean producing = burnTicks > 0;
        if (producing) {
            burnTicks--;
            heatNode.addHeat(20);
            if (burnTicks == 0 && pendingAshes) {
                if (level != null && level.getRandom().nextBoolean()) {
                    if (storeContainer(ModItems1201.byId("ashes"))) {
                        pendingAshes = false;
                    }
                } else {
                    pendingAshes = false;
                }
            }
        }
        return producing;
    }

    private boolean canStoreAshes() {
        ItemStack cont = slots[CONTAINER_SLOT];
        if (cont.isEmpty()) return true;
        Item ashes = ModItems1201.byId("ashes");
        return ashes != null && cont.is(ashes) && cont.getCount() < cont.getMaxStackSize();
    }

    private boolean tickFluidHeatGenerator() {
        long fluidPer20t = 20L * DROPLETS_PER_MB;
        if (burnTicks <= 0 && heatNode.buffer() < heatNode.capacity()
                && !fluidTank.getResource().isBlank() && fluidTank.getAmount() >= fluidPer20t) {
            FluidVariant res = fluidTank.getResource();
            int rate = TagRecipeResolver1201.isFluid(res, TagRecipeResolver1201.FLUID_BIOGAS)
                    || TagRecipeResolver1201.isFluid(res, TagRecipeResolver1201.FLUID_BIOFUEL)
                    || TagRecipeResolver1201.isFluid(res, TagRecipeResolver1201.FLUID_DIESEL) ? 32
                    : (TagRecipeResolver1201.isLava(res) ? 20
                    : (TagRecipeResolver1201.isFluid(res, TagRecipeResolver1201.FLUID_CREOSOTE)
                    || TagRecipeResolver1201.isFluid(res, TagRecipeResolver1201.FLUID_BIOMASS)
                    || TagRecipeResolver1201.isFluid(res, TagRecipeResolver1201.FLUID_CRUDE_OIL) ? 16 : 0));
            if (rate > 0) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.extract(fluidTank.getResource(), fluidPer20t, tx) == fluidPer20t) {
                        tx.commit();
                        burnTicks = 20;
                        totalBurnTicks = 20;
                        fluidHeatRate = rate;
                    }
                }
            }
        }
        boolean producing = burnTicks > 0;
        if (producing) {
            burnTicks--;
            heatNode.addHeat(fluidHeatRate > 0 ? fluidHeatRate : 20);
        }
        return producing;
    }

    private boolean tickElectricHeatGenerator() {
        if (heatNode.buffer() >= heatNode.capacity()) return false;
        int coils = Math.min(10, countItem("coil"));
        if (coils <= 0) return false;
        int room = Math.max(0, heatNode.capacity() - heatNode.buffer());
        long maxEu = Math.min(coils * 10L, room);
        long affordable = consumerNode.buffer().stored();
        long spend = Math.min(maxEu, affordable);
        if (spend <= 0L) return false;
        long spent = consumerNode.buffer().extract(spend);
        if (spent > 0) {
            heatNode.addHeat((int) spent);
            return true;
        }
        return false;
    }

    private boolean tickRtHeatGenerator() {
        int pellets = countItem("radioisotope_heat_generator_pellet");
        if (pellets <= 0 || heatNode.buffer() >= heatNode.capacity()) return false;
        int hu = 1 << Math.min(6, pellets);
        heatNode.addHeat(hu);
        return true;
    }

    public record WindReading(boolean openSky, boolean frontBlocked, int frontSolid, double clearance, double wind) { }

    public static WindReading measureKineticWind(Level world, BlockPos pos, Direction front) {
        if (world == null || pos == null || front == null) {
            return new WindReading(false, true, 0, 0.25, 0.0);
        }
        boolean openSky = world.dimensionType().hasSkyLight()
                && (world.canSeeSky(pos.above()) || world.canSeeSky(pos.relative(front)));
        if (!openSky) {
            return new WindReading(false, false, 0, 0.25, 0.0);
        }
        BlockPos hubFront = pos.relative(front);
        boolean frontBlocked = world.hasChunkAt(hubFront)
                && world.getBlockState(hubFront).isSolidRender();
        int frontSolid = 0;
        Direction perp = front.getClockWise();
        for (int dy = 0; dy <= 1; dy++) {
            for (int dSide = -1; dSide <= 1; dSide++) {
                if (dy == 0 && dSide == 0) continue;
                BlockPos checkPos = hubFront.offset(perp.getStepX() * dSide, dy, perp.getStepZ() * dSide);
                if (world.hasChunkAt(checkPos) && world.getBlockState(checkPos).isSolidRender()) {
                    frontSolid++;
                }
            }
        }
        double clearance = Math.max(0.25, 1.0 - frontSolid * 0.12);
        double weather = world.isThundering() ? 1.5 : (world.isRaining() ? 1.25 : 1.0);
        double heightAboveSea = Math.max(0.0, pos.getY() - 60);
        double wind = (14.0 + Math.min(66.0, heightAboveSea * 0.6)) * weather * clearance;
        return new WindReading(true, frontBlocked, frontSolid, clearance, wind);
    }

    private boolean tickWindKineticGenerator(Level world, BlockPos pos) {
        kineticOutputRate = 0;
        windStrengthInt = 0;
        requiredWindInt = 0;
        RotorSpec rotor = findRotor(RotorSpec.Kind.WIND);
        if (rotor == null) {
            kineticStatusCode = 1;
            return false;
        }
        requiredWindInt = (int) Math.ceil(rotor.minWind());
        WindReading reading = measureKineticWind(world, pos, facing());
        if (!reading.openSky()) {
            kineticStatusCode = 2;
            return false;
        }
        if (reading.frontBlocked()) {
            kineticStatusCode = 3;
            return false;
        }
        double wind = reading.wind();
        windStrengthInt = (int) Math.round(wind);
        if (wind < rotor.minWind()) {
            kineticStatusCode = 4;
            return false;
        }
        int ku = Math.max(1, (int) Math.round(Math.min(wind, rotor.maxWind()) * rotor.efficiency() * 8.0));
        kineticOutputRate = ku;
        kineticStatusCode = 0;
        if (kineticNode.buffer() < kineticNode.capacity()) {
            kineticNode.addKinetic(ku);
            if (world.getGameTime() % 32L == 0L) {
                damageRotorSlot(wind > rotor.maxWind() ? 4 : 1);
            }
        }
        return true;
    }

    private boolean tickWaterKineticGenerator(Level world, BlockPos pos) {
        kineticOutputRate = 0;
        windStrengthInt = 0;
        requiredWindInt = 0;
        RotorSpec rotor = findRotor(RotorSpec.Kind.WATER);
        if (rotor == null) {
            kineticStatusCode = 1;
            return false;
        }
        if (!isWaterAdjacent(world, pos)) {
            kineticStatusCode = 5;
            return false;
        }
        boolean inOcean = world.getBiome(pos).is(BiomeTags.IS_OCEAN);
        boolean inRiverOrOcean = inOcean || world.getBiome(pos).is(BiomeTags.IS_RIVER);
        if (!inRiverOrOcean) {
            kineticStatusCode = 6;
            return false;
        }
        int ku = Math.round((float) (200.0 * rotor.efficiency()));
        kineticOutputRate = ku;
        kineticStatusCode = 0;
        if (kineticNode.buffer() < kineticNode.capacity()) {
            kineticNode.addKinetic(ku);
            if (world.getGameTime() % 20L == 0L) {
                damageRotorSlot(1);
            }
        }
        return ku > 0;
    }

    private boolean tickSteamKineticGenerator() {
        kineticOutputRate = 0;
        RotorSpec turbine = findRotor(RotorSpec.Kind.STEAM);
        long steamPerTick = 100L * DROPLETS_PER_MB;
        if (turbine == null || fluidTank.isResourceBlank() || fluidTank.getAmount() < steamPerTick) return false;
        boolean superheated = TagRecipeResolver1201.isFluid(fluidTank.getResource(), TagRecipeResolver1201.FLUID_SUPERHEATED_STEAM);
        if (!superheated && !TagRecipeResolver1201.isFluid(fluidTank.getResource(), TagRecipeResolver1201.FLUID_STEAM)) return false;
        int ku = superheated ? 200 : 100;
        if (kineticNode.space() < ku) return false;
        FluidVariant exhaust = FluidVariant.of(BuiltInRegistries.FLUID.getValue(Identifier.fromNamespaceAndPath("ic2port",
                superheated ? "steam" : "distilled_water")));
        long exhaustDrops = (superheated ? 100L : 1L) * DROPLETS_PER_MB;
        try (Transaction tx = Transaction.openOuter()) {
            long extracted = fluidTank.extract(fluidTank.getResource(), steamPerTick, tx);
            long exhaustInserted = fluidOutputTank.insert(exhaust, exhaustDrops, tx);
            if (extracted == steamPerTick && exhaustInserted == exhaustDrops) {
                tx.commit();
                kineticOutputRate = ku;
                kineticNode.addKinetic(ku);
                if (level != null && level.getGameTime() % 20L == 0L) {
                    damageRotorSlot(superheated ? 1 : 2);
                }
                return true;
            }
        }
        return false;
    }

    private boolean tickElectricKineticGenerator() {
        kineticOutputRate = 0;
        if (kineticNode.buffer() >= kineticNode.capacity()) return false;
        int motors = Math.min(10, countItem("electric_motor"));
        if (motors <= 0) return false;
        long roomEu = Math.max(0L, (kineticNode.capacity() - kineticNode.buffer() + 3L) / 4L);
        long maxEuCost = Math.min(motors * 25L, Math.max(0L, roomEu));
        long affordable = consumerNode.buffer().stored();
        long euCost = Math.min(maxEuCost, affordable);
        if (euCost <= 0L) return false;
        long spent = consumerNode.buffer().extract(euCost);
        if (spent > 0) {
            int ku = (int) (spent * 4L);
            kineticOutputRate = ku;
            kineticNode.addKinetic(ku);
            return true;
        }
        return false;
    }

    private boolean tickStirlingKineticGenerator(Level world, BlockPos pos) {
        int space = kineticNode.space();
        if (space < 2) return false;
        Fluid hotCoolantFluid = BuiltInRegistries.FLUID.getValue(Identifier.parse("ic2port:hot_coolant"));
        if (hotCoolantFluid == Fluids.EMPTY) return false;
        if (fluidTank.isResourceBlank()
                || !TagRecipeResolver1201.isFluid(fluidTank.getResource(), TagRecipeResolver1201.FLUID_COOLANT)
                || fluidTank.getAmount() < DROPLETS_PER_MB) {
            return false;
        }
        FluidVariant hotVariant = FluidVariant.of(hotCoolantFluid);
        long freeHotMb = (fluidOutputTank.getCapacity() - fluidOutputTank.getAmount()) / DROPLETS_PER_MB;
        if (freeHotMb < 1L || (!fluidOutputTank.isResourceBlank() && !fluidOutputTank.getResource().equals(hotVariant))) {
            return false;
        }
        int maxHu = Math.min(100, space / 2);
        int hu = HeatSourceProvider1201.pullFromSide(world, pos, facing(), maxHu);
        if (hu < 1) return false;
        stirlingCoolantAccum += hu / 20.0;
        long wantMb = (long) stirlingCoolantAccum;
        int effectiveHu = hu;
        if (wantMb > 0L) {
            long moveMb = Math.min(fluidTank.getAmount() / DROPLETS_PER_MB, Math.min(freeHotMb, wantMb));
            long movedMb = 0L;
            long moveDrops = moveMb * DROPLETS_PER_MB;
            if (moveDrops > 0L) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.extract(fluidTank.getResource(), moveDrops, tx) == moveDrops
                            && fluidOutputTank.insert(hotVariant, moveDrops, tx) == moveDrops) {
                        tx.commit();
                        movedMb = moveMb;
                        stirlingCoolantAccum -= moveMb;
                    }
                }
            }
            if (movedMb == 0L) {
                stirlingCoolantAccum = Math.min(stirlingCoolantAccum, 0.9999);
                return false;
            }
            if (movedMb < wantMb) {
                effectiveHu = Math.max(1, (int) Math.round(hu * ((double) movedMb / wantMb)));
                stirlingCoolantAccum = 0.0;
            }
        }
        kineticNode.addKinetic(effectiveHu * 2);
        return true;
    }

    private boolean tickManualKineticGenerator() {
        if (manualCrankTicks > 0) {
            manualCrankTicks--;
            return true;
        }
        return kineticNode.buffer() > 0;
    }

    private boolean isBoilerOwnerOffline(Level world) {
        if (ownerUuid == null) return false;
        if (world instanceof net.minecraft.server.level.ServerLevel sw && sw.getServer() != null) {
            return sw.getServer().getPlayerList().getPlayer(ownerUuid) == null;
        }
        return true;
    }

    private boolean triggerBoilerExplosion(Level world, BlockPos pos) {
        if (!Ic2Config1201.get().enableSteamBoilerExplosions()) return false;
        Player owner = null;
        if (ownerUuid != null && world instanceof net.minecraft.server.level.ServerLevel sw && sw.getServer() != null) {
            owner = sw.getServer().getPlayerList().getPlayer(ownerUuid);
        }
        if (ownerUuid != null && owner == null) {
            return false;
        }
        if (owner != null) {
            if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, owner, pos)) {
                return false;
            }
        } else if (world instanceof net.minecraft.server.level.ServerLevel sw
                && com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201.isWithinSpawnProtection(sw, pos)) {
            return false;
        }
        exploded = true;
        world.removeBlock(pos, false);
        com.ic2port.fabric.v26.special.ExplosiveEntity1201.createProtectedExplosion(
                world, owner, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                10.0f, 0.1f, 1.0f, false);
        return true;
    }

    private boolean tickSteamGenerator(Level world, BlockPos pos) {
        long freeOutMb = (fluidOutputTank.getCapacity() - fluidOutputTank.getAmount()) / DROPLETS_PER_MB;
        FluidVariant res = fluidTank.getResource();
        boolean distilled = TagRecipeResolver1201.isFluid(res, TagRecipeResolver1201.FLUID_DISTILLED_WATER);
        boolean isWater = !fluidTank.isResourceBlank() && (distilled || TagRecipeResolver1201.isWater(res));
        if (freeOutMb < 100L) {
            lastSteamHeatInput = 0;
            boiler.coolIdle();
            return false;
        }
        long waterAvailMb = isWater ? Math.min(fluidTank.getAmount() / DROPLETS_PER_MB, freeOutMb / 100L) : 0L;
        if (!fluidOutputTank.isResourceBlank()) {
            String outPath = BuiltInRegistries.FLUID.getKey(fluidOutputTank.getResource().getFluid()).getPath();
            boolean wantSuperheated = boiler.isSuperheated();
            if ((wantSuperheated && !"superheated_steam".equals(outPath))
                    || (!wantSuperheated && !"steam".equals(outPath))) {
                lastSteamHeatInput = 0;
                boiler.coolIdle();
                return false;
            }
        }
        int wantedHu = boiler.maxUsefulHeatInputHu(waterAvailMb);
        if (wantedHu > 0 && waterAvailMb > 0L) {
            SteamBoilerState preview = boiler.snapshot();
            SteamBoilerState.StepResult previewStep = preview.tick(wantedHu, waterAvailMb, distilled);
            if (previewStep.steamProduced() > 0L) {
                Fluid targetFluid = BuiltInRegistries.FLUID.getValue(Identifier.fromNamespaceAndPath("ic2port",
                    previewStep.superheated() ? "superheated_steam" : "steam"));
                if (targetFluid == Fluids.EMPTY) {
                    lastSteamHeatInput = 0;
                    boiler.coolIdle();
                    return false;
                }
                FluidVariant targetVariant = FluidVariant.of(targetFluid);
                long targetDrops = previewStep.steamProduced() * DROPLETS_PER_MB;
                if ((!fluidOutputTank.isResourceBlank() && !fluidOutputTank.getResource().equals(targetVariant))
                        || fluidOutputTank.getCapacity() - fluidOutputTank.getAmount() < targetDrops) {
                    lastSteamHeatInput = 0;
                    boiler.coolIdle();
                    return false;
                }
            }
        }
        int hu = wantedHu > 0 ? HeatSourceProvider1201.pullAdjacentHeat(world, pos, wantedHu) : 0;
        lastSteamHeatInput = hu;

        SteamBoilerState snap = boiler.snapshot();
        SteamBoilerState.StepResult step = boiler.tick(hu, waterAvailMb, distilled);
        if (step.explosion()) {
            if (triggerBoilerExplosion(world, pos)) {
                return false;
            }
            if (Ic2Config1201.get().enableSteamBoilerExplosions() && isBoilerOwnerOffline(world)) {
                boiler.setWasDry(true);
                return false;
            }
        }
        if (step.waterConsumed() > 0 || step.steamProduced() > 0) {
            Fluid outFluid = BuiltInRegistries.FLUID.getValue(Identifier.fromNamespaceAndPath("ic2port",
                    step.superheated() ? "superheated_steam" : "steam"));
            long waterDrops = step.waterConsumed() * DROPLETS_PER_MB;
            long steamDrops = step.steamProduced() * DROPLETS_PER_MB;
            try (Transaction tx = Transaction.openOuter()) {
                long w = waterDrops > 0
                        ? fluidTank.extract(fluidTank.getResource(), waterDrops, tx) : 0L;
                long s = steamDrops > 0
                        ? fluidOutputTank.insert(FluidVariant.of(outFluid), steamDrops, tx) : 0L;
                if (w == waterDrops && s == steamDrops && s > 0L) {
                    tx.commit();
                    return true;
                }
            }
            boiler.restoreFrom(snap);
            return false;
        }
        return hu > 0;
    }

    private boolean tickSteamEngine() {
        long steamPerTick = 50L * DROPLETS_PER_MB;
        if (fluidTank.isResourceBlank() || fluidTank.getAmount() < steamPerTick) {
            return false;
        }
        boolean superheated = TagRecipeResolver1201.isFluid(fluidTank.getResource(), TagRecipeResolver1201.FLUID_SUPERHEATED_STEAM);
        if (!superheated && !TagRecipeResolver1201.isFluid(fluidTank.getResource(), TagRecipeResolver1201.FLUID_STEAM)) {
            return false;
        }
        int ku = superheated ? 100 : 50;
        if (kineticNode.space() < ku) {
            return false;
        }
        try (Transaction tx = Transaction.openOuter()) {
            if (fluidTank.extract(fluidTank.getResource(), steamPerTick, tx) == steamPerTick) {
                tx.commit();
                kineticNode.addKinetic(ku);
                return true;
            }
        }
        return false;
    }

    private boolean tickSteamRepressurizer(Level world, BlockPos pos) {
        if (fluidTank.isResourceBlank()) return false;
        if (!TagRecipeResolver1201.isFluid(fluidTank.getResource(), TagRecipeResolver1201.FLUID_STEAM)) return false;
        long availMb = fluidTank.getAmount() / DROPLETS_PER_MB;
        long freeOutMb = (fluidOutputTank.getCapacity() - fluidOutputTank.getAmount()) / DROPLETS_PER_MB;
        int maxBatches = (int) Math.min(50L, Math.min(availMb, freeOutMb));
        if (maxBatches <= 0) return false;
        FluidVariant superSteam = FluidVariant.of(BuiltInRegistries.FLUID.getValue(Identifier.fromNamespaceAndPath("ic2port", "superheated_steam")));
        if (!fluidOutputTank.isResourceBlank() && !fluidOutputTank.getResource().equals(superSteam)) return false;
        int hu = HeatSourceProvider1201.pullAdjacentHeat(world, pos, maxBatches);
        if (hu <= 0) return false;
        long convDrops = (long) hu * DROPLETS_PER_MB;
        try (Transaction tx = Transaction.openOuter()) {
            if (fluidTank.extract(fluidTank.getResource(), convDrops, tx) == convDrops
                    && fluidOutputTank.insert(superSteam, convDrops, tx) == convDrops) {
                tx.commit();
                return true;
            }
        }
        return false;
    }

    private void dischargeSlotBattery() {
        long room = consumerNode.buffer().capacity() - consumerNode.buffer().stored();
        if (room <= 0) return;
        ItemStack st = slots[EXTRA_SLOT_START];
        if (st.isEmpty() || !ChargeableItem1201.isDischargeable(st)) return;
        if (ChargeableItem1201.capacityOf(st) > 0L
                && ChargeableItem1201.tierOf(st).level() > consumerNode.tier().level()) return;
        long pulled = ChargeableItem1201.discharge(st, VoltageTier.HV.packetLimit(), room, consumerNode.buffer().capacity());
        if (pulled > 0) {
            if (st.isEmpty()) slots[EXTRA_SLOT_START] = ItemStack.EMPTY;
            consumerNode.buffer().insert(pulled);
        }
    }

    private void chargeSlotBattery() {
        long avail = node.available();
        if (avail <= 0) return;
        boolean isCreative = "creative_generator".equals(generatorId);
        long maxRate = isCreative ? Math.max(node.packetLimit(), 8192L) : node.packetLimit();
        for (int s : new int[]{CONTAINER_SLOT, EXTRA_SLOT_START}) {
            ItemStack st = slots[s];
            if (st.isEmpty() || ChargeableItem1201.capacityOf(st) <= 0) continue;
            if (!isCreative && ChargeableItem1201.tierOf(st).level() > node.tier().level()) continue;
            long maxSend = Math.min(avail, maxRate);
            if (isCreative) {
                long charged = ChargeableItem1201.insert(st, maxSend);
                if (charged > 0) setChanged();
                continue;
            }
            long offered = node.offer(maxSend);
            if (offered > 0) {
                long charged = ChargeableItem1201.insert(st, offered);
                if (charged < offered) {
                    node.refund(offered - charged);
                }
                avail = node.available();
                if (avail <= 0) break;
            }
        }
    }

    private void drainFluidInputItem() {
        if (!usesFluids() || slots[FUEL_SLOT].isEmpty()) return;
        ItemStack stack = slots[FUEL_SLOT];
        if (stack.getItem() instanceof BucketItem) {
            Fluid f = resolveBucketFluid(stack);
            FluidVariant fv = f != Fluids.EMPTY ? FluidVariant.of(f) : FluidVariant.blank();
            if (!fv.isBlank() && acceptsFluidVariant(fv) && storeContainer(Items.BUCKET)) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.insert(fv, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                        tx.commit();
                        stack.shrink(1);
                        if (stack.isEmpty()) slots[FUEL_SLOT] = ItemStack.EMPTY;
                        return;
                    }
                }
                removeContainer(Items.BUCKET);
            }
        } else if (stack.is(ModItems1201.byId("biofuel_cell"))) {
            Fluid biogas = BuiltInRegistries.FLUID.getValue(Identifier.parse("ic2port:biogas"));
            FluidVariant fv = biogas != Fluids.EMPTY ? FluidVariant.of(biogas) : FluidVariant.blank();
            Item emptyCell = ModItems1201.byId("empty_cell");
            if (!fv.isBlank() && acceptsFluidVariant(fv) && emptyCell != null) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.insert(fv, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET
                            && storeContainer(emptyCell)) {
                        tx.commit();
                        stack.shrink(1);
                        if (stack.isEmpty()) slots[FUEL_SLOT] = ItemStack.EMPTY;
                    }
                }
            }
        } else if (stack.getItem() instanceof FluidCellItem1201) {
            FluidVariant fv = FluidCellItem1201.fluid(stack);
            int mb = FluidCellItem1201.amountMb(stack);
            long addDrops = (long) mb * DROPLETS_PER_MB;
            if (!fv.isBlank() && mb > 0 && acceptsFluidVariant(fv)) {
                Item univ = ModItems1201.byId("universal_fluid_cell");
                Item generic = ModItems1201.byId("fluid_cell");
                Item returnItem = (univ != null && stack.is(univ)) ? univ
                        : ((generic != null && stack.is(generic)) ? generic : ModItems1201.byId("empty_cell"));
                try (Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.insert(fv, addDrops, tx) == addDrops
                            && returnItem != null && storeContainer(returnItem)) {
                        tx.commit();
                        stack.shrink(1);
                        if (stack.isEmpty()) slots[FUEL_SLOT] = ItemStack.EMPTY;
                    }
                }
            }
        }
    }

    /** Direct player fluid interaction for fluid generators without a visible container slot. */
    public ItemStack interactFluidDirect(ItemStack stack) {
        if (!usesFluids() || stack.isEmpty()) return ItemStack.EMPTY;
        if (stack.getItem() instanceof BucketItem) {
            Fluid f = resolveBucketFluid(stack);
            FluidVariant fv = f != Fluids.EMPTY ? FluidVariant.of(f) : FluidVariant.blank();
            if (!fv.isBlank() && acceptsFluidVariant(fv)) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.insert(fv, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                        tx.commit();
                        setChanged();
                        return new ItemStack(Items.BUCKET);
                    }
                }
            }
        } else if (stack.is(ModItems1201.byId("biofuel_cell"))) {
            Fluid biogas = BuiltInRegistries.FLUID.getValue(Identifier.parse("ic2port:biogas"));
            FluidVariant fv = biogas != Fluids.EMPTY ? FluidVariant.of(biogas) : FluidVariant.blank();
            Item emptyCell = ModItems1201.byId("empty_cell");
            if (!fv.isBlank() && acceptsFluidVariant(fv) && emptyCell != null) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.insert(fv, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                        tx.commit();
                        setChanged();
                        return new ItemStack(emptyCell);
                    }
                }
            }
        } else if (stack.getItem() instanceof FluidCellItem1201) {
            FluidVariant fv = FluidCellItem1201.fluid(stack);
            int mb = FluidCellItem1201.amountMb(stack);
            long addDrops = (long) mb * DROPLETS_PER_MB;
            if (!fv.isBlank() && mb > 0 && acceptsFluidVariant(fv)) {
                Item univ = ModItems1201.byId("universal_fluid_cell");
                Item generic = ModItems1201.byId("fluid_cell");
                Item returnItem = (univ != null && stack.is(univ)) ? univ
                        : ((generic != null && stack.is(generic)) ? generic : ModItems1201.byId("empty_cell"));
                if (returnItem != null) {
                    try (Transaction tx = Transaction.openOuter()) {
                        if (fluidTank.insert(fv, addDrops, tx) == addDrops) {
                            tx.commit();
                            setChanged();
                            return new ItemStack(returnItem);
                        }
                    }
                }
            }
        }
        if (fluidOutputTank.isResourceBlank() || fluidOutputTank.getAmount() < FluidConstants.BUCKET) {
            return ItemStack.EMPTY;
        }
        FluidVariant fv = fluidOutputTank.getResource();
        boolean isBlankUniv = stack.is(ModItems1201.byId("universal_fluid_cell"))
                && FluidCellItem1201.fluid(stack).isBlank();
        boolean isBlankFluidCell = stack.is(ModItems1201.byId("fluid_cell"))
                && FluidCellItem1201.fluid(stack).isBlank();
        boolean isEmptyCell = stack.is(ModItems1201.byId("empty_cell"));
        boolean isEmptyBucket = stack.is(Items.BUCKET);
        if (!isBlankUniv && !isBlankFluidCell && !isEmptyCell && !isEmptyBucket) return ItemStack.EMPTY;
        ItemStack filled;
        if (isBlankUniv) {
            filled = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
            FluidCellItem1201.setFluid(filled, fv);
        } else if (isBlankFluidCell) {
            filled = new ItemStack(ModItems1201.byId("fluid_cell"));
            FluidCellItem1201.setFluid(filled, fv);
        } else if (isEmptyBucket) {
            String path = BuiltInRegistries.FLUID.getKey(fv.getFluid()).getPath();
            Item bucketItem = fv.getFluid() == Fluids.WATER ? Items.WATER_BUCKET
                    : (fv.getFluid() == Fluids.LAVA ? Items.LAVA_BUCKET
                    : BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("ic2port", path + "_bucket")));
            if (bucketItem == Items.AIR) return ItemStack.EMPTY;
            filled = new ItemStack(bucketItem);
        } else {
            filled = FluidCellItem1201.filledCell(fv);
        }
        if (filled.isEmpty()) return ItemStack.EMPTY;
        try (Transaction tx = Transaction.openOuter()) {
            if (fluidOutputTank.extract(fv, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                tx.commit();
                setChanged();
                return filled;
            }
        }
        return ItemStack.EMPTY;
    }

    private static Fluid resolveBucketFluid(ItemStack stack) {
        if (stack.is(Items.LAVA_BUCKET)) return Fluids.LAVA;
        if (stack.is(Items.WATER_BUCKET)) return Fluids.WATER;
        if (stack.is(Items.BUCKET)) return Fluids.EMPTY;
        Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String path = itemId.getPath();
        if (!path.endsWith("_bucket")) return Fluids.EMPTY;
        Identifier fluidId = Identifier.fromNamespaceAndPath(itemId.getNamespace(), path.substring(0, path.length() - 7));
        return BuiltInRegistries.FLUID.containsKey(fluidId) ? BuiltInRegistries.FLUID.getValue(fluidId) : Fluids.EMPTY;
    }

    private void pushOutputFluid(Level world, BlockPos pos) {
        if (fluidOutputTank.isResourceBlank() || fluidOutputTank.getAmount() <= 0) return;
        for (Direction dir : Direction.values()) {
            BlockPos adj = pos.relative(dir);
            if (!world.hasChunkAt(adj)) continue;
            Storage<FluidVariant> target = FluidStorage.SIDED.find(world, adj, dir.getOpposite());
            if (target == null || !target.supportsInsertion()) continue;
            try (Transaction tx = Transaction.openOuter()) {
                FluidVariant fv = fluidOutputTank.getResource();
                long avail = fluidOutputTank.getAmount();
                long inserted = target.insert(fv, Math.min(avail, FluidConstants.BUCKET), tx);
                if (inserted > 0 && fluidOutputTank.extract(fv, inserted, tx) == inserted) {
                    tx.commit();
                    if (fluidOutputTank.getAmount() <= 0) break;
                }
            }
        }
    }

    private int countItem(String itemId) {
        int count = 0;
        for (int i = 0; i < SIZE; i++) {
            ItemStack st = slots[i];
            if (!st.isEmpty() && BuiltInRegistries.ITEM.getKey(st.getItem()).getPath().equals(itemId)) {
                count += st.getCount();
            }
        }
        return count;
    }

    public boolean hasInstalledRotor() {
        for (int i : new int[]{FUEL_SLOT, EXTRA_SLOT_START}) {
            if (slots[i].isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(slots[i].getItem()).getPath();
            if (RotorSpec.find(id) != null) return true;
        }
        return false;
    }

    public String installedRotorMaterial() {
        for (int i : new int[]{FUEL_SLOT, EXTRA_SLOT_START}) {
            if (slots[i].isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(slots[i].getItem()).getPath();
            if (RotorSpec.find(id) != null) {
                if (id.contains("carbon")) return "carbon";
                if (id.contains("steel")) return "steel";
                if (id.contains("bronze")) return "bronze";
                if (id.contains("wood")) return "wood";
                return "iron";
            }
        }
        return generatorId.contains("water") ? "wood" : "iron";
    }

    public float rotorRadius() {
        RotorSpec rotor = findRotor(generatorId.contains("water") ? RotorSpec.Kind.WATER : RotorSpec.Kind.WIND);
        if (rotor != null) {
            return switch (rotor.radius()) {
                case 5 -> 1.25f;
                case 7 -> 1.65f;
                case 9 -> 2.0f;
                case 11 -> 2.4f;
                default -> 1.5f;
            };
        }
        return generatorId.contains("wind") ? 1.8f : 1.25f;
    }

    private RotorSpec findRotor(RotorSpec.Kind kind) {
        for (int i : new int[]{FUEL_SLOT, EXTRA_SLOT_START}) {
            if (slots[i].isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(slots[i].getItem()).getPath();
            if ("water_kinetic_generator".equals(generatorId) && "rotor_wood".equals(id)) {
                RotorSpec wr = RotorSpec.find(id);
                if (wr != null) return wr;
            }
            RotorSpec r = RotorSpec.find(id);
            if (r != null && (r.kind() == kind || (kind == RotorSpec.Kind.WATER && r.kind() == RotorSpec.Kind.WIND))) {
                return r;
            }
        }
        return null;
    }

    private void damageRotorSlot(int amount) {
        if (amount <= 0) return;
        RotorSpec.Kind expected = "steam_kinetic_generator".equals(generatorId) ? RotorSpec.Kind.STEAM
                : ("water_kinetic_generator".equals(generatorId) ? RotorSpec.Kind.WATER : RotorSpec.Kind.WIND);
        for (int i : new int[]{FUEL_SLOT, EXTRA_SLOT_START}) {
            ItemStack st = slots[i];
            if (st.isEmpty()) continue;
            RotorSpec r = RotorSpec.find(BuiltInRegistries.ITEM.getKey(st.getItem()).getPath());
            if (r == null || (r.kind() != expected && !(expected == RotorSpec.Kind.WATER && r.kind() == RotorSpec.Kind.WIND))) continue;
            long dmg = Math.max(0L, (long) com.ic2port.fabric.v26.util.ItemNbt1206.getInt(st, "rotorDamage")) + amount;
            if (dmg >= r.maxDamage()) {
                slots[i] = ItemStack.EMPTY;
                if (level != null && !level.isClientSide()) {
                    level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
                }
            } else com.ic2port.fabric.v26.util.ItemNbt1206.putInt(st, "rotorDamage", (int) dmg);
            break;
        }
    }

    private static int clampMultiplier(double pct) {
        if (!Double.isFinite(pct) || pct <= 0.0) return 0;
        return (int) Math.min(100_000L, Math.round(pct));
    }

    private static int scalePercent(double factor) {
        return clampMultiplier(100.0 * factor);
    }

    private void startFuel() {
        ItemStack fuel = slots[FUEL_SLOT];
        if (fuel.isEmpty() || fuel.is(Items.LAVA_BUCKET)) return;
        int rawTicks = fuelTicks(fuel.getItem());
        if (rawTicks <= 0) return;
        int duration = Math.max(1, rawTicks / 4);
        var remTpl = fuel.getItem().getCraftingRemainder();
        ItemStack remStack = remTpl == null ? ItemStack.EMPTY : remTpl.create();
        Item remainder = remStack.isEmpty() ? null : remStack.getItem();
        if (remainder != null && remainder != Items.AIR) {
            if ((slotMask() & 2) == 0) {
                if (fuel.getCount() != 1) return;
                burnTicks = duration;
                totalBurnTicks = duration;
                slots[FUEL_SLOT] = new ItemStack(remainder);
                return;
            }
            if (!storeContainer(remainder)) return;
        }
        burnTicks = duration;
        totalBurnTicks = duration;
        fuel.shrink(1);
        if (fuel.isEmpty()) slots[FUEL_SLOT] = ItemStack.EMPTY;
    }

    private void startLava() {
        ItemStack fuel = slots[FUEL_SLOT];
        if (fuel.isEmpty() || fuel.getItem() != Items.LAVA_BUCKET) return;
        if (!storeContainer(Items.BUCKET)) return;
        burnTicks = 1000;
        totalBurnTicks = 1000;
        fuel.shrink(1);
        if (fuel.isEmpty()) slots[FUEL_SLOT] = ItemStack.EMPTY;
    }

    private boolean storeContainer(Item item) {
        if (item == null || item == Items.AIR) return false;
        ItemStack sample = new ItemStack(item);
        int limit = Math.min(getMaxStackSize(), sample.getMaxStackSize());
        if (slots[CONTAINER_SLOT].isEmpty()) {
            slots[CONTAINER_SLOT] = sample;
            return true;
        }
        if (ItemStack.isSameItemSameComponents(slots[CONTAINER_SLOT], sample) && slots[CONTAINER_SLOT].getCount() < limit) {
            slots[CONTAINER_SLOT].grow(1);
            return true;
        }
        return false;
    }

    private void removeContainer(Item item) {
        if (!slots[CONTAINER_SLOT].isEmpty() && slots[CONTAINER_SLOT].is(item)) {
            slots[CONTAINER_SLOT].shrink(1);
            if (slots[CONTAINER_SLOT].isEmpty()) slots[CONTAINER_SLOT] = ItemStack.EMPTY;
        }
    }

    private static int fuelTicks(Item item) {
        Integer ticks = Fuel121.get(item);
        return ticks == null ? 0 : ticks;
    }

    private static boolean isWaterAdjacent(Level world, BlockPos pos) {
        return countWaterBlocks(world, pos) > 0;
    }

    private static int countWaterBlocks(Level world, BlockPos pos) {
        int count = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    BlockPos adj = pos.offset(dx, dy, dz);
                    if (world.hasChunkAt(adj) && world.getFluidState(adj).is(FluidTags.WATER)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private static int countWindObstructions(Level world, BlockPos pos) {
        int count = 0;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = 0; dy <= 5; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    BlockPos adj = pos.offset(dx, dy, dz);
                    if (world.hasChunkAt(adj) && !world.getBlockState(adj).isAir()) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private boolean acceptsFluidItem(ItemStack stack, boolean allowEmptyFillContainer) {
        if (stack.getItem() instanceof BucketItem) {
            Fluid f = resolveBucketFluid(stack);
            if (f == Fluids.EMPTY) {
                return allowEmptyFillContainer && stack.is(Items.BUCKET);
            }
            return acceptsFluidVariant(FluidVariant.of(f));
        }
        if (stack.is(ModItems1201.byId("biofuel_cell"))) {
            Fluid biogas = BuiltInRegistries.FLUID.getValue(Identifier.parse("ic2port:biogas"));
            return biogas != Fluids.EMPTY && acceptsFluidVariant(FluidVariant.of(biogas));
        }
        if (stack.getItem() instanceof FluidCellItem1201) {
            FluidVariant fv = FluidCellItem1201.fluid(stack);
            if (fv.isBlank()) {
                return allowEmptyFillContainer && (stack.is(ModItems1201.byId("empty_cell"))
                        || stack.is(ModItems1201.byId("universal_fluid_cell"))
                        || stack.is(ModItems1201.byId("fluid_cell")));
            }
            return acceptsFluidVariant(fv);
        }
        return false;
    }

    private boolean acceptsFuel(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return switch (generatorId) {
            case "geothermal_generator", "semifluid_generator", "fluid_heat_generator" ->
                    acceptsFluidItem(stack, false);
            case "water_generator" -> stack.is(Items.WATER_BUCKET)
                    || (stack.getItem() instanceof FluidCellItem1201 && FluidCellItem1201.fluid(stack).isOf(Fluids.WATER));
            case "rt_generator", "rt_heat_generator" -> "radioisotope_heat_generator_pellet".equals(path);
            case "electric_heat_generator" -> "coil".equals(path);
            case "electric_kinetic_generator" -> "electric_motor".equals(path);
            case "wind_kinetic_generator" -> {
                RotorSpec rotor = RotorSpec.find(path);
                yield rotor != null && rotor.kind() == RotorSpec.Kind.WIND;
            }
            case "water_kinetic_generator" -> {
                RotorSpec rotor = RotorSpec.find(path);
                yield rotor != null && (rotor.kind() == RotorSpec.Kind.WATER || rotor.kind() == RotorSpec.Kind.WIND);
            }
            case "steam_kinetic_generator" -> {
                RotorSpec rotor = RotorSpec.find(path);
                yield rotor != null && rotor.kind() == RotorSpec.Kind.STEAM;
            }
            case "generator", "solid_heat_generator" -> !stack.is(Items.LAVA_BUCKET) && fuelTicks(stack.getItem()) > 0;
            default -> false;
        };
    }

    public boolean insertFuel(ItemStack stack) {
        return insertFuelAmount(stack) > 0;
    }

    public int insertFuelAmount(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (!acceptsFuel(stack)) {
            boolean isCreative = "creative_generator".equals(generatorId);
            boolean acceptsExtra = isEuConsumer()
                    ? (ChargeableItem1201.isDischargeable(stack)
                            && (ChargeableItem1201.capacityOf(stack) <= 0L
                            || ChargeableItem1201.tierOf(stack).level() <= consumerNode.tier().level()))
                    : (ChargeableItem1201.capacityOf(stack) > 0
                            && (isCreative || ChargeableItem1201.tierOf(stack).level() <= node.tier().level()));
            if (!isNonEuBlock() && acceptsExtra && slots[EXTRA_SLOT_START].isEmpty()) {
                slots[EXTRA_SLOT_START] = stack.copyWithCount(1);
                setChanged();
                return 1;
            }
            return 0;
        }
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if ("radioisotope_heat_generator_pellet".equals(path) || "coil".equals(path)
                || "electric_motor".equals(path) || "steam_turbine".equals(path)) {
            int maxStack = "steam_turbine".equals(path) ? 1
                    : ("radioisotope_heat_generator_pellet".equals(path) ? 6 : 10);
            ItemStack cur = slots[FUEL_SLOT];
            if (cur.isEmpty()) {
                int add = Math.min(maxStack, Math.min(stack.getMaxStackSize(), stack.getCount()));
                if (add > 0) {
                    slots[FUEL_SLOT] = stack.copyWithCount(add);
                    setChanged();
                }
                return add;
            }
            if (maxStack > 1 && ItemStack.isSameItemSameComponents(cur, stack) && cur.getCount() < maxStack) {
                int add = Math.min(maxStack - cur.getCount(), stack.getCount());
                cur.grow(add);
                setChanged();
                return add;
            }
            return 0;
        }
        int fuelLimit = Math.min(getMaxStackSize(), stack.getMaxStackSize());
        if (slots[FUEL_SLOT].isEmpty()) slots[FUEL_SLOT] = stack.copyWithCount(1);
        else if (ItemStack.isSameItemSameComponents(slots[FUEL_SLOT], stack) && slots[FUEL_SLOT].getCount() < fuelLimit) {
            slots[FUEL_SLOT].grow(1);
        } else return 0;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        return 1;
    }

    public float advanceClientRotorAngle(long worldTime, float tickDelta, float speed) {
        double now = (double) (worldTime % 72000L) + tickDelta;
        if (Double.isNaN(lastClientRenderTick)) {
            lastClientRenderTick = now;
            return 0.0f;
        }
        double delta = now - lastClientRenderTick;
        if (delta < -36000.0) delta += 72000.0;
        if (delta <= 0.0) return 0.0f;
        if (delta > 20.0) delta = 1.0;
        lastClientRenderTick = now;
        return (float) delta;
    }

    public void resetClientRotorRenderTick(double now) {
        lastClientRenderTick = now;
    }

    public int burnTicks() { return burnTicks; }

    public float spinSpeedDegPerTick() {
        boolean spinning = getBlockState().hasProperty(GeneratorBlock1201.LIT)
                && getBlockState().getValue(GeneratorBlock1201.LIT);
        if (!spinning) return 0.0f;
        int rate = kineticOutputRate > 0 ? kineticOutputRate : kineticNode.buffer();
        return Math.min(18.0f, Math.max(3.5f, 3.5f + rate * 0.025f));
    }

    public ItemStack takeContainer() {
        ItemStack result = slots[CONTAINER_SLOT].copy();
        slots[CONTAINER_SLOT] = ItemStack.EMPTY;
        setChanged();
        return result;
    }

    public ItemStack takeFuel() {
        ItemStack result = slots[FUEL_SLOT].copy();
        slots[FUEL_SLOT] = ItemStack.EMPTY;
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        return result;
    }

    public void dropExtraSlots(Level world, BlockPos pos) {
        for (int i = EXTRA_SLOT_START; i < SIZE; i++) {
            if (!slots[i].isEmpty()) {
                Containers.dropItemStack(world, pos.getX(), pos.getY(), pos.getZ(), slots[i].copy());
                slots[i] = ItemStack.EMPTY;
            }
        }
    }

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {nbt.putString("generator", generatorId);
        nbt.putLong("available", node.available());
        nbt.putLong("consumerStored", consumerNode.buffer().stored());
        nbt.putInt("burnTicks", burnTicks);
        nbt.putInt("totalBurnTicks", totalBurnTicks);
        nbt.putBoolean("pendingAshes", pendingAshes);
        nbt.putInt("fluidHeatRate", fluidHeatRate);
        nbt.putInt("semifluidRate", semifluidRate);
        nbt.putInt("heatBuffer", heatNode.buffer());
        nbt.putInt("kineticBuffer", kineticNode.buffer());
        nbt.putInt("kineticOutputRate", kineticOutputRate);
        nbt.putDouble("boilerTemp", boiler.temperature());
        nbt.putInt("boilerPressure", boiler.pressureSetting());
        nbt.putInt("boilerRate", boiler.inputRateMb());
        nbt.putInt("boilerCalc", boiler.calcification());
        nbt.putDouble("boilerHeatBuffer", boiler.heatBuffer());
        nbt.putBoolean("boilerWasDry", boiler.wasDry());
        nbt.putDouble("stirlingCoolantAccum", stirlingCoolantAccum);
        nbt.putDouble("waterEuAccum", waterEuAccum);
        nbt.putDouble("stirlingEuAccum", stirlingEuAccum);
        nbt.putDouble("kineticEuAccum", kineticEuAccum);
        if ("kinetic_generator".equals(generatorId)) {
            nbt.putLong("kineticPacketLimit", kineticPacketLimit);
        }
        if (ownerUuid != null) {
            com.ic2port.fabric.v26.util.Nbt121.putUuid(nbt, "ownerUuid", ownerUuid);
        }
        if (!slots[FUEL_SLOT].isEmpty()) nbt.put("fuel", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(slots[FUEL_SLOT], registryLookup));
        if (!slots[CONTAINER_SLOT].isEmpty()) nbt.put("container", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(slots[CONTAINER_SLOT], registryLookup));
        ListTag extras = new ListTag();
        for (int i = EXTRA_SLOT_START; i < SIZE; i++) {
            CompoundTag c = new CompoundTag();
            if (!slots[i].isEmpty()) c = (CompoundTag) com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(slots[i], registryLookup);
            extras.add(c);
        }
        nbt.put("extras", extras);
        CompoundTag inTank = new CompoundTag();
        com.ic2port.fabric.v26.util.View121.writeTank(fluidTank, inTank, registryLookup);
        nbt.put("fluidTank", inTank);
        CompoundTag outTank = new CompoundTag();
        com.ic2port.fabric.v26.util.View121.writeTank(fluidOutputTank, outTank, registryLookup);
        nbt.put("fluidOutputTank", outTank);
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {node.restoreAvailable(com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "available"));
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {node.restoreAvailable(com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "available"));*///? }
        consumerNode.buffer().setStored(Math.max(0, Math.min(consumerNode.buffer().capacity(), com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "consumerStored"))));
        burnTicks = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "burnTicks"));
        totalBurnTicks = Math.max(burnTicks, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "totalBurnTicks"));
        if (nbt.contains("waterEuAccum")) { double wea = com.ic2port.fabric.v26.util.Nbt121.getDouble(nbt, "waterEuAccum"); waterEuAccum = Double.isFinite(wea) && wea >= 0.0 ? Math.min(wea, 1000.0) : 0.0; }
        if (nbt.contains("stirlingEuAccum")) { double sea = com.ic2port.fabric.v26.util.Nbt121.getDouble(nbt, "stirlingEuAccum"); stirlingEuAccum = Double.isFinite(sea) && sea >= 0.0 ? Math.min(sea, 1000.0) : 0.0; }
        if (nbt.contains("kineticEuAccum")) { double kea = com.ic2port.fabric.v26.util.Nbt121.getDouble(nbt, "kineticEuAccum"); kineticEuAccum = Double.isFinite(kea) && kea >= 0.0 ? Math.min(kea, 1000.0) : 0.0; }
        if (nbt.contains("stirlingCoolantAccum")) { double sca = com.ic2port.fabric.v26.util.Nbt121.getDouble(nbt, "stirlingCoolantAccum"); stirlingCoolantAccum = Double.isFinite(sca) && sca >= 0.0 ? Math.min(sca, 100.0) : 0.0; }
        pendingAshes = com.ic2port.fabric.v26.util.Nbt121.getBoolean(nbt, "pendingAshes");
        if (nbt.contains("fluidHeatRate")) fluidHeatRate = Math.max(0, Math.min(200, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "fluidHeatRate")));
        if (nbt.contains("semifluidRate") && com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "semifluidRate") > 0) {
            semifluidRate = Math.max(1, Math.min(256, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "semifluidRate")));
        }
        heatNode.setBuffer(com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "heatBuffer"));
        kineticNode.setBuffer(com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "kineticBuffer"));
        kineticOutputRate = Math.max(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "kineticOutputRate"));
        if ("kinetic_generator".equals(generatorId) && nbt.contains("kineticPacketLimit")) {
            long kl = com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "kineticPacketLimit");
            kineticPacketLimit = kl >= 512L ? 512L : (kl >= 128L ? 128L : 32L);
            node.setPacketLimitOverride(kineticPacketLimit);
        }
        ownerUuid = com.ic2port.fabric.v26.util.Nbt121.containsUuid(nbt, "ownerUuid")
                ? com.ic2port.fabric.v26.util.Nbt121.getUuid(nbt, "ownerUuid") : null;
        if (nbt.contains("boilerTemp")) {
            boiler.restore(com.ic2port.fabric.v26.util.Nbt121.getDouble(nbt, "boilerTemp"), com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "boilerPressure"),
                    Math.max(1, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "boilerRate")), com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "boilerCalc"),
                    com.ic2port.fabric.v26.util.Nbt121.getDouble(nbt, "boilerHeatBuffer"), com.ic2port.fabric.v26.util.Nbt121.getBoolean(nbt, "boilerWasDry"));
        }
        slots[FUEL_SLOT] = nbt.contains("fuel") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "fuel")) : ItemStack.EMPTY;
        slots[CONTAINER_SLOT] = nbt.contains("container") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "container")) : ItemStack.EMPTY;
        ListTag extras = com.ic2port.fabric.v26.util.Nbt121.getList(nbt, "extras", 10);
        for (int i = EXTRA_SLOT_START; i < SIZE; i++) {
            int idx = i - EXTRA_SLOT_START;
            slots[i] = idx < extras.size() && !com.ic2port.fabric.v26.util.Nbt121.listCompound(extras, idx).isEmpty()
                    ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.listCompound(extras, idx)) : ItemStack.EMPTY;
        }
        if (nbt.contains("fluidTank")) {
            com.ic2port.fabric.v26.util.View121.readTank(fluidTank, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "fluidTank"), registryLookup);
            fluidTank.amount = Math.max(0L, Math.min(fluidTank.getCapacity(), fluidTank.amount));
            if (fluidTank.amount == 0L || fluidTank.variant.isBlank()) {
                fluidTank.amount = 0L;
                fluidTank.variant = FluidVariant.blank();
            }
        }
        if (nbt.contains("fluidOutputTank")) {
            com.ic2port.fabric.v26.util.View121.readTank(fluidOutputTank, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "fluidOutputTank"), registryLookup);
            fluidOutputTank.amount = Math.max(0L, Math.min(fluidOutputTank.getCapacity(), fluidOutputTank.amount));
            if (fluidOutputTank.amount == 0L || fluidOutputTank.variant.isBlank()) {
                fluidOutputTank.amount = 0L;
                fluidOutputTank.variant = FluidVariant.blank();
            }
        }
    }

    //? if <26.4 {
    @Override public CompoundTag getUpdateTag(net.minecraft.core.HolderLookup.Provider registryLookup) {
        CompoundTag tag = new CompoundTag();
        tag.putString("generator", generatorId);
        if ("wind_kinetic_generator".equals(generatorId) || "water_kinetic_generator".equals(generatorId)) {
            tag.putInt("kineticOutputRate", kineticOutputRate);
            if (!slots[FUEL_SLOT].isEmpty()) tag.put("fuel", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(slots[FUEL_SLOT], registryLookup));
        }
        return tag;
    }
    //? } else {
    /*@Override public CompoundTag getUpdateTag(net.minecraft.core.HolderGetter.Provider registryLookup) {
        CompoundTag tag = new CompoundTag();
        tag.putString("generator", generatorId);
        if ("wind_kinetic_generator".equals(generatorId) || "water_kinetic_generator".equals(generatorId)) {
            tag.putInt("kineticOutputRate", kineticOutputRate);
            if (!slots[FUEL_SLOT].isEmpty()) tag.put("fuel", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(slots[FUEL_SLOT], registryLookup));
        }
        return tag;
    }*///? }
    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    public GeneratorNode node() { return node; }
    public long storedEnergy() {
        return isNonEuBlock() ? 0L : (isEuConsumer() ? consumerNode.buffer().stored() : node.available());
    }
    public long energyCapacity() {
        return isNonEuBlock() ? 0L : (isEuConsumer() ? consumerNode.buffer().capacity() : spec.buffer());
    }
    public EnergyNode activeEnergyNode() { return isEuConsumer() ? consumerNode : node; }
    public ContainerData properties() { return properties; }

    @Override public EnergyNode energyNode() { return isEuConsumer() ? consumerNode : node; }
    @Override public EnergyNetwork.Role energyRole() {
        return isEuConsumer() ? EnergyNetwork.Role.CONSUMER : EnergyNetwork.Role.PRODUCER;
    }
    @Override public int maxPacketsPerTick() { return "creative_generator".equals(generatorId) ? 10 : 1; }
    @Override public boolean canEmitTo(Direction side) {
        if (isNonEuBlock() || isEuConsumer()) return false;
        if ("stirling_generator".equals(generatorId) || "kinetic_generator".equals(generatorId)) {
            return side != facing();
        }
        return true;
    }
    @Override public boolean canAcceptFrom(Direction side) { return isEuConsumer(); }

    @Override public int[] getSlotsForFace(Direction side) {
        if (side == null) return NO_SLOTS;
        return SidedAccessPolicy1201.isBottom(side.ordinal())
                ? ((slotMask() & 2) == 0 ? INPUT_OUTPUT_SLOTS : OUTPUT_SLOTS)
                : INPUT_OUTPUT_SLOTS;
    }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (side == null || !SidedAccessPolicy1201.canInsert(side.ordinal(), slot) || !canPlaceItem(FUEL_SLOT, stack)) {
            return false;
        }
        int limit = maxCountForSlot(slot, stack);
        ItemStack cur = slots[slot];
        return cur.isEmpty() || (ItemStack.isSameItemSameComponents(cur, stack) && cur.getCount() < limit);
    }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (side == null) return false;
        if (slot == FUEL_SLOT && (slotMask() & 2) == 0 && SidedAccessPolicy1201.isBottom(side.ordinal())) {
            return !stack.isEmpty() && !acceptsFuel(stack);
        }
        if (!SidedAccessPolicy1201.canExtract(side.ordinal(), slot)) return false;
        long cap = ChargeableItem1201.capacityOf(stack);
        if (cap > 0L) {
            return ChargeableItem1201.charge(stack) >= cap;
        }
        return true;
    }
    private int maxCountForSlot(int slot, ItemStack stack) {
        if (stack.isEmpty()) return 64;
        if (slot == EXTRA_SLOT_START) {
            return ChargeableItem1201.capacityOf(stack) > 0 ? 1 : 64;
        }
        if (slot == FUEL_SLOT) {
            String p = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            if ("radioisotope_heat_generator_pellet".equals(p)) return 6;
            if ("coil".equals(p) || "electric_motor".equals(p)) return 10;
            if ("steam_turbine".equals(p) || RotorSpec.find(p) != null) return 1;
        }
        return Math.min(getMaxStackSize(), stack.getMaxStackSize());
    }
    @Override public int getContainerSize() { return SIZE; }
    @Override public boolean isEmpty() {
        for (ItemStack s : slots) if (!s.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getItem(int slot) { return slot >= 0 && slot < SIZE ? slots[slot] : ItemStack.EMPTY; }
    @Override public ItemStack removeItem(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0) return ItemStack.EMPTY;
        ItemStack stack = slots[slot];
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = stack.split(amount);
        if (stack.isEmpty()) slots[slot] = ItemStack.EMPTY;
        setChanged();
        if (level != null && !level.isClientSide() && (slot == FUEL_SLOT || slot == EXTRA_SLOT_START)) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        return result;
    }
    @Override public ItemStack removeItemNoUpdate(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack result = slots[slot].copy();
        slots[slot] = ItemStack.EMPTY;
        setChanged();
        if (level != null && !level.isClientSide() && (slot == FUEL_SLOT || slot == EXTRA_SLOT_START)) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
        return result;
    }
    @Override public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        slots[slot] = stack;
        if (!stack.isEmpty()) {
            int limit = maxCountForSlot(slot, stack);
            if (stack.getCount() > limit) stack.setCount(limit);
        }
        setChanged();
        if (level != null && !level.isClientSide() && (slot == FUEL_SLOT || slot == EXTRA_SLOT_START)) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }
    @Override public boolean stillValid(Player player) {
        return level != null && player.level() == level && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + .5, worldPosition.getY() + .5, worldPosition.getZ() + .5) <= 64.0;
    }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        int mask = slotMask();
        if (slot == FUEL_SLOT) {
            return (mask & 1) != 0 && acceptsFuel(stack);
        }
        if (slot == EXTRA_SLOT_START) {
            if ((mask & 4) == 0) return false;
            if (isEuConsumer()) return ChargeableItem1201.isDischargeable(stack)
                    && (ChargeableItem1201.capacityOf(stack) <= 0L
                    || ChargeableItem1201.tierOf(stack).level() <= consumerNode.tier().level());
            if ("creative_generator".equals(generatorId)) {
                return ChargeableItem1201.capacityOf(stack) > 0;
            }
            return ChargeableItem1201.capacityOf(stack) > 0
                    && ChargeableItem1201.tierOf(stack).level() <= node.tier().level();
        }
        if (slot == CONTAINER_SLOT) {
            return (mask & 2) != 0;
        }
        return false;
    }
    @Override public void clearContent() {
        for (int i = 0; i < SIZE; i++) slots[i] = ItemStack.EMPTY;
        setChanged();
    }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        if (level != null && !level.isClientSide() && !oldState.is(level.getBlockState(pos).getBlock())) {
            net.minecraft.world.Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), takeFuel()); net.minecraft.world.Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), takeContainer()); dropExtraSlots(level, pos);
        }
        super.preRemoveSideEffects(pos, oldState);
    }
}
