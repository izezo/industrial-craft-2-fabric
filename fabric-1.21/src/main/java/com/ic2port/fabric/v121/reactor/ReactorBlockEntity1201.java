package com.ic2port.fabric.v121.reactor;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.core.reactor.ReactorLayout;
import com.ic2port.core.reactor.ReactorNode;
import com.ic2port.core.reactor.ReactorState;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.config.Ic2Config1201;
import com.ic2port.fabric.v121.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v121.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v121.radiation.RadiationStatusEffect1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import com.ic2port.core.reactor.ComponentState;
import com.ic2port.fabric.v121.Ic2PortFabric1201;
import com.ic2port.fabric.v121.recipe.TagRecipeResolver1201;
import com.ic2port.fabric.v121.screen.EnergyProperties1201;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ItemScatterer;

/** Nuclear reactor block entity: 6x3..6x9 EU reactor or 5x5 Fluid Reactor. */
public final class ReactorBlockEntity1201 extends BlockEntity implements EnergyNodeProvider1201, SidedInventory {
    public static final int SLOTS = ReactorLayout.SLOTS;
    private static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000L;

    private final ReactorLayout layout = new ReactorLayout();
    private final ReactorState state = new ReactorState(ReactorNode.defaultSpec(), layout);
    private final ReactorNode node = new ReactorNode(state, VoltageTier.IV, 100_000);
    private final SingleFluidStorage coolantTank = SingleFluidStorage.withFixedCapacity(
            FluidConstants.BUCKET * 10, this::markDirty);
    private final SingleFluidStorage hotCoolantTank = SingleFluidStorage.withFixedCapacity(
            FluidConstants.BUCKET * 10, this::markDirty);
    private boolean exploded;
    private int tickCounter;
    private int chambers;
    private boolean fluidReactor;
    private boolean cachedFluidChecked;
    private boolean lastPowered;
    private long lastCycleEuPerTick;
    private long lastFluidOutputPerTick;
    @org.jetbrains.annotations.Nullable
    private java.util.UUID ownerUuid;
    private final PropertyDelegate properties = new PropertyDelegate() {
        @Override public int get(int index) {
            double mult = Ic2Config1201.get().nuclearFactor() * Ic2Config1201.get().globalEuGenerationFactor();
            long outRate = (!lastPowered || state.melted()) ? 0L
                    : (fluidReactor ? lastFluidOutputPerTick : Math.round(lastCycleEuPerTick * mult));
            return switch (index) {
                case 0 -> EnergyProperties1201.low16(state.heat());
                case 1 -> EnergyProperties1201.low16(state.maxHeat());
                case 2 -> EnergyProperties1201.low16(node.stored());
                case 3 -> state.melted() ? 1 : 0;
                case 4 -> chambers;
                case 5 -> fluidReactor ? 1 : 0;
                case 6 -> EnergyProperties1201.low16(outRate);
                case 7 -> (int) (coolantTank.getAmount() * 1000L / FluidConstants.BUCKET);
                case 8 -> (int) (hotCoolantTank.getAmount() * 1000L / FluidConstants.BUCKET);
                case 9 -> EnergyProperties1201.high16(state.heat());
                case 10 -> EnergyProperties1201.high16(state.maxHeat());
                case 11 -> EnergyProperties1201.high16(node.stored());
                case 12 -> EnergyProperties1201.high16(outRate);
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int size() { return 14; }
    };

    public ReactorBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.REACTOR_ENTITY, pos, state);
        this.layout.setChambers(0);
        this.node.setTickSource(() -> world != null ? world.getTime() : -1L);
    }

