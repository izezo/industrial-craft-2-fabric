package com.ic2port.fabric.v114.machine;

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
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.config.Ic2Config1201;
import com.ic2port.fabric.v114.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v114.energy.HeatSourceProvider1201;
import com.ic2port.fabric.v114.energy.KineticSourceProvider1201;
import com.ic2port.fabric.v114.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v114.inventory.SidedAccessPolicy1201;
import com.ic2port.fabric.v114.item.ChargeableItem1201;
import com.ic2port.fabric.v114.item.FluidCellItem1201;
import com.ic2port.fabric.v114.network.Ic2Packets1201;
import com.ic2port.fabric.v114.recipe.TagRecipeResolver1201;
import net.fabricmc.fabric.api.registry.FuelRegistry;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import com.ic2port.fabric.v114.fluid.compat.FluidStorage;
import com.ic2port.fabric.v114.fluid.compat.FluidVariant;
import com.ic2port.fabric.v114.fluid.compat.SingleFluidStorage;
import com.ic2port.fabric.v114.fluid.compat.Storage;
import com.ic2port.fabric.v114.fluid.compat.CombinedStorage;
import com.ic2port.fabric.v114.fluid.compat.Transaction;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.BucketItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.tag.FluidTags;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import net.minecraft.world.biome.Biome;
import java.util.Arrays;
import com.ic2port.fabric.v114.screen.EnergyProperties1201;
import com.ic2port.fabric.v114.fluid.compat.FilteringStorage;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ItemScatterer;

/**
 * Specialized server-authoritative block entity backing all 23 IC2 Experimental
 * EU, Heat (hU), Kinetic (kU), and Steam generators.
 */
public final class GeneratorBlockEntity1201 extends BlockEntity implements SidedInventory, EnergyNodeProvider1201, HeatSourceProvider1201,
        KineticSourceProvider1201, Ic2Packets1201.MachineActionHandler, net.minecraft.util.Tickable{
    @Override public void tick() {
        if (world == null || world.isClient) return;
        tick(world, pos, getCachedState(), this);
    }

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

    private String generatorId;
    private GeneratorCatalog.GeneratorSpec spec;
    private GeneratorNode node;
    private BufferedEnergyNode consumerNode;
    private final HeatNode heatNode = new HeatNode(1_000);
    private final KineticNode kineticNode = new KineticNode(4_000);
    private final SteamBoilerState boiler = new SteamBoilerState();

    private final SingleFluidStorage fluidTank = new SingleFluidStorage() {
        //? if >=1.19 {
        /*@Override protected long getCapacity(FluidVariant variant) { return fluidTankCapacityDrops(); }
        *///?} else {
        @Override public long getCapacity() { return fluidTankCapacityDrops(); }
        //?}
        @Override protected boolean canInsert(FluidVariant variant) { return acceptsFluidVariant(variant); }
        @Override protected void onFinalCommit() { markDirty(); }
    };
    private final SingleFluidStorage fluidOutputTank = new SingleFluidStorage() {
        //? if >=1.19 {
        /*@Override protected long getCapacity(FluidVariant variant) { return fluidTankCapacityDrops(); }
        *///?} else {
        @Override public long getCapacity() { return fluidTankCapacityDrops(); }
        //?}
        @Override protected void onFinalCommit() { markDirty(); }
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
    private boolean exploded;
    private double waterEuAccum;
    private double stirlingCoolantAccum;
    public float clientRotorAngle;
    private double lastClientRenderTick = Double.NaN;

    private final PropertyDelegate properties = new PropertyDelegate() {
        @Override public int get(int index) {
            switch (index) {
    case 0:
return burnTicks;
    case 1:
return totalBurnTicks;
    case 2:
return EnergyProperties1201.low16(storedEnergy());
    case 3:
return "steam_generator".equals(generatorId) ? lastSteamHeatInput
        : ("stirling_generator".equals(generatorId) ? lastStirlingHeatInput : heatNode.buffer());
    case 4:
return "kinetic_generator".equals(generatorId) ? lastKineticInput : kineticNode.buffer();
    case 5:
return (int) Math.round(boiler.temperature());
    case 6:
return (int) (fluidTank.getAmount() * 1000L / FluidConstants.BUCKET);
    case 7:
return (int) (fluidOutputTank.getAmount() * 1000L / FluidConstants.BUCKET);
    case 8:
return EnergyProperties1201.high16(storedEnergy());
    case 9:
return EnergyProperties1201.low16(energyCapacity());
    case 10:
return EnergyProperties1201.high16(energyCapacity());
    case 11:
return boiler.pressureSetting();
    case 12:
return boiler.inputRateMb();
    case 13:
return (hasWorld() && getCachedState().contains(GeneratorBlock1201.LIT)
&& getCachedState().get(GeneratorBlock1201.LIT)) ? 1 : 0;
    case 14:
return kineticOutputRate;
    case 15:
return windStrengthInt;
    case 16:
return kineticStatusCode;
    case 17:
return requiredWindInt;
    case 18:
return boiler.calcification() * 100 / SteamBoilerState.MAX_CALCIFICATION;
    case 19:
return fluidTank.isResourceBlank() ? 0 : Reg119.FLUID.getRawId(fluidTank.getResource().getFluid());
    case 20:
return fluidOutputTank.isResourceBlank() ? 0 : Reg119.FLUID.getRawId(fluidOutputTank.getResource().getFluid());
    case 21:
return slotMask();
    default:
return 0;
}
        }
        @Override public void set(int index, int value) { }
        @Override public int size() { return 22; }
    };

    public int slotMask() {
        switch (generatorId) {
    case "geothermal_generator":
    case "semifluid_generator":
    case "water_generator":
return 7;
    case "solid_heat_generator":
    case "fluid_heat_generator":
return 3;
    case "solar_generator":
    case "wind_generator":
    case "stirling_generator":
    case "kinetic_generator":
    case "creative_generator":
return 4;
    case "generator":
    case "rt_generator":
    case "electric_heat_generator":
    case "electric_kinetic_generator":
return 5;
    case "rt_heat_generator":
    case "wind_kinetic_generator":
    case "water_kinetic_generator":
    case "steam_kinetic_generator":
return 1;
    case "steam_generator":
    case "stirling_kinetic_generator":
    case "steam_repressurizer":
    case "manual_kinetic_generator":
    case "steam_engine":
return 0;
    default:
return 7;
}
    }

    private int ratedKineticPerTick() {
        switch (generatorId) {
    case "manual_kinetic_generator":
return 100;
    case "steam_kinetic_generator":
    case "stirling_kinetic_generator":
return 200;
    case "electric_kinetic_generator":
return Math.max(100, Math.min(10, countItem("electric_motor")) * 100);
    case "wind_kinetic_generator":
    case "water_kinetic_generator":
return Math.max(100, kineticOutputRate);
    default:
return 200;
}
    }

    @Override
    public void handleMachineAction(ServerPlayerEntity player, int actionId, int arg) {
        if (!"steam_generator".equals(generatorId)) return;
        int step = Math.max(1, Math.min(100, arg));
        switch (actionId) {
    case ACTION_PRESSURE_DOWN:
        boiler.setPressureSetting(boiler.pressureSetting() - 10 * step);
        break;
    case ACTION_PRESSURE_UP:
        boiler.setPressureSetting(boiler.pressureSetting() + 10 * step);
        break;
    case ACTION_RATE_DOWN:
        boiler.setInputRateMb(boiler.inputRateMb() - step);
        break;
    case ACTION_RATE_UP:
        boiler.setInputRateMb(boiler.inputRateMb() + step);
        break;
    default:
        {
            return;
        }
}
        markDirty();
    }

    private void initFromState(BlockState state) {
        if (state == null) return;
        String nextId = ModBlocks1201.generatorId(state);
        if (nextId == null || nextId.equals(this.generatorId)) return;
        GeneratorCatalog.GeneratorSpec nextSpec = GeneratorCatalog.find(nextId);
        if (nextSpec == null) throw new IllegalStateException("unknown generator block: " + nextId);
        this.generatorId = nextId;
        this.spec = nextSpec;
        this.node = new GeneratorNode(nextSpec.tier(), nextSpec.euPerTick(), nextSpec.buffer());
        if ("kinetic_generator".equals(nextId)) {
            this.node.setPacketLimitOverride(32L);
        }
        if (this.consumerNode == null) {
            this.consumerNode = new BufferedEnergyNode(VoltageTier.HV, 16_000);
        }
    }

    public GeneratorBlockEntity1201() { this(ModBlocks1201.blockById("generator").getDefaultState()); }
    public GeneratorBlockEntity1201(BlockState state) {
        super(ModBlocks1201.GENERATOR_ENTITY);
        initFromState(state);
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
        Storage<FluidVariant> filteredInput = new FilteringStorage<FluidVariant>(fluidTank) {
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
        switch (generatorId) {
    case "geothermal_generator":
    case "semifluid_generator":
    case "fluid_heat_generator":
    case "steam_generator":
    case "steam_kinetic_generator":
    case "steam_engine":
    case "steam_repressurizer":
    case "stirling_kinetic_generator":
return true;
    default:
return false;
}
    }

    private boolean isHeatProducer() {
        switch (generatorId) {
    case "solid_heat_generator":
    case "fluid_heat_generator":
    case "electric_heat_generator":
    case "rt_heat_generator":
return true;
    default:
return false;
}
    }

    private boolean isKineticProducer() {
        switch (generatorId) {
    case "wind_kinetic_generator":
    case "water_kinetic_generator":
    case "steam_kinetic_generator":
    case "electric_kinetic_generator":
    case "stirling_kinetic_generator":
    case "manual_kinetic_generator":
    case "steam_engine":
return true;
    default:
return false;
}
    }

    private boolean isEuConsumer() {
        switch (generatorId) {
    case "electric_heat_generator":
    case "electric_kinetic_generator":
return true;
    default:
return false;
}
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
        if (!hasWorld()) return Direction.NORTH;
        BlockState state = getCachedState();
        return state.contains(GeneratorBlock1201.FACING) ? state.get(GeneratorBlock1201.FACING) : Direction.NORTH;
    }

    @Override public int requestHeat(Direction onSideOfSource, int maxHu) {
        if (!isHeatProducer() || onSideOfSource != facing()) return 0;
        int taken = heatNode.extractHeat(maxHu);
        if (taken > 0) markDirty();
        return taken;
    }

    private boolean acceptsFluidVariant(FluidVariant variant) {
        if (variant == null || variant.isBlank()) return false;
        switch (generatorId) {
    case "geothermal_generator":
return TagRecipeResolver1201.isLava(variant);
    case "semifluid_generator":
return TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_BIOGAS)
    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_BIOMASS)
    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_CREOSOTE)
    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_BIOFUEL)
    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_DIESEL)
    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_CRUDE_OIL);
    case "fluid_heat_generator":
