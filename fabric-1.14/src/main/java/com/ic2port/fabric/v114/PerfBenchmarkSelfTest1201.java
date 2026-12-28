package com.ic2port.fabric.v114;

import com.ic2port.core.energy.EnergyNode;
import com.ic2port.fabric.v114.config.Ic2Config1201;
import com.ic2port.fabric.v114.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v114.energy.StorageBlock1201;
import com.ic2port.fabric.v114.energy.StorageBlockEntity1201;
import com.ic2port.fabric.v114.energy.TransformerBlock1201;
import com.ic2port.fabric.v114.energy.TransformerBlockEntity1201;
import com.ic2port.fabric.v114.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v114.fluid.FluidPipeBlockEntity1201;
import com.ic2port.fabric.v114.fluid.TankBlockEntity1201;
import com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201;
import com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v114.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v114.machine.PumpBlockEntity1201;
import com.ic2port.fabric.v114.radiation.RadiationStatusEffect1201;
import com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import com.ic2port.fabric.v114.fluid.compat.FluidVariant;
import com.ic2port.fabric.v114.fluid.compat.SingleFluidStorage;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Automated endgame-base MSPT performance benchmark.
 * Enabled via {@code -Pic2portPerfBench=true :fabric-1.20.1:runServer}.
 *
 * <p>Builds a heavy endgame IC2 base in force-loaded chunks, warms up for 40 ticks,
 * measures 200 steady-state ticks broken down per subsystem, and also measures
 * E-Net graph rebuild latency across 10 invalidations.</p>
 */
public final class PerfBenchmarkSelfTest1201 {
    private static final Logger LOGGER = LogManager.getLogger("ic2port-perf");
    private static final int WARMUP_TICKS = 40;
    private static final int MEASURE_TICKS = 200;
    private static final int REBUILD_ITERS = 10;
    private static final double BUDGET_MS = 50.0;

    private PerfBenchmarkSelfTest1201() { }