    public static void tick(World world, BlockPos pos, BlockState blockState, ReactorBlockEntity1201 entity) {
        if (world.isClient || entity.exploded) return;
        int prevChambers = entity.chambers;
        boolean prevFluid = entity.fluidReactor;
        long prevHeat = entity.state.heat();
        long prevStored = entity.node.stored();
        int prevTickCounter = entity.tickCounter;

        int newChambers = countChambersIfLoaded(world, pos);
        if (newChambers < 0) return;
        if (newChambers < prevChambers) {
            entity.dropDeactivatedColumnComponents(newChambers);
        }
        if (newChambers != prevChambers) {
            entity.cachedFluidChecked = false;
        }
        entity.chambers = newChambers;
        entity.layout.setChambers(entity.chambers);
        if (!entity.cachedFluidChecked || world.getTime() % 20L == 0L) {
            Boolean fluidComplete = checkFluidReactorComplete(world, pos);
            if (fluidComplete != null) {
                entity.fluidReactor = fluidComplete;
                entity.cachedFluidChecked = true;
            }
        }
        if (entity.fluidReactor && !prevFluid) {
            entity.lastCycleEuPerTick = 0L;
            entity.node.restore(0L);
            entity.node.setPacketTier(VoltageTier.LV);
        } else if (!entity.fluidReactor && prevFluid) {
            entity.lastFluidOutputPerTick = 0L;
        }
        entity.state.setFluidMode(entity.fluidReactor);

        boolean powered = isReactorPowered(world, pos, entity.fluidReactor);
        entity.lastPowered = powered;
        boolean stepped = false;
        if (entity.layout.fuelRodCount() == 0 || entity.state.melted()) {
            entity.lastCycleEuPerTick = 0L;
            entity.lastFluidOutputPerTick = 0L;
        }
        if (powered) {
            if (entity.tickCounter == 0) {
                entity.stepReactorCycle(world, pos);
                stepped = true;
            }
            entity.tickCounter = (entity.tickCounter + 1) % 20;
            if (!entity.fluidReactor && entity.lastCycleEuPerTick > 0L && !entity.state.melted()) {
                double mult = Ic2Config1201.get().nuclearFactor() * Ic2Config1201.get().globalEuGenerationFactor();
                entity.node.setPacketTier(ReactorNode.tierForOutput(Math.round(entity.lastCycleEuPerTick * mult)));
                entity.node.depositPerTickEu(entity.lastCycleEuPerTick, mult);
            }
        } else {
            entity.lastFluidOutputPerTick = 0L;
            if (world.getTime() % 20L == 0L && entity.state.heat() > 0L
                    && Ic2Config1201.get().enableReactorMeltdown()) {
                entity.applyHullHeatEffects(world, pos);
            }
        }
        if (blockState.contains(ReactorBlock1201.LIT)) {
            boolean lit = powered && entity.layout.fuelRodCount() > 0 && !entity.state.melted();
            if (blockState.get(ReactorBlock1201.LIT) != lit) {
                world.setBlockState(pos, blockState.with(ReactorBlock1201.LIT, lit), Block.NOTIFY_LISTENERS);
            }
        }
        if (entity.state.melted() || entity.state.heat() >= entity.state.maxHeat()) {
            entity.triggerMeltdown(world, pos);
            return;
        }
        WorldEnergyNetworks1201.get(world).networkFor(pos);
        if (entity.state.heat() != prevHeat) {
            world.updateComparators(pos, blockState.getBlock());
            for (Direction dir : Direction.values()) {
                BlockPos cp = pos.offset(dir);
                if (world.isChunkLoaded(cp) && world.getBlockState(cp).getBlock() instanceof ReactorChamberBlock1201 ch) {
                    world.updateComparators(cp, ch);
                }
            }
            if (entity.fluidReactor) {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dy = -2; dy <= 2; dy++) {
                        for (int dz = -2; dz <= 2; dz++) {
                            if (Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) != 2) continue;
                            BlockPos pp = pos.add(dx, dy, dz);
                            if (world.isChunkLoaded(pp) && world.getBlockState(pp).getBlock() instanceof ReactorPortBlock1201 port) {
                                world.updateComparators(pp, port);
                            }
                        }
                    }
                }
            }
        }
        if (stepped || entity.state.heat() != prevHeat || entity.chambers != prevChambers
                || entity.fluidReactor != prevFluid) {
            world.updateListeners(pos, world.getBlockState(pos), world.getBlockState(pos), Block.NOTIFY_LISTENERS);
        }
        if (stepped || entity.tickCounter != prevTickCounter || entity.chambers != prevChambers
                || entity.fluidReactor != prevFluid || entity.state.heat() != prevHeat
                || entity.node.stored() != prevStored) {
            entity.markDirty();
        }
    }

    /** Executes one 20-tick reactor pulse cycle directly (also usable in tests). */
    public void stepReactorCycle(World world, BlockPos pos) {
        if (exploded) return;
        boolean cooled;
        if (fluidReactor) {
            lastCycleEuPerTick = 0L;
            Fluid hotCoolant = Registries.FLUID.get(Identifier.of("ic2port:hot_coolant"));
            long freeHot = (hotCoolantTank.getResource().isBlank() || hotCoolantTank.getResource().isOf(hotCoolant))
                    ? Math.max(0L, hotCoolantTank.getCapacity() - hotCoolantTank.getAmount()) : 0L;
            long availDroplets = (hotCoolant != Fluids.EMPTY
                    && TagRecipeResolver1201.isFluid(
                            coolantTank.getResource(),
                            TagRecipeResolver1201.FLUID_COOLANT))
                    ? Math.min(coolantTank.getAmount(), freeHot) : 0L;
            long availMb = availDroplets / DROPLETS_PER_MB;
            cooled = availMb > 0L;
            node.tick(cooled, Ic2Config1201.get().nuclearFactor() * Ic2Config1201.get().globalEuGenerationFactor());
            long convertedMb = 0L;
            if (cooled && state.lastFluidHeat() > 0) {
                // lastFluidHeat() is hU/t; liquid_heat_exchanger yields 10 hU/mB, so 2 mB per hU/t per 20-tick cycle.
                long desiredMb = state.lastFluidHeat() * 2L;
                long targetMb = Math.min(availMb, desiredMb);
                long conv = targetMb * DROPLETS_PER_MB;
                if (conv > 0L) {
                    try (Transaction tx = Transaction.openOuter()) {
                        if (coolantTank.extract(coolantTank.getResource(), conv, tx) == conv
                                && hotCoolantTank.insert(FluidVariant.of(hotCoolant), conv, tx) == conv) {
                            tx.commit();
                            convertedMb = targetMb;
                        }
                    }
                }
                long uncooled = Math.max(0L, (desiredMb - convertedMb + 3L) / 4L);
                if (uncooled > 0L) state.addHeat(uncooled);
            }
            lastFluidOutputPerTick = cooled ? (convertedMb / 2L) : 0L;
            if (state.heat() >= state.maxHeat() && !state.melted()) {
                state.restore(state.maxHeat(), 0, true);
            }
        } else {
            lastFluidOutputPerTick = 0L;
            cooled = true;
            lastCycleEuPerTick = state.tick(cooled);
            double mult = Ic2Config1201.get().nuclearFactor() * Ic2Config1201.get().globalEuGenerationFactor();
            node.setPacketTier(ReactorNode.tierForOutput(Math.round(lastCycleEuPerTick * mult)));
            // When stepReactorCycle is invoked directly inside ReactorBlockEntity1201.tick (tickCounter == 0
            // on powered tick), tick() deposits this tick's 1x slice; skip dumping 20x lump-sum packets!
        }
        if (world != null && Ic2Config1201.get().enableReactorMeltdown()) {
            applyHullHeatEffects(world, pos);
        }
    }

    @org.jetbrains.annotations.Nullable
    public java.util.UUID ownerUuid() { return ownerUuid; }
    public void setOwnerUuid(@org.jetbrains.annotations.Nullable java.util.UUID uuid) {
        this.ownerUuid = uuid;
        markDirty();
    }

    public static boolean canHeatAffectPosition(World world, BlockPos targetPos) {
        if (world instanceof net.minecraft.server.world.ServerWorld serverWorld) {
            return com.ic2port.fabric.v121.machine.MinerBlockEntity1201.canMinePosition(serverWorld, targetPos);
        }
        return world.isInBuildLimit(targetPos) && world.isChunkLoaded(targetPos)
                && world.getWorldBorder().contains(targetPos) && world.canSetBlock(targetPos);
    }

    public static boolean canHeatAffectPosition(World world, BlockPos targetPos,
            @org.jetbrains.annotations.Nullable java.util.UUID ownerUuid) {
        if (!canHeatAffectPosition(world, targetPos)) return false;
        if (world instanceof net.minecraft.server.world.ServerWorld sw) {
            if (ownerUuid != null && sw.getServer() != null) {
                PlayerEntity owner = sw.getServer().getPlayerManager().getPlayer(ownerUuid);
                if (owner != null) {
                    return com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(
                            sw, owner, targetPos, sw.getBlockState(targetPos), sw.getBlockEntity(targetPos));
                }
                return !com.ic2port.fabric.v121.special.ExplosiveBlock1201.hasClaimModLoaded();
            }
            return com.ic2port.fabric.v121.special.ExplosiveBlock1201.canModifyWithoutActor(sw, targetPos);
        }
        return true;
    }

    public static boolean isProtectedFromHeatMelt(World world, BlockPos targetPos) {
        BlockEntity be = world.getBlockEntity(targetPos);
        if (be instanceof com.ic2port.fabric.v121.special.SpecialMachineBlockEntity1201 special
                && (special.isSafe() || special.isTrade() || special.isWirelessTrade())) {
            return true;
        }
        if (be instanceof com.ic2port.fabric.v121.machine.LogisticsBlockEntity1201 log
                && "energy_o_mat".equals(log.machineId())) {
            return true;
        }
        return false;
    }

    private void applyHullHeatEffects(World world, BlockPos pos) {
        long max = Math.max(1L, state.maxHeat());
        double ratio = (double) state.heat() / max;
        if (ratio >= 0.40) {
            boolean evaporated = false;
            for (Direction d : Direction.values()) {
                BlockPos adj = pos.offset(d);
                if (canHeatAffectPosition(world, adj, ownerUuid) && world.getBlockState(adj).isOf(Blocks.WATER)) {
                    world.setBlockState(adj, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                    evaporated = true;
                }
            }
            if (evaporated) {
                world.playSound(null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH,
                        SoundCategory.BLOCKS, 0.5f, 2.2f);
            }
        }
        if (ratio >= 0.50) {
            boolean radEnabled = Ic2Config1201.get().enableRadiation();
            List<LivingEntity> entities = world.getEntitiesByClass(LivingEntity.class,
                    new Box(pos).expand(8.0), e -> !e.isSpectator() && !(e instanceof net.minecraft.entity.player.PlayerEntity p && p.isCreative()) && !RadiationStatusEffect1201.hasHazmatProtection(e));
            for (LivingEntity e : entities) {
                if (radEnabled) {
                    e.addStatusEffect(new StatusEffectInstance(RadiationStatusEffect1201.RADIATION, 100, 0));
                }
                if (ratio >= 0.85) {
                    e.setOnFireFor(3);
                    com.ic2port.fabric.v121.util.Damage121.damage(e, world, e.getDamageSources().inFire(), 4.0f);
                }
            }
        }
        if (ratio >= 0.70) {
            int dx = world.random.nextInt(5) - 2;
            int dy = world.random.nextInt(5) - 2;
            int dz = world.random.nextInt(5) - 2;
            if (fluidReactor && Math.abs(dx) <= 1 && Math.abs(dy) <= 1 && Math.abs(dz) <= 1) {
                return;
            }
            BlockPos melt = pos.add(dx, dy, dz);
            if (canHeatAffectPosition(world, melt, ownerUuid)) {
                BlockState s = world.getBlockState(melt);
                BlockEntity meltBe = world.getBlockEntity(melt);
                String meltPath = Registries.BLOCK.getId(s.getBlock()).getPath();
                if (s.isAir() && world.isChunkLoaded(melt.down())
                        && world.getBlockState(melt.down()).isSideSolidFullSquare(world, melt.down(), Direction.UP)) {
                    world.setBlockState(melt, Blocks.FIRE.getDefaultState(), Block.NOTIFY_ALL);
                } else if (!s.isAir() && s.getHardness(world, melt) >= 0 && !s.isOf(Blocks.BEDROCK)
                        && !s.isOf(Blocks.FIRE) && !s.isOf(Blocks.LAVA)
                        && !(meltBe instanceof ReactorBlockEntity1201)
                        && !(meltBe instanceof ReactorChamberBlockEntity1201)
                        && !(meltBe instanceof ReactorPortBlockEntity1201)
                        && !isProtectedFromHeatMelt(world, melt)
                        && !"reactor_vessel".equals(meltPath)
                        && !"reinforced_stone".equals(meltPath)
                        && !"reinforced_glass".equals(meltPath)
                        && !"reinforced_glass_pane".equals(meltPath)
                        && !"reinforced_door".equals(meltPath)) {
                    world.setBlockState(melt, Blocks.LAVA.getDefaultState(), Block.NOTIFY_ALL);
                }
            }
        }
    }

    private void triggerMeltdown(World world, BlockPos pos) {
        if (Ic2Config1201.get().enableReactorMeltdown()) {
            exploded = true;
            double reduction = layout.explosionMultiplier();
            int totalCells = 0;
            int activeCols = Math.max(3, Math.min(ReactorLayout.COLUMNS, 3 + chambers));
            for (int slot = 0; slot < SLOTS; slot++) {
                if ((slot % ReactorLayout.COLUMNS) >= activeCols) continue;
                ReactorComponents.Component comp = ReactorComponents.find(layout.get(slot));
                if (comp != null && comp.kind() == ReactorComponents.Kind.FUEL) {
                    totalCells += Math.max(1, comp.cells());
                }
            }
            double limit = Ic2Config1201.get().explosionPowerLimit();
            float power = limit <= 0.0 ? 0.0f
                    : (float) Math.min(limit, Math.max(2.0, (10.0 + totalCells) * reduction));
            for (int slot = 0; slot < SLOTS; slot++) layout.clear(slot);
            world.removeBlock(pos, false);
            if (Ic2Config1201.get().enableRadiation()) {
                List<LivingEntity> victims = world.getEntitiesByClass(LivingEntity.class,
                        new Box(pos).expand(16.0), e -> !e.isSpectator()
                                && !(e instanceof net.minecraft.entity.player.PlayerEntity p && p.isCreative())
                                && !RadiationStatusEffect1201.hasHazmatProtection(e));
                for (LivingEntity victim : victims) {
                    if (!canHeatAffectPosition(world, victim.getBlockPos(), ownerUuid)) continue;
                    victim.addStatusEffect(new StatusEffectInstance(RadiationStatusEffect1201.RADIATION, 600, 1));
                }
            }
            if (power > 0.0f) {
                com.ic2port.fabric.v121.special.ExplosiveEntity1201.createProtectedExplosion(
                        world, null, ownerUuid, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        power, Math.min(1.0f, 1.0f / Math.max(1.0f, power)), 1.0f, true);
            }
        } else {
            BlockState bs = world.getBlockState(pos);
            if (bs.contains(ReactorBlock1201.LIT) && bs.get(ReactorBlock1201.LIT)) {
                world.setBlockState(pos, bs.with(ReactorBlock1201.LIT, false), Block.NOTIFY_LISTENERS);
            }
            world.updateListeners(pos, world.getBlockState(pos), world.getBlockState(pos), Block.NOTIFY_LISTENERS);
            markDirty();
        }
    }

    private static int countChambersIfLoaded(World world, BlockPos pos) {
        if (world == null) return -1;
        Block chamberBlock = Registries.BLOCK.get(Identifier.of("ic2port:reactor_chamber"));
        int count = 0;
        for (Direction d : Direction.values()) {
            BlockPos p = pos.offset(d);
            if (!world.isChunkLoaded(p)) return -1;
            if (world.getBlockState(p).isOf(chamberBlock)) count++;
        }
        return count;
    }

    public static int countChambers(World world, BlockPos pos) {
        if (world == null) return 0;
        Block chamberBlock = Registries.BLOCK.get(Identifier.of("ic2port:reactor_chamber"));
        int count = 0;
        for (Direction d : Direction.values()) {
            BlockPos p = pos.offset(d);
            if (world.isChunkLoaded(p) && world.getBlockState(p).isOf(chamberBlock)) count++;
        }
        return count;
    }

    public static Boolean checkFluidReactorComplete(World world, BlockPos pos) {
        if (world == null) return null;
        int chambersLoaded = countChambersIfLoaded(world, pos);
        if (chambersLoaded < 0) return null;
        if (chambersLoaded != 6) return Boolean.FALSE;
        Block vessel = Registries.BLOCK.get(Identifier.of("ic2port:reactor_vessel"));
        Block fluidPort = Registries.BLOCK.get(Identifier.of("ic2port:reactor_fluid_port"));
        Block redPort = Registries.BLOCK.get(Identifier.of("ic2port:reactor_redstone_port"));
        Block hatch = Registries.BLOCK.get(Identifier.of("ic2port:reactor_access_hatch"));
        boolean hasFluidPort = false;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int maxAbs = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
                    if (maxAbs == 1 && (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 1)) {
                        BlockPos interiorPos = pos.add(dx, dy, dz);
                        if (!world.isChunkLoaded(interiorPos)) return null;
                        if (!world.getBlockState(interiorPos).isAir()) return Boolean.FALSE;
                        continue;
                    }
                    if (maxAbs != 2) continue;
                    BlockPos p = pos.add(dx, dy, dz);
                    if (!world.isChunkLoaded(p)) return null;
                    BlockState bs = world.getBlockState(p);
                    if (bs.isOf(fluidPort)) {
                        hasFluidPort = true;
                    } else if (!bs.isOf(vessel) && !bs.isOf(redPort) && !bs.isOf(hatch)) {
                        return Boolean.FALSE;
                    }
                }
            }
        }
        if (hasFluidPort) {
            for (int ox = -4; ox <= 4; ox++) {
                for (int oy = -4; oy <= 4; oy++) {
                    for (int oz = -4; oz <= 4; oz++) {
                        if (ox == 0 && oy == 0 && oz == 0) continue;
                        BlockPos other = pos.add(ox, oy, oz);
                        if (!world.isChunkLoaded(other)) return null;
                        if (world.getBlockEntity(other) instanceof ReactorBlockEntity1201 otherReactor
                                && otherReactor.isFluidReactor()) {
                            return Boolean.FALSE;
                        }
                    }
                }
            }
        }
        return hasFluidPort;
    }

    public static boolean isFluidReactorComplete(World world, BlockPos pos) {
        return Boolean.TRUE.equals(checkFluidReactorComplete(world, pos));
    }

    public static boolean isReactorPowered(World world, BlockPos pos, boolean fluidMode) {
        if (world == null) return false;
        if (world.isReceivingRedstonePower(pos)) return true;
        Block chamberBlock = Registries.BLOCK.get(Identifier.of("ic2port:reactor_chamber"));
        for (Direction d : Direction.values()) {
            BlockPos p = pos.offset(d);
            if (world.isChunkLoaded(p) && world.getBlockState(p).isOf(chamberBlock)
                    && world.isReceivingRedstonePower(p)) return true;
        }
        if (fluidMode) {
            Block redPort = Registries.BLOCK.get(Identifier.of("ic2port:reactor_redstone_port"));
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        BlockPos p = pos.add(dx, dy, dz);
                        if (world.isChunkLoaded(p) && world.getBlockState(p).isOf(redPort)
                                && world.isReceivingRedstonePower(p)) return true;
                    }
                }
            }
        }
        return false;
    }

    public SingleFluidStorage coolantTank() { return coolantTank; }
    public SingleFluidStorage hotCoolantTank() { return hotCoolantTank; }
    public int chambers() { return chambers; }
    public boolean isFluidReactor() { return fluidReactor; }
    public void setChambersCount(int count) { this.chambers = Math.max(0, Math.min(6, count)); layout.setChambers(this.chambers); }

    public ReactorLayout layout() { return layout; }
    public ReactorState state() { return state; }
    public ReactorNode node() { return node; }
    public PropertyDelegate properties() { return properties; }

    @Override public EnergyNode energyNode() { return node; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.PRODUCER; }

    public void dropDeactivatedColumnComponents(int newChambers) {
        int nextActiveCols = Math.max(3, Math.min(ReactorLayout.COLUMNS, 3 + newChambers));
        if (world == null || world.isClient) return;
        for (int slot = 0; slot < SLOTS; slot++) {
            if ((slot % ReactorLayout.COLUMNS) < nextActiveCols) continue;
            String id = layout.get(slot);
            if (id == null) continue;
            Item item = Registries.ITEM.get(Identifier.of(
                    Ic2PortFabric1201.MOD_ID, id));
            if (item != Items.AIR) {
                ItemStack stack = new ItemStack(item);
                ComponentState cs = layout.getState(slot);
                if (cs != null && (cs.damage() > 0 || cs.storedHeat() > 0)) {
                    com.ic2port.fabric.v121.util.ItemNbt1206.update(stack, componentNbt -> {
                        componentNbt.putInt("reactorDamage", cs.damage());
                        componentNbt.putLong("reactorHeat", cs.storedHeat());
                    });
                }
                ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
            }
            layout.clear(slot);
        }
        this.chambers = Math.max(0, Math.min(6, newChambers));
        layout.setChambers(this.chambers);
        markDirty();
    }

    public void dropComponents() {
        if (world == null || world.isClient) return;
        for (int slot = 0; slot < SLOTS; slot++) {
            String id = layout.get(slot);
            if (id == null) continue;
            Item item = Registries.ITEM.get(Identifier.of(
                    Ic2PortFabric1201.MOD_ID, id));
            if (item != Items.AIR) {
                ItemStack stack = new ItemStack(item);
                ComponentState componentState = layout.getState(slot);
                if (componentState != null && (componentState.damage() > 0 || componentState.storedHeat() > 0)) {
                    com.ic2port.fabric.v121.util.ItemNbt1206.update(stack, componentNbt -> {
                        componentNbt.putInt("reactorDamage", componentState.damage());
                        componentNbt.putLong("reactorHeat", componentState.storedHeat());
                    });
                }
                ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
            layout.clear(slot);
        }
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
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {nbt.putLong("heat", state.heat());
        nbt.putInt("fuel", state.fuelRemaining());
        nbt.putBoolean("melted", state.melted());
        nbt.putLong("stored", node.stored());
        nbt.putInt("chambers", chambers);
        nbt.putInt("tickCounter", tickCounter);
        nbt.putBoolean("fluidReactor", fluidReactor);
        nbt.putBoolean("exploded", exploded);
        nbt.putLong("lastCycleEu", lastCycleEuPerTick);
        nbt.putLong("lastFluidOutput", lastFluidOutputPerTick);
        if (ownerUuid != null) {
            com.ic2port.fabric.v121.util.Nbt121.putUuid(nbt, "owner", ownerUuid);
        }
        NbtCompound cNbt = new NbtCompound();
        com.ic2port.fabric.v121.util.View121.writeTank(coolantTank, cNbt, registryLookup);
        nbt.put("coolantTank", cNbt);
        NbtCompound hNbt = new NbtCompound();
        com.ic2port.fabric.v121.util.View121.writeTank(hotCoolantTank, hNbt, registryLookup);
        nbt.put("hotCoolantTank", hNbt);
        NbtList components = new NbtList();
        for (int slot = 0; slot < SLOTS; slot++) {
            NbtCompound entry = new NbtCompound();
            String id = layout.get(slot);
            if (id != null) {
                entry.putString("id", id);
                ComponentState compState = layout.getState(slot);
                if (compState != null) {
                    entry.putInt("damage", compState.damage());
                    entry.putLong("heat", compState.storedHeat());
                }
            }
            components.add(entry);
        }
        nbt.put("reactorComponents", components);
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
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {List<String> restored = new ArrayList<String>(SLOTS);
        NbtList components = com.ic2port.fabric.v121.util.Nbt121.containsType(nbt, "reactorComponents", 9)
                ? com.ic2port.fabric.v121.util.Nbt121.getList(nbt, "reactorComponents", 10)
                : com.ic2port.fabric.v121.util.Nbt121.getList(nbt, "components", 10);
        for (int slot = 0; slot < SLOTS; slot++) {
            if (slot < components.size() && com.ic2port.fabric.v121.util.Nbt121.listCompound(components, slot).contains("id")) {
                restored.add(com.ic2port.fabric.v121.util.Nbt121.getString(com.ic2port.fabric.v121.util.Nbt121.listCompound(components, slot), "id"));
            } else {
                restored.add(null);
            }
        }
        layout.restore(restored);

        // Restore component states
        for (int slot = 0; slot < SLOTS && slot < components.size(); slot++) {
            NbtCompound entry = com.ic2port.fabric.v121.util.Nbt121.listCompound(components, slot);
            if (!entry.contains("id")) continue;
            ComponentState compState = layout.getState(slot);
            if (compState != null) {
                compState.restore(Math.max(0, Math.min(1_000_000, com.ic2port.fabric.v121.util.Nbt121.getInt(entry, "damage"))),
                        Math.max(0, Math.min(1_000_000, com.ic2port.fabric.v121.util.Nbt121.getLong(entry, "heat"))));
            }
        }

        node.restore(com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "stored"));
        chambers = Math.max(0, Math.min(6, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "chambers")));
        tickCounter = Math.max(0, Math.min(19, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "tickCounter")));
        layout.setChambers(chambers);
        fluidReactor = com.ic2port.fabric.v121.util.Nbt121.getBoolean(nbt, "fluidReactor");
        state.setFluidMode(fluidReactor);
        exploded = com.ic2port.fabric.v121.util.Nbt121.getBoolean(nbt, "exploded");
        ownerUuid = com.ic2port.fabric.v121.util.Nbt121.containsUuid(nbt, "owner")
                ? com.ic2port.fabric.v121.util.Nbt121.getUuid(nbt, "owner") : null;
        lastCycleEuPerTick = Math.max(0L, com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "lastCycleEu"));
        lastFluidOutputPerTick = Math.max(0L, com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "lastFluidOutput"));
        if (!fluidReactor) {
            double mult = Ic2Config1201.get().nuclearFactor() * Ic2Config1201.get().globalEuGenerationFactor();
            node.setPacketTier(lastCycleEuPerTick > 0L
                    ? ReactorNode.tierForOutput(Math.round(lastCycleEuPerTick * mult)) : VoltageTier.LV);
        } else {
            node.setPacketTier(VoltageTier.LV);
        }
        if (nbt.contains("coolantTank")) {
            com.ic2port.fabric.v121.util.View121.readTank(coolantTank, com.ic2port.fabric.v121.util.Nbt121.getCompound(nbt, "coolantTank"), registryLookup);
            coolantTank.amount = Math.max(0L, Math.min(FluidConstants.BUCKET * 10, coolantTank.amount));
            if (coolantTank.amount == 0L || coolantTank.variant.isBlank()) {
                coolantTank.amount = 0L;
                coolantTank.variant = FluidVariant.blank();
            }
        }
        if (nbt.contains("hotCoolantTank")) {
            com.ic2port.fabric.v121.util.View121.readTank(hotCoolantTank, com.ic2port.fabric.v121.util.Nbt121.getCompound(nbt, "hotCoolantTank"), registryLookup);
            hotCoolantTank.amount = Math.max(0L, Math.min(FluidConstants.BUCKET * 10, hotCoolantTank.amount));
            if (hotCoolantTank.amount == 0L || hotCoolantTank.variant.isBlank()) {
                hotCoolantTank.amount = 0L;
                hotCoolantTank.variant = FluidVariant.blank();
            }
        }
        try {
            state.restore(com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "heat"), com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "fuel"), com.ic2port.fabric.v121.util.Nbt121.getBoolean(nbt, "melted"));
        } catch (IllegalArgumentException ignored) {
            state.restore(0, 0, false);
        }
    }

    @Override public NbtCompound toInitialChunkDataNbt(net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        NbtCompound tag = new NbtCompound();
        tag.putInt("chambers", chambers);
        tag.putBoolean("fluidReactor", fluidReactor);
        return tag;
    }
    @Override public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    private boolean isActiveSlot(int slot) {
        if (slot < 0 || slot >= SLOTS) return false;
        int activeCols = Math.max(3, Math.min(ReactorLayout.COLUMNS, 3 + chambers));
        return (slot % ReactorLayout.COLUMNS) < activeCols;
    }

    @Override public int size() { return SLOTS; }
    @Override public int getMaxCountPerStack() { return 1; }
    @Override public boolean isEmpty() {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isActiveSlot(slot) && layout.get(slot) != null) return false;
        }
        return true;
    }
    @Override public ItemStack getStack(int slot) {
        if (!isActiveSlot(slot)) return ItemStack.EMPTY;
        String id = layout.get(slot);
        if (id == null) return ItemStack.EMPTY;
        Item item = Registries.ITEM.get(Identifier.of(Ic2PortFabric1201.MOD_ID, id));
        if (item == Items.AIR) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item);
        ComponentState cs = layout.getState(slot);
        if (cs != null && (cs.damage() > 0 || cs.storedHeat() > 0)) {
            com.ic2port.fabric.v121.util.ItemNbt1206.update(stack, nbt -> {
                nbt.putInt("reactorDamage", cs.damage());
                nbt.putLong("reactorHeat", cs.storedHeat());
            });
        }
        return stack;
    }
    @Override public ItemStack removeStack(int slot, int amount) {
        return amount <= 0 ? ItemStack.EMPTY : removeStack(slot);
    }
    @Override public ItemStack removeStack(int slot) {
        if (!isActiveSlot(slot)) return ItemStack.EMPTY;
        ItemStack out = getStack(slot);
        if (!out.isEmpty()) {
            layout.clear(slot);
            if (layout.fuelRodCount() == 0) lastCycleEuPerTick = 0L;
            markDirty();
        }
        return out;
    }
    @Override public void setStack(int slot, ItemStack stack) {
        if (!isActiveSlot(slot)) return;
        if (stack.isEmpty()) {
            layout.clear(slot);
            if (layout.fuelRodCount() == 0) lastCycleEuPerTick = 0L;
            markDirty();
            return;
        }
        var itemId = Registries.ITEM.getId(stack.getItem());
        if (!"ic2port".equals(itemId.getNamespace())) return;
        String id = itemId.getPath();
        if (ReactorComponents.find(id) == null) return;
        layout.set(slot, id);
        ComponentState cs = layout.getState(slot);
        if (cs != null) {
            NbtCompound stackNbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack);
            if (stackNbt != null) {
                cs.restore(Math.max(0, Math.min(1_000_000, com.ic2port.fabric.v121.util.Nbt121.getInt(stackNbt, "reactorDamage"))),
                        Math.max(0L, Math.min(1_000_000L, com.ic2port.fabric.v121.util.Nbt121.getLong(stackNbt, "reactorHeat"))));
            }
        }
        markDirty();
    }
    @Override public boolean canPlayerUse(PlayerEntity player) {
        return world != null && com.ic2port.fabric.v121.util.World121.entityWorld(player) == world && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
    @Override public void clear() {
        for (int slot = 0; slot < SLOTS; slot++) layout.clear(slot);
        lastCycleEuPerTick = 0L;
        markDirty();
    }
    @Override public int[] getAvailableSlots(Direction side) {
        int activeCols = Math.max(3, Math.min(ReactorLayout.COLUMNS, 3 + chambers));
        int[] slots = new int[ReactorLayout.ROWS * activeCols];
        int idx = 0;
        for (int row = 0; row < ReactorLayout.ROWS; row++) {
            for (int col = 0; col < activeCols; col++) {
                slots[idx++] = row * ReactorLayout.COLUMNS + col;
            }
        }
        return slots;
    }
    @Override public boolean isValid(int slot, ItemStack stack) {
        if (!isActiveSlot(slot) || stack.isEmpty()) return false;
        Identifier id = Registries.ITEM.getId(stack.getItem());
        return Ic2PortFabric1201.MOD_ID.equals(id.getNamespace())
                && ReactorComponents.find(id.getPath()) != null;
    }
    @Override public boolean canInsert(int slot, ItemStack stack, Direction dir) {
        return isValid(slot, stack) && layout.get(slot) == null;
    }
    @Override public boolean canExtract(int slot, ItemStack stack, Direction dir) {
        if (!isActiveSlot(slot)) return false;
        String id = layout.get(slot);
        if (id == null) return false;
        ReactorComponents.Component comp = ReactorComponents.find(id);
        return comp != null && comp.kind() == ReactorComponents.Kind.DEPLETED_FUEL;
    }

    //? if >=1.21.5 {
    /*@Override public void onBlockReplaced(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState oldState) {
        if (world != null && !world.isClient && !oldState.isOf(world.getBlockState(pos).getBlock())) {
            dropComponents();
        }
        super.onBlockReplaced(pos, oldState);
    }*/
    //? }
}
