package com.ic2port.fabric.v1201.energy;

import com.ic2port.core.energy.CableSpec;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v1201.Ic2DamageTypes1201;
import com.ic2port.fabric.v1201.ModBlocks1201;
import com.ic2port.fabric.v1201.config.Ic2Config1201;
import com.ic2port.fabric.v1201.item.ElectricArmorItem1201;
import com.ic2port.fabric.v1201.special.CableAppearance1201;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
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
import com.ic2port.fabric.v1201.Ic2Advancements1201;
import com.ic2port.fabric.v1201.ModSounds1201;
import com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v1201.special.SpecialMachineBlockEntity1201;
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
                if (world.isChunkLoaded(p) && world.getBlockEntity(p) instanceof CableAppearance1201 cable) {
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
        if (world == null || !world.isChunkLoaded(origin)) return null;
        EnergyNetwork cached = byPosition.get(origin);
        if (cached != null) return cached;
        Built built = build(world, origin);
        if (built == null) return null;
        if (!built.truncated) {
            for (BlockPos position : built.positions) {
                EnergyNetwork prev = byPosition.get(position);
                if (prev != null && prev != built.network) drop(prev);
            }
            builtByNetwork.put(built.network, built);
            for (BlockPos position : built.positions) byPosition.put(position, built.network);
        } else {
            for (BlockPos position : built.positions) {
                EnergyNetwork prev = byPosition.get(position);
                if (prev != null && prev != built.network) drop(prev);
            }
            builtByNetwork.put(built.network, built);
            for (BlockPos position : built.positions) {
                byPosition.put(position, built.network);
            }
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
        Set<BlockPos> newlyEnergizedCables = new HashSet<BlockPos>();
        Set<BlockPos> newlyDetectedCables = new HashSet<BlockPos>();
        Map<BlockPos, VoltageTier> cableVoltage = new HashMap<BlockPos, VoltageTier>();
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
            for (EnergyNetwork.TransferEdge edge : result.activeEdges()) {
                BlockPos srcPos = built.posById.get(edge.sourceId());
                BlockPos dstPos = built.posById.get(edge.sinkId());
                if (srcPos != null && world.isChunkLoaded(srcPos)) {
                    BlockEntity srcBe = world.getBlockEntity(srcPos);
                    if (srcBe != null) srcBe.markDirty();
                }
                if (dstPos != null && world.isChunkLoaded(dstPos)) {
                    BlockEntity dstBe = world.getBlockEntity(dstPos);
                    if (dstBe != null) dstBe.markDirty();
                }
                List<BlockPos> path = built.edgeCables.get(edgeKey(edge.sourceId(), edge.sinkId()));
                if (path != null && edge.amount() > 0L) {
                    newlyDetectedCables.addAll(path);
                    long srcLimit = built.sourcePacketLimitById.getOrDefault(edge.sourceId(), edge.amount());
                    if (srcPos != null && world.isChunkLoaded(srcPos)
                            && world.getBlockEntity(srcPos) instanceof EnergyNodeProvider1201 srcProv) {
                        srcLimit = srcProv.energyNode().packetLimit();
                    }
                    long effVoltage = Math.max(edge.amount(), srcLimit);
                    VoltageTier tier = tierForPacket(effVoltage);
                    for (BlockPos cablePos : path) {
                        newlyEnergizedCables.add(cablePos);
                        cableVoltage.merge(cablePos, tier, (a, b) -> a.packetLimit() >= b.packetLimit() ? a : b);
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
            if (!world.isChunkLoaded(pos)) continue;
            if (cableSpec(world, pos) == CableTypes.DETECTOR && world.getBlockEntity(pos) instanceof CableAppearance1201 cable) {
                boolean wasOff = cable.poweredTicks <= 0;
                cable.poweredTicks = 2;
                activeDetectors.add(pos);
                if (wasOff) {
                    Block block = world.getBlockState(pos).getBlock();
                    world.updateNeighborsAlways(pos, block);
                    for (Direction d : Direction.values()) {
                        world.updateNeighborsAlways(pos.offset(d), block);
                    }
                }
            }
        }
        if (!activeDetectors.isEmpty()) {
            for (BlockPos pos : new ArrayList<BlockPos>(activeDetectors)) {
                if (!world.isChunkLoaded(pos)) {
                    activeDetectors.remove(pos);
                    continue;
                }
                if (world.getBlockEntity(pos) instanceof CableAppearance1201 cable) {
                    if (!energized.contains(pos)) {
                        cable.poweredTicks--;
                        if (cable.poweredTicks <= 0) {
                            cable.poweredTicks = 0;
                            activeDetectors.remove(pos);
                            Block block = world.getBlockState(pos).getBlock();
                            world.updateNeighborsAlways(pos, block);
                            for (Direction d : Direction.values()) {
                                world.updateNeighborsAlways(pos.offset(d), block);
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
        if (!world.isChunkLoaded(pos)) return;
        if (world.getBlockEntity(pos) instanceof CableAppearance1201 ca && (ca.foamed || ca.cover != null)) return;
        CableSpec spec = cableSpec(world, pos);
        if (spec == null || isSafeForVoltage(spec, tier)) return;
        float damage = switch (tier) {
            case LV -> 2.0f;
            case MV -> 5.0f;
            case HV -> 10.0f;
            case EV, IV -> 18.0f;
        };
        List<LivingEntity> entities = world.getEntitiesByClass(LivingEntity.class, new Box(pos).expand(0.15),
                e -> e.isAlive() && !e.isSpectator() && (!(e instanceof PlayerEntity p) || !p.isCreative()));
        for (LivingEntity entity : entities) {
            if (isInsulatedFromShock(entity)) continue;
            if (entity.damage(Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.ELECTRICITY,
                    world.getDamageSources().lightningBolt()), damage)) {
                world.playSound(null, pos, ModSounds1201.ELECTROSHOCK,
                        SoundCategory.BLOCKS, 0.7f, 1.0f);
                if (entity instanceof ServerPlayerEntity sp) {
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
        return entity instanceof PlayerEntity player
                && (RadiationStatusEffect1201.hasFullHazmatOnly(player)
                || ElectricArmorItem1201.hasChargedQuantumSuit(player));
    }

    private void handleOvervoltage(ServerWorld world, Built built, EnergyNetwork.OvervoltageEvent event) {
        if (event.kind() == EnergyNetwork.OvervoltageEvent.Kind.CABLE_OVERLOAD) {
            List<BlockPos> path = built.edgeCables.get(edgeKey(event.sourceId(), event.sinkId()));
            if (path != null) {
                for (BlockPos cablePos : path) {
                    if (!world.isChunkLoaded(cablePos)) continue;
                    CableSpec spec = cableSpec(world, cablePos);
                    if (spec != null && spec.tier().packetLimit() < event.offeredPacket()) {
                        world.removeBlock(cablePos, false);
                        world.spawnParticles(ParticleTypes.SMOKE, cablePos.getX() + 0.5, cablePos.getY() + 0.5,
                                cablePos.getZ() + 0.5, 8, 0.2, 0.2, 0.2, 0.02);
                        world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, cablePos.getX() + 0.5, cablePos.getY() + 0.5,
                                cablePos.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0.05);
                        world.playSound(null, cablePos, ModSounds1201.MACHINE_OVERLOAD,
                                SoundCategory.BLOCKS, 0.8f, 1.0f);
                        invalidate(cablePos);
                    }
                }
            }
        } else if (event.kind() == EnergyNetwork.OvervoltageEvent.Kind.SINK_OVERLOAD) {
            BlockPos sinkPos = built.posById.get(event.sinkId());
            if (sinkPos != null && world.isChunkLoaded(sinkPos)) {
                if (world.getBlockState(sinkPos).getHardness(world, sinkPos) < 0.0f) {
                    return;
                }
                invalidate(sinkPos);
                world.playSound(null, sinkPos, ModSounds1201.MACHINE_OVERLOAD,
                        SoundCategory.BLOCKS, 1.0f, 0.9f);
                world.removeBlock(sinkPos, false);
                world.createExplosion(null, sinkPos.getX() + 0.5, sinkPos.getY() + 0.5, sinkPos.getZ() + 0.5,
                        2.5f, false, World.ExplosionSourceType.BLOCK);
                Ic2Advancements1201.grantNearby(world, sinkPos, 24.0, "explode_machine");
            }
        }
    }

    private boolean stillLoaded(ServerWorld world, Built built) {
        for (BlockPos position : built.positions) {
            if (!world.isChunkLoaded(position)) return false;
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
        private final Map<BlockPos, BlockEntity> expectedEntities;
        private final Map<String, BlockPos> posById;
        private final Map<String, Long> sourcePacketLimitById;
        private final Map<String, List<BlockPos>> edgeCables;
        private final boolean truncated;

        private Built(EnergyNetwork network, Set<BlockPos> positions, Map<BlockPos, BlockEntity> expectedEntities,
                Map<String, BlockPos> posById, Map<String, Long> sourcePacketLimitById,
                Map<String, List<BlockPos>> edgeCables, boolean truncated) {
            this.network = network;
            this.positions = positions;
            this.expectedEntities = expectedEntities;
            this.posById = posById;
            this.sourcePacketLimitById = sourcePacketLimitById;
            this.edgeCables = edgeCables;
            this.truncated = truncated;
        }
    }

    private static final class PathInfo {
        private final int blocks;
        private final long lossMilliEu;
        private final long packetSize;
        private final long tierLimit;
        private final List<BlockPos> cables;

        private PathInfo(int blocks, long lossMilliEu, long packetSize, long tierLimit, List<BlockPos> cables) {
            this.blocks = blocks;
            this.lossMilliEu = lossMilliEu;
            this.packetSize = packetSize;
            this.tierLimit = tierLimit;
            this.cables = cables;
        }
    }

    private Built build(ServerWorld world, BlockPos origin) {
        if (!world.isChunkLoaded(origin)) return null;
        Set<BlockPos> cables = new HashSet<BlockPos>();
        Set<BlockPos> machines = new HashSet<BlockPos>();
        Queue<BlockPos> pending = new ArrayDeque<BlockPos>();

        if (isMachine(world, origin)) machines.add(origin);
        seed(world, origin, cables, machines, pending);

        int nodeLimit = Math.max(1, Ic2Config1201.get().networkNodeLimit());
        int inspected = 0;
        boolean truncated = false;
        while (!pending.isEmpty()) {
            if (inspected++ >= nodeLimit) {
                truncated = true;
                break;
            }
            seed(world, pending.remove(), cables, machines, pending);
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
        List<BlockPos> ordered = new ArrayList<BlockPos>(ids.keySet());
        Collections.sort(ordered);
        for (BlockPos source : ordered) {
            EnergyNodeProvider1201 sourceProvider = (EnergyNodeProvider1201) expectedEntities.get(source);
            Map<BlockPos, PathInfo> paths = cablePaths(world, source, sourceProvider, cables);
            for (BlockPos target : ordered) {
                if (source.equals(target)) continue;
                PathInfo path = paths.get(target);
                if (path == null) continue;
                EnergyNodeProvider1201 targetProvider = (EnergyNodeProvider1201) expectedEntities.get(target);
                String srcId = ids.get(source);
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
                edgeCables.put(edgeKey(srcId, dstId), path.cables);
            }
        }

        Set<BlockPos> positions = new HashSet<BlockPos>(cables);
        positions.addAll(ids.keySet());
        return new Built(network, positions, expectedEntities, posById, sourcePacketLimitById, edgeCables, truncated);
    }

    private void seed(ServerWorld world, BlockPos from, Set<BlockPos> cables, Set<BlockPos> machines, Queue<BlockPos> pending) {
        boolean fromIsCable = isCable(world, from);
        for (Direction direction : Direction.values()) {
            BlockPos adjacent = from.offset(direction);
            if (!world.isChunkLoaded(adjacent)) continue;
            if (isConductingCable(world, adjacent)) {
                if (fromIsCable && !CableBlock1201.colorsCompatible(world, from, adjacent)) continue;
                if (cables.add(adjacent)) pending.add(adjacent);
            } else if (isMachine(world, adjacent)) {
                if (machines.add(adjacent)) pending.add(adjacent);
            }
        }
    }

    private record QueueEntry(BlockPos pos, long lossMilliEu, long packetSize) implements Comparable<QueueEntry> {
        @Override public int compareTo(QueueEntry other) {
            if (this.lossMilliEu != other.lossMilliEu) return Long.compare(this.lossMilliEu, other.lossMilliEu);
            if (this.packetSize != other.packetSize) return Long.compare(other.packetSize, this.packetSize);
            return this.pos.compareTo(other.pos);
        }
    }

    private Map<BlockPos, PathInfo> cablePaths(ServerWorld world, BlockPos source,
            EnergyNodeProvider1201 sourceProvider, Set<BlockPos> componentCables) {
        Map<BlockPos, PathInfo> machines = new HashMap<BlockPos, PathInfo>();
        Map<BlockPos, PathInfo> best = new HashMap<BlockPos, PathInfo>();
        PriorityQueue<QueueEntry> queue = new PriorityQueue<QueueEntry>(16);

        for (Direction direction : Direction.values()) {
            if (!sourceProvider.canEmitTo(direction)) continue;
            BlockPos adjacent = source.offset(direction);
            if (!world.isChunkLoaded(adjacent)) continue;
            if (isMachine(world, adjacent) && !adjacent.equals(source)) {
                EnergyNodeProvider1201 targetProvider = (EnergyNodeProvider1201) world.getBlockEntity(adjacent);
                if (targetProvider != null && targetProvider.canAcceptFrom(direction.getOpposite())) {
                    machines.put(adjacent, new PathInfo(0, 0, Long.MAX_VALUE, Long.MAX_VALUE, Collections.emptyList()));
                }
            }
            if (isConductingCable(world, adjacent) && componentCables.contains(adjacent) && !best.containsKey(adjacent)) {
                CableSpec spec = cableSpec(world, adjacent);
                long firstLoss = scaledCableLoss(spec);
                best.put(adjacent, new PathInfo(1, firstLoss,
                        spec.packetSize(), spec.tier().packetLimit(), Collections.singletonList(adjacent)));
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
                if (!world.isChunkLoaded(adjacent)) continue;
                if (isMachine(world, adjacent) && !adjacent.equals(source)) {
                    EnergyNodeProvider1201 targetProvider = (EnergyNodeProvider1201) world.getBlockEntity(adjacent);
                    if (targetProvider != null && targetProvider.canAcceptFrom(direction.getOpposite())) {
                        PathInfo known = machines.get(adjacent);
                        if (known == null || current.lossMilliEu < known.lossMilliEu
                                || (current.lossMilliEu == known.lossMilliEu
                                && current.packetSize > known.packetSize)) {
                            machines.put(adjacent, current);
                        }
                    }
                }
                if (!isConductingCable(world, adjacent) || !componentCables.contains(adjacent)) continue;
                if (!CableBlock1201.colorsCompatible(world, cable, adjacent)) continue;
                CableSpec spec = cableSpec(world, adjacent);
                long loss = saturatingAdd(current.lossMilliEu, scaledCableLoss(spec));
                PathInfo known = best.get(adjacent);
                long packetSize = Math.min(current.packetSize, spec.packetSize());
                long tierLimit = Math.min(current.tierLimit, spec.tier().packetLimit());
                if (known == null || loss < known.lossMilliEu
                        || (loss == known.lossMilliEu && packetSize > known.packetSize)) {
                    List<BlockPos> nextCables = new ArrayList<BlockPos>(current.cables.size() + 1);
                    nextCables.addAll(current.cables);
                    nextCables.add(adjacent);
                    best.put(adjacent, new PathInfo(current.blocks + 1, loss, packetSize, tierLimit,
                            Collections.unmodifiableList(nextCables)));
                    queue.add(new QueueEntry(adjacent, loss, packetSize));
                }
            }
        }
        return machines;
    }

    private static long scaledCableLoss(CableSpec spec) {
        var cfg = Ic2Config1201.get();
        if (!cfg.enableCableLoss()) return 0L;
        return Math.max(0L, Math.round(spec.lossPerBlockMilliEu() * cfg.cableLossFactor())
                + cfg.cableLossPerBlock() * 1000L);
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
        if (be instanceof SpecialMachineBlockEntity1201 sp
                && (sp.isSafe() || sp.isTrade() || sp.isWirelessTrade())) {
            return false;
        }
        if (!(be instanceof EnergyNodeProvider1201 provider)) return false;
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
