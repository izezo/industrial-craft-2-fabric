package com.ic2port.fabric.v114.energy;

import com.ic2port.core.energy.CableSpec;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v114.Ic2DamageTypes1201;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.config.Ic2Config1201;
import com.ic2port.fabric.v114.item.ElectricArmorItem1201;
import com.ic2port.fabric.v114.special.CableAppearance1201;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;
import java.util.WeakHashMap;
import com.ic2port.fabric.v114.Ic2Advancements1201;
import com.ic2port.fabric.v114.ModSounds1201;
import com.ic2port.fabric.v114.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;

/**
 * Per-world cache of the EU graph with directional ports, cable loss,
 * splitter cutoff, detector redstone activity, cable electrocution, and
 * overvoltage explosions.
 */
public final class WorldEnergyNetworks1201 {
    private static final Map<World, WorldEnergyNetworks1201> INSTANCES =
            new WeakHashMap<World, WorldEnergyNetworks1201>();
    private static final int MAX_CABLES_PER_NETWORK = 4096;

    private final WeakReference<ServerWorld> worldRef;
    private final Map<BlockPos, EnergyNetwork> byPosition = new HashMap<BlockPos, EnergyNetwork>();
    private final Map<EnergyNetwork, Built> builtByNetwork = new HashMap<EnergyNetwork, Built>();
    private final Set<BlockPos> activeDetectors = new HashSet<BlockPos>();

    private WorldEnergyNetworks1201(ServerWorld world) {
        this.worldRef = new WeakReference<ServerWorld>(world);
    }

    private ServerWorld world() {
        return worldRef.get();
    }

    public static void clearAll() {
        for (WorldEnergyNetworks1201 mgr : INSTANCES.values()) {
            mgr.byPosition.clear();
            mgr.builtByNetwork.clear();
            mgr.activeDetectors.clear();
        }
        INSTANCES.clear();
    }

    public static void clearWorld(World world) {
        if (world == null) return;
        WorldEnergyNetworks1201 mgr = INSTANCES.remove(world);
        if (mgr != null) {
            mgr.byPosition.clear();
            mgr.builtByNetwork.clear();
            mgr.activeDetectors.clear();
        }
    }

