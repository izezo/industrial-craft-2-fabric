package com.ic2port.fabric.v114.reactor;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.core.reactor.ReactorLayout;
import com.ic2port.core.reactor.ReactorNode;
import com.ic2port.core.reactor.ReactorState;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.config.Ic2Config1201;
import com.ic2port.fabric.v114.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v114.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v114.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import com.ic2port.fabric.v114.fluid.compat.FluidVariant;
import com.ic2port.fabric.v114.fluid.compat.SingleFluidStorage;
import com.ic2port.fabric.v114.fluid.compat.Transaction;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import com.ic2port.core.reactor.ComponentState;
import com.ic2port.fabric.v114.Ic2PortFabric1201;
import com.ic2port.fabric.v114.recipe.TagRecipeResolver1201;
import com.ic2port.fabric.v114.screen.EnergyProperties1201;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ItemScatterer;

/** Nuclear reactor block entity: 6x3..6x9 EU reactor or 5x5 Fluid Reactor. */
public final class ReactorBlockEntity1201 extends BlockEntity implements EnergyNodeProvider1201, SidedInventory, net.minecraft.util.Tickable{
    @Override public void tick() {
        if (world == null || world.isClient) return;
        tick(world, pos, getCachedState(), this);
    }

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
            switch (index) {
    case 0:
return EnergyProperties1201.low16(state.heat());
    case 1:
return EnergyProperties1201.low16(state.maxHeat());
    case 2:
return EnergyProperties1201.low16(node.stored());
    case 3:
return state.melted() ? 1 : 0;
    case 4:
return chambers;
    case 5:
return fluidReactor ? 1 : 0;
    case 6:
return EnergyProperties1201.low16(outRate);
    case 7:
return (int) (coolantTank.getAmount() * 1000L / FluidConstants.BUCKET);
    case 8:
return (int) (hotCoolantTank.getAmount() * 1000L / FluidConstants.BUCKET);
    case 9:
return EnergyProperties1201.high16(state.heat());
    case 10:
return EnergyProperties1201.high16(state.maxHeat());
    case 11:
return EnergyProperties1201.high16(node.stored());
    case 12:
return EnergyProperties1201.high16(outRate);
    default:
return 0;
}
        }
        @Override public void set(int index, int value) { }
        @Override public int size() { return 14; }
    };

    public ReactorBlockEntity1201() {
        super(ModBlocks1201.REACTOR_ENTITY);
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
            if (world.getTime() % 20L == 0L && entity.state.heat() > 0L && Ic2Config1201.get().enableReactorMeltdown()) {
                entity.applyHullHeatEffects(world, pos);
            }
        }
        if (blockState.contains(ReactorBlock1201.LIT)) {
            boolean lit = powered && entity.layout.fuelRodCount() > 0 && !entity.state.melted();
            if (blockState.get(ReactorBlock1201.LIT) != lit) {
                world.setBlockState(pos, blockState.with(ReactorBlock1201.LIT, lit), 2);
            }
        }
        if (entity.state.melted() || entity.state.heat() >= entity.state.maxHeat()) {
            entity.triggerMeltdown(world, pos);
            return;
        }
        WorldEnergyNetworks1201.get(world).networkFor(pos);
        if (entity.state.heat() != prevHeat) {
            world.updateHorizontalAdjacent(pos, blockState.getBlock());
            for (Direction dir : Direction.values()) {
                BlockPos cp = pos.offset(dir);
                if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, cp) && world.getBlockState(cp).getBlock() instanceof ReactorChamberBlock1201) { ReactorChamberBlock1201 ch = (ReactorChamberBlock1201) (world.getBlockState(cp).getBlock()); 
                    world.updateHorizontalAdjacent(cp, ch);
                }
            }
            if (entity.fluidReactor) {
                for (int dx = -2; dx <= 2; dx++) {
                    for (int dy = -2; dy <= 2; dy++) {
                        for (int dz = -2; dz <= 2; dz++) {
                            if (Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) != 2) continue;
                            BlockPos pp = pos.add(dx, dy, dz);
                            if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, pp) && world.getBlockState(pp).getBlock() instanceof ReactorPortBlock1201) { ReactorPortBlock1201 port = (ReactorPortBlock1201) (world.getBlockState(pp).getBlock()); 
                                world.updateHorizontalAdjacent(pp, port);
                            }
                        }
                    }
                }
            }
        }
        if (stepped || entity.state.heat() != prevHeat || entity.chambers != prevChambers
                || entity.fluidReactor != prevFluid) {
            world.updateListeners(pos, world.getBlockState(pos), world.getBlockState(pos), 2);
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
            Fluid hotCoolant = Reg119.FLUID.get(new Identifier("ic2port:hot_coolant"));
            long freeHot = (hotCoolantTank.getResource().isBlank() || com.ic2port.fabric.v114.util.Misc116.isOf(hotCoolantTank.getResource(), hotCoolant))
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
        if (world instanceof net.minecraft.server.world.ServerWorld) { net.minecraft.server.world.ServerWorld serverWorld = (net.minecraft.server.world.ServerWorld) (world); 
            return com.ic2port.fabric.v114.machine.MinerBlockEntity1201.canMinePosition(serverWorld, targetPos);
        }
        return !net.minecraft.world.World.isHeightInvalid(targetPos) && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, targetPos)
                && world.getWorldBorder().contains(targetPos) && world.canSetBlock(targetPos);
    }

    public static boolean canHeatAffectPosition(World world, BlockPos targetPos,
            @org.jetbrains.annotations.Nullable java.util.UUID ownerUuid) {
        if (!canHeatAffectPosition(world, targetPos)) return false;
        if (world instanceof net.minecraft.server.world.ServerWorld) {
            net.minecraft.server.world.ServerWorld sw = (net.minecraft.server.world.ServerWorld) world;
            if (ownerUuid != null && sw.getServer() != null) {
                PlayerEntity owner = sw.getServer().getPlayerManager().getPlayer(ownerUuid);
                if (owner != null) {
                    return com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                            sw, owner, targetPos, sw.getBlockState(targetPos), sw.getBlockEntity(targetPos));
                }
                return !com.ic2port.fabric.v114.special.ExplosiveBlock1201.hasClaimModLoaded();
            }
            return com.ic2port.fabric.v114.special.ExplosiveBlock1201.canModifyWithoutActor(sw, targetPos);
        }
        return true;
    }

    public static boolean isProtectedFromHeatMelt(World world, BlockPos targetPos) {
        BlockEntity be = world.getBlockEntity(targetPos);
        if (be instanceof com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201) { com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201 special = (com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201) be; if (special.isSafe() || special.isTrade() || special.isWirelessTrade()) { return true; } }
        if (be instanceof com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201
                && "energy_o_mat".equals(((com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201) (be)).machineId())) { com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201 log = (com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201) (be); 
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
                if (canHeatAffectPosition(world, adj, ownerUuid) && com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(adj), Blocks.WATER)) {
                    world.setBlockState(adj, Blocks.AIR.getDefaultState(), 3);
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
            List<LivingEntity> entities = world.getEntities(LivingEntity.class,
                    new Box(pos).expand(8.0), e -> !e.isSpectator() && !(e instanceof net.minecraft.entity.player.PlayerEntity && ((net.minecraft.entity.player.PlayerEntity) e).isCreative()) && !RadiationStatusEffect1201.hasHazmatProtection(e));
            for (LivingEntity e : entities) {
                if (radEnabled) {
                    e.addStatusEffect(new StatusEffectInstance(RadiationStatusEffect1201.RADIATION, 100, 0));
                }
                if (ratio >= 0.85) {
                    e.setOnFireFor(3);
                    e.damage(com.ic2port.fabric.v114.util.Damage119.inFire(e.world), 4.0f);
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
                String meltPath = Reg119.BLOCK.getId(s.getBlock()).getPath();
                if (s.isAir() && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, melt.down())
                        && world.getBlockState(melt.down()).isSideSolidFullSquare(world, melt.down(), Direction.UP)) {
                    world.setBlockState(melt, Blocks.FIRE.getDefaultState(), 3);
                } else if (!s.isAir() && s.getHardness(world, melt) >= 0 && !com.ic2port.fabric.v114.util.Misc116.isOf(s, Blocks.BEDROCK)
                        && !com.ic2port.fabric.v114.util.Misc116.isOf(s, Blocks.FIRE) && !com.ic2port.fabric.v114.util.Misc116.isOf(s, Blocks.LAVA)
                        && !(meltBe instanceof ReactorBlockEntity1201)
                        && !(meltBe instanceof ReactorChamberBlockEntity1201)
                        && !(meltBe instanceof ReactorPortBlockEntity1201)
                        && !isProtectedFromHeatMelt(world, melt)
                        && !"reactor_vessel".equals(meltPath)
                        && !"reinforced_stone".equals(meltPath)
                        && !"reinforced_glass".equals(meltPath)
                        && !"reinforced_glass_pane".equals(meltPath)
                        && !"reinforced_door".equals(meltPath)) {
                    world.setBlockState(melt, Blocks.LAVA.getDefaultState(), 3);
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
                List<LivingEntity> victims = world.getEntities(LivingEntity.class,
                        new Box(pos).expand(16.0), e -> !e.isSpectator()
                                && !(e instanceof PlayerEntity && ((PlayerEntity) e).isCreative())
                                && !RadiationStatusEffect1201.hasHazmatProtection(e));
                for (LivingEntity victim : victims) {
                    if (!canHeatAffectPosition(world, new BlockPos(victim.x, victim.y, victim.z), ownerUuid)) continue;
                    victim.addStatusEffect(new StatusEffectInstance(RadiationStatusEffect1201.RADIATION, 600, 1));
                }
            }
            if (power > 0.0f) {
                com.ic2port.fabric.v114.special.ExplosiveEntity1201.createProtectedExplosion(
                        world, null, ownerUuid, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        power, Math.min(1.0f, 1.0f / Math.max(1.0f, power)), 1.0f, true);
            }
        } else {
            BlockState bs = world.getBlockState(pos);
            if (bs.contains(ReactorBlock1201.LIT) && bs.get(ReactorBlock1201.LIT)) {
                world.setBlockState(pos, bs.with(ReactorBlock1201.LIT, false), 2);
            }
            world.updateListeners(pos, world.getBlockState(pos), world.getBlockState(pos), 2);
            markDirty();
        }
    }

    private static int countChambersIfLoaded(World world, BlockPos pos) {
        if (world == null) return -1;
        Block chamberBlock = Reg119.BLOCK.get(new Identifier("ic2port:reactor_chamber"));
        int count = 0;
        for (Direction d : Direction.values()) {
            BlockPos p = pos.offset(d);
            if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, p)) return -1;
            if (com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(p), chamberBlock)) count++;
        }
        return count;
    }

    public static int countChambers(World world, BlockPos pos) {
        if (world == null) return 0;
        Block chamberBlock = Reg119.BLOCK.get(new Identifier("ic2port:reactor_chamber"));
        int count = 0;
        for (Direction d : Direction.values()) {
            BlockPos p = pos.offset(d);
            if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, p) && com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(p), chamberBlock)) count++;
        }
        return count;
    }

    public static Boolean checkFluidReactorComplete(World world, BlockPos pos) {
        if (world == null) return null;
        int chambersLoaded = countChambersIfLoaded(world, pos);
        if (chambersLoaded < 0) return null;
        if (chambersLoaded != 6) return Boolean.FALSE;
        Block vessel = Reg119.BLOCK.get(new Identifier("ic2port:reactor_vessel"));
        Block fluidPort = Reg119.BLOCK.get(new Identifier("ic2port:reactor_fluid_port"));
        Block redPort = Reg119.BLOCK.get(new Identifier("ic2port:reactor_redstone_port"));
        Block hatch = Reg119.BLOCK.get(new Identifier("ic2port:reactor_access_hatch"));
        boolean hasFluidPort = false;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int maxAbs = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
                    if (maxAbs == 1 && (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 1)) {
                        BlockPos interiorPos = pos.add(dx, dy, dz);
                        if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, interiorPos)) return null;
                        if (!world.getBlockState(interiorPos).isAir()) return Boolean.FALSE;
                        continue;
                    }
                    if (maxAbs != 2) continue;
                    BlockPos p = pos.add(dx, dy, dz);
                    if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, p)) return null;
                    BlockState bs = world.getBlockState(p);
                    if (com.ic2port.fabric.v114.util.Misc116.isOf(bs, fluidPort)) {
                        hasFluidPort = true;
                    } else if (!com.ic2port.fabric.v114.util.Misc116.isOf(bs, vessel) && !com.ic2port.fabric.v114.util.Misc116.isOf(bs, redPort) && !com.ic2port.fabric.v114.util.Misc116.isOf(bs, hatch)) {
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
                        if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, other)) return null;
                        if (world.getBlockEntity(other) instanceof ReactorBlockEntity1201
                                && ((ReactorBlockEntity1201) world.getBlockEntity(other)).isFluidReactor()) {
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
        Block chamberBlock = Reg119.BLOCK.get(new Identifier("ic2port:reactor_chamber"));
        for (Direction d : Direction.values()) {
            BlockPos p = pos.offset(d);
            if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, p) && com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(p), chamberBlock)
                    && world.isReceivingRedstonePower(p)) return true;
        }
        if (fluidMode) {
            Block redPort = Reg119.BLOCK.get(new Identifier("ic2port:reactor_redstone_port"));
            for (int dx = -2; dx <= 2; dx++) {
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        BlockPos p = pos.add(dx, dy, dz);
                        if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, p) && com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(p), redPort)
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
            Item item = Reg119.ITEM.get(new Identifier(
                    Ic2PortFabric1201.MOD_ID, id));
            if (item != Items.AIR) {
                ItemStack stack = new ItemStack(item);
                ComponentState cs = layout.getState(slot);
                if (cs != null && (cs.damage() > 0 || cs.storedHeat() > 0)) {
                    CompoundTag componentNbt = stack.getOrCreateTag();
                    componentNbt.putInt("reactorDamage", cs.damage());
                    componentNbt.putLong("reactorHeat", cs.storedHeat());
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
            Item item = Reg119.ITEM.get(new Identifier(
                    Ic2PortFabric1201.MOD_ID, id));
            if (item != Items.AIR) {
                ItemStack stack = new ItemStack(item);
                ComponentState componentState = layout.getState(slot);
                if (componentState != null && (componentState.damage() > 0 || componentState.storedHeat() > 0)) {
                    CompoundTag componentNbt = stack.getOrCreateTag();
                    componentNbt.putInt("reactorDamage", componentState.damage());
                    componentNbt.putLong("reactorHeat", componentState.storedHeat());
                }
                ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
            layout.clear(slot);
        }
    }

    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt);
        nbt.putLong("heat", state.heat());
        nbt.putInt("fuel", state.fuelRemaining());
        nbt.putBoolean("melted", state.melted());
        nbt.putLong("stored", node.stored());
        nbt.putInt("chambers", chambers);
        nbt.putInt("tickCounter", tickCounter);
        nbt.putBoolean("fluidReactor", fluidReactor);
        nbt.putBoolean("exploded", exploded);
        nbt.putLong("lastCycleEu", lastCycleEuPerTick);
        nbt.putLong("lastFluidOutput", lastFluidOutputPerTick);
        if (ownerUuid != null) nbt.putUuid("owner", ownerUuid);
        CompoundTag cNbt = new CompoundTag();
        coolantTank.toTag(cNbt);
        nbt.put("coolantTank", cNbt);
        CompoundTag hNbt = new CompoundTag();
        hotCoolantTank.toTag(hNbt);
        nbt.put("hotCoolantTank", hNbt);
        ListTag components = new ListTag();
        for (int slot = 0; slot < SLOTS; slot++) {
            CompoundTag entry = new CompoundTag();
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
        nbt.put("components", components);
    

        return nbt;

    }

    @Override public void fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        List<String> restored = new ArrayList<String>(SLOTS);
        ListTag components = nbt.getList("components", 10);
        for (int slot = 0; slot < SLOTS; slot++) {
            if (slot < components.size() && components.getCompound(slot).contains("id")) {
                restored.add(components.getCompound(slot).getString("id"));
            } else {
                restored.add(null);
            }
        }
        layout.restore(restored);

        // Restore component states
        for (int slot = 0; slot < SLOTS && slot < components.size(); slot++) {
            CompoundTag entry = components.getCompound(slot);
            if (!entry.contains("id")) continue;
            ComponentState compState = layout.getState(slot);
            if (compState != null) {
                compState.restore(Math.max(0, Math.min(1_000_000, entry.getInt("damage"))),
                        Math.max(0, Math.min(1_000_000, entry.getLong("heat"))));
            }
        }

        node.restore(nbt.getLong("stored"));
        chambers = Math.max(0, Math.min(6, nbt.getInt("chambers")));
        tickCounter = Math.max(0, Math.min(19, nbt.getInt("tickCounter")));
        layout.setChambers(chambers);
        fluidReactor = nbt.getBoolean("fluidReactor");
        state.setFluidMode(fluidReactor);
        exploded = nbt.getBoolean("exploded");
        lastCycleEuPerTick = Math.max(0L, nbt.getLong("lastCycleEu"));
        lastFluidOutputPerTick = Math.max(0L, nbt.getLong("lastFluidOutput"));
        ownerUuid = nbt.containsUuid("owner") ? nbt.getUuid("owner") : null;
        if (!fluidReactor) {
            double mult = Ic2Config1201.get().nuclearFactor() * Ic2Config1201.get().globalEuGenerationFactor();
            node.setPacketTier(lastCycleEuPerTick > 0L
                    ? ReactorNode.tierForOutput(Math.round(lastCycleEuPerTick * mult)) : VoltageTier.LV);
        } else {
            node.setPacketTier(VoltageTier.LV);
        }
        if (nbt.contains("coolantTank")) {
            coolantTank.readNbt(nbt.getCompound("coolantTank"));
            coolantTank.amount = Math.max(0L, Math.min(FluidConstants.BUCKET * 10, coolantTank.amount));
            if (coolantTank.amount == 0L || coolantTank.variant.isBlank()) {
                coolantTank.amount = 0L;
                coolantTank.variant = FluidVariant.blank();
            }
        }
        if (nbt.contains("hotCoolantTank")) {
            hotCoolantTank.readNbt(nbt.getCompound("hotCoolantTank"));
            hotCoolantTank.amount = Math.max(0L, Math.min(FluidConstants.BUCKET * 10, hotCoolantTank.amount));
            if (hotCoolantTank.amount == 0L || hotCoolantTank.variant.isBlank()) {
                hotCoolantTank.amount = 0L;
                hotCoolantTank.variant = FluidVariant.blank();
            }
        }
        try {
            state.restore(nbt.getLong("heat"), nbt.getInt("fuel"), nbt.getBoolean("melted"));
        } catch (IllegalArgumentException ignored) {
            state.restore(0, 0, false);
        }
    }

    @Override public CompoundTag toInitialChunkDataTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("chambers", chambers);
        tag.putBoolean("fluidReactor", fluidReactor);
        return tag;
    }
    @Override public BlockEntityUpdateS2CPacket toUpdatePacket() {
        return new BlockEntityUpdateS2CPacket(this.pos, 0, this.toInitialChunkDataTag());
    }

    private boolean isActiveSlot(int slot) {
        if (slot < 0 || slot >= SLOTS) return false;
        int activeCols = Math.max(3, Math.min(ReactorLayout.COLUMNS, 3 + chambers));
        return (slot % ReactorLayout.COLUMNS) < activeCols;
    }

    @Override public int getInvSize() { return SLOTS; }
    @Override public int getInvMaxStackAmount() { return 1; }
    @Override public boolean isInvEmpty() {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (isActiveSlot(slot) && layout.get(slot) != null) return false;
        }
        return true;
    }
    @Override public ItemStack getInvStack(int slot) {
        if (!isActiveSlot(slot)) return ItemStack.EMPTY;
        String id = layout.get(slot);
        if (id == null) return ItemStack.EMPTY;
        Item item = Reg119.ITEM.get(new Identifier(Ic2PortFabric1201.MOD_ID, id));
        if (item == Items.AIR) return ItemStack.EMPTY;
        ItemStack stack = new ItemStack(item);
        ComponentState cs = layout.getState(slot);
        if (cs != null && (cs.damage() > 0 || cs.storedHeat() > 0)) {
            CompoundTag nbt = stack.getOrCreateTag();
            nbt.putInt("reactorDamage", cs.damage());
            nbt.putLong("reactorHeat", cs.storedHeat());
        }
        return stack;
    }
    @Override public ItemStack takeInvStack(int slot, int amount) {
        return amount <= 0 ? ItemStack.EMPTY : removeInvStack(slot);
    }
    @Override public ItemStack removeInvStack(int slot) {
        if (!isActiveSlot(slot)) return ItemStack.EMPTY;
        ItemStack out = getInvStack(slot);
        if (!out.isEmpty()) {
            layout.clear(slot);
            if (layout.fuelRodCount() == 0) lastCycleEuPerTick = 0L;
            markDirty();
        }
        return out;
    }
    @Override public void setInvStack(int slot, ItemStack stack) {
        if (!isActiveSlot(slot)) return;
        if (stack.isEmpty()) {
            layout.clear(slot);
            if (layout.fuelRodCount() == 0) lastCycleEuPerTick = 0L;
            markDirty();
            return;
        }
        net.minecraft.util.Identifier itemId = Reg119.ITEM.getId(stack.getItem());
        if (!"ic2port".equals(itemId.getNamespace())) return;
        String id = itemId.getPath();
        if (ReactorComponents.find(id) == null) return;
        layout.set(slot, id);
        ComponentState cs = layout.getState(slot);
        if (cs != null && stack.getTag() != null) {
            cs.restore(Math.max(0, Math.min(1_000_000, stack.getTag().getInt("reactorDamage"))),
                    Math.max(0L, Math.min(1_000_000L, stack.getTag().getLong("reactorHeat"))));
        }
        markDirty();
    }
    @Override public boolean canPlayerUseInv(PlayerEntity player) {
        return world != null && player.world == world && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
    @Override public void clear() {
        for (int slot = 0; slot < SLOTS; slot++) layout.clear(slot);
        lastCycleEuPerTick = 0L;
        markDirty();
    }
    @Override public int[] getInvAvailableSlots(Direction side) {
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
    @Override public boolean isValidInvStack(int slot, ItemStack stack) {
        if (!isActiveSlot(slot) || stack.isEmpty()) return false;
        Identifier id = Reg119.ITEM.getId(stack.getItem());
        return Ic2PortFabric1201.MOD_ID.equals(id.getNamespace())
                && ReactorComponents.find(id.getPath()) != null;
    }
    @Override public boolean canInsertInvStack(int slot, ItemStack stack, Direction dir) {
        return isValidInvStack(slot, stack) && layout.get(slot) == null;
    }
    @Override public boolean canExtractInvStack(int slot, ItemStack stack, Direction dir) {
        if (!isActiveSlot(slot)) return false;
        String id = layout.get(slot);
        if (id == null) return false;
        ReactorComponents.Component comp = ReactorComponents.find(id);
        return comp != null && comp.kind() == ReactorComponents.Kind.DEPLETED_FUEL;
    }
}
