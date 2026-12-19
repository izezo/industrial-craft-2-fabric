package com.ic2port.fabric.v1201.reactor;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.reactor.ReactorLayout;
import com.ic2port.core.reactor.ReactorNode;
import com.ic2port.core.reactor.ReactorState;
import com.ic2port.fabric.v1201.ModBlocks1201;
import com.ic2port.fabric.v1201.config.Ic2Config1201;
import com.ic2port.fabric.v1201.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v1201.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201;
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
import com.ic2port.fabric.v1201.Ic2PortFabric1201;
import com.ic2port.fabric.v1201.recipe.TagRecipeResolver1201;
import com.ic2port.fabric.v1201.screen.EnergyProperties1201;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.ItemScatterer;

/** Nuclear reactor block entity: 6x3..6x9 EU reactor or 5x5 Fluid Reactor. */
public final class ReactorBlockEntity1201 extends BlockEntity implements EnergyNodeProvider1201 {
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
    private long lastCycleEuPerTick;
    private final PropertyDelegate properties = new PropertyDelegate() {
        @Override public int get(int index) {
            long outRate = fluidReactor ? state.heatPerTick() * 2L : state.euPerTick();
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
        entity.chambers = newChambers;
        entity.layout.setChambers(entity.chambers);
        if (!entity.cachedFluidChecked || world.getTime() % 20L == 0L) {
            Boolean fluidComplete = checkFluidReactorComplete(world, pos);
            if (fluidComplete != null) {
                entity.fluidReactor = fluidComplete;
                entity.cachedFluidChecked = true;
            }
        }
        entity.state.setFluidMode(entity.fluidReactor);

        boolean powered = isReactorPowered(world, pos, entity.fluidReactor);
        boolean stepped = false;
        if (powered) {
            if (++entity.tickCounter >= 20) {
                entity.tickCounter = 0;
                entity.stepReactorCycle(world, pos);
                stepped = true;
            }
            if (!entity.fluidReactor && entity.lastCycleEuPerTick > 0L && !entity.state.melted()) {
                double mult = Ic2Config1201.get().nuclearFactor() * Ic2Config1201.get().globalEuGenerationFactor();
                entity.node.setPacketTier(ReactorNode.tierForOutput(Math.round(entity.lastCycleEuPerTick * mult)));
                entity.node.depositPerTickEu(entity.lastCycleEuPerTick, mult);
            }
        } else {
            entity.lastCycleEuPerTick = 0L;
        }
        if (blockState.contains(ReactorBlock1201.LIT)) {
            boolean lit = powered && entity.layout.fuelRodCount() > 0;
            if (blockState.get(ReactorBlock1201.LIT) != lit) {
                world.setBlockState(pos, blockState.with(ReactorBlock1201.LIT, lit), Block.NOTIFY_LISTENERS);
            }
        }
        if (entity.state.melted() || entity.state.heat() >= entity.state.maxHeat()) {
            entity.triggerMeltdown(world, pos);
            return;
        }
        WorldEnergyNetworks1201.get(world).networkFor(pos);
        if (stepped) {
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
            Fluid hotCoolant = Registries.FLUID.get(new Identifier("ic2port:hot_coolant"));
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
            if (cooled && state.lastFluidHeat() > 0) {
                long targetMb = Math.min(availMb, state.lastFluidHeat());
                long conv = targetMb * DROPLETS_PER_MB;
                long convertedMb = 0L;
                if (conv > 0L) {
                    try (Transaction tx = Transaction.openOuter()) {
                        if (coolantTank.extract(coolantTank.getResource(), conv, tx) == conv
                                && hotCoolantTank.insert(FluidVariant.of(hotCoolant), conv, tx) == conv) {
                            tx.commit();
                            convertedMb = targetMb;
                        }
                    }
                }
                long uncooled = Math.max(0L, (state.lastFluidHeat() - convertedMb) / 2L);
                if (uncooled > 0L) state.addHeat(uncooled);
            }
            if (state.heat() >= state.maxHeat() && !state.melted()) {
                state.restore(state.maxHeat(), 0, true);
            }
        } else {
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

    private void applyHullHeatEffects(World world, BlockPos pos) {
        long max = Math.max(1L, state.maxHeat());
        double ratio = (double) state.heat() / max;
        if (ratio >= 0.40) {
            for (Direction d : Direction.values()) {
                BlockPos adj = pos.offset(d);
                if (world.isChunkLoaded(adj) && world.getBlockState(adj).isOf(Blocks.WATER)) {
                    world.setBlockState(adj, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
                }
            }
        }
        if (ratio >= 0.50) {
            boolean radEnabled = Ic2Config1201.get().enableRadiation();
            List<LivingEntity> entities = world.getEntitiesByClass(LivingEntity.class,
                    new Box(pos).expand(8.0), e -> !RadiationStatusEffect1201.hasHazmatProtection(e));
            for (LivingEntity e : entities) {
                if (radEnabled) {
                    e.addStatusEffect(new StatusEffectInstance(RadiationStatusEffect1201.RADIATION, 100, 0));
                }
                if (ratio >= 0.85) {
                    e.setOnFireFor(3);
                    e.damage(e.getDamageSources().inFire(), 4.0f);
                }
            }
        }
        if (ratio >= 0.70) {
            BlockPos melt = pos.add(world.random.nextInt(5) - 2, -1, world.random.nextInt(5) - 2);
            if (world.isChunkLoaded(melt)) {
                BlockState s = world.getBlockState(melt);
                BlockEntity meltBe = world.getBlockEntity(melt);
                String meltPath = Registries.BLOCK.getId(s.getBlock()).getPath();
                if (!s.isAir() && s.getHardness(world, melt) >= 0 && !s.isOf(Blocks.BEDROCK)
                        && !(meltBe instanceof ReactorBlockEntity1201)
                        && !(meltBe instanceof ReactorChamberBlockEntity1201)
                        && !(meltBe instanceof ReactorPortBlockEntity1201)
                        && !"reactor_vessel".equals(meltPath)
                        && !"reinforced_stone".equals(meltPath)
                        && !"reinforced_glass".equals(meltPath)
                        && !"reinforced_door".equals(meltPath)) {
                    world.setBlockState(melt, Blocks.LAVA.getDefaultState(), Block.NOTIFY_ALL);
                }
            }
        }
    }

    private void triggerMeltdown(World world, BlockPos pos) {
        exploded = true;
        if (Ic2Config1201.get().enableReactorMeltdown()) {
            double reduction = layout.explosionMultiplier();
            float power = (float) Math.max(2.0,
                    Math.min(Ic2Config1201.get().explosionPowerLimit(), (6.0 + layout.fuelRodCount() * 1.5) * reduction));
            for (int slot = 0; slot < SLOTS; slot++) layout.clear(slot);
            world.removeBlock(pos, false);
            if (Ic2Config1201.get().enableRadiation()) {
                List<LivingEntity> victims = world.getEntitiesByClass(LivingEntity.class,
                        new Box(pos).expand(16.0), e -> !RadiationStatusEffect1201.hasHazmatProtection(e));
                for (LivingEntity victim : victims) {
                    victim.addStatusEffect(new StatusEffectInstance(RadiationStatusEffect1201.RADIATION, 600, 1));
                }
            }
            world.createExplosion(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    power, true, World.ExplosionSourceType.BLOCK);
        } else {
            BlockState bs = world.getBlockState(pos);
            if (bs.contains(ReactorBlock1201.LIT) && bs.get(ReactorBlock1201.LIT)) {
                world.setBlockState(pos, bs.with(ReactorBlock1201.LIT, false), Block.NOTIFY_LISTENERS);
            }
            markDirty();
        }
    }

    private static int countChambersIfLoaded(World world, BlockPos pos) {
        if (world == null) return -1;
        Block chamberBlock = Registries.BLOCK.get(new Identifier("ic2port:reactor_chamber"));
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
        Block chamberBlock = Registries.BLOCK.get(new Identifier("ic2port:reactor_chamber"));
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
        Block vessel = Registries.BLOCK.get(new Identifier("ic2port:reactor_vessel"));
        Block fluidPort = Registries.BLOCK.get(new Identifier("ic2port:reactor_fluid_port"));
        Block redPort = Registries.BLOCK.get(new Identifier("ic2port:reactor_redstone_port"));
        Block hatch = Registries.BLOCK.get(new Identifier("ic2port:reactor_access_hatch"));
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
        return hasFluidPort;
    }

    public static boolean isFluidReactorComplete(World world, BlockPos pos) {
        return Boolean.TRUE.equals(checkFluidReactorComplete(world, pos));
    }

    public static boolean isReactorPowered(World world, BlockPos pos, boolean fluidMode) {
        if (world == null) return false;
        if (world.isReceivingRedstonePower(pos)) return true;
        Block chamberBlock = Registries.BLOCK.get(new Identifier("ic2port:reactor_chamber"));
        for (Direction d : Direction.values()) {
            BlockPos p = pos.offset(d);
            if (world.isChunkLoaded(p) && world.getBlockState(p).isOf(chamberBlock)
                    && world.isReceivingRedstonePower(p)) return true;
        }
        if (fluidMode) {
            Block redPort = Registries.BLOCK.get(new Identifier("ic2port:reactor_redstone_port"));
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
            Item item = Registries.ITEM.get(new Identifier(
                    Ic2PortFabric1201.MOD_ID, id));
            if (item != Items.AIR) {
                ItemStack stack = new ItemStack(item);
                ComponentState cs = layout.getState(slot);
                if (cs != null && (cs.damage() > 0 || cs.storedHeat() > 0)) {
                    NbtCompound componentNbt = stack.getOrCreateNbt();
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
            Item item = Registries.ITEM.get(new Identifier(
                    Ic2PortFabric1201.MOD_ID, id));
            if (item != Items.AIR) {
                ItemStack stack = new ItemStack(item);
                ComponentState componentState = layout.getState(slot);
                if (componentState != null && (componentState.damage() > 0 || componentState.storedHeat() > 0)) {
                    NbtCompound componentNbt = stack.getOrCreateNbt();
                    componentNbt.putInt("reactorDamage", componentState.damage());
                    componentNbt.putLong("reactorHeat", componentState.storedHeat());
                }
                ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
            layout.clear(slot);
        }
    }

    @Override protected void writeNbt(NbtCompound nbt) {
        super.writeNbt(nbt);
        nbt.putLong("heat", state.heat());
        nbt.putInt("fuel", state.fuelRemaining());
        nbt.putBoolean("melted", state.melted());
        nbt.putLong("stored", node.stored());
        nbt.putInt("chambers", chambers);
        nbt.putInt("tickCounter", tickCounter);
        nbt.putBoolean("fluidReactor", fluidReactor);
        nbt.putBoolean("exploded", exploded);
        nbt.putLong("lastCycleEu", lastCycleEuPerTick);
        NbtCompound cNbt = new NbtCompound();
        coolantTank.writeNbt(cNbt);
        nbt.put("coolantTank", cNbt);
        NbtCompound hNbt = new NbtCompound();
        hotCoolantTank.writeNbt(hNbt);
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
        nbt.put("components", components);
    }

    @Override public void readNbt(NbtCompound nbt) {
        super.readNbt(nbt);
        List<String> restored = new ArrayList<String>(SLOTS);
        NbtList components = nbt.getList("components", 10);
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
            NbtCompound entry = components.getCompound(slot);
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
        if (!fluidReactor) {
            node.setPacketTier(lastCycleEuPerTick > 0L
                    ? ReactorNode.tierForOutput(lastCycleEuPerTick) : VoltageTier.LV);
        }
        if (nbt.contains("coolantTank")) {
            coolantTank.readNbt(nbt.getCompound("coolantTank"));
            coolantTank.amount = Math.max(0L, Math.min(FluidConstants.BUCKET * 10, coolantTank.amount));
        }
        if (nbt.contains("hotCoolantTank")) {
            hotCoolantTank.readNbt(nbt.getCompound("hotCoolantTank"));
            hotCoolantTank.amount = Math.max(0L, Math.min(FluidConstants.BUCKET * 10, hotCoolantTank.amount));
        }
        try {
            state.restore(nbt.getLong("heat"), nbt.getInt("fuel"), nbt.getBoolean("melted"));
        } catch (IllegalArgumentException ignored) {
            state.restore(0, 0, false);
        }
    }

    @Override public NbtCompound toInitialChunkDataNbt() { return createNbt(); }
    @Override public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }
}