    public static void invalidateChunk(World world, ChunkPos chunkPos) {
        if (world == null || chunkPos == null) return;
        WorldEnergyNetworks1201 mgr = INSTANCES.get(world);
        if (mgr == null) return;
        for (EnergyNetwork net : new ArrayList<EnergyNetwork>(mgr.builtByNetwork.keySet())) {
            Built built = mgr.builtByNetwork.get(net);
            if (built == null) continue;
            for (BlockPos p : built.positions) {
                if ((p.getX() >> 4) == chunkPos.x && (p.getZ() >> 4) == chunkPos.z) {
                    mgr.drop(net);
                    break;
                }
            }
        }
        mgr.activeDetectors.removeIf(p -> {
            if ((p.getX() >> 4) == chunkPos.x && (p.getZ() >> 4) == chunkPos.z) {
                if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, p) && world.getBlockEntity(p) instanceof CableAppearance1201) { CableAppearance1201 cable = (CableAppearance1201) (world.getBlockEntity(p)); 
                    cable.poweredTicks = 0;
                }
                return true;
            }
            return false;
        });
    }

    public static void invalidateChunkAndNeighbors(World world, ChunkPos chunkPos) {
        if (world == null || chunkPos == null) return;
        int cx = chunkPos.x;
        int cz = chunkPos.z;
        invalidateChunk(world, chunkPos);
        invalidateChunk(world, new ChunkPos(cx - 1, cz));
        invalidateChunk(world, new ChunkPos(cx + 1, cz));
        invalidateChunk(world, new ChunkPos(cx, cz - 1));
        invalidateChunk(world, new ChunkPos(cx, cz + 1));
    }

    public static WorldEnergyNetworks1201 get(World world) {
        if (!(world instanceof ServerWorld)) {
            throw new IllegalArgumentException("energy networks are server-authoritative");
        }
        ServerWorld serverWorld = (ServerWorld) world;
        WorldEnergyNetworks1201 manager = INSTANCES.get(serverWorld);
        if (manager == null) {
            manager = new WorldEnergyNetworks1201(serverWorld);
            INSTANCES.put(serverWorld, manager);
        }
        return manager;
    }

    private static final java.util.concurrent.atomic.AtomicLong INVALIDATION_EPOCH =
            new java.util.concurrent.atomic.AtomicLong(0L);
    private long seenInvalidationEpoch = 0L;

    public static void invalidateAll() {
        INVALIDATION_EPOCH.incrementAndGet();
    }

    private void syncInvalidationEpoch() {
        long epoch = INVALIDATION_EPOCH.get();
        if (epoch != seenInvalidationEpoch) {
            seenInvalidationEpoch = epoch;
            byPosition.clear();
            builtByNetwork.clear();
        }
    }

    /** Drops the cached network for {@code pos} and its neighbours; the next tick rebuilds it. */
    public void invalidate(BlockPos pos) {
        drop(pos);
        for (Direction direction : Direction.values()) drop(pos.offset(direction));
    }

    private void drop(BlockPos pos) {
        EnergyNetwork network = byPosition.get(pos);
        if (network != null) drop(network);
    }

    private void drop(EnergyNetwork network) {
        Built built = builtByNetwork.remove(network);
        if (built != null) {
            for (BlockPos member : built.positions) byPosition.remove(member);
        }
    }

    /** Returns the network containing {@code origin}, building and caching it if needed. */
    public EnergyNetwork networkFor(BlockPos origin) {
        ServerWorld world = world();
        if (world == null || !com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, origin)) return null;
        EnergyNetwork cached = byPosition.get(origin);
        if (cached != null) return cached;
        Built built = build(world, origin);
        if (built == null) return null;
        for (BlockPos position : built.positions) {
            EnergyNetwork prev = byPosition.get(position);
            if (prev != null && prev != built.network) drop(prev);
        }
        builtByNetwork.put(built.network, built);
        for (BlockPos position : built.positions) {
            byPosition.put(position, built.network);
        }
        return built.network;
    }

    /** Runs one transfer pass for every cached network. Called once per world tick. */
    public void tickAll() {
        ServerWorld world = world();
        if (world == null) return;
        syncInvalidationEpoch();
        boolean explosions = Ic2Config1201.get().enableOvervoltageExplosions();
        boolean electrocution = Ic2Config1201.get().enableCableElectrocution();
        Set<BlockPos> newlyDetectedCables = new HashSet<BlockPos>();
        Map<BlockPos, VoltageTier> cableVoltage = new HashMap<BlockPos, VoltageTier>();
        Set<BlockPos> dirtied = new HashSet<BlockPos>();
        List<Runnable> postTickEffects = new ArrayList<Runnable>();

        for (EnergyNetwork network : new ArrayList<EnergyNetwork>(builtByNetwork.keySet())) {
            Built built = builtByNetwork.get(network);
            if (built == null || !stillLoaded(world, built)) {
                drop(network);
                continue;
            }
            network.setOvervoltageTracking(explosions);
            network.setKirchhoffRouting(true);
            EnergyNetwork.TickResult result = network.tick();
            boolean hasDetectors = !built.edgeDetectorCables.isEmpty();
            boolean hasUnsafe = electrocution && !built.edgeUnsafeCables.isEmpty();
            for (EnergyNetwork.TransferEdge edge : result.activeEdges()) {
                BlockPos srcPos = built.posById.get(edge.sourceId());
                BlockPos dstPos = built.posById.get(edge.sinkId());
                if (srcPos != null && dirtied.add(srcPos)) {
                    BlockEntity srcBe = built.expectedEntities.get(srcPos);
                    if (srcBe != null) srcBe.markDirty();
                }
                if (dstPos != null && dirtied.add(dstPos)) {
                    BlockEntity dstBe = built.expectedEntities.get(dstPos);
                    if (dstBe != null) dstBe.markDirty();
                }
                if (edge.amount() > 0L && (hasDetectors || hasUnsafe)) {
                    String key = edgeKey(edge.sourceId(), edge.sinkId());
                    if (hasDetectors) {
                        List<BlockPos> detPath = built.edgeDetectorCables.get(key);
                        if (detPath != null) newlyDetectedCables.addAll(detPath);
                    }
                    if (hasUnsafe) {
                        List<BlockPos> unsafePath = built.edgeUnsafeCables.get(key);
                        if (unsafePath != null) {
                            long srcLimit = built.sourcePacketLimitById.getOrDefault(edge.sourceId(), edge.amount());
                            if (srcPos != null) {
                                BlockEntity srcBe = built.expectedEntities.get(srcPos);
                                if (srcBe instanceof EnergyNodeProvider1201) { EnergyNodeProvider1201 srcProv = (EnergyNodeProvider1201) (srcBe); 
                                    srcLimit = srcProv.energyNode().packetLimit();
                                }
                            }
                            long effVoltage = Math.max(edge.amount(), srcLimit);
                            VoltageTier tier = tierForPacket(effVoltage);
                            for (BlockPos cablePos : unsafePath) {
                                cableVoltage.merge(cablePos, tier, (a, b) -> a.packetLimit() >= b.packetLimit() ? a : b);
                            }
                        }
                    }
                }
            }
            if (explosions && !result.overvoltageEvents().isEmpty()) {
                Set<BlockPos> explodedSinksThisTick = new HashSet<BlockPos>();
                for (EnergyNetwork.OvervoltageEvent event : result.overvoltageEvents()) {
                    postTickEffects.add(() -> {
                        if (event.kind() == EnergyNetwork.OvervoltageEvent.Kind.SINK_OVERLOAD) {
                            BlockPos sinkPos = built.posById.get(event.sinkId());
                            if (sinkPos == null || !explodedSinksThisTick.add(sinkPos)) return;
                        }
                        handleOvervoltage(world, built, event);
                    });
                }
            }
        }

        updateDetectors(world, newlyDetectedCables);

        if (electrocution) {
            for (Map.Entry<BlockPos, VoltageTier> entry : cableVoltage.entrySet()) {
                electrocuteAlongCable(world, entry.getKey(), entry.getValue());
            }
        }

        for (Runnable effect : postTickEffects) effect.run();
    }

    private void updateDetectors(ServerWorld world, Set<BlockPos> energized) {
        for (BlockPos pos : energized) {
            if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, pos)) continue;
            if (cableSpec(world, pos) == CableTypes.DETECTOR && world.getBlockEntity(pos) instanceof CableAppearance1201) { CableAppearance1201 cable = (CableAppearance1201) (world.getBlockEntity(pos)); 
                boolean wasOff = cable.poweredTicks <= 0;
                cable.poweredTicks = 2;
                activeDetectors.add(pos);
                if (wasOff) {
                    Block block = world.getBlockState(pos).getBlock();
                    world.updateNeighborsAlways(pos, block);
                    for (Direction d : Direction.values()) {
                        BlockPos adj = pos.offset(d);
                        if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adj)) world.updateNeighborsAlways(adj, block);
                    }
                }
            }
        }
        if (!activeDetectors.isEmpty()) {
            for (BlockPos pos : new ArrayList<BlockPos>(activeDetectors)) {
                if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, pos)) {
                    activeDetectors.remove(pos);
                    continue;
                }
                if (world.getBlockEntity(pos) instanceof CableAppearance1201) { CableAppearance1201 cable = (CableAppearance1201) (world.getBlockEntity(pos)); 
                    if (!energized.contains(pos)) {
                        cable.poweredTicks--;
                        if (cable.poweredTicks <= 0) {
                            cable.poweredTicks = 0;
                            activeDetectors.remove(pos);
                            Block block = world.getBlockState(pos).getBlock();
                            world.updateNeighborsAlways(pos, block);
                            for (Direction d : Direction.values()) {
                                BlockPos adj = pos.offset(d);
                                if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adj)) world.updateNeighborsAlways(adj, block);
                            }
                        }
                    }
                } else {
                    activeDetectors.remove(pos);
                }
            }
        }
    }

    private void electrocuteAlongCable(ServerWorld world, BlockPos pos, VoltageTier tier) {
        if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, pos)) return;
        if (world.getBlockEntity(pos) instanceof CableAppearance1201) { CableAppearance1201 ca = (CableAppearance1201) world.getBlockEntity(pos); if (ca.foamed || ca.cover != null) return; }
        CableSpec spec = cableSpec(world, pos);
        if (spec == null || isSafeForVoltage(spec, tier)) return;
        float damage = ((java.util.function.Supplier<Float>) (() -> { switch (tier) {
            case LV:
                return 2.0f;
            case MV:
                return 5.0f;
            case HV:
                return 10.0f;
            case EV:
            case IV:
                return 18.0f;
        } throw new AssertionError(); })).get();
        List<LivingEntity> entities = world.getEntities(LivingEntity.class, new Box(pos).expand(0.15),
                e -> e.isAlive() && !e.isSpectator() && (!(e instanceof PlayerEntity) || !((PlayerEntity) e).isCreative()));
        for (LivingEntity entity : entities) {
            if (isInsulatedFromShock(entity)) continue;
            if (entity.damage(Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.ELECTRICITY,
                    com.ic2port.fabric.v114.util.Damage119.lightningBolt(world)), damage)) {
                world.playSound(null, pos, ModSounds1201.ELECTROSHOCK,
                        SoundCategory.BLOCKS, 0.7f, 1.0f);
                if (entity instanceof ServerPlayerEntity) { ServerPlayerEntity sp = (ServerPlayerEntity) (entity); 
                    Ic2Advancements1201.grant(sp, "get_zapped");
                }
            }
        }
    }

    private static VoltageTier tierForPacket(long amount) {
        if (amount <= VoltageTier.LV.packetLimit()) return VoltageTier.LV;
        if (amount <= VoltageTier.MV.packetLimit()) return VoltageTier.MV;
        if (amount <= VoltageTier.HV.packetLimit()) return VoltageTier.HV;
        if (amount <= VoltageTier.EV.packetLimit()) return VoltageTier.EV;
        return VoltageTier.IV;
    }

    public static boolean isSafeForVoltage(CableSpec spec, VoltageTier tier) {
        if (spec.insulated()) return true;
        long pkt = tier.packetLimit();
        if (spec == CableTypes.INSULATED_GOLD || spec == CableTypes.INSULATED_HV) {
            return pkt <= VoltageTier.MV.packetLimit();
        }
        if (spec == CableTypes.DOUBLE_INSULATED_IRON) {
            return pkt <= VoltageTier.HV.packetLimit();
        }
        return false;
    }

    private static boolean isInsulatedFromShock(LivingEntity entity) {
        if (!(entity instanceof PlayerEntity)) return false;
        PlayerEntity player = (PlayerEntity) entity;
        return RadiationStatusEffect1201.hasFullHazmatOnly(player)
                || ElectricArmorItem1201.hasChargedQuantumSuit(player);
    }

    private void handleOvervoltage(ServerWorld world, Built built, EnergyNetwork.OvervoltageEvent event) {
        if (event.kind() == EnergyNetwork.OvervoltageEvent.Kind.CABLE_OVERLOAD) {
            List<BlockPos> path = built.edgeCables.get(edgeKey(event.sourceId(), event.sinkId()));
            if (path != null) {
                for (BlockPos cablePos : path) {
                    if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, cablePos)) continue;
                    CableSpec spec = cableSpec(world, cablePos);
                    if (spec != null && spec.tier().packetLimit() < event.offeredPacket()) {
                        if (!com.ic2port.fabric.v114.special.ExplosiveBlock1201.canModifyWithoutActor(world, cablePos)) continue;
                        net.minecraft.fluid.FluidState ovFluid = world.getFluidState(cablePos); /* LOW-OV-WATER */
                        if (ovFluid.getFluid() == net.minecraft.fluid.Fluids.WATER && ovFluid.isStill()) {
                            world.setBlockState(cablePos, net.minecraft.block.Blocks.WATER.getDefaultState(), 3);
                        } else {
                            world.removeBlock(cablePos, false);
                        }
                        world.spawnParticles(ParticleTypes.SMOKE, cablePos.getX() + 0.5, cablePos.getY() + 0.5,
                                cablePos.getZ() + 0.5, 8, 0.2, 0.2, 0.2, 0.02);
                        world.spawnParticles(ParticleTypes.CRIT, cablePos.getX() + 0.5, cablePos.getY() + 0.5,
                                cablePos.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0.05);
                        world.playSound(null, cablePos, ModSounds1201.MACHINE_OVERLOAD,
                                SoundCategory.BLOCKS, 0.8f, 1.0f);
                        invalidate(cablePos);
                    }
                }
            }
        } else if (event.kind() == EnergyNetwork.OvervoltageEvent.Kind.SINK_OVERLOAD) {
            BlockPos sinkPos = built.posById.get(event.sinkId());
            if (sinkPos != null && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, sinkPos)) {
                if (world.getBlockState(sinkPos).getHardness(world, sinkPos) < 0.0f) {
                    return;
                }
                if (!com.ic2port.fabric.v114.special.ExplosiveBlock1201.canModifyWithoutActor(world, sinkPos)) return;
                invalidate(sinkPos);
                world.playSound(null, sinkPos, ModSounds1201.MACHINE_OVERLOAD,
                        SoundCategory.BLOCKS, 1.0f, 0.9f);
                world.removeBlock(sinkPos, false);
                com.ic2port.fabric.v114.special.ExplosiveEntity1201.createProtectedExplosion(
                        world, null, sinkPos.getX() + 0.5, sinkPos.getY() + 0.5, sinkPos.getZ() + 0.5,
                        2.5f, 0.4f, 1.0f, false);
                Ic2Advancements1201.grantNearby(world, sinkPos, 24.0, "explode_machine");
            }
        }
    }

    private boolean stillLoaded(ServerWorld world, Built built) {
        for (int i = 0; i < built.chunkRepPositions.size(); i++) {
            if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, built.chunkRepPositions.get(i))) return false;
        }
        for (Map.Entry<BlockPos, BlockEntity> entry : built.expectedEntities.entrySet()) {
            BlockEntity current = world.getBlockEntity(entry.getKey());
            if (current == null || current != entry.getValue() || current.isRemoved()
                    || !(current instanceof EnergyNodeProvider1201)) {
                return false;
            }
        }
        return true;
    }

    private static final class Built {
        private final EnergyNetwork network;
        private final Set<BlockPos> positions;
        private final List<BlockPos> chunkRepPositions;
        private final Map<BlockPos, BlockEntity> expectedEntities;
        private final Map<String, BlockPos> posById;
        private final Map<String, Long> sourcePacketLimitById;
        private final Map<String, List<BlockPos>> edgeCables;
        private final Map<String, List<BlockPos>> edgeDetectorCables;
        private final Map<String, List<BlockPos>> edgeUnsafeCables;
        private final boolean truncated;

        private Built(EnergyNetwork network, Set<BlockPos> positions, List<BlockPos> chunkRepPositions,
                Map<BlockPos, BlockEntity> expectedEntities, Map<String, BlockPos> posById,
                Map<String, Long> sourcePacketLimitById, Map<String, List<BlockPos>> edgeCables,
                Map<String, List<BlockPos>> edgeDetectorCables, Map<String, List<BlockPos>> edgeUnsafeCables,
                boolean truncated) {
            this.network = network;
            this.positions = positions;
            this.chunkRepPositions = chunkRepPositions;
            this.expectedEntities = expectedEntities;
            this.posById = posById;
            this.sourcePacketLimitById = sourcePacketLimitById;
            this.edgeCables = edgeCables;
            this.edgeDetectorCables = edgeDetectorCables;
            this.edgeUnsafeCables = edgeUnsafeCables;
            this.truncated = truncated;
        }
    }

    private static final class PathInfo {
        private final int blocks;
        private final long lossMilliEu;
        private final long packetSize;
        private final long tierLimit;
        private final BlockPos lastCable;

        private PathInfo(int blocks, long lossMilliEu, long packetSize, long tierLimit, BlockPos lastCable) {
            this.blocks = blocks;
            this.lossMilliEu = lossMilliEu;
            this.packetSize = packetSize;
            this.tierLimit = tierLimit;
            this.lastCable = lastCable;
        }
    }

    private static boolean canEmitAny(EnergyNodeProvider1201 provider) {
        for (Direction direction : Direction.values()) {
            if (provider.canEmitTo(direction)) return true;
        }
        return false;
    }

    private static List<BlockPos> reconstructPath(BlockPos lastCable, Map<BlockPos, BlockPos> parent) {
        if (lastCable == null) return Collections.emptyList();
        List<BlockPos> path = new ArrayList<BlockPos>();
        BlockPos cur = lastCable;
        while (cur != null) {
            path.add(cur);
            cur = parent.get(cur);
        }
        Collections.reverse(path);
        return Collections.unmodifiableList(path);
    }

    private static List<BlockPos> filterPath(List<BlockPos> path, Set<BlockPos> filter) {
        if (path.isEmpty() || filter.isEmpty()) return null;
        List<BlockPos> filtered = null;
        for (int i = 0; i < path.size(); i++) {
            BlockPos p = path.get(i);
            if (filter.contains(p)) {
                if (filtered == null) filtered = new ArrayList<BlockPos>();
                filtered.add(p);
            }
        }
        return filtered;
    }

    private Built build(ServerWorld world, BlockPos origin) {
        if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, origin)) return null;
        Set<BlockPos> cables = new HashSet<BlockPos>();
        Map<BlockPos, CableSpec> cableSpecs = new HashMap<BlockPos, CableSpec>();
        Set<BlockPos> machines = new HashSet<BlockPos>();
        Queue<BlockPos> pending = new ArrayDeque<BlockPos>();

        CableSpec originSpec = cableSpec(world, origin);
        if (originSpec == CableTypes.SPLITTER && world.isReceivingRedstonePower(origin)) {
            return null;
        }
        if (originSpec != null) {
            cableSpecs.put(origin, originSpec);
        }
        if (isMachine(world, origin)) machines.add(origin);
        seed(world, origin, cables, cableSpecs, machines, pending);

        int nodeLimit = Math.max(1, Ic2Config1201.get().networkNodeLimit());
        int inspected = 0;
        boolean truncated = false;
        while (!pending.isEmpty()) {
            if (inspected++ >= nodeLimit) {
                truncated = true;
                break;
            }
            seed(world, pending.remove(), cables, cableSpecs, machines, pending);
        }

        Set<BlockPos> detectorCables = new HashSet<BlockPos>();
        Set<BlockPos> unsafeCables = new HashSet<BlockPos>();
        for (Map.Entry<BlockPos, CableSpec> e : cableSpecs.entrySet()) {
            CableSpec spec = e.getValue();
            if (spec == CableTypes.DETECTOR) detectorCables.add(e.getKey());
            if (!spec.insulated()) unsafeCables.add(e.getKey());
        }

        Map<BlockPos, String> ids = new HashMap<BlockPos, String>();
        Map<BlockPos, BlockEntity> expectedEntities = new HashMap<BlockPos, BlockEntity>();
        Map<String, BlockPos> posById = new HashMap<String, BlockPos>();
        for (BlockPos machine : machines) {
            BlockEntity be = world.getBlockEntity(machine);
            if (be instanceof EnergyNodeProvider1201 && !be.isRemoved()) {
                String id = idOf(machine);
                ids.put(machine, id);
                expectedEntities.put(machine, be);
                posById.put(id, machine);
            }
        }
        if (ids.isEmpty()) return null;

        EnergyNetwork network = new EnergyNetwork(nodeLimit + ids.size());
        Map<String, Long> sourcePacketLimitById = new HashMap<String, Long>();
        for (Map.Entry<BlockPos, String> entry : ids.entrySet()) {
            EnergyNodeProvider1201 provider = (EnergyNodeProvider1201) expectedEntities.get(entry.getKey());
            network.register(entry.getValue(), provider.energyNode(), provider.energyRole(), provider.maxPacketsPerTick());
            sourcePacketLimitById.put(entry.getValue(), provider.energyNode().packetLimit());
        }

        Map<String, List<BlockPos>> edgeCables = new HashMap<String, List<BlockPos>>();
        Map<String, List<BlockPos>> edgeDetectorCables = new HashMap<String, List<BlockPos>>();
        Map<String, List<BlockPos>> edgeUnsafeCables = new HashMap<String, List<BlockPos>>();
        List<BlockPos> ordered = new ArrayList<BlockPos>(ids.keySet());
        Collections.sort(ordered);
        for (BlockPos source : ordered) {
            EnergyNodeProvider1201 sourceProvider = (EnergyNodeProvider1201) expectedEntities.get(source);
            if (!canEmitAny(sourceProvider)) continue;
            Map<BlockPos, BlockPos> parent = new HashMap<BlockPos, BlockPos>();
            Map<BlockPos, PathInfo> paths = cablePaths(world, source, sourceProvider, cables, cableSpecs, expectedEntities, parent);
            String srcId = ids.get(source);
            for (BlockPos target : ordered) {
                if (source.equals(target)) continue;
                PathInfo path = paths.get(target);
                if (path == null) continue;
                EnergyNodeProvider1201 targetProvider = (EnergyNodeProvider1201) expectedEntities.get(target);
                String dstId = ids.get(target);
                EnergyNetwork.Link link = path.blocks <= 0
                        ? EnergyNetwork.Link.direct()
                        : EnergyNetwork.Link.mixed(path.lossMilliEu, path.packetSize, path.tierLimit, path.blocks);
                if (sourceProvider.isDirectional() || targetProvider.isDirectional()
                        || sourceProvider.energyRole() != targetProvider.energyRole()) {
                    network.connectDirected(srcId, dstId, link);
                } else if (source.compareTo(target) < 0) {
                    network.connect(srcId, dstId, link);
                }
                List<BlockPos> fullPath = reconstructPath(path.lastCable, parent);
                String key = edgeKey(srcId, dstId);
                edgeCables.put(key, fullPath);
                List<BlockPos> det = filterPath(fullPath, detectorCables);
                if (det != null) edgeDetectorCables.put(key, det);
                List<BlockPos> unsafe = filterPath(fullPath, unsafeCables);
                if (unsafe != null) edgeUnsafeCables.put(key, unsafe);
            }
        }

        Set<BlockPos> positions = new HashSet<BlockPos>(cables);
        positions.addAll(ids.keySet());
        Set<Long> seenChunks = new HashSet<Long>();
        List<BlockPos> chunkRepPositions = new ArrayList<BlockPos>();
        for (BlockPos pos : positions) {
            long ck = ChunkPos.toLong(pos.getX() >> 4, pos.getZ() >> 4);
            if (seenChunks.add(ck)) chunkRepPositions.add(pos);
        }
        return new Built(network, positions, chunkRepPositions, expectedEntities, posById,
                sourcePacketLimitById, edgeCables, edgeDetectorCables, edgeUnsafeCables, truncated);
    }

    private void seed(ServerWorld world, BlockPos from, Set<BlockPos> cables,
            Map<BlockPos, CableSpec> cableSpecs, Set<BlockPos> machines, Queue<BlockPos> pending) {
        boolean fromIsCable = cableSpecs.containsKey(from);
        for (Direction direction : Direction.values()) {
            BlockPos adjacent = from.offset(direction);
            if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adjacent)) continue;
            CableSpec spec = cableSpecs.get(adjacent);
            if (spec == null) {
                CableSpec worldSpec = cableSpec(world, adjacent);
                if (worldSpec != null) {
                    if (worldSpec == CableTypes.SPLITTER && world.isReceivingRedstonePower(adjacent)) {
                        continue;
                    }
                    spec = worldSpec;
                }
            }
            if (spec != null) {
                if (fromIsCable && !CableBlock1201.colorsCompatible(world, from, adjacent)) continue;
                cableSpecs.put(adjacent, spec);
                if (cables.add(adjacent)) pending.add(adjacent);
            } else if (isMachine(world, adjacent)) {
                if (machines.add(adjacent)) pending.add(adjacent);
            }
        }
    }

    private static final class QueueEntry implements Comparable<QueueEntry> {
    private final BlockPos pos;
    private final long lossMilliEu;
    private final long packetSize;
    private QueueEntry(BlockPos pos, long lossMilliEu, long packetSize) {
        this.pos = pos;
        this.lossMilliEu = lossMilliEu;
        this.packetSize = packetSize;
    }
    public BlockPos pos() { return this.pos; }
    public long lossMilliEu() { return this.lossMilliEu; }
    public long packetSize() { return this.packetSize; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof QueueEntry)) return false;
        QueueEntry that = (QueueEntry) o;
        return java.util.Objects.equals(this.pos, that.pos) && java.util.Objects.equals(this.lossMilliEu, that.lossMilliEu) && java.util.Objects.equals(this.packetSize, that.packetSize);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.pos, this.lossMilliEu, this.packetSize); }
    @Override public String toString() { return "QueueEntry[pos=" + this.pos + ", lossMilliEu=" + this.lossMilliEu + ", packetSize=" + this.packetSize + "]"; }
    @Override public int compareTo(QueueEntry other) {
            if (this.lossMilliEu != other.lossMilliEu) return Long.compare(this.lossMilliEu, other.lossMilliEu);
            if (this.packetSize != other.packetSize) return Long.compare(other.packetSize, this.packetSize);
            return this.pos.compareTo(other.pos);
        }
}

    private Map<BlockPos, PathInfo> cablePaths(ServerWorld world, BlockPos source,
            EnergyNodeProvider1201 sourceProvider, Set<BlockPos> componentCables,
            Map<BlockPos, CableSpec> cableSpecs, Map<BlockPos, BlockEntity> expectedEntities,
            Map<BlockPos, BlockPos> parent) {
        Map<BlockPos, PathInfo> machines = new HashMap<BlockPos, PathInfo>();
        Map<BlockPos, PathInfo> best = new HashMap<BlockPos, PathInfo>();
        PriorityQueue<QueueEntry> queue = new PriorityQueue<QueueEntry>(16);

        for (Direction direction : Direction.values()) {
            if (!sourceProvider.canEmitTo(direction)) continue;
            BlockPos adjacent = source.offset(direction);
            BlockEntity adjBe = expectedEntities.get(adjacent);
            if (adjBe instanceof EnergyNodeProvider1201 && !adjacent.equals(source)) { EnergyNodeProvider1201 targetProvider = (EnergyNodeProvider1201) (adjBe); 
                if (targetProvider.canAcceptFrom(direction.getOpposite())) {
                    machines.put(adjacent, new PathInfo(0, 0, Long.MAX_VALUE, Long.MAX_VALUE, null));
                }
            }
            if (componentCables.contains(adjacent) && !best.containsKey(adjacent)) {
                CableSpec spec = cableSpecs.get(adjacent);
                if (spec == null) continue;
                long firstLoss = scaledCableLoss(spec);
                best.put(adjacent, new PathInfo(1, firstLoss,
                        spec.packetSize(), spec.tier().packetLimit(), adjacent));
                parent.put(adjacent, null);
                queue.add(new QueueEntry(adjacent, firstLoss, spec.packetSize()));
            }
        }

        while (!queue.isEmpty()) {
            QueueEntry entry = queue.poll();
            BlockPos cable = entry.pos();
            PathInfo current = best.get(cable);
            if (current == null || entry.lossMilliEu() != current.lossMilliEu
                    || entry.packetSize() != current.packetSize) continue;
            for (Direction direction : Direction.values()) {
                BlockPos adjacent = cable.offset(direction);
                BlockEntity adjBe = expectedEntities.get(adjacent);
                if (adjBe instanceof EnergyNodeProvider1201 && !adjacent.equals(source)) { EnergyNodeProvider1201 targetProvider = (EnergyNodeProvider1201) (adjBe); 
                    if (targetProvider.canAcceptFrom(direction.getOpposite())) {
                        PathInfo known = machines.get(adjacent);
                        if (known == null || current.lossMilliEu < known.lossMilliEu
                                || (current.lossMilliEu == known.lossMilliEu
                                && current.packetSize > known.packetSize)) {
                            machines.put(adjacent, current);
                        }
                    }
                }
                if (!componentCables.contains(adjacent)) continue;
                if (!CableBlock1201.colorsCompatible(world, cable, adjacent)) continue;
                CableSpec spec = cableSpecs.get(adjacent);
                if (spec == null) continue;
                long loss = saturatingAdd(current.lossMilliEu, scaledCableLoss(spec));
                PathInfo known = best.get(adjacent);
                long packetSize = Math.min(current.packetSize, spec.packetSize());
                long tierLimit = Math.min(current.tierLimit, spec.tier().packetLimit());
                if (known == null || loss < known.lossMilliEu
                        || (loss == known.lossMilliEu && packetSize > known.packetSize)) {
                    best.put(adjacent, new PathInfo(current.blocks + 1, loss, packetSize, tierLimit, adjacent));
                    parent.put(adjacent, cable);
                    queue.add(new QueueEntry(adjacent, loss, packetSize));
                }
            }
        }
        return machines;
    }

    private static long scaledCableLoss(CableSpec spec) {
        com.ic2port.core.config.PortConfig cfg = Ic2Config1201.get();
        if (!cfg.enableCableLoss()) return 0L;
        double base = spec.lossPerBlockMilliEu() * cfg.cableLossFactor(); /* LOW-LOSS */
        long a = Double.isFinite(base) && base > 0.0 ? Math.min(Long.MAX_VALUE / 2L, Math.round(base)) : 0L;
        long perBlock = Math.max(0L, Math.min(Long.MAX_VALUE / 2000L, cfg.cableLossPerBlock())) * 1000L;
        return saturatingAdd(a, perBlock);
    }

    private CableSpec cableSpec(ServerWorld world, BlockPos pos) {
        return ModBlocks1201.cableSpec(world.getBlockState(pos));
    }

    private boolean isCable(ServerWorld world, BlockPos pos) {
        return cableSpec(world, pos) != null;
    }

    private boolean isConductingCable(ServerWorld world, BlockPos pos) {
        CableSpec spec = cableSpec(world, pos);
        if (spec == null) return false;
        return !(spec == CableTypes.SPLITTER && world.isReceivingRedstonePower(pos));
    }

    private boolean isMachine(ServerWorld world, BlockPos pos) {
        BlockEntity be = world.getBlockEntity(pos);
        if (be instanceof SpecialMachineBlockEntity1201) {
            SpecialMachineBlockEntity1201 sp = (SpecialMachineBlockEntity1201) be;
            if (sp.isSafe() || sp.isTrade() || sp.isWirelessTrade()) {
                return false;
            }
        }
        if (!(be instanceof EnergyNodeProvider1201)) return false; EnergyNodeProvider1201 provider = (EnergyNodeProvider1201) (be); 
        for (Direction dir : Direction.values()) {
            if (provider.canEmitTo(dir) || provider.canAcceptFrom(dir)) return true;
        }
        return false;
    }

    private static String idOf(BlockPos pos) {
        return pos.getX() + ":" + pos.getY() + ":" + pos.getZ();
    }

    private static String edgeKey(String sourceId, String sinkId) {
        return sourceId + "->" + sinkId;
    }

    private static long saturatingAdd(long left, long right) {
        if (right > 0 && left > Long.MAX_VALUE - right) return Long.MAX_VALUE;
        return left + right;
    }
}