    private static final class PlacedBE<T extends BlockEntity> {
    private final BlockPos pos;
    private final T be;
    private PlacedBE(BlockPos pos, T be) {
        this.pos = pos;
        this.be = be;
    }
    public BlockPos pos() { return this.pos; }
    public T be() { return this.be; }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlacedBE)) return false;
        PlacedBE that = (PlacedBE) o;
        return java.util.Objects.equals(this.pos, that.pos) && java.util.Objects.equals(this.be, that.be);
    }
    @Override public int hashCode() { return java.util.Objects.hash(this.pos, this.be); }
    @Override public String toString() { return "PlacedBE[pos=" + this.pos + ", be=" + this.be + "]"; }
}

    public static void run(ServerWorld world, BlockPos origin) {
        Set<ChunkPos> forcedChunks = new HashSet<>();
        int minCx = (origin.getX() - 32) >> 4;
        int maxCx = (origin.getX() + 144) >> 4;
        int minCz = (origin.getZ() - 32) >> 4;
        int maxCz = (origin.getZ() + 112) >> 4;
        for (int cx = minCx; cx <= maxCx; cx++) {
            for (int cz = minCz; cz <= maxCz; cz++) {
                ChunkPos cp = new ChunkPos(cx, cz);
                world.setChunkForced(cx, cz, true);
                forcedChunks.add(cp);
            }
        }

        try {
            runInsideForcedChunks(world, origin);
        } finally {
            WorldEnergyNetworks1201.clearWorld(world);
            for (ChunkPos cp : forcedChunks) {
                world.setChunkForced(cp.x, cp.z, false);
            }
        }
    }

    private static void runInsideForcedChunks(ServerWorld world, BlockPos origin) {
        LOGGER.info("ic2port perf: building endgame base at {}...", origin);
        long setupStart = System.nanoTime();

        // Isolate world energy networks from spawn selftest artifacts if any
        WorldEnergyNetworks1201.clearWorld(world);

        // --- 1. E-Net + 500 cables + 100 active machines + 4 storages + 4 transformers + 10 generators ---
        List<BlockPos> cablePositions = new ArrayList<>();
        List<PlacedBE<StorageBlockEntity1201>> storages = new ArrayList<>();
        List<PlacedBE<TransformerBlockEntity1201>> transformers = new ArrayList<>();
        List<PlacedBE<GeneratorBlockEntity1201>> generators = new ArrayList<>();
        List<PlacedBE<ProcessingMachineBlockEntity1201>> procMachines = new ArrayList<>();
        List<PlacedBE<MultiOutputMachineBlockEntity1201>> multiMachines = new ArrayList<>();
        List<BlockPos> allMachinePositions = new ArrayList<>();
        List<BlockPos> chestPositions = new ArrayList<>();

        buildEnetAndMachines(world, origin, cablePositions, storages, transformers, generators,
                procMachines, multiMachines, allMachinePositions, chestPositions);

        // --- 2. Fluid network: 100 connected fluid pipes (5 chains x 20) ---
        List<PlacedBE<FluidPipeBlockEntity1201>> fluidPipes = new ArrayList<>();
        List<PlacedBE<TankBlockEntity1201>> sourceTanks = new ArrayList<>();
        List<PlacedBE<TankBlockEntity1201>> sinkTanks = new ArrayList<>();
        buildFluidNetwork(world, origin.add(0, 0, 40), fluidPipes, sourceTanks, sinkTanks);

        // --- 3. Pumps (3 regimes: 2 active, 2 dry, 2 unpowered) ---
        BlockPos pumpBase = origin.add(40, 0, 40);
        List<PlacedBE<PumpBlockEntity1201>> pumpsActive = new ArrayList<>();
        List<PlacedBE<PumpBlockEntity1201>> pumpsDry = new ArrayList<>();
        List<PlacedBE<PumpBlockEntity1201>> pumpsUnpowered = new ArrayList<>();
        List<BlockPos> waterPoolRefillCenters = new ArrayList<>();
        buildPumps(world, pumpBase, pumpsActive, pumpsDry, pumpsUnpowered, waterPoolRefillCenters);

        // --- 4. Miners (3 regimes: 2 active std, 2 stalled std, 2 active adv) ---
        BlockPos minerBase = origin.add(0, 0, 68);
        List<PlacedBE<MinerBlockEntity1201>> minersActive = new ArrayList<>();
        List<PlacedBE<MinerBlockEntity1201>> minersStalled = new ArrayList<>();
        List<PlacedBE<MinerBlockEntity1201>> advMinersActive = new ArrayList<>();
        buildMiners(world, minerBase, minersActive, minersStalled, advMinersActive);

        // --- 5. Reactors (1 EU 6-chamber + 1 5x5 fluid) ---
        BlockPos reactorBase = origin.add(50, 0, 68);
        List<PlacedBE<ReactorBlockEntity1201>> reactors = new ArrayList<>();
        buildReactors(world, reactorBase, reactors, storages);

        // --- 6. Logistics (12 blocks: 3 item_buffer, 3 sorting_machine, 3 weighted_item_dist, 3 fluid_dist) ---
        BlockPos logBase = origin.add(80, 0, 40);
        List<PlacedBE<LogisticsBlockEntity1201>> logistics = new ArrayList<>();
        List<PlacedBE<TankBlockEntity1201>> logSourceTanks = new ArrayList<>();
        List<PlacedBE<TankBlockEntity1201>> logSinkTanks = new ArrayList<>();
        buildLogistics(world, logBase, logistics, logSourceTanks, logSinkTanks);

        // Pre-warm network cache
        BlockPos anchorCable = cablePositions.get(0);
        com.ic2port.core.energy.EnergyNetwork mainNet = WorldEnergyNetworks1201.get(world).networkFor(anchorCable);
        int mainNetSize = mainNet != null ? mainNet.size() : 0;
        int nodeLimit = Ic2Config1201.get().networkNodeLimit();

        long setupMs = (System.nanoTime() - setupStart) / 1_000_000L;
        LOGGER.info("ic2port perf: setup done in {} ms (cables={}, machines={}, proc={}, multi={}, pipes={}, "
                        + "pumps={}/{}/{}, miners={}/{}/{}, reactors={}, logistics={}, mainNetNodes={}/{})",
                setupMs, cablePositions.size(), allMachinePositions.size(),
                procMachines.size(), multiMachines.size(), fluidPipes.size(),
                pumpsActive.size(), pumpsDry.size(), pumpsUnpowered.size(),
                minersActive.size(), minersStalled.size(), advMinersActive.size(),
                reactors.size(), logistics.size(), mainNetSize, nodeLimit);

        // Verify machines are powered/fed & warmup
        for (int t = 0; t < WARMUP_TICKS; t++) {
            refillFixtures(world, t, storages, procMachines, multiMachines, sourceTanks, sinkTanks,
                    pumpsActive, pumpsDry, pumpsUnpowered, waterPoolRefillCenters,
                    minersActive, advMinersActive, reactors, logistics, logSourceTanks, logSinkTanks,
                    chestPositions);
            tickAllStoragesAndTransformers(world, storages, transformers);
            tickGenerators(world, generators);
            tickMachines(world, procMachines, multiMachines);
            tickFluidPipes(world, fluidPipes);
            tickPumps(world, pumpsActive);
            tickPumps(world, pumpsDry);
            tickPumps(world, pumpsUnpowered);
            tickMiners(world, minersActive);
            tickMiners(world, minersStalled);
            tickMiners(world, advMinersActive);
            tickReactors(world, reactors);
            tickLogistics(world, logistics);
            WorldEnergyNetworks1201.get(world).tickAll();
            RadiationStatusEffect1201.tickWorldRadiation(world);
        }

        int aliveAfterWarmup = countAlive(world, allMachinePositions);
        if (aliveAfterWarmup != allMachinePositions.size()) {
            throw new IllegalStateException("Machines lost during warmup! alive="
                    + aliveAfterWarmup + "/" + allMachinePositions.size());
        }

        // Track energy transferred & fluid moved during measured window
        long[] enetAccepted = {0L};
        double[] fluidMovedBuckets = {0.0};

        // Measure heap before
        long heapBeforeMb = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024L * 1024L);

        // Timing arrays (nanoseconds)
        long[] tStoragesXform = new long[MEASURE_TICKS];
        long[] tGenerators = new long[MEASURE_TICKS];
        long[] tMachinesProc = new long[MEASURE_TICKS];
        long[] tMachinesMulti = new long[MEASURE_TICKS];
        long[] tFluidPipes = new long[MEASURE_TICKS];
        long[] tPumpsActive = new long[MEASURE_TICKS];
        long[] tPumpsDry = new long[MEASURE_TICKS];
        long[] tPumpsUnpowered = new long[MEASURE_TICKS];
        long[] tMinersActive = new long[MEASURE_TICKS];
        long[] tMinersStalled = new long[MEASURE_TICKS];
        long[] tAdvMinersActive = new long[MEASURE_TICKS];
        long[] tReactors = new long[MEASURE_TICKS];
        long[] tLogistics = new long[MEASURE_TICKS];
        long[] tEnetTick = new long[MEASURE_TICKS];
        long[] tRadiation = new long[MEASURE_TICKS];
        long[] tTotal = new long[MEASURE_TICKS];

        // Count machine energy deltas to verify EU truly flows
        long prevMachineEnergySum = sumEnergy(procMachines, multiMachines);
        long totalEuDrawnByMachines = 0L;

        for (int t = 0; t < MEASURE_TICKS; t++) {
            refillFixtures(world, WARMUP_TICKS + t, storages, procMachines, multiMachines, sourceTanks, sinkTanks,
                    pumpsActive, pumpsDry, pumpsUnpowered, waterPoolRefillCenters,
                    minersActive, advMinersActive, reactors, logistics, logSourceTanks, logSinkTanks,
                    chestPositions);

            // Track fluid sink amounts before pipe tick
            long sinkBefore = 0L;
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.fluid.TankBlockEntity1201> st : sinkTanks) sinkBefore += st.be().tank.getAmount();

            long s0, s1;

            s0 = System.nanoTime();
            tickAllStoragesAndTransformers(world, storages, transformers);
            s1 = System.nanoTime();
            tStoragesXform[t] = s1 - s0;

            s0 = System.nanoTime();
            tickGenerators(world, generators);
            s1 = System.nanoTime();
            tGenerators[t] = s1 - s0;

            s0 = System.nanoTime();
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201> p : procMachines) {
                ProcessingMachineBlockEntity1201.tick(world, p.pos(), world.getBlockState(p.pos()), p.be());
            }
            s1 = System.nanoTime();
            tMachinesProc[t] = s1 - s0;

            s0 = System.nanoTime();
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201> m : multiMachines) {
                MultiOutputMachineBlockEntity1201.tick(world, m.pos(), world.getBlockState(m.pos()), m.be());
            }
            s1 = System.nanoTime();
            tMachinesMulti[t] = s1 - s0;

            s0 = System.nanoTime();
            tickFluidPipes(world, fluidPipes);
            s1 = System.nanoTime();
            tFluidPipes[t] = s1 - s0;

            long sinkAfter = 0L;
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.fluid.TankBlockEntity1201> st : sinkTanks) sinkAfter += st.be().tank.getAmount();
            if (sinkAfter > sinkBefore) {
                fluidMovedBuckets[0] += (double) (sinkAfter - sinkBefore) / FluidConstants.BUCKET;
            }

            s0 = System.nanoTime();
            tickPumps(world, pumpsActive);
            s1 = System.nanoTime();
            tPumpsActive[t] = s1 - s0;

            s0 = System.nanoTime();
            tickPumps(world, pumpsDry);
            s1 = System.nanoTime();
            tPumpsDry[t] = s1 - s0;

            s0 = System.nanoTime();
            tickPumps(world, pumpsUnpowered);
            s1 = System.nanoTime();
            tPumpsUnpowered[t] = s1 - s0;

            s0 = System.nanoTime();
            tickMiners(world, minersActive);
            s1 = System.nanoTime();
            tMinersActive[t] = s1 - s0;

            s0 = System.nanoTime();
            tickMiners(world, minersStalled);
            s1 = System.nanoTime();
            tMinersStalled[t] = s1 - s0;

            s0 = System.nanoTime();
            tickMiners(world, advMinersActive);
            s1 = System.nanoTime();
            tAdvMinersActive[t] = s1 - s0;

            s0 = System.nanoTime();
            tickReactors(world, reactors);
            s1 = System.nanoTime();
            tReactors[t] = s1 - s0;

            s0 = System.nanoTime();
            tickLogistics(world, logistics);
            s1 = System.nanoTime();
            tLogistics[t] = s1 - s0;

            long beforeEnetEnergy = sumEnergy(procMachines, multiMachines);
            s0 = System.nanoTime();
            WorldEnergyNetworks1201.get(world).tickAll();
            s1 = System.nanoTime();
            tEnetTick[t] = s1 - s0;
            long afterEnetEnergy = sumEnergy(procMachines, multiMachines);
            if (afterEnetEnergy > beforeEnetEnergy) {
                enetAccepted[0] += (afterEnetEnergy - beforeEnetEnergy);
            }

            s0 = System.nanoTime();
            RadiationStatusEffect1201.tickWorldRadiation(world);
            s1 = System.nanoTime();
            tRadiation[t] = s1 - s0;

            tTotal[t] = tStoragesXform[t] + tGenerators[t] + tMachinesProc[t] + tMachinesMulti[t]
                    + tFluidPipes[t] + tPumpsActive[t] + tPumpsDry[t] + tPumpsUnpowered[t]
                    + tMinersActive[t] + tMinersStalled[t] + tAdvMinersActive[t]
                    + tReactors[t] + tLogistics[t] + tEnetTick[t] + tRadiation[t];

            long curSum = afterEnetEnergy;
            if (prevMachineEnergySum > beforeEnetEnergy) {
                totalEuDrawnByMachines += (prevMachineEnergySum - beforeEnetEnergy);
            }
            prevMachineEnergySum = curSum;
        }

        // Measure heap after steady state
        long heapAfterMb = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / (1024L * 1024L);

        // Sanity checks
        int aliveAfterMeasure = countAlive(world, allMachinePositions);
        if (aliveAfterMeasure != allMachinePositions.size()) {
            throw new IllegalStateException("Machines exploded/lost during benchmark! alive="
                    + aliveAfterMeasure + "/" + allMachinePositions.size());
        }
        if (enetAccepted[0] <= 0L) {
            throw new IllegalStateException("E-Net transferred 0 EU to machines during 200 measured ticks!");
        }

        // --- 7. Separate E-Net Rebuild Spike benchmark (10 iterations) ---
        long[] tRebuild = new long[REBUILD_ITERS];
        for (int i = 0; i < REBUILD_ITERS; i++) {
            long s0 = System.nanoTime();
            WorldEnergyNetworks1201.get(world).invalidate(anchorCable);
            com.ic2port.core.energy.EnergyNetwork rebuilt = WorldEnergyNetworks1201.get(world).networkFor(anchorCable);
            long s1 = System.nanoTime();
            tRebuild[i] = s1 - s0;
            if (rebuilt == null || rebuilt.size() == 0) {
                throw new IllegalStateException("E-Net rebuild returned empty network on iteration " + i);
            }
        }

        // Format report
        StringBuilder sb = new StringBuilder();
        sb.append("=== IC2 Port Endgame Base Performance Benchmark ===\n");
        sb.append(String.format(Locale.ROOT,
                "Warmup: %d ticks | Measured: %d ticks | Rebuild iters: %d | Budget: %.1f ms/tick (20 TPS)\n",
                WARMUP_TICKS, MEASURE_TICKS, REBUILD_ITERS, BUDGET_MS));
        sb.append(String.format(Locale.ROOT,
                "Base: cables=%d, machines=%d (%d proc + %d multi), storages=%d, transformers=%d, generators=%d, "
                        + "fluid_pipes=%d, pumps=%d (%dA/%dD/%dU), miners=%d (%dA/%dS/%dAdv), reactors=%d, logistics=%d\n",
                cablePositions.size(), allMachinePositions.size(), procMachines.size(), multiMachines.size(),
                storages.size(), transformers.size(), generators.size(),
                fluidPipes.size(), pumpsActive.size() + pumpsDry.size() + pumpsUnpowered.size(),
                pumpsActive.size(), pumpsDry.size(), pumpsUnpowered.size(),
                minersActive.size() + minersStalled.size() + advMinersActive.size(),
                minersActive.size(), minersStalled.size(), advMinersActive.size(),
                reactors.size(), logistics.size()));
        sb.append(String.format(Locale.ROOT,
                "Main E-Net nodes: %d (limit=%d) | EU delivered to machines (200t): %,d EU | EU consumed by machines: %,d EU\n",
                mainNetSize, nodeLimit, enetAccepted[0], totalEuDrawnByMachines));
        sb.append(String.format(Locale.ROOT,
                "Machines alive: %d/%d | Fluid pushed to sink tanks (200t): %.2f B | Heap used: %d MB -> %d MB\n",
                aliveAfterMeasure, allMachinePositions.size(), fluidMovedBuckets[0], heapBeforeMb, heapAfterMb));
        sb.append("\n");
        sb.append(String.format(Locale.ROOT, "%-26s %10s %10s %10s %10s %9s\n",
                "Subsystem", "Avg (ms)", "p50 (ms)", "p95 (ms)", "Max (ms)", "% of 50ms"));
        sb.append("--------------------------------------------------------------------------------\n");
        appendRow(sb, "TOTAL_ENDGAME_TICK", tTotal);
        sb.append("--------------------------------------------------------------------------------\n");
        appendRow(sb, "enet_tick_steady", tEnetTick);
        appendRow(sb, "machines_proc_80", tMachinesProc);
        appendRow(sb, "machines_multi_20", tMachinesMulti);
        appendRow(sb, "fluid_pipes_100", tFluidPipes);
        appendRow(sb, "pumps_active_2", tPumpsActive);
        appendRow(sb, "pumps_dry_2", tPumpsDry);
        appendRow(sb, "pumps_unpowered_2", tPumpsUnpowered);
        appendRow(sb, "miners_active_2", tMinersActive);
        appendRow(sb, "miners_stalled_2", tMinersStalled);
        appendRow(sb, "adv_miners_active_2", tAdvMinersActive);
        appendRow(sb, "reactors_2", tReactors);
        appendRow(sb, "logistics_12", tLogistics);
        appendRow(sb, "storages_xform_9", tStoragesXform);
        appendRow(sb, "generators_10", tGenerators);
        appendRow(sb, "radiation_world_tick", tRadiation);
        sb.append("--------------------------------------------------------------------------------\n");
        appendRow(sb, "enet_rebuild_spike (x10)", tRebuild);

        String report = sb.toString();
        LOGGER.info("\n{}", report);
        writeReportFile(report);
    }

    private static void appendRow(StringBuilder sb, String name, long[] samplesNs) {
        long[] sorted = Arrays.copyOf(samplesNs, samplesNs.length);
        Arrays.sort(sorted);
        double sumMs = 0.0;
        for (long v : sorted) sumMs += v / 1_000_000.0;
        double avg = sumMs / sorted.length;
        double p50 = percentileMs(sorted, 0.50);
        double p95 = percentileMs(sorted, 0.95);
        double max = sorted[sorted.length - 1] / 1_000_000.0;
        double pct = (avg / BUDGET_MS) * 100.0;
        sb.append(String.format(Locale.ROOT, "%-26s %10.3f %10.3f %10.3f %10.3f %8.2f%%\n",
                name, avg, p50, p95, max, pct));
    }

    private static double percentileMs(long[] sortedNs, double p) {
        int idx = (int) Math.min(sortedNs.length - 1, Math.max(0, Math.ceil(p * sortedNs.length) - 1));
        return sortedNs[idx] / 1_000_000.0;
    }

    private static void writeReportFile(String report) {
        String resultProp = System.getProperty("ic2port.selftest.result");
        Path outPath;
        if (resultProp != null && !com.ic2port.fabric.v114.util.Col116.isBlank(resultProp)) {
            Path parent = java.nio.file.Paths.get(resultProp).getParent();
            outPath = (parent != null ? parent : java.nio.file.Paths.get(".")).resolve("perf-report.txt");
        } else {
            outPath = java.nio.file.Paths.get("perf-report.txt");
        }
        try {
            if (outPath.getParent() != null) Files.createDirectories(outPath.getParent());
            com.ic2port.fabric.v114.util.Col116.writeString(outPath, report, StandardCharsets.UTF_8);
            LOGGER.info("ic2port perf: wrote report to {}", outPath.toAbsolutePath());
        } catch (IOException ex) {
            LOGGER.warn("ic2port perf: failed to write report to {}: {}", outPath, ex.getMessage());
        }
    }

    // -------------------------------------------------------------------------
    // Builders
    // -------------------------------------------------------------------------

    private static void buildEnetAndMachines(ServerWorld world, BlockPos origin,
            List<BlockPos> cables,
            List<PlacedBE<StorageBlockEntity1201>> storages,
            List<PlacedBE<TransformerBlockEntity1201>> transformers,
            List<PlacedBE<GeneratorBlockEntity1201>> generators,
            List<PlacedBE<ProcessingMachineBlockEntity1201>> procMachines,
            List<PlacedBE<MultiOutputMachineBlockEntity1201>> multiMachines,
            List<BlockPos> allMachinePositions,
            List<BlockPos> chestPositions) {

        // Clear a flat stone platform so nothing interferes
        for (int dx = -4; dx <= 64; dx++) {
            for (int dz = -4; dz <= 32; dz++) {
                world.setBlockState(origin.add(dx, -1, dz), Blocks.STONE.getDefaultState(), 2);
                for (int dy = 0; dy <= 4; dy++) {
                    world.setBlockState(origin.add(dx, dy, dz), Blocks.AIR.getDefaultState(), 2);
                }
            }
        }

        Block glassFiber = block("glass_fiber_cable");
        Block copperCable = block("copper_cable");

        // Build 500 cables:
        //   Main bus: 20 rows x 20 cols? Better: 100-long main spine (z=0) + 10 branches of 40 = 500?
        //   Simpler exact 500:
        //     - Spine: x = 0..59, y = 0, z = 0  -> 60 glass_fiber_cable
        //     - 10 north-south feeder rows at x = 2, 8, 14, 20, 26, 32, 38, 44, 50, 56 (Wait: 10 machines per row)
        //       Let's place:
        //       Spine along z = 0, x = 0..49 (50 glass_fiber_cable)
        //       10 branches along z = 1..20 at x = 2,7,12,17,22,27,32,37,42,47 -> 200 cables (first 2 on branch 9 are copper_cable -> 20 uninsulated)
        //       Plus a snaking cable rack at y = 2: 5 strips of 50 cables (250 glass_fiber_cable) connected to x=0, z=0 spine!
        //       Total = 50 + 200 + 250 = 500 cables exactly!
        for (int x = 0; x < 50; x++) {
            BlockPos p = origin.add(x, 0, 0);
            place(world, p, glassFiber.getDefaultState());
            cables.add(p);
        }
        // 10 branches of 20 cables = 200 cables (branch 0..8 insulated glass_fiber, branch 9 copper_cable)
        for (int b = 0; b < 10; b++) {
            int bx = 2 + b * 5;
            Block cb = (b == 9) ? copperCable : glassFiber;
            for (int z = 1; z <= 20; z++) {
                BlockPos p = origin.add(bx, 0, z);
                place(world, p, cb.getDefaultState());
                cables.add(p);
            }
        }
        // Upper rack at y = 2 connected at x=0, y=1, z=0 (1 riser + 249 = 250 cables -> total 500)
        BlockPos riser = origin.add(0, 1, 0);
        place(world, riser, glassFiber.getDefaultState());
        cables.add(riser);
        int rackAdded = 1;
        for (int row = 0; row < 5 && rackAdded < 250; row++) {
            int z = row * 2;
            if (row > 0) {
                // Connect row-1 to row at alternating ends
                int connX = (row % 2 == 1) ? 48 : 0;
                BlockPos bridge = origin.add(connX, 2, z - 1);
                place(world, bridge, glassFiber.getDefaultState());
                cables.add(bridge);
                rackAdded++;
            }
            for (int x = 0; x < 49 && rackAdded < 250; x++) {
                BlockPos p = origin.add(x, 2, z);
                place(world, p, glassFiber.getDefaultState());
                cables.add(p);
                rackAdded++;
            }
        }

        // Power cascade: mfsu (EV) -> hv_transformer (HV) -> mv_transformer (MV) -> lv_transformer (LV) -> spine (0,0,0)
        // Put lv_transformer at (-1,0,0) facing WEST (high face WEST, low face EAST -> spine)
        placeStorage(world, origin.add(-4, 0, 0), "mfsu", Direction.EAST, storages);
        placeTransformer(world, origin.add(-3, 0, 0), "hv_transformer", Direction.WEST, transformers);
        placeTransformer(world, origin.add(-2, 0, 0), "mv_transformer", Direction.WEST, transformers);
        placeTransformer(world, origin.add(-1, 0, 0), "lv_transformer", Direction.WEST, transformers);

        // Additional storages feeding LV spine from z=-1 at safe LV packet limit (32 EU/t):
        //   3 batboxes facing SOUTH -> spine at x=10, 25, 40
        placeStorage(world, origin.add(10, 0, -1), "batbox", Direction.SOUTH, storages);
        placeStorage(world, origin.add(25, 0, -1), "batbox", Direction.SOUTH, storages);
        placeStorage(world, origin.add(40, 0, -1), "batbox", Direction.SOUTH, storages);

        // 10 generators (6 solar_panel + 4 generator) connected to spine z=-1 at safe LV output
        for (int i = 0; i < 6; i++) {
            BlockPos gp = origin.add(4 + i * 3, 0, -1);
            place(world, gp, block("solar_generator").getDefaultState());
            if (world.getBlockEntity(gp) instanceof GeneratorBlockEntity1201) { GeneratorBlockEntity1201 g = (GeneratorBlockEntity1201) (world.getBlockEntity(gp)); 
                generators.add(new PlacedBE<>(gp, g));
            }
        }
        for (int i = 0; i < 4; i++) {
            BlockPos gp = origin.add(28 + i * 3, 0, -1);
            place(world, gp, block("generator").getDefaultState());
            if (world.getBlockEntity(gp) instanceof GeneratorBlockEntity1201) { GeneratorBlockEntity1201 g = (GeneratorBlockEntity1201) (world.getBlockEntity(gp)); 
                g.setInvStack(0, new ItemStack(Items.COAL_BLOCK, 64));
                generators.add(new PlacedBE<>(gp, g));
            }
        }

        // 100 active machines along the 10 branches (10 machines per branch, z = 2,4,6,8,10,12,14,16,18,20, offset east by 1)
        String[] procIds = {"macerator", "electric_furnace", "compressor", "extractor"};
        Item overclocker = item("overclocker_upgrade");
        Item ejector = item("ejector_upgrade");
        Item pulling = item("pulling_upgrade");
        Item stickyResin = item("sticky_resin");
        Item crushedIron = item("crushed_iron");

        int machineIdx = 0;
        for (int b = 0; b < 10; b++) {
            int mx = 2 + b * 5 + 1;
            for (int r = 0; r < 10; r++) {
                int mz = 2 + r * 2;
                BlockPos mp = origin.add(mx, 0, mz);
                if (machineIdx < 80) {
                    String id = procIds[machineIdx % procIds.length];
                    place(world, mp, block(id).getDefaultState());
                    BlockEntity be = world.getBlockEntity(mp);
                    if (be instanceof ProcessingMachineBlockEntity1201) { ProcessingMachineBlockEntity1201 pm = (ProcessingMachineBlockEntity1201) (be); 
                        pm.setInvStack(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START, new ItemStack(overclocker, 2));
                        pm.setInvStack(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START + 1, new ItemStack(ejector, 1));
                        pm.setInvStack(ProcessingMachineBlockEntity1201.UPGRADE_SLOT_START + 2, new ItemStack(pulling, 1));
                        refillProcessingInput(pm, id, stickyResin);
                        // Pre-seed small energy so machines immediately work on tick 0
                        pm.machine().restoreEnergy(pm.machine().energyCapacity());
                        procMachines.add(new PlacedBE<>(mp, pm));
                        allMachinePositions.add(mp);
                    }
                    // Put a chest next to 20 of them so pull/push upgrades actually execute real inventory transfers
                    if (machineIdx < 20) {
                        BlockPos cp = mp.east();
                        place(world, cp, Blocks.CHEST.getDefaultState());
                        if (world.getBlockEntity(cp) instanceof ChestBlockEntity) { ChestBlockEntity chest = (ChestBlockEntity) (world.getBlockEntity(cp)); 
                            chest.setInvStack(0, new ItemStack(Items.COAL, 64));
                        }
                        chestPositions.add(cp);
                    }
                } else {
                    String id = (machineIdx % 2 == 0) ? "ore_washer" : "thermal_centrifuge";
                    place(world, mp, block(id).getDefaultState());
                    BlockEntity be = world.getBlockEntity(mp);
                    if (be instanceof MultiOutputMachineBlockEntity1201) { MultiOutputMachineBlockEntity1201 mm = (MultiOutputMachineBlockEntity1201) (be); 
                        mm.setInvStack(MultiOutputMachineBlockEntity1201.UPGRADE_SLOT_START, new ItemStack(overclocker, 2));
                        mm.setInvStack(MultiOutputMachineBlockEntity1201.UPGRADE_SLOT_START + 1, new ItemStack(ejector, 1));
                        mm.setInvStack(MultiOutputMachineBlockEntity1201.INPUT_SLOT, new ItemStack(crushedIron, 64));
                        if ("ore_washer".equals(id)) {
                            fillStorage(mm.waterTank(), Fluids.WATER, FluidConstants.BUCKET * 8);
                        }
                        mm.machine().restoreEnergy(mm.machine().energyCapacity());
                        multiMachines.add(new PlacedBE<>(mp, mm));
                        allMachinePositions.add(mp);
                    }
                }
                machineIdx++;
            }
        }
    }

    private static void buildFluidNetwork(ServerWorld world, BlockPos base,
            List<PlacedBE<FluidPipeBlockEntity1201>> pipes,
            List<PlacedBE<TankBlockEntity1201>> sourceTanks,
            List<PlacedBE<TankBlockEntity1201>> sinkTanks) {
        Block pipeBlock = block("fluid_pipe");
        Block tankBlock = block("iridium_tank");
        for (int chain = 0; chain < 5; chain++) {
            int cz = chain * 3;
            BlockPos srcPos = base.add(0, 0, cz);
            place(world, srcPos, tankBlock.getDefaultState());
            if (world.getBlockEntity(srcPos) instanceof TankBlockEntity1201) { TankBlockEntity1201 src = (TankBlockEntity1201) (world.getBlockEntity(srcPos)); 
                fillStorage(src.tank, Fluids.WATER, src.tank.getCapacity());
                sourceTanks.add(new PlacedBE<>(srcPos, src));
            }
            for (int i = 1; i <= 20; i++) {
                BlockPos pp = base.add(i, 0, cz);
                place(world, pp, pipeBlock.getDefaultState());
                if (world.getBlockEntity(pp) instanceof FluidPipeBlockEntity1201) { FluidPipeBlockEntity1201 pipe = (FluidPipeBlockEntity1201) (world.getBlockEntity(pp)); 
                    if (i == 1 && chain < 2) {
                        pipe.installPumpCover(Direction.WEST, "cover_pump_lv");
                    }
                    pipes.add(new PlacedBE<>(pp, pipe));
                }
            }
            BlockPos dstPos = base.add(21, 0, cz);
            place(world, dstPos, tankBlock.getDefaultState());
            if (world.getBlockEntity(dstPos) instanceof TankBlockEntity1201) { TankBlockEntity1201 dst = (TankBlockEntity1201) (world.getBlockEntity(dstPos)); 
                sinkTanks.add(new PlacedBE<>(dstPos, dst));
            }
        }
    }

    private static void buildPumps(ServerWorld world, BlockPos base,
            List<PlacedBE<PumpBlockEntity1201>> active,
            List<PlacedBE<PumpBlockEntity1201>> dry,
            List<PlacedBE<PumpBlockEntity1201>> unpowered,
            List<BlockPos> poolCenters) {
        Block pumpBlock = block("pump");

        // 2 active pumps over 5x5x2 water pools
        for (int i = 0; i < 2; i++) {
            BlockPos poolCenter = base.add(i * 10, -2, 0);
            fillWaterPool(world, poolCenter);
            poolCenters.add(poolCenter);
            BlockPos pp = base.add(i * 10, 0, 0);
            world.setBlockState(pp.down(), Blocks.AIR.getDefaultState(), 2);
            place(world, pp, pumpBlock.getDefaultState());
            if (world.getBlockEntity(pp) instanceof PumpBlockEntity1201) { PumpBlockEntity1201 pump = (PumpBlockEntity1201) (world.getBlockEntity(pp)); 
                pump.energyNode().restore(pump.energyNode().capacity());
                active.add(new PlacedBE<>(pp, pump));
            }
        }

        // 2 dry pumps over solid stone
        for (int i = 0; i < 2; i++) {
            BlockPos pp = base.add(i * 10, 0, 10);
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    for (int dy = -1; dy >= -5; dy--) {
                        world.setBlockState(pp.add(dx, dy, dz), Blocks.STONE.getDefaultState(), 2);
                    }
                }
            }
            place(world, pp, pumpBlock.getDefaultState());
            if (world.getBlockEntity(pp) instanceof PumpBlockEntity1201) { PumpBlockEntity1201 pump = (PumpBlockEntity1201) (world.getBlockEntity(pp)); 
                pump.energyNode().restore(pump.energyNode().capacity());
                dry.add(new PlacedBE<>(pp, pump));
            }
        }

        // 2 unpowered pumps over 5x5x2 water pools (0 EU)
        for (int i = 0; i < 2; i++) {
            BlockPos poolCenter = base.add(i * 10, -2, 20);
            fillWaterPool(world, poolCenter);
            BlockPos pp = base.add(i * 10, 0, 20);
            world.setBlockState(pp.down(), Blocks.AIR.getDefaultState(), 2);
            place(world, pp, pumpBlock.getDefaultState());
            if (world.getBlockEntity(pp) instanceof PumpBlockEntity1201) { PumpBlockEntity1201 pump = (PumpBlockEntity1201) (world.getBlockEntity(pp)); 
                pump.energyNode().restore(0L);
                unpowered.add(new PlacedBE<>(pp, pump));
            }
        }
    }

    private static void fillWaterPool(ServerWorld world, BlockPos center) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                world.setBlockState(center.add(dx, 0, dz), Blocks.WATER.getDefaultState(), 2);
                world.setBlockState(center.add(dx, -1, dz), Blocks.WATER.getDefaultState(), 2);
                world.setBlockState(center.add(dx, -2, dz), Blocks.STONE.getDefaultState(), 2);
            }
        }
    }

    private static void buildMiners(ServerWorld world, BlockPos base,
            List<PlacedBE<MinerBlockEntity1201>> active,
            List<PlacedBE<MinerBlockEntity1201>> stalled,
            List<PlacedBE<MinerBlockEntity1201>> advActive) {
        Block minerBlock = block("miner");
        Block advMinerBlock = block("advanced_miner");
        Item diamondDrill = item("diamond_drill");
        Item odScanner = item("od_scanner");
        Item miningPipe = block("mining_pipe").asItem();

        // 2 active standard miners with drill + scanner + pipes over stone + iron_ore
        for (int i = 0; i < 2; i++) {
            BlockPos mp = base.add(i * 14, 0, 0);
            for (int dy = -1; dy >= -10; dy--) {
                for (int dx = -4; dx <= 4; dx++) {
                    for (int dz = -4; dz <= 4; dz++) {
                        Block b = ((dx + dz + dy) % 7 == 0) ? Blocks.IRON_ORE : Blocks.STONE;
                        world.setBlockState(mp.add(dx, dy, dz), b.getDefaultState(), 2);
                    }
                }
            }
            place(world, mp, minerBlock.getDefaultState());
            if (world.getBlockEntity(mp) instanceof MinerBlockEntity1201) { MinerBlockEntity1201 m = (MinerBlockEntity1201) (world.getBlockEntity(mp)); 
                m.setInvStack(MinerBlockEntity1201.DRILL_SLOT, new ItemStack(diamondDrill));
                m.setInvStack(MinerBlockEntity1201.SCANNER_SLOT, new ItemStack(odScanner));
                m.setInvStack(MinerBlockEntity1201.PIPE_SLOT, new ItemStack(miningPipe, 64));
                m.energyNode().restore(m.energyNode().capacity());
                active.add(new PlacedBE<>(mp, m));
            }
        }

        // 2 stalled standard miners (0 mining pipes, stone below)
        for (int i = 0; i < 2; i++) {
            BlockPos mp = base.add(i * 14, 0, 14);
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    world.setBlockState(mp.add(dx, -1, dz), Blocks.STONE.getDefaultState(), 2);
                }
            }
            place(world, mp, minerBlock.getDefaultState());
            if (world.getBlockEntity(mp) instanceof MinerBlockEntity1201) { MinerBlockEntity1201 m = (MinerBlockEntity1201) (world.getBlockEntity(mp)); 
                m.setInvStack(MinerBlockEntity1201.DRILL_SLOT, new ItemStack(diamondDrill));
                m.setInvStack(MinerBlockEntity1201.SCANNER_SLOT, new ItemStack(odScanner));
                m.energyNode().restore(m.energyNode().capacity());
                stalled.add(new PlacedBE<>(mp, m));
            }
        }

        // 2 active advanced miners
        for (int i = 0; i < 2; i++) {
            BlockPos mp = base.add(28 + i * 10, 0, 0);
            for (int dy = -1; dy >= -6; dy--) {
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        Block b = ((dx + dz + dy) % 5 == 0) ? Blocks.IRON_ORE : Blocks.STONE;
                        world.setBlockState(mp.add(dx, dy, dz), b.getDefaultState(), 2);
                    }
                }
            }
            place(world, mp, advMinerBlock.getDefaultState());
            if (world.getBlockEntity(mp) instanceof MinerBlockEntity1201) { MinerBlockEntity1201 m = (MinerBlockEntity1201) (world.getBlockEntity(mp)); 
                m.setInvStack(MinerBlockEntity1201.SCANNER_SLOT, new ItemStack(odScanner));
                m.energyNode().restore(m.energyNode().capacity());
                advActive.add(new PlacedBE<>(mp, m));
            }
        }
    }

    private static void buildReactors(ServerWorld world, BlockPos base,
            List<PlacedBE<ReactorBlockEntity1201>> reactors,
            List<PlacedBE<StorageBlockEntity1201>> storages) {
        Block reactorBlock = block("nuclear_reactor");
        Block chamberBlock = block("reactor_chamber");
        Block vesselBlock = block("reactor_vessel");
        Block fluidPortBlock = block("reactor_fluid_port");
        Block redstonePortBlock = block("reactor_redstone_port");
        Item fuelRod = item("uranium_fuel_rod");
        Item overclockedVent = item("overclocked_heat_vent");
        Item componentVent = item("component_heat_vent");

        // 1. Full 6-chamber EU nuclear reactor on isolated EV->mfsu link
        BlockPos euPos = base;
        place(world, euPos, reactorBlock.getDefaultState());
        for (Direction d : Direction.values()) {
            place(world, euPos.offset(d), chamberBlock.getDefaultState());
        }
        place(world, euPos.up(2), Blocks.REDSTONE_BLOCK.getDefaultState());
        // Place ev_transformer + mfsu separated to absorb EU safely without touching LV machine grid
        BlockPos xPos = euPos.east(2);
        placeTransformer(world, xPos, "ev_transformer", Direction.WEST, new ArrayList<>());
        placeStorage(world, xPos.east(), "mfsu", Direction.EAST, storages);
        if (world.getBlockEntity(euPos) instanceof ReactorBlockEntity1201) { ReactorBlockEntity1201 rx = (ReactorBlockEntity1201) (world.getBlockEntity(euPos)); 
            seedSafeReactorLayout(rx, fuelRod, overclockedVent, componentVent);
            reactors.add(new PlacedBE<>(euPos, rx));
        }

        // 2. Full 5x5 Fluid Reactor
        BlockPos frPos = base.add(12, 2, 0);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int maxAbs = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));
                    BlockPos p = frPos.add(dx, dy, dz);
                    if (maxAbs == 2) {
                        if (dx == 2 && dy == 0 && dz == 0) {
                            place(world, p, fluidPortBlock.getDefaultState());
                        } else if (dx == -2 && dy == 0 && dz == 0) {
                            place(world, p, redstonePortBlock.getDefaultState());
                        } else {
                            place(world, p, vesselBlock.getDefaultState());
                        }
                    } else if (maxAbs == 1 && (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) > 1)) {
                        world.setBlockState(p, Blocks.AIR.getDefaultState(), 2);
                    }
                }
            }
        }
        place(world, frPos, reactorBlock.getDefaultState());
        for (Direction d : Direction.values()) {
            place(world, frPos.offset(d), chamberBlock.getDefaultState());
        }
        place(world, frPos.add(-3, 0, 0), Blocks.REDSTONE_BLOCK.getDefaultState());
        if (world.getBlockEntity(frPos) instanceof ReactorBlockEntity1201) { ReactorBlockEntity1201 fr = (ReactorBlockEntity1201) (world.getBlockEntity(frPos)); 
            seedSafeReactorLayout(fr, fuelRod, overclockedVent, componentVent);
            fillStorage(fr.coolantTank(), Fluids.WATER, FluidConstants.BUCKET * 10);
            reactors.add(new PlacedBE<>(frPos, fr));
        }
    }

    private static void seedSafeReactorLayout(ReactorBlockEntity1201 rx,
            Item fuelRod, Item overclockedVent, Item componentVent) {
        // Zero-heat safe checkerboard: 4 single uranium rods (4 heat/t each) surrounded by overclocked vents (20 cooling/t)
        rx.setInvStack(0, new ItemStack(fuelRod));
        rx.setInvStack(1, new ItemStack(overclockedVent));
        rx.setInvStack(9, new ItemStack(overclockedVent));
        rx.setInvStack(10, new ItemStack(componentVent));

        rx.setInvStack(4, new ItemStack(fuelRod));
        rx.setInvStack(3, new ItemStack(overclockedVent));
        rx.setInvStack(5, new ItemStack(overclockedVent));
        rx.setInvStack(13, new ItemStack(componentVent));

        rx.setInvStack(8, new ItemStack(fuelRod));
        rx.setInvStack(7, new ItemStack(overclockedVent));
        rx.setInvStack(17, new ItemStack(overclockedVent));

        rx.setInvStack(22, new ItemStack(fuelRod));
        rx.setInvStack(21, new ItemStack(overclockedVent));
        rx.setInvStack(23, new ItemStack(overclockedVent));
        rx.setInvStack(12, new ItemStack(componentVent));
    }

    private static void buildLogistics(ServerWorld world, BlockPos base,
            List<PlacedBE<LogisticsBlockEntity1201>> logistics,
            List<PlacedBE<TankBlockEntity1201>> logSrcTanks,
            List<PlacedBE<TankBlockEntity1201>> logDstTanks) {
        Block tankBlock = block("iridium_tank");
        String[] types = {"item_buffer", "sorting_machine", "weighted_item_distributor", "fluid_distributor"};
        for (int t = 0; t < types.length; t++) {
            String type = types[t];
            Block blk = block(type);
            for (int i = 0; i < 3; i++) {
                BlockPos lp = base.add(i * 4, 0, t * 4);
                place(world, lp, blk.getDefaultState());
                if ("fluid_distributor".equals(type)) {
                    BlockPos srcPos = lp.west();
                    BlockPos dstPos = lp.east();
                    place(world, srcPos, tankBlock.getDefaultState());
                    place(world, dstPos, tankBlock.getDefaultState());
                    if (world.getBlockEntity(srcPos) instanceof TankBlockEntity1201) { TankBlockEntity1201 st = (TankBlockEntity1201) (world.getBlockEntity(srcPos)); 
                        fillStorage(st.tank, Fluids.WATER, st.tank.getCapacity());
                        logSrcTanks.add(new PlacedBE<>(srcPos, st));
                    }
                    if (world.getBlockEntity(dstPos) instanceof TankBlockEntity1201) { TankBlockEntity1201 dt = (TankBlockEntity1201) (world.getBlockEntity(dstPos)); 
                        logDstTanks.add(new PlacedBE<>(dstPos, dt));
                    }
                } else {
                    place(world, lp.north(), Blocks.CHEST.getDefaultState());
                    place(world, lp.east(), Blocks.CHEST.getDefaultState());
                }
                if (world.getBlockEntity(lp) instanceof LogisticsBlockEntity1201) { LogisticsBlockEntity1201 be = (LogisticsBlockEntity1201) (world.getBlockEntity(lp)); 
                    be.energyNode().restore(be.energyNode().capacity());
                    if (!"fluid_distributor".equals(type)) {
                        be.setInvStack(0, new ItemStack(Items.COBBLESTONE, 64));
                        be.setInvStack(1, new ItemStack(Items.IRON_INGOT, 64));
                    } else {
                        fillStorage(be.tank(), Fluids.WATER, FluidConstants.BUCKET * 4);
                    }
                    logistics.add(new PlacedBE<>(lp, be));
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Per-tick helpers
    // -------------------------------------------------------------------------

    private static void refillFixtures(ServerWorld world, int tick,
            List<PlacedBE<StorageBlockEntity1201>> storages,
            List<PlacedBE<ProcessingMachineBlockEntity1201>> procMachines,
            List<PlacedBE<MultiOutputMachineBlockEntity1201>> multiMachines,
            List<PlacedBE<TankBlockEntity1201>> sourceTanks,
            List<PlacedBE<TankBlockEntity1201>> sinkTanks,
            List<PlacedBE<PumpBlockEntity1201>> pumpsActive,
            List<PlacedBE<PumpBlockEntity1201>> pumpsDry,
            List<PlacedBE<PumpBlockEntity1201>> pumpsUnpowered,
            List<BlockPos> poolCenters,
            List<PlacedBE<MinerBlockEntity1201>> minersActive,
            List<PlacedBE<MinerBlockEntity1201>> advMinersActive,
            List<PlacedBE<ReactorBlockEntity1201>> reactors,
            List<PlacedBE<LogisticsBlockEntity1201>> logistics,
            List<PlacedBE<TankBlockEntity1201>> logSrcTanks,
            List<PlacedBE<TankBlockEntity1201>> logDstTanks,
            List<BlockPos> chestPositions) {
        // Keep storage buffers charged so all 100 machines are fed every tick
        for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.energy.StorageBlockEntity1201> st : storages) {
            st.be().node().buffer().setStored(st.be().spec().capacity());
        }

        if (tick % 10 == 0) {
            Item stickyResin = item("sticky_resin");
            Item crushedIron = item("crushed_iron");
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201> pm : procMachines) {
                refillProcessingInput(pm.be(), pm.be().machineId(), stickyResin);
                pm.be().setInvStack(ProcessingMachineBlockEntity1201.OUTPUT_SLOT, ItemStack.EMPTY);
                pm.be().setInvStack(ProcessingMachineBlockEntity1201.AUX_OUTPUT_SLOT, ItemStack.EMPTY);
            }
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201> mm : multiMachines) {
                mm.be().setInvStack(MultiOutputMachineBlockEntity1201.INPUT_SLOT, new ItemStack(crushedIron, 64));
                mm.be().setInvStack(MultiOutputMachineBlockEntity1201.PRIMARY_OUTPUT, ItemStack.EMPTY);
                mm.be().setInvStack(MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_1, ItemStack.EMPTY);
                mm.be().setInvStack(MultiOutputMachineBlockEntity1201.SECONDARY_OUTPUT_2, ItemStack.EMPTY);
                if ("ore_washer".equals(mm.be().machineId())) {
                    fillStorage(mm.be().waterTank(), Fluids.WATER, FluidConstants.BUCKET * 8);
                }
            }
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.fluid.TankBlockEntity1201> src : sourceTanks) {
                fillStorage(src.be().tank, Fluids.WATER, src.be().tank.getCapacity());
            }
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.fluid.TankBlockEntity1201> dst : sinkTanks) {
                dst.be().tank.amount = 0L;
                dst.be().tank.variant = FluidVariant.blank();
            }
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.fluid.TankBlockEntity1201> st : logSrcTanks) {
                fillStorage(st.be().tank, Fluids.WATER, st.be().tank.getCapacity());
            }
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.fluid.TankBlockEntity1201> dt : logDstTanks) {
                dt.be().tank.amount = 0L;
                dt.be().tank.variant = FluidVariant.blank();
            }
            for (net.minecraft.util.math.BlockPos cp : chestPositions) {
                if (world.getBlockEntity(cp) instanceof ChestBlockEntity) { ChestBlockEntity chest = (ChestBlockEntity) (world.getBlockEntity(cp)); 
                    chest.setInvStack(0, new ItemStack(Items.COAL, 64));
                    chest.setInvStack(1, ItemStack.EMPTY);
                }
            }
        }

        if (tick % 20 == 0) {
            for (net.minecraft.util.math.BlockPos center : poolCenters) {
                fillWaterPool(world, center);
            }
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.PumpBlockEntity1201> p : pumpsActive) {
                p.be().tank().amount = 0L;
                p.be().tank().variant = FluidVariant.blank();
                p.be().energyNode().restore(p.be().energyNode().capacity());
            }
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.PumpBlockEntity1201> p : pumpsDry) {
                p.be().energyNode().restore(p.be().energyNode().capacity());
            }
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.MinerBlockEntity1201> m : minersActive) {
                m.be().energyNode().restore(m.be().energyNode().capacity());
                for (int s = MinerBlockEntity1201.OUTPUT_START; s < MinerBlockEntity1201.OUTPUT_START + MinerBlockEntity1201.OUTPUT_COUNT; s++) {
                    m.be().setInvStack(s, ItemStack.EMPTY);
                }
            }
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.MinerBlockEntity1201> m : advMinersActive) {
                m.be().energyNode().restore(m.be().energyNode().capacity());
                for (int s = MinerBlockEntity1201.OUTPUT_START; s < MinerBlockEntity1201.OUTPUT_START + MinerBlockEntity1201.OUTPUT_COUNT; s++) {
                    m.be().setInvStack(s, ItemStack.EMPTY);
                }
            }
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201> rx : reactors) {
                fillStorage(rx.be().coolantTank(), Fluids.WATER, FluidConstants.BUCKET * 10);
                rx.be().hotCoolantTank().amount = 0L;
                rx.be().hotCoolantTank().variant = FluidVariant.blank();
            }
            for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201> lg : logistics) {
                lg.be().energyNode().restore(lg.be().energyNode().capacity());
                if ("fluid_distributor".equals(lg.be().machineId())) {
                    fillStorage(lg.be().tank(), Fluids.WATER, FluidConstants.BUCKET * 4);
                } else {
                    lg.be().setInvStack(0, new ItemStack(Items.COBBLESTONE, 64));
                    lg.be().setInvStack(1, new ItemStack(Items.IRON_INGOT, 64));
                }
            }
        }
    }

    private static void tickAllStoragesAndTransformers(ServerWorld world,
            List<PlacedBE<StorageBlockEntity1201>> storages,
            List<PlacedBE<TransformerBlockEntity1201>> transformers) {
        for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.energy.StorageBlockEntity1201> s : storages) {
            StorageBlockEntity1201.tick(world, s.pos(), world.getBlockState(s.pos()), s.be());
        }
        for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.energy.TransformerBlockEntity1201> tr : transformers) {
            TransformerBlockEntity1201.tick(world, tr.pos(), world.getBlockState(tr.pos()), tr.be());
        }
    }

    private static void tickGenerators(ServerWorld world, List<PlacedBE<GeneratorBlockEntity1201>> generators) {
        for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.GeneratorBlockEntity1201> g : generators) {
            GeneratorBlockEntity1201.tick(world, g.pos(), world.getBlockState(g.pos()), g.be());
        }
    }

    private static void tickMachines(ServerWorld world,
            List<PlacedBE<ProcessingMachineBlockEntity1201>> procMachines,
            List<PlacedBE<MultiOutputMachineBlockEntity1201>> multiMachines) {
        for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201> p : procMachines) {
            ProcessingMachineBlockEntity1201.tick(world, p.pos(), world.getBlockState(p.pos()), p.be());
        }
        for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201> m : multiMachines) {
            MultiOutputMachineBlockEntity1201.tick(world, m.pos(), world.getBlockState(m.pos()), m.be());
        }
    }

    private static void tickFluidPipes(ServerWorld world, List<PlacedBE<FluidPipeBlockEntity1201>> pipes) {
        for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.fluid.FluidPipeBlockEntity1201> p : pipes) {
            FluidPipeBlockEntity1201.tick(world, p.pos(), world.getBlockState(p.pos()), p.be());
        }
    }

    private static void tickPumps(ServerWorld world, List<PlacedBE<PumpBlockEntity1201>> pumps) {
        for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.PumpBlockEntity1201> p : pumps) {
            PumpBlockEntity1201.tick(world, p.pos(), world.getBlockState(p.pos()), p.be());
        }
    }

    private static void tickMiners(ServerWorld world, List<PlacedBE<MinerBlockEntity1201>> miners) {
        for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.MinerBlockEntity1201> m : miners) {
            MinerBlockEntity1201.tick(world, m.pos(), world.getBlockState(m.pos()), m.be());
        }
    }

    private static void tickReactors(ServerWorld world, List<PlacedBE<ReactorBlockEntity1201>> reactors) {
        for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.reactor.ReactorBlockEntity1201> r : reactors) {
            ReactorBlockEntity1201.tick(world, r.pos(), world.getBlockState(r.pos()), r.be());
        }
    }

    private static void tickLogistics(ServerWorld world, List<PlacedBE<LogisticsBlockEntity1201>> logistics) {
        for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201> l : logistics) {
            LogisticsBlockEntity1201.tick(world, l.pos(), world.getBlockState(l.pos()), l.be());
        }
    }

    // -------------------------------------------------------------------------
    // Utility helpers
    // -------------------------------------------------------------------------

    private static void refillProcessingInput(ProcessingMachineBlockEntity1201 pm, String id, Item stickyResin) {
        ItemStack in = ((java.util.function.Supplier<net.minecraft.item.ItemStack>) (() -> { switch (id) {
            case "macerator":
                return new ItemStack(Items.COAL, 64);
            case "electric_furnace":
                return new ItemStack(Items.IRON_ORE, 64);
            case "compressor":
                return new ItemStack(Items.CLAY_BALL, 64);
            case "extractor":
                return new ItemStack(stickyResin, 64);
            default:
                return new ItemStack(Items.COAL, 64);
        } })).get();
        pm.setInvStack(ProcessingMachineBlockEntity1201.INPUT_SLOT, in);
    }

    private static void placeStorage(ServerWorld world, BlockPos pos, String id, Direction facing,
            List<PlacedBE<StorageBlockEntity1201>> out) {
        Block b = block(id);
        BlockState st = b.getDefaultState();
        if (st.contains(StorageBlock1201.FACING)) st = st.with(StorageBlock1201.FACING, facing);
        place(world, pos, st);
        if (world.getBlockEntity(pos) instanceof StorageBlockEntity1201) { StorageBlockEntity1201 be = (StorageBlockEntity1201) (world.getBlockEntity(pos)); 
            be.node().buffer().setStored(be.spec().capacity());
            out.add(new PlacedBE<>(pos, be));
        }
    }

    private static void placeTransformer(ServerWorld world, BlockPos pos, String id, Direction hvFacing,
            List<PlacedBE<TransformerBlockEntity1201>> out) {
        Block b = block(id);
        BlockState st = b.getDefaultState();
        if (st.contains(TransformerBlock1201.FACING)) st = st.with(TransformerBlock1201.FACING, hvFacing);
        place(world, pos, st);
        if (world.getBlockEntity(pos) instanceof TransformerBlockEntity1201) { TransformerBlockEntity1201 be = (TransformerBlockEntity1201) (world.getBlockEntity(pos)); 
            be.handleMachineAction(null, 1, TransformerBlockEntity1201.Mode.FIXED_STEP_DOWN.ordinal());
            out.add(new PlacedBE<>(pos, be));
        }
    }

    private static void fillStorage(SingleFluidStorage storage, net.minecraft.fluid.Fluid fluid, long amount) {
        storage.variant = FluidVariant.of(fluid);
        storage.amount = Math.min(amount, storage.getCapacity());
    }

    private static long sumEnergy(List<PlacedBE<ProcessingMachineBlockEntity1201>> proc,
            List<PlacedBE<MultiOutputMachineBlockEntity1201>> multi) {
        long sum = 0L;
        for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.ProcessingMachineBlockEntity1201> p : proc) sum += p.be().machine().storedEnergy();
        for (com.ic2port.fabric.v114.PerfBenchmarkSelfTest1201.PlacedBE<com.ic2port.fabric.v114.machine.MultiOutputMachineBlockEntity1201> m : multi) sum += m.be().machine().storedEnergy();
        return sum;
    }

    private static int countAlive(ServerWorld world, List<BlockPos> positions) {
        int alive = 0;
        for (BlockPos p : positions) {
            if (world.getBlockEntity(p) instanceof EnergyNodeProvider1201) alive++;
        }
        return alive;
    }

    private static void place(ServerWorld world, BlockPos pos, BlockState state) {
        world.setBlockState(pos, state, 3);
    }

    private static Block block(String id) {
        Block b = Reg119.BLOCK.get(new Identifier("ic2port", id));
        if (b == Blocks.AIR) {
            throw new IllegalStateException("Unknown ic2port block id: " + id);
        }
        return b;
    }

    private static Item item(String id) {
        Item it = Reg119.ITEM.get(new Identifier("ic2port", id));
        if (it == Items.AIR) {
            throw new IllegalStateException("Unknown ic2port item id: " + id);
        }
        return it;
    }
}