return TagRecipeResolver1201.isLava(variant)
    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_BIOGAS)
    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_BIOMASS)
    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_CREOSOTE)
    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_BIOFUEL)
    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_DIESEL)
    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_CRUDE_OIL);
    case "steam_generator":
return TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_DISTILLED_WATER)
    || TagRecipeResolver1201.isWater(variant);
    case "steam_kinetic_generator":
    case "steam_engine":
return TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_STEAM)
    || TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_SUPERHEATED_STEAM);
    case "steam_repressurizer":
return TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_STEAM);
    case "stirling_kinetic_generator":
return TagRecipeResolver1201.isFluid(variant, TagRecipeResolver1201.FLUID_COOLANT);
    default:
return false;
}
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
        if (taken > 0) markDirty();
        return taken;
    }

    public void setOwnerUuid(java.util.UUID uuid) {
        this.ownerUuid = uuid;
        markDirty();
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
        markDirty();
        return true;
    }

    public static void tick(World world, BlockPos pos, BlockState state, GeneratorBlockEntity1201 entity) {
        if (world.isClient || entity.exploded) return;
        entity.drainFluidInputItem();
        entity.fillFluidOutputItem();

        boolean active = ((java.util.function.Supplier<Boolean>) (() -> { switch (entity.generatorId) {
            case "generator":
                return entity.tickCoalGenerator();
            case "geothermal_generator":
                return entity.tickGeothermalGenerator();
            case "semifluid_generator":
                return entity.tickSemifluidGenerator();
            case "solar_generator":
                return entity.tickSolarGenerator(world, pos);
            case "water_generator":
                return entity.tickWaterGenerator(world, pos);
            case "wind_generator":
                return entity.tickWindGenerator(world, pos);
            case "rt_generator":
                return entity.tickRtGenerator();
            case "stirling_generator":
                return entity.tickStirlingGenerator(world, pos);
            case "kinetic_generator":
                return entity.tickKineticGenerator(world, pos);
            case "creative_generator":
                entity.node.setProductionMultiplier(1000); entity.node.tick(true); return true;
            case "solid_heat_generator":
                return entity.tickSolidHeatGenerator();
            case "fluid_heat_generator":
                return entity.tickFluidHeatGenerator();
            case "electric_heat_generator":
                return entity.tickElectricHeatGenerator();
            case "rt_heat_generator":
                return entity.tickRtHeatGenerator();
            case "wind_kinetic_generator":
                return entity.tickWindKineticGenerator(world, pos);
            case "water_kinetic_generator":
                return entity.tickWaterKineticGenerator(world, pos);
            case "steam_kinetic_generator":
                return entity.tickSteamKineticGenerator();
            case "electric_kinetic_generator":
                return entity.tickElectricKineticGenerator();
            case "stirling_kinetic_generator":
                return entity.tickStirlingKineticGenerator(world, pos);
            case "manual_kinetic_generator":
                return entity.tickManualKineticGenerator();
            case "steam_generator":
                return entity.tickSteamGenerator(world, pos);
            case "steam_engine":
                return entity.tickSteamEngine();
            case "steam_repressurizer":
                return entity.tickSteamRepressurizer(world, pos);
            default:
                return false;
        } })).get();

        if (!entity.isNonEuBlock() && !entity.isEuConsumer()) {
            entity.chargeSlotBattery();
        } else if (entity.isEuConsumer()) {
            entity.dischargeSlotBattery();
        }
        if (entity.usesFluids()) {
            entity.pushOutputFluid(world, pos);
        }
        if (state.contains(GeneratorBlock1201.LIT) && state.get(GeneratorBlock1201.LIT) != active) {
            world.setBlockState(pos, state.with(GeneratorBlock1201.LIT, active), 2);
        }
        if (("wind_kinetic_generator".equals(entity.generatorId) || "water_kinetic_generator".equals(entity.generatorId))
                && world.getTime() % 20 == 0 && entity.hasInstalledRotor()) {
            if (Math.abs(entity.kineticOutputRate - entity.lastSyncedRate) >= 5) {
                entity.lastSyncedRate = entity.kineticOutputRate;
                world.updateListeners(pos, state, state, 2);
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
                || Double.compare(entity.waterEuAccum, entity.prevMarkWaterEu) != 0) {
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
            entity.markDirty();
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

    private boolean tickSolarGenerator(World world, BlockPos pos) {
        //? if >=1.19.4 {
        /*boolean noPrecip = world.getBiome(pos).getPrecipitation(pos.up()) == Biome.Precipitation.NONE;
        *///?} else {
        boolean noPrecip = world.getBiome(pos).getPrecipitation() == Biome.Precipitation.NONE;
        //?}
        boolean precipBlocked = world.isRaining() && !noPrecip;
        long tod = world.getTimeOfDay() % 24000L;
        boolean daylight = world.isDay() || (noPrecip && world.isThundering() && (tod < 12542L || tod >= 23460L));
        boolean producing = world.getDimension().hasSkyLight()
                && daylight && !precipBlocked && world.isSkyVisible(pos.up());
        node.setProductionMultiplier(scalePercent(
                Ic2Config1201.get().solarFactor() * Ic2Config1201.get().globalEuGenerationFactor()));
        node.tick(producing);
        return producing;
    }

    private boolean tickWaterGenerator(World world, BlockPos pos) {
        if (burnTicks <= 0 && node.available() < spec.buffer()) {
            ItemStack fuel = slots[FUEL_SLOT];
            if (!fuel.isEmpty()) {
                if (com.ic2port.fabric.v114.util.Misc116.isOf(fuel, Items.WATER_BUCKET) && storeContainer(Items.BUCKET)) {
                    fuel.decrement(1);
                    if (fuel.isEmpty()) slots[FUEL_SLOT] = ItemStack.EMPTY;
                    burnTicks = 500;
                    totalBurnTicks = 500;
                } else if (fuel.getItem() instanceof FluidCellItem1201
                        && com.ic2port.fabric.v114.util.Misc116.isOf(FluidCellItem1201.fluid(fuel), Fluids.WATER)) {
                    int mb = FluidCellItem1201.amountMb(fuel);
                    int ticks = mb / 2;
                    if (ticks > 0) {
                        Item ret = com.ic2port.fabric.v114.util.Misc116.isOf(fuel, ModItems1201.byId("universal_fluid_cell"))
                                ? ModItems1201.byId("universal_fluid_cell")
                                : (com.ic2port.fabric.v114.util.Misc116.isOf(fuel, ModItems1201.byId("fluid_cell"))
                                ? ModItems1201.byId("fluid_cell") : ModItems1201.byId("empty_cell"));
                        if (ret != null && storeContainer(ret)) {
                            fuel.decrement(1);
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

    private boolean tickWindGenerator(World world, BlockPos pos) {
        if (!world.getDimension().hasSkyLight() || pos.getY() <= 64 || !world.isSkyVisible(pos.up())) {
            windStrengthInt = 0;
            node.tick(false);
            return false;
        }
        long now = world.getTime();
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

    private boolean tickStirlingGenerator(World world, BlockPos pos) {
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
        double eu = hu / 2.0;
        node.setProductionMultiplier(clampMultiplier((eu * 100.0 / Math.max(1L, spec.euPerTick()))
                * Ic2Config1201.get().stirlingFactor() * Ic2Config1201.get().globalEuGenerationFactor()));
        node.tick(true);
        return true;
    }

    private boolean tickKineticGenerator(World world, BlockPos pos) {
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
        long eu = Math.max(0L, Math.round((ku / 4.0)
                * Ic2Config1201.get().kineticFactor() * Ic2Config1201.get().globalEuGenerationFactor()));
        if (eu <= 0L) {
            node.tick(false);
            return false;
        }
        long pktTier = eu <= 32L ? 32L : (eu <= 128L ? 128L : 512L);
        kineticPacketLimit = pktTier;
        node.setPacketLimitOverride(pktTier);
        node.produce(eu);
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
                if (world != null && world.random.nextBoolean()) {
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
        return ashes != null && com.ic2port.fabric.v114.util.Misc116.isOf(cont, ashes) && cont.getCount() < cont.getMaxCount();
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

    public static final class WindReading {
    private final boolean openSky;
    private final boolean frontBlocked;
    private final int frontSolid;
    private final double clearance;
    private final double wind;
    public WindReading(boolean openSky, boolean frontBlocked, int frontSolid, double clearance, double wind) {
        this.openSky = openSky;
        this.frontBlocked = frontBlocked;
        this.frontSolid = frontSolid;
        this.clearance = clearance;
        this.wind = wind;
    }
    public boolean openSky() { return this.openSky; }
    public boolean frontBlocked() { return this.frontBlocked; }
    public int frontSolid() { return this.frontSolid; }
    public double clearance() { return this.clearance; }
    public double wind() { return this.wind; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof WindReading)) return false;
        WindReading that = (WindReading) o;
        return java.util.Objects.equals(this.openSky, that.openSky) && java.util.Objects.equals(this.frontBlocked, that.frontBlocked) && java.util.Objects.equals(this.frontSolid, that.frontSolid) && java.util.Objects.equals(this.clearance, that.clearance) && java.util.Objects.equals(this.wind, that.wind);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.openSky, this.frontBlocked, this.frontSolid, this.clearance, this.wind); }
    @Override public String toString() { return "WindReading[openSky=" + this.openSky + ", frontBlocked=" + this.frontBlocked + ", frontSolid=" + this.frontSolid + ", clearance=" + this.clearance + ", wind=" + this.wind + "]"; }
}

    public static WindReading measureKineticWind(World world, BlockPos pos, Direction front) {
        if (world == null || pos == null || front == null) {
            return new WindReading(false, true, 0, 0.25, 0.0);
        }
        boolean openSky = world.getDimension().hasSkyLight()
                && (world.isSkyVisible(pos.up()) || world.isSkyVisible(pos.offset(front)));
        if (!openSky) {
            return new WindReading(false, false, 0, 0.25, 0.0);
        }
        BlockPos hubFront = pos.offset(front);
        boolean frontBlocked = com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, hubFront)
                && world.getBlockState(hubFront).isFullOpaque(world, hubFront);
        int frontSolid = 0;
        Direction perp = front.rotateYClockwise();
        for (int dy = 0; dy <= 1; dy++) {
            for (int dSide = -1; dSide <= 1; dSide++) {
                if (dy == 0 && dSide == 0) continue;
                BlockPos checkPos = hubFront.add(perp.getOffsetX() * dSide, dy, perp.getOffsetZ() * dSide);
                if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, checkPos) && world.getBlockState(checkPos).isFullOpaque(world, checkPos)) {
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

    private boolean tickWindKineticGenerator(World world, BlockPos pos) {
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
            if (world.getTime() % 32L == 0L) {
                damageRotorSlot(wind > rotor.maxWind() ? 4 : 1);
            }
        }
        return true;
    }

    private boolean tickWaterKineticGenerator(World world, BlockPos pos) {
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
        boolean inOcean = (world.getBiome(pos).getCategory() == net.minecraft.world.biome.Biome.Category.OCEAN);
        boolean inRiverOrOcean = inOcean || (world.getBiome(pos).getCategory() == net.minecraft.world.biome.Biome.Category.RIVER);
        if (!inRiverOrOcean) {
            kineticStatusCode = 6;
            return false;
        }
        int ku = Math.round((float) (200.0 * rotor.efficiency()));
        kineticOutputRate = ku;
        kineticStatusCode = 0;
        if (kineticNode.buffer() < kineticNode.capacity()) {
            kineticNode.addKinetic(ku);
            if (world.getTime() % 20L == 0L) {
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
        FluidVariant exhaust = FluidVariant.of(Reg119.FLUID.get(new Identifier("ic2port",
                superheated ? "steam" : "distilled_water")));
        long exhaustDrops = (superheated ? 100L : 1L) * DROPLETS_PER_MB;
        try (Transaction tx = Transaction.openOuter()) {
            long extracted = fluidTank.extract(fluidTank.getResource(), steamPerTick, tx);
            long exhaustInserted = fluidOutputTank.insert(exhaust, exhaustDrops, tx);
            if (extracted == steamPerTick && exhaustInserted == exhaustDrops) {
                tx.commit();
                kineticOutputRate = ku;
                kineticNode.addKinetic(ku);
                if (world != null && world.getTime() % 20L == 0L) {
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

    private boolean tickStirlingKineticGenerator(World world, BlockPos pos) {
        int space = kineticNode.space();
        if (space < 2) return false;
        Fluid hotCoolantFluid = Reg119.FLUID.get(new Identifier("ic2port:hot_coolant"));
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

    private boolean triggerBoilerExplosion(World world, BlockPos pos) {
        if (!Ic2Config1201.get().enableSteamBoilerExplosions()) return false;
        PlayerEntity owner = null;
        if (ownerUuid != null && world instanceof net.minecraft.server.world.ServerWorld && world.getServer() != null) {
            owner = world.getServer().getPlayerManager().getPlayer(ownerUuid);
        }
        if (ownerUuid != null && owner == null) {
            return false;
        }
        if (owner != null) {
            if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, owner, pos)) {
                return false;
            }
        } else if (world instanceof net.minecraft.server.world.ServerWorld
                && com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201.isWithinSpawnProtection((net.minecraft.server.world.ServerWorld) world, pos)) {
            return false;
        }
        exploded = true;
        world.removeBlock(pos, false);
        com.ic2port.fabric.v114.special.ExplosiveEntity1201.createProtectedExplosion(
                world, owner, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                10.0f, 0.1f, 1.0f, false);
        return true;
    }

    private boolean tickSteamGenerator(World world, BlockPos pos) {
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
            String outPath = Reg119.FLUID.getId(fluidOutputTank.getResource().getFluid()).getPath();
            boolean wantSuperheated = boiler.isSuperheated();
            if ((wantSuperheated && !"superheated_steam".equals(outPath))
                    || (!wantSuperheated && !"steam".equals(outPath))) {
                lastSteamHeatInput = 0;
                boiler.coolIdle();
                return false;
            }
        }
        int wantedHu = boiler.maxUsefulHeatInputHu(waterAvailMb);
        int hu = wantedHu > 0 ? HeatSourceProvider1201.pullAdjacentHeat(world, pos, wantedHu) : 0;
        lastSteamHeatInput = hu;

        SteamBoilerState snap = boiler.snapshot();
        SteamBoilerState.StepResult step = boiler.tick(hu, waterAvailMb, distilled);
        if (step.explosion() && triggerBoilerExplosion(world, pos)) {
            return false;
        }
        if (step.waterConsumed() > 0 || step.steamProduced() > 0) {
            Fluid outFluid = Reg119.FLUID.get(new Identifier("ic2port",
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

    private boolean tickSteamRepressurizer(World world, BlockPos pos) {
        if (fluidTank.isResourceBlank()) return false;
        if (!TagRecipeResolver1201.isFluid(fluidTank.getResource(), TagRecipeResolver1201.FLUID_STEAM)) return false;
        long availMb = fluidTank.getAmount() / DROPLETS_PER_MB;
        long freeOutMb = (fluidOutputTank.getCapacity() - fluidOutputTank.getAmount()) / DROPLETS_PER_MB;
        int maxBatches = (int) Math.min(50L, Math.min(availMb, freeOutMb));
        if (maxBatches <= 0) return false;
        FluidVariant superSteam = FluidVariant.of(Reg119.FLUID.get(new Identifier("ic2port", "superheated_steam")));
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
                if (charged > 0) markDirty();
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
                        stack.decrement(1);
                        if (stack.isEmpty()) slots[FUEL_SLOT] = ItemStack.EMPTY;
                        return;
                    }
                }
                removeContainer(Items.BUCKET);
            }
        } else if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("biofuel_cell"))) {
            Fluid biogas = Reg119.FLUID.get(new Identifier("ic2port:biogas"));
            FluidVariant fv = biogas != Fluids.EMPTY ? FluidVariant.of(biogas) : FluidVariant.blank();
            Item emptyCell = ModItems1201.byId("empty_cell");
            if (!fv.isBlank() && acceptsFluidVariant(fv) && emptyCell != null) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.insert(fv, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET
                            && storeContainer(emptyCell)) {
                        tx.commit();
                        stack.decrement(1);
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
                Item returnItem = (univ != null && com.ic2port.fabric.v114.util.Misc116.isOf(stack, univ)) ? univ
                        : ((generic != null && com.ic2port.fabric.v114.util.Misc116.isOf(stack, generic)) ? generic : ModItems1201.byId("empty_cell"));
                try (Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.insert(fv, addDrops, tx) == addDrops
                            && returnItem != null && storeContainer(returnItem)) {
                        tx.commit();
                        stack.decrement(1);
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
                        markDirty();
                        return new ItemStack(Items.BUCKET);
                    }
                }
            }
        } else if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("biofuel_cell"))) {
            Fluid biogas = Reg119.FLUID.get(new Identifier("ic2port:biogas"));
            FluidVariant fv = biogas != Fluids.EMPTY ? FluidVariant.of(biogas) : FluidVariant.blank();
            Item emptyCell = ModItems1201.byId("empty_cell");
            if (!fv.isBlank() && acceptsFluidVariant(fv) && emptyCell != null) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (fluidTank.insert(fv, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                        tx.commit();
                        markDirty();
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
                Item returnItem = (univ != null && com.ic2port.fabric.v114.util.Misc116.isOf(stack, univ)) ? univ
                        : ((generic != null && com.ic2port.fabric.v114.util.Misc116.isOf(stack, generic)) ? generic : ModItems1201.byId("empty_cell"));
                if (returnItem != null) {
                    try (Transaction tx = Transaction.openOuter()) {
                        if (fluidTank.insert(fv, addDrops, tx) == addDrops) {
                            tx.commit();
                            markDirty();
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
        boolean isBlankUniv = com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("universal_fluid_cell"))
                && FluidCellItem1201.fluid(stack).isBlank();
        boolean isBlankFluidCell = com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("fluid_cell"))
                && FluidCellItem1201.fluid(stack).isBlank();
        boolean isEmptyCell = com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("empty_cell"));
        boolean isEmptyBucket = com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.BUCKET);
        if (!isBlankUniv && !isBlankFluidCell && !isEmptyCell && !isEmptyBucket) return ItemStack.EMPTY;
        ItemStack filled;
        if (isBlankUniv) {
            filled = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
            FluidCellItem1201.setFluid(filled, fv);
        } else if (isBlankFluidCell) {
            filled = new ItemStack(ModItems1201.byId("fluid_cell"));
            FluidCellItem1201.setFluid(filled, fv);
        } else if (isEmptyBucket) {
            String path = Reg119.FLUID.getId(fv.getFluid()).getPath();
            Item bucketItem = fv.getFluid() == Fluids.WATER ? Items.WATER_BUCKET
                    : (fv.getFluid() == Fluids.LAVA ? Items.LAVA_BUCKET
                    : Reg119.ITEM.get(new Identifier("ic2port", path + "_bucket")));
            if (bucketItem == Items.AIR) return ItemStack.EMPTY;
            filled = new ItemStack(bucketItem);
        } else {
            filled = FluidCellItem1201.filledCell(fv);
        }
        if (filled.isEmpty()) return ItemStack.EMPTY;
        try (Transaction tx = Transaction.openOuter()) {
            if (fluidOutputTank.extract(fv, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                tx.commit();
                markDirty();
                return filled;
            }
        }
        return ItemStack.EMPTY;
    }

    private void fillFluidOutputItem() {
        if (!"steam_generator".equals(generatorId)
                && !"steam_repressurizer".equals(generatorId)
                && !"steam_kinetic_generator".equals(generatorId)
                && !"stirling_kinetic_generator".equals(generatorId)) return;
        ItemStack stack = slots[FUEL_SLOT];
        if (stack.isEmpty()) return;
        if (fluidOutputTank.isResourceBlank() || fluidOutputTank.getAmount() < FluidConstants.BUCKET) return;
        FluidVariant fv = fluidOutputTank.getResource();
        boolean isBlankUniv = com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("universal_fluid_cell"))
                && FluidCellItem1201.fluid(stack).isBlank();
        boolean isBlankFluidCell = com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("fluid_cell"))
                && FluidCellItem1201.fluid(stack).isBlank();
        boolean isEmptyCell = com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("empty_cell"));
        boolean isEmptyBucket = com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.BUCKET);
        if (!isBlankUniv && !isBlankFluidCell && !isEmptyCell && !isEmptyBucket) return;
        ItemStack filled;
        if (isBlankUniv) {
            filled = new ItemStack(ModItems1201.byId("universal_fluid_cell"));
            FluidCellItem1201.setFluid(filled, fv);
        } else if (isBlankFluidCell) {
            filled = new ItemStack(ModItems1201.byId("fluid_cell"));
            FluidCellItem1201.setFluid(filled, fv);
        } else if (isEmptyBucket) {
            String path = Reg119.FLUID.getId(fv.getFluid()).getPath();
            Item bucketItem = fv.getFluid() == Fluids.WATER ? Items.WATER_BUCKET
                    : (fv.getFluid() == Fluids.LAVA ? Items.LAVA_BUCKET
                    : Reg119.ITEM.get(new Identifier("ic2port", path + "_bucket")));
            if (bucketItem == Items.AIR) return;
            filled = new ItemStack(bucketItem);
        } else {
            filled = FluidCellItem1201.filledCell(fv);
        }
        if (filled.isEmpty()) return;
        int maxOut = Math.min(getInvMaxStackAmount(), filled.getMaxCount());
        if (slots[CONTAINER_SLOT].isEmpty()
                || (com.ic2port.fabric.v114.util.Misc116.canCombine(slots[CONTAINER_SLOT], filled) && slots[CONTAINER_SLOT].getCount() < maxOut)) {
            try (Transaction tx = Transaction.openOuter()) {
                if (fluidOutputTank.extract(fv, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                    tx.commit();
                    stack.decrement(1);
                    if (stack.isEmpty()) slots[FUEL_SLOT] = ItemStack.EMPTY;
                    if (slots[CONTAINER_SLOT].isEmpty()) slots[CONTAINER_SLOT] = filled;
                    else slots[CONTAINER_SLOT].increment(1);
                }
            }
        }
    }

    private static Fluid resolveBucketFluid(ItemStack stack) {
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.LAVA_BUCKET)) return Fluids.LAVA;
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.WATER_BUCKET)) return Fluids.WATER;
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.BUCKET)) return Fluids.EMPTY;
        Identifier itemId = Reg119.ITEM.getId(stack.getItem());
        String path = itemId.getPath();
        if (!path.endsWith("_bucket")) return Fluids.EMPTY;
        Identifier fluidId = new Identifier(itemId.getNamespace(), path.substring(0, path.length() - 7));
        return com.ic2port.fabric.v114.util.Reg119.containsId(Reg119.FLUID, fluidId) ? Reg119.FLUID.get(fluidId) : Fluids.EMPTY;
    }

    private void pushOutputFluid(World world, BlockPos pos) {
        if (fluidOutputTank.isResourceBlank() || fluidOutputTank.getAmount() <= 0) return;
        for (Direction dir : Direction.values()) {
            BlockPos adj = pos.offset(dir);
            if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adj)) continue;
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
            if (!st.isEmpty() && Reg119.ITEM.getId(st.getItem()).getPath().equals(itemId)) {
                count += st.getCount();
            }
        }
        return count;
    }

    public boolean hasInstalledRotor() {
        for (int i : new int[]{FUEL_SLOT, EXTRA_SLOT_START}) {
            if (slots[i].isEmpty()) continue;
            String id = Reg119.ITEM.getId(slots[i].getItem()).getPath();
            if (RotorSpec.find(id) != null) return true;
        }
        return false;
    }

    public String installedRotorMaterial() {
        for (int i : new int[]{FUEL_SLOT, EXTRA_SLOT_START}) {
            if (slots[i].isEmpty()) continue;
            String id = Reg119.ITEM.getId(slots[i].getItem()).getPath();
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
            switch (rotor.radius()) {
    case 5:
return 1.25f;
    case 7:
return 1.65f;
    case 9:
return 2.0f;
    case 11:
return 2.4f;
    default:
return 1.5f;
}
        }
        return generatorId.contains("wind") ? 1.8f : 1.25f;
    }

    private RotorSpec findRotor(RotorSpec.Kind kind) {
        for (int i : new int[]{FUEL_SLOT, EXTRA_SLOT_START}) {
            if (slots[i].isEmpty()) continue;
            String id = Reg119.ITEM.getId(slots[i].getItem()).getPath();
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
            RotorSpec r = RotorSpec.find(Reg119.ITEM.getId(st.getItem()).getPath());
            if (r == null || (r.kind() != expected && !(expected == RotorSpec.Kind.WATER && r.kind() == RotorSpec.Kind.WIND))) continue;
            long dmg = Math.max(0L, (long) st.getOrCreateTag().getInt("rotorDamage")) + amount;
            if (dmg >= r.maxDamage()) {
                slots[i] = ItemStack.EMPTY;
                if (world != null && !world.isClient) {
                    world.updateListeners(pos, getCachedState(), getCachedState(), 2);
                }
            } else st.getOrCreateTag().putInt("rotorDamage", (int) dmg);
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
        if (fuel.isEmpty() || com.ic2port.fabric.v114.util.Misc116.isOf(fuel, Items.LAVA_BUCKET)) return;
        int rawTicks = fuelTicks(fuel.getItem());
        if (rawTicks <= 0) return;
        int duration = Math.max(1, rawTicks / 4);
        Item remainder = fuel.getItem().getRecipeRemainder();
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
        fuel.decrement(1);
        if (fuel.isEmpty()) slots[FUEL_SLOT] = ItemStack.EMPTY;
    }

    private void startLava() {
        ItemStack fuel = slots[FUEL_SLOT];
        if (fuel.isEmpty() || fuel.getItem() != Items.LAVA_BUCKET) return;
        if (!storeContainer(Items.BUCKET)) return;
        burnTicks = 1000;
        totalBurnTicks = 1000;
        fuel.decrement(1);
        if (fuel.isEmpty()) slots[FUEL_SLOT] = ItemStack.EMPTY;
    }

    private boolean storeContainer(Item item) {
        if (item == null || item == Items.AIR) return false;
        ItemStack sample = new ItemStack(item);
        int limit = Math.min(getInvMaxStackAmount(), sample.getMaxCount());
        if (slots[CONTAINER_SLOT].isEmpty()) {
            slots[CONTAINER_SLOT] = sample;
            return true;
        }
        if (com.ic2port.fabric.v114.util.Misc116.canCombine(slots[CONTAINER_SLOT], sample) && slots[CONTAINER_SLOT].getCount() < limit) {
            slots[CONTAINER_SLOT].increment(1);
            return true;
        }
        return false;
    }

    private void removeContainer(Item item) {
        if (!slots[CONTAINER_SLOT].isEmpty() && com.ic2port.fabric.v114.util.Misc116.isOf(slots[CONTAINER_SLOT], item)) {
            slots[CONTAINER_SLOT].decrement(1);
            if (slots[CONTAINER_SLOT].isEmpty()) slots[CONTAINER_SLOT] = ItemStack.EMPTY;
        }
    }

    private static int fuelTicks(Item item) {
        Integer ticks = FuelRegistry.INSTANCE.get(item);
        return ticks == null ? 0 : ticks;
    }

    private static boolean isWaterAdjacent(World world, BlockPos pos) {
        return countWaterBlocks(world, pos) > 0;
    }

    private static int countWaterBlocks(World world, BlockPos pos) {
        int count = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    BlockPos adj = pos.add(dx, dy, dz);
                    if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adj) && world.getFluidState(adj).matches(FluidTags.WATER)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private static int countWindObstructions(World world, BlockPos pos) {
        int count = 0;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = 0; dy <= 5; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (dx == 0 && dy == 0 && dz == 0) continue;
                    BlockPos adj = pos.add(dx, dy, dz);
                    if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adj) && !world.getBlockState(adj).isAir()) {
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
                return allowEmptyFillContainer && com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.BUCKET);
            }
            return acceptsFluidVariant(FluidVariant.of(f));
        }
        if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("biofuel_cell"))) {
            Fluid biogas = Reg119.FLUID.get(new Identifier("ic2port:biogas"));
            return biogas != Fluids.EMPTY && acceptsFluidVariant(FluidVariant.of(biogas));
        }
        if (stack.getItem() instanceof FluidCellItem1201) {
            FluidVariant fv = FluidCellItem1201.fluid(stack);
            if (fv.isBlank()) {
                return allowEmptyFillContainer && (com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("empty_cell"))
                        || com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("universal_fluid_cell"))
                        || com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("fluid_cell")));
            }
            return acceptsFluidVariant(fv);
        }
        return false;
    }

    private boolean acceptsFuel(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String path = Reg119.ITEM.getId(stack.getItem()).getPath();
        switch (generatorId) {
    case "geothermal_generator":
    case "semifluid_generator":
    case "fluid_heat_generator":
return acceptsFluidItem(stack, false);
    case "water_generator":
return com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.WATER_BUCKET)
    || (stack.getItem() instanceof FluidCellItem1201 && com.ic2port.fabric.v114.util.Misc116.isOf(FluidCellItem1201.fluid(stack), Fluids.WATER));
    case "rt_generator":
    case "rt_heat_generator":
return "radioisotope_heat_generator_pellet".equals(path);
    case "electric_heat_generator":
return "coil".equals(path);
    case "electric_kinetic_generator":
return "electric_motor".equals(path);
    case "wind_kinetic_generator": {
RotorSpec rotor = RotorSpec.find(path);
return rotor != null && rotor.kind() == RotorSpec.Kind.WIND;
    }
    case "water_kinetic_generator": {
RotorSpec rotor = RotorSpec.find(path);
return rotor != null && (rotor.kind() == RotorSpec.Kind.WATER || rotor.kind() == RotorSpec.Kind.WIND);
    }
    case "steam_kinetic_generator": {
RotorSpec rotor = RotorSpec.find(path);
return rotor != null && rotor.kind() == RotorSpec.Kind.STEAM;
    }
    case "generator":
    case "solid_heat_generator":
return !com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.LAVA_BUCKET) && fuelTicks(stack.getItem()) > 0;
    default:
return false;
}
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
                slots[EXTRA_SLOT_START] = com.ic2port.fabric.v114.util.Misc119.copyWithCount(stack, 1);
                markDirty();
                return 1;
            }
            return 0;
        }
        String path = Reg119.ITEM.getId(stack.getItem()).getPath();
        if ("radioisotope_heat_generator_pellet".equals(path) || "coil".equals(path)
                || "electric_motor".equals(path) || "steam_turbine".equals(path)) {
            int maxStack = "steam_turbine".equals(path) ? 1
                    : ("radioisotope_heat_generator_pellet".equals(path) ? 6 : 10);
            ItemStack cur = slots[FUEL_SLOT];
            if (cur.isEmpty()) {
                int add = Math.min(maxStack, Math.min(stack.getMaxCount(), stack.getCount()));
                if (add > 0) {
                    slots[FUEL_SLOT] = com.ic2port.fabric.v114.util.Misc119.copyWithCount(stack, add);
                    markDirty();
                }
                return add;
            }
            if (maxStack > 1 && com.ic2port.fabric.v114.util.Misc116.canCombine(cur, stack) && cur.getCount() < maxStack) {
                int add = Math.min(maxStack - cur.getCount(), stack.getCount());
                cur.increment(add);
                markDirty();
                return add;
            }
            return 0;
        }
        int fuelLimit = Math.min(getInvMaxStackAmount(), stack.getMaxCount());
        if (slots[FUEL_SLOT].isEmpty()) slots[FUEL_SLOT] = com.ic2port.fabric.v114.util.Misc119.copyWithCount(stack, 1);
        else if (com.ic2port.fabric.v114.util.Misc116.canCombine(slots[FUEL_SLOT], stack) && slots[FUEL_SLOT].getCount() < fuelLimit) {
            slots[FUEL_SLOT].increment(1);
        } else return 0;
        markDirty();
        if (world != null && !world.isClient) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 2);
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
        if (!hasWorld()) return 0.0f;
        boolean spinning = getCachedState().contains(GeneratorBlock1201.LIT)
                && getCachedState().get(GeneratorBlock1201.LIT);
        if (!spinning) return 0.0f;
        int rate = kineticOutputRate > 0 ? kineticOutputRate : kineticNode.buffer();
        return Math.min(18.0f, Math.max(3.5f, 3.5f + rate * 0.025f));
    }

    public ItemStack takeContainer() {
        ItemStack result = slots[CONTAINER_SLOT].copy();
        slots[CONTAINER_SLOT] = ItemStack.EMPTY;
        markDirty();
        return result;
    }

    public ItemStack takeFuel() {
        ItemStack result = slots[FUEL_SLOT].copy();
        slots[FUEL_SLOT] = ItemStack.EMPTY;
        markDirty();
        if (world != null && !world.isClient) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 2);
        }
        return result;
    }

    public void dropExtraSlots(World world, BlockPos pos) {
        for (int i = EXTRA_SLOT_START; i < SIZE; i++) {
            if (!slots[i].isEmpty()) {
                ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), slots[i].copy());
                slots[i] = ItemStack.EMPTY;
            }
        }
    }

    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt);
        nbt.putString("generator", generatorId);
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
        if ("kinetic_generator".equals(generatorId)) {
            nbt.putLong("kineticPacketLimit", kineticPacketLimit);
        }
        if (ownerUuid != null) {
            nbt.putUuid("ownerUuid", ownerUuid);
        }
        if (!slots[FUEL_SLOT].isEmpty()) nbt.put("fuel", slots[FUEL_SLOT].toTag(new CompoundTag()));
        if (!slots[CONTAINER_SLOT].isEmpty()) nbt.put("container", slots[CONTAINER_SLOT].toTag(new CompoundTag()));
        ListTag extras = new ListTag();
        for (int i = EXTRA_SLOT_START; i < SIZE; i++) {
            CompoundTag c = new CompoundTag();
            if (!slots[i].isEmpty()) slots[i].toTag(c);
            extras.add(c);
        }
        nbt.put("extras", extras);
        CompoundTag inTank = new CompoundTag();
        fluidTank.toTag(inTank);
        nbt.put("fluidTank", inTank);
        CompoundTag outTank = new CompoundTag();
        fluidOutputTank.toTag(outTank);
        nbt.put("fluidOutputTank", outTank);
    

        return nbt;

    }

    @Override public void fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        if (hasWorld()) initFromState(getCachedState());
        else if (nbt.contains("generator")) {
            Block b = ModBlocks1201.blockById(nbt.getString("generator"));
            if (b != null) initFromState(b.getDefaultState());
        }
        node.restoreAvailable(nbt.getLong("available"));
        consumerNode.buffer().setStored(Math.max(0, Math.min(consumerNode.buffer().capacity(), nbt.getLong("consumerStored"))));
        burnTicks = Math.max(0, nbt.getInt("burnTicks"));
        totalBurnTicks = Math.max(burnTicks, nbt.getInt("totalBurnTicks"));
        if (nbt.contains("waterEuAccum")) { double wea = nbt.getDouble("waterEuAccum"); waterEuAccum = Double.isFinite(wea) && wea >= 0.0 ? Math.min(wea, 1000.0) : 0.0; }
        if (nbt.contains("stirlingCoolantAccum")) { double sca = nbt.getDouble("stirlingCoolantAccum"); stirlingCoolantAccum = Double.isFinite(sca) && sca >= 0.0 ? Math.min(sca, 100.0) : 0.0; }
        pendingAshes = nbt.getBoolean("pendingAshes");
        if (nbt.contains("fluidHeatRate")) fluidHeatRate = Math.max(0, Math.min(200, nbt.getInt("fluidHeatRate")));
        if (nbt.contains("semifluidRate") && nbt.getInt("semifluidRate") > 0) {
            semifluidRate = Math.max(1, Math.min(256, nbt.getInt("semifluidRate")));
        }
        heatNode.setBuffer(nbt.getInt("heatBuffer"));
        kineticNode.setBuffer(nbt.getInt("kineticBuffer"));
        kineticOutputRate = Math.max(0, nbt.getInt("kineticOutputRate"));
        if ("kinetic_generator".equals(generatorId) && nbt.contains("kineticPacketLimit")) {
            long kl = nbt.getLong("kineticPacketLimit");
            kineticPacketLimit = kl >= 512L ? 512L : (kl >= 128L ? 128L : 32L);
            node.setPacketLimitOverride(kineticPacketLimit);
        }
        ownerUuid = nbt.containsUuid("ownerUuid") ? nbt.getUuid("ownerUuid") : null;
        if (nbt.contains("boilerTemp")) {
            boiler.restore(nbt.getDouble("boilerTemp"), nbt.getInt("boilerPressure"),
                    Math.max(1, nbt.getInt("boilerRate")), nbt.getInt("boilerCalc"),
                    nbt.getDouble("boilerHeatBuffer"), nbt.getBoolean("boilerWasDry"));
        }
        slots[FUEL_SLOT] = nbt.contains("fuel") ? ItemStack.fromTag(nbt.getCompound("fuel")) : ItemStack.EMPTY;
        slots[CONTAINER_SLOT] = nbt.contains("container") ? ItemStack.fromTag(nbt.getCompound("container")) : ItemStack.EMPTY;
        ListTag extras = nbt.getList("extras", 10);
        for (int i = EXTRA_SLOT_START; i < SIZE; i++) {
            int idx = i - EXTRA_SLOT_START;
            slots[i] = idx < extras.size() && !extras.getCompound(idx).isEmpty()
                    ? ItemStack.fromTag(extras.getCompound(idx)) : ItemStack.EMPTY;
        }
        if (nbt.contains("fluidTank")) {
            fluidTank.readNbt(nbt.getCompound("fluidTank"));
            fluidTank.amount = Math.max(0L, Math.min(fluidTank.getCapacity(), fluidTank.amount));
            if (fluidTank.amount == 0L || fluidTank.variant.isBlank()) {
                fluidTank.amount = 0L;
                fluidTank.variant = FluidVariant.blank();
            }
        }
        if (nbt.contains("fluidOutputTank")) {
            fluidOutputTank.readNbt(nbt.getCompound("fluidOutputTank"));
            fluidOutputTank.amount = Math.max(0L, Math.min(fluidOutputTank.getCapacity(), fluidOutputTank.amount));
            if (fluidOutputTank.amount == 0L || fluidOutputTank.variant.isBlank()) {
                fluidOutputTank.amount = 0L;
                fluidOutputTank.variant = FluidVariant.blank();
            }
        }
    }

    @Override public CompoundTag toInitialChunkDataTag() {
        CompoundTag tag = new CompoundTag();
        tag.putString("generator", generatorId);
        if ("wind_kinetic_generator".equals(generatorId) || "water_kinetic_generator".equals(generatorId)) {
            tag.putInt("kineticOutputRate", kineticOutputRate);
            if (!slots[FUEL_SLOT].isEmpty()) tag.put("fuel", slots[FUEL_SLOT].toTag(new CompoundTag()));
        }
        return tag;
    }
    @Override public BlockEntityUpdateS2CPacket toUpdatePacket() {
        return new BlockEntityUpdateS2CPacket(this.pos, 0, this.toInitialChunkDataTag());
    }

    public GeneratorNode node() { return node; }
    public long storedEnergy() {
        return isNonEuBlock() ? 0L : (isEuConsumer() ? consumerNode.buffer().stored() : node.available());
    }
    public long energyCapacity() {
        return isNonEuBlock() ? 0L : (isEuConsumer() ? consumerNode.buffer().capacity() : spec.buffer());
    }
    public EnergyNode activeEnergyNode() { return isEuConsumer() ? consumerNode : node; }
    public PropertyDelegate properties() { return properties; }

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

    @Override public int[] getInvAvailableSlots(Direction side) {
        if (side == null) return NO_SLOTS;
        return SidedAccessPolicy1201.isBottom(side.ordinal())
                ? ((slotMask() & 2) == 0 ? INPUT_OUTPUT_SLOTS : OUTPUT_SLOTS)
                : INPUT_OUTPUT_SLOTS;
    }
    @Override public boolean canInsertInvStack(int slot, ItemStack stack, Direction side) {
        if (side == null || !SidedAccessPolicy1201.canInsert(side.ordinal(), slot) || !isValidInvStack(FUEL_SLOT, stack)) {
            return false;
        }
        int limit = maxCountForSlot(slot, stack);
        ItemStack cur = slots[slot];
        return cur.isEmpty() || (com.ic2port.fabric.v114.util.Misc116.canCombine(cur, stack) && cur.getCount() < limit);
    }
    @Override public boolean canExtractInvStack(int slot, ItemStack stack, Direction side) {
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
            String p = Reg119.ITEM.getId(stack.getItem()).getPath();
            if ("radioisotope_heat_generator_pellet".equals(p)) return 6;
            if ("coil".equals(p) || "electric_motor".equals(p)) return 10;
            if ("steam_turbine".equals(p) || RotorSpec.find(p) != null) return 1;
        }
        return Math.min(getInvMaxStackAmount(), stack.getMaxCount());
    }
    @Override public int getInvSize() { return SIZE; }
    @Override public boolean isInvEmpty() {
        for (ItemStack s : slots) if (!s.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getInvStack(int slot) { return slot >= 0 && slot < SIZE ? slots[slot] : ItemStack.EMPTY; }
    @Override public ItemStack takeInvStack(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0) return ItemStack.EMPTY;
        ItemStack stack = slots[slot];
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack result = stack.split(amount);
        if (stack.isEmpty()) slots[slot] = ItemStack.EMPTY;
        markDirty();
        if (world != null && !world.isClient && (slot == FUEL_SLOT || slot == EXTRA_SLOT_START)) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 2);
        }
        return result;
    }
    @Override public ItemStack removeInvStack(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack result = slots[slot].copy();
        slots[slot] = ItemStack.EMPTY;
        markDirty();
        if (world != null && !world.isClient && (slot == FUEL_SLOT || slot == EXTRA_SLOT_START)) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 2);
        }
        return result;
    }
    @Override public void setInvStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        slots[slot] = stack;
        if (!stack.isEmpty()) {
            int limit = maxCountForSlot(slot, stack);
            if (stack.getCount() > limit) stack.setCount(limit);
        }
        markDirty();
        if (world != null && !world.isClient && (slot == FUEL_SLOT || slot == EXTRA_SLOT_START)) {
            world.updateListeners(pos, getCachedState(), getCachedState(), 2);
        }
    }
    @Override public boolean canPlayerUseInv(PlayerEntity player) {
        return world != null && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64.0;
    }
    @Override public boolean isValidInvStack(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        String path = Reg119.ITEM.getId(stack.getItem()).getPath();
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
    @Override public void clear() {
        for (int i = 0; i < SIZE; i++) slots[i] = ItemStack.EMPTY;
        markDirty();
    }
}
