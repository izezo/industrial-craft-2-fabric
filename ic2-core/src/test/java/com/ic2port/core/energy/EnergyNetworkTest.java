package com.ic2port.core.energy;

/** Deterministic graph, topology and packet-boundary checks. */
public final class EnergyNetworkTest {
    public static void main(String[] args) {
        GeneratorNode generator = new GeneratorNode(VoltageTier.LV, 64, 128);
        BufferedEnergyNode first = new BufferedEnergyNode(VoltageTier.LV, 64);
        BufferedEnergyNode second = new BufferedEnergyNode(VoltageTier.LV, 64);
        EnergyNetwork network = new EnergyNetwork(8);
        network.register("generator", generator, EnergyNetwork.Role.PRODUCER);
        network.register("z_sink", second, EnergyNetwork.Role.CONSUMER);
        network.register("a_sink", first, EnergyNetwork.Role.CONSUMER);
        network.connect("generator", "z_sink");
        network.connect("generator", "a_sink");
        check(network.topologyVersion() == 5, "topology version tracks registration and links");
        generator.tick();
        EnergyNetwork.TickResult result = network.tick();
        check(result.accepted() == 32, "one LV packet is emitted per sink pass");
        check(first.buffer().stored() == 32 && second.buffer().stored() == 0,
                "sink order is stable by id");
        network.disconnect("generator", "a_sink");
        generator.tick();
        network.tick();
        check(second.buffer().stored() == 32, "disconnect rebuilds reachable topology");
        network.remove("z_sink");
        check(network.size() == 2 && network.topologyVersion() == 7, "remove detaches links");
        checkThrows(() -> network.register("generator", first, EnergyNetwork.Role.CONSUMER));
        checkThrows(() -> network.connect("missing", "generator"));

        GeneratorNode fairGenerator = new GeneratorNode(VoltageTier.LV, 64, 128);
        BufferedEnergyNode left = new BufferedEnergyNode(VoltageTier.LV, 64);
        BufferedEnergyNode right = new BufferedEnergyNode(VoltageTier.LV, 64);
        EnergyNetwork fairNetwork = new EnergyNetwork();
        fairNetwork.register("source", fairGenerator, EnergyNetwork.Role.PRODUCER);
        fairNetwork.register("left", left, EnergyNetwork.Role.CONSUMER);
        fairNetwork.register("right", right, EnergyNetwork.Role.CONSUMER);
        fairNetwork.connect("source", "left");
        fairNetwork.connect("source", "right");
        fairGenerator.tick();
        fairNetwork.tick();
        fairGenerator.tick();
        fairNetwork.tick();
        check(left.buffer().stored() == 32 && right.buffer().stored() == 32,
                "a source rotates deterministically between reachable sinks");

        // Directed buffer-to-buffer cascade (e.g. BatBox -> MFE) transfers without oscillating.
        StorageNode batbox = new StorageNode(VoltageTier.LV, 40_000);
        StorageNode mfe = new StorageNode(VoltageTier.HV, 4_000_000);
        batbox.buffer().insert(64);
        EnergyNetwork cascade = new EnergyNetwork();
        cascade.register("batbox", batbox, EnergyNetwork.Role.BUFFER);
        cascade.register("mfe", mfe, EnergyNetwork.Role.BUFFER);
        cascade.connectDirected("batbox", "mfe");
        cascade.tick();
        check(batbox.buffer().stored() == 32 && mfe.buffer().stored() == 32,
                "directed buffer-to-buffer transfers one packet");
        cascade.tick();
        check(batbox.buffer().stored() == 0 && mfe.buffer().stored() == 64,
                "directed buffer-to-buffer does not bounce energy back");

        // Partial-packet remainder splits across multiple sinks in one tick.
        GeneratorNode splitGen = new GeneratorNode(VoltageTier.LV, 32, 32);
        BufferedEnergyNode smallA = new BufferedEnergyNode(VoltageTier.LV, 10);
        BufferedEnergyNode smallB = new BufferedEnergyNode(VoltageTier.LV, 22);
        EnergyNetwork splitNet = new EnergyNetwork();
        splitNet.register("gen", splitGen, EnergyNetwork.Role.PRODUCER);
        splitNet.register("a", smallA, EnergyNetwork.Role.CONSUMER);
        splitNet.register("b", smallB, EnergyNetwork.Role.CONSUMER);
        splitNet.connect("gen", "a");
        splitNet.connect("gen", "b");
        splitGen.tick();
        EnergyNetwork.TickResult splitRes = splitNet.tick();
        check(splitRes.accepted() == 32 && smallA.buffer().stored() == 10 && smallB.buffer().stored() == 22,
                "remaining packet budget feeds additional sinks in same tick");

        // Overvoltage tracking detects overloaded machine and cable.
        GeneratorNode hvGen = new GeneratorNode(VoltageTier.HV, 512, 512);
        BufferedEnergyNode lvMachine = new BufferedEnergyNode(VoltageTier.LV, 100);
        EnergyNetwork ovNet = new EnergyNetwork();
        ovNet.setOvervoltageTracking(true);
        ovNet.register("hv", hvGen, EnergyNetwork.Role.PRODUCER);
        ovNet.register("lv", lvMachine, EnergyNetwork.Role.CONSUMER);
        ovNet.connect("hv", "lv", EnergyNetwork.Link.cable(CableTypes.TIN, 1));
        hvGen.tick();
        EnergyNetwork.TickResult ovRes = ovNet.tick();
        check(ovRes.accepted() == 0 && ovRes.overvoltageEvents().size() == 1
                        && ovRes.overvoltageEvents().get(0).kind() == EnergyNetwork.OvervoltageEvent.Kind.CABLE_OVERLOAD,
                "overvoltage tracking flags cable overload without delivering EU");

        // Golden IC2 parity: sink overload when MV packet reaches LV machine over MV-safe copper cable
        GeneratorNode mvGen = new GeneratorNode(VoltageTier.MV, 128, 128);
        BufferedEnergyNode lvTarget = new BufferedEnergyNode(VoltageTier.LV, 1000);
        EnergyNetwork sinkOvNet = new EnergyNetwork();
        sinkOvNet.setOvervoltageTracking(true);
        sinkOvNet.register("mv", mvGen, EnergyNetwork.Role.PRODUCER);
        sinkOvNet.register("lv", lvTarget, EnergyNetwork.Role.CONSUMER);
        sinkOvNet.connect("mv", "lv", EnergyNetwork.Link.cable(CableTypes.COPPER, 1));
        mvGen.tick();
        EnergyNetwork.TickResult sinkOvRes = sinkOvNet.tick();
        check(sinkOvRes.accepted() == 0 && sinkOvRes.overvoltageEvents().size() == 1
                        && sinkOvRes.overvoltageEvents().get(0).kind() == EnergyNetwork.OvervoltageEvent.Kind.SINK_OVERLOAD,
                "overvoltage tracking flags sink overload when MV hits LV machine");

        // Golden IC2 parity: multi-source parallel feed into one MV buffer
        GeneratorNode genA = new GeneratorNode(VoltageTier.LV, 32, 64);
        GeneratorNode genB = new GeneratorNode(VoltageTier.LV, 32, 64);
        StorageNode cesu = new StorageNode(VoltageTier.MV, 300_000);
        EnergyNetwork multiSrc = new EnergyNetwork();
        multiSrc.register("g1", genA, EnergyNetwork.Role.PRODUCER);
        multiSrc.register("g2", genB, EnergyNetwork.Role.PRODUCER);
        multiSrc.register("cesu", cesu, EnergyNetwork.Role.BUFFER);
        multiSrc.connect("g1", "cesu");
        multiSrc.connect("g2", "cesu");
        genA.tick();
        genB.tick();
        EnergyNetwork.TickResult multiRes = multiSrc.tick();
        check(multiRes.accepted() == 64 && cesu.buffer().stored() == 64,
                "two LV sources feed one MV buffer simultaneously");

        // Golden IC2 parity: step-down transformer emits up to 4x lower-tier packets per tick
        TransformerNode mvTx = new TransformerNode(TransformerCatalog.find("lv_transformer"));
        mvTx.accept(128);
        BufferedEnergyNode lvSinkA = new BufferedEnergyNode(VoltageTier.LV, 256);
        EnergyNetwork txNet = new EnergyNetwork();
        txNet.register("tx", mvTx, EnergyNetwork.Role.PRODUCER, 4);
        txNet.register("sink", lvSinkA, EnergyNetwork.Role.CONSUMER);
        txNet.connectDirected("tx", "sink");
        EnergyNetwork.TickResult txRes = txNet.tick();
        check(txRes.accepted() == 128 && lvSinkA.buffer().stored() == 128,
                "step-down transformer emits 4x32 LV packets in one tick");

        // Stage 16: Kirchhoff conductance parallel-cable split (glass fiber vs high-loss copper)
        java.util.Map<String, Double> shares = EnergyGridSolver.solveCurrentShares(
                java.util.Arrays.asList("glass_branch", "copper_branch"),
                java.util.Arrays.asList(Long.valueOf(25L), Long.valueOf(1000L)));
        check(shares.get("glass_branch") > 0.90 && shares.get("copper_branch") < 0.05,
                "Kirchhoff solver sends >90% current through glass fiber vs copper");

        GeneratorNode kirchGen = new GeneratorNode(VoltageTier.MV, 128, 128);
        BufferedEnergyNode glassSink = new BufferedEnergyNode(VoltageTier.MV, 1000);
        BufferedEnergyNode copperSink = new BufferedEnergyNode(VoltageTier.MV, 1000);
        EnergyNetwork kirchNet = new EnergyNetwork();
        kirchNet.register("src", kirchGen, EnergyNetwork.Role.PRODUCER);
        kirchNet.register("glass_sink", glassSink, EnergyNetwork.Role.CONSUMER);
        kirchNet.register("copper_sink", copperSink, EnergyNetwork.Role.CONSUMER);
        kirchNet.connect("src", "glass_sink", EnergyNetwork.Link.cable(CableTypes.GLASS_FIBER, 1));
        kirchNet.connect("src", "copper_sink", EnergyNetwork.Link.cable(CableTypes.COPPER, 5));
        kirchGen.tick();
        kirchNet.tick();
        check(glassSink.buffer().stored() >= 110 && glassSink.buffer().stored() > copperSink.buffer().stored() * 10,
                "Kirchhoff network routes proportional share to lower-resistance branch");

        // Stage 16: 1000-node E-Net performance remains well under 50ms/tick
        EnergyNetwork largeNet = new EnergyNetwork(1024);
        GeneratorNode rootGen = new GeneratorNode(VoltageTier.HV, 512, 100_000);
        largeNet.register("n0", rootGen, EnergyNetwork.Role.PRODUCER);
        for (int i = 1; i < 1000; i++) {
            largeNet.register("n" + i, new BufferedEnergyNode(VoltageTier.HV, 1000), EnergyNetwork.Role.CONSUMER);
            largeNet.connect("n" + (i - 1), "n" + i, EnergyNetwork.Link.direct());
        }
        largeNet.tick(); // warm cache
        long startNs = System.nanoTime();
        for (int i = 0; i < 10; i++) {
            rootGen.tick();
            largeNet.tick();
        }
        long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
        check(elapsedMs < 500L, "1000-node E-Net 10 ticks took " + elapsedMs + "ms (<500ms)");

        // Stage T1: All 5 voltage tiers packet limits & step-up/step-down conservation
        check(VoltageTier.LV.packetLimit() == 32L && VoltageTier.MV.packetLimit() == 128L
                && VoltageTier.HV.packetLimit() == 512L && VoltageTier.EV.packetLimit() == 2048L
                && VoltageTier.IV.packetLimit() == 8192L, "all 5 VoltageTier packet limits");

        TransformerNode stepUpTx = new TransformerNode(TransformerCatalog.find("lv_transformer"));
        stepUpTx.setStepUp(true);
        for (int p = 0; p < 4; p++) check(stepUpTx.accept(32) == 32, "step-up accepts LV packets");
        check(stepUpTx.offer(128) == 128 && stepUpTx.buffer().stored() == 0,
                "step-up conserves 4x32 EU -> 1x128 MV packet without creating EU");

        // Cyclic graph & disconnected islands do not hang or leak
        EnergyNetwork islandNet = new EnergyNetwork();
        GeneratorNode islGenA = new GeneratorNode(VoltageTier.LV, 32, 64);
        GeneratorNode islGenB = new GeneratorNode(VoltageTier.LV, 32, 64);
        BufferedEnergyNode islSinkA = new BufferedEnergyNode(VoltageTier.LV, 100);
        BufferedEnergyNode islSinkB = new BufferedEnergyNode(VoltageTier.LV, 100);
        islandNet.register("ga", islGenA, EnergyNetwork.Role.PRODUCER);
        islandNet.register("sa", islSinkA, EnergyNetwork.Role.CONSUMER);
        islandNet.register("gb", islGenB, EnergyNetwork.Role.PRODUCER);
        islandNet.register("sb", islSinkB, EnergyNetwork.Role.CONSUMER);
        islandNet.connect("ga", "sa");
        islandNet.connect("sa", "ga"); // cycle
        islandNet.connect("gb", "sb"); // isolated island
        islGenA.tick();
        islGenB.tick();
        islandNet.tick();
        check(islSinkA.buffer().stored() == 32 && islSinkB.buffer().stored() == 32,
                "cyclic and disconnected graph islands run independently");

        // Intermediate buffer cannot be bypassed in one tick by an upstream producer
        GeneratorNode hvSrc = new GeneratorNode(VoltageTier.HV, 512, 512);
        BufferedEnergyNode fullBuf = new BufferedEnergyNode(VoltageTier.HV, 512);
        fullBuf.accept(512);
        BufferedEnergyNode bypassedSink = new BufferedEnergyNode(VoltageTier.LV, 100);
        EnergyNetwork bufOvNet = new EnergyNetwork();
        bufOvNet.setOvervoltageTracking(true);
        bufOvNet.register("a_hv_src", hvSrc, EnergyNetwork.Role.PRODUCER);
        bufOvNet.register("b_full_buf", fullBuf, EnergyNetwork.Role.BUFFER);
        bufOvNet.register("c_lv_end", bypassedSink, EnergyNetwork.Role.CONSUMER);
        bufOvNet.connectDirected("a_hv_src", "b_full_buf");
        bufOvNet.connectDirected("b_full_buf", "c_lv_end");
        hvSrc.tick();
        EnergyNetwork.TickResult bufOvRes = bufOvNet.tick();
        check(bypassedSink.buffer().stored() == 0 && bufOvRes.accepted() == 0
                        && hvSrc.offer(512) == 512,
                "HV source cannot route through BUFFER to LV sink in same tick");

        // Zero-deliverable lossy packet refunds source instead of destroying 1 EU/t
        BufferedEnergyNode trickleSrc = new BufferedEnergyNode(VoltageTier.LV, 100);
        trickleSrc.accept(1);
        BufferedEnergyNode trickleSink = new BufferedEnergyNode(VoltageTier.LV, 100);
        EnergyNetwork trickleNet = new EnergyNetwork();
        trickleNet.register("tsrc", trickleSrc, EnergyNetwork.Role.PRODUCER);
        trickleNet.register("tsink", trickleSink, EnergyNetwork.Role.CONSUMER);
        trickleNet.connect("tsrc", "tsink", EnergyNetwork.Link.cable(CableTypes.COPPER, 10));
        EnergyNetwork.TickResult trickleRes = trickleNet.tick();
        check(trickleRes.accepted() == 0 && trickleSrc.buffer().stored() == 1,
                "0-deliverable lossy packet refunds source EU cleanly");

        // Phase 1 regressions: topologyVersion updates on link replacement and directed symmetrization
        EnergyNetwork topoNet = new EnergyNetwork();
        BufferedEnergyNode tA = new BufferedEnergyNode(VoltageTier.MV, 1000);
        BufferedEnergyNode tB = new BufferedEnergyNode(VoltageTier.MV, 1000);
        topoNet.register("a", tA, EnergyNetwork.Role.PRODUCER);
        topoNet.register("b", tB, EnergyNetwork.Role.CONSUMER);
        topoNet.connect("a", "b", EnergyNetwork.Link.cable(CableTypes.TIN, 1));
        long v1 = topoNet.topologyVersion();
        topoNet.connect("a", "b", EnergyNetwork.Link.cable(CableTypes.COPPER, 1));
        long v2 = topoNet.topologyVersion();
        check(v2 > v1, "replacing an edge with a different Link increments topologyVersion");
        topoNet.connectDirected("b", "a", EnergyNetwork.Link.direct());
        check(topoNet.topologyVersion() > v2, "connectDirected increments topologyVersion when clearing reverse undirected link");

        GeneratorNode dirSrc = new GeneratorNode(VoltageTier.MV, 128, 128);
        BufferedEnergyNode dirSink = new BufferedEnergyNode(VoltageTier.MV, 1000);
        BufferedEnergyNode undirSink = new BufferedEnergyNode(VoltageTier.MV, 1000);
        EnergyNetwork dirNet = new EnergyNetwork();
        dirNet.register("src", dirSrc, EnergyNetwork.Role.PRODUCER);
        dirNet.register("dir", dirSink, EnergyNetwork.Role.CONSUMER);
        dirNet.register("undir", undirSink, EnergyNetwork.Role.CONSUMER);
        dirNet.connectDirected("src", "dir", EnergyNetwork.Link.cable(CableTypes.GLASS_FIBER, 1));
        dirNet.connect("src", "undir", EnergyNetwork.Link.cable(CableTypes.COPPER, 5));
        dirSrc.tick();
        dirNet.tick();
        check(dirSink.buffer().stored() > undirSink.buffer().stored(),
                "Kirchhoff solver routes current along incoming directed edges");

        // Bidirectional directed links coexist cleanly without deleting the reverse directed edge.
        StorageNode dA = new StorageNode(VoltageTier.LV, 40_000);
        StorageNode dB = new StorageNode(VoltageTier.LV, 40_000);
        dA.buffer().insert(32);
        EnergyNetwork biDirNet = new EnergyNetwork();
        biDirNet.register("da", dA, EnergyNetwork.Role.BUFFER);
        biDirNet.register("db", dB, EnergyNetwork.Role.BUFFER);
        biDirNet.connectDirected("da", "db", EnergyNetwork.Link.direct());
        biDirNet.connectDirected("db", "da", EnergyNetwork.Link.direct());
        EnergyNetwork.TickResult biRes = biDirNet.tick();
        check(biRes.transfers() == 2 && biRes.accepted() == 64
                        && dA.buffer().stored() == 32 && dB.buffer().stored() == 0,
                "bidirectional directed links preserve both da -> db and db -> da in topology");

        // weightedSplit phase-1 redistribution must still respect per-path minPacket across both phases.
        BufferedEnergyNode hvLimitedSrc = new BufferedEnergyNode(VoltageTier.HV, 1000);
        hvLimitedSrc.buffer().insert(512);
        BufferedEnergyNode limitedSink = new BufferedEnergyNode(VoltageTier.HV, 1000);
        BufferedEnergyNode fullHighSink = new BufferedEnergyNode(VoltageTier.HV, 100);
        fullHighSink.buffer().insert(100);
        EnergyNetwork pathCapNet = new EnergyNetwork();
        pathCapNet.register("src", hvLimitedSrc, EnergyNetwork.Role.PRODUCER);
        pathCapNet.register("cap_sink", limitedSink, EnergyNetwork.Role.CONSUMER);
        pathCapNet.register("full_sink", fullHighSink, EnergyNetwork.Role.CONSUMER);
        pathCapNet.connect("src", "cap_sink", EnergyNetwork.Link.mixed(1000L, 128L, 128L, 1));
        pathCapNet.connect("src", "full_sink", EnergyNetwork.Link.mixed(5000L, 512L, 512L, 5));
        pathCapNet.tick();
        check(limitedSink.buffer().stored() <= 127L,
                "weightedSplit respects path minPacket (128 EU including 1 EU loss) across both phases");

        // Boundary 1: minPacket == baseLoss + 1 (32 == 31 + 1) delivers 1 EU on s1 while s2 takes 10 EU (conserving 128 EU).
        BufferedEnergyNode b1Src = new BufferedEnergyNode(VoltageTier.MV, 1000);
        b1Src.buffer().insert(128);
        BufferedEnergyNode b1S1 = new BufferedEnergyNode(VoltageTier.MV, 1000);
        BufferedEnergyNode b1S2 = new BufferedEnergyNode(VoltageTier.MV, 10);
        EnergyNetwork b1Net = new EnergyNetwork();
        b1Net.register("src", b1Src, EnergyNetwork.Role.PRODUCER);
        b1Net.register("s1", b1S1, EnergyNetwork.Role.CONSUMER);
        b1Net.register("s2", b1S2, EnergyNetwork.Role.CONSUMER);
        b1Net.connect("src", "s1", EnergyNetwork.Link.mixed(31_000L, 32L, 128L, 1));
        b1Net.connect("src", "s2", EnergyNetwork.Link.mixed(1_000L, 128L, 128L, 1));
        EnergyNetwork.TickResult b1Res = b1Net.tick();
        check(b1S2.buffer().stored() == 10L && b1S1.buffer().stored() == 1L
                        && b1Src.buffer().stored() == 85L && b1Res.accepted() == 11L,
                "weightedSplit minPacket == baseLoss + 1 delivers 1 EU and preserves EU conservation");

        // Boundary 2: minPacket == baseLoss (32 == 32) skips s1 with 0 EU burned and routes cleanly to s2.
        BufferedEnergyNode b2Src = new BufferedEnergyNode(VoltageTier.MV, 1000);
        b2Src.buffer().insert(128);
        BufferedEnergyNode b2S1 = new BufferedEnergyNode(VoltageTier.MV, 1000);
        BufferedEnergyNode b2S2 = new BufferedEnergyNode(VoltageTier.MV, 10);
        EnergyNetwork b2Net = new EnergyNetwork();
        b2Net.register("src", b2Src, EnergyNetwork.Role.PRODUCER);
        b2Net.register("s1", b2S1, EnergyNetwork.Role.CONSUMER);
        b2Net.register("s2", b2S2, EnergyNetwork.Role.CONSUMER);
        b2Net.connect("src", "s1", EnergyNetwork.Link.mixed(32_000L, 32L, 128L, 1));
        b2Net.connect("src", "s2", EnergyNetwork.Link.mixed(1_000L, 128L, 128L, 1));
        EnergyNetwork.TickResult b2Res = b2Net.tick();
        check(b2S1.buffer().stored() == 0L && b2S2.buffer().stored() == 10L
                        && b2Src.buffer().stored() == 117L && b2Res.accepted() == 10L,
                "weightedSplit minPacket == baseLoss burns 0 EU on s1 and preserves remainder at source");

        // Boundary 3: Phase-0 partial fill (s1 cap 50) + phase-1 remainder routing to s2 (cap 1000) with exact EU conservation.
        BufferedEnergyNode b3Src = new BufferedEnergyNode(VoltageTier.MV, 1000);
        b3Src.buffer().insert(128);
        BufferedEnergyNode b3S1 = new BufferedEnergyNode(VoltageTier.MV, 50);
        BufferedEnergyNode b3S2 = new BufferedEnergyNode(VoltageTier.MV, 1000);
        EnergyNetwork b3Net = new EnergyNetwork();
        b3Net.register("src", b3Src, EnergyNetwork.Role.PRODUCER);
        b3Net.register("s1", b3S1, EnergyNetwork.Role.CONSUMER);
        b3Net.register("s2", b3S2, EnergyNetwork.Role.CONSUMER);
        b3Net.connect("src", "s1", EnergyNetwork.Link.mixed(1_000L, 128L, 128L, 1));
        b3Net.connect("src", "s2", EnergyNetwork.Link.mixed(3_000L, 128L, 128L, 3));
        EnergyNetwork.TickResult b3Res = b3Net.tick();
        check(b3S1.buffer().stored() == 50L && b3S2.buffer().stored() == 74L
                        && b3Src.buffer().stored() == 0L && b3Res.accepted() == 124L,
                "weightedSplit phase-0 partial fill + phase-1 remainder conserves exact 128 EU (124 delivered + 4 loss)");

        // MED-2 regression: step-up TransformerNode never emits partial sub-packets.
        TransformerNode atomicTx = new TransformerNode(TransformerCatalog.find("lv_transformer"));
        atomicTx.setStepUp(true);
        atomicTx.buffer().insert(128);
        check(atomicTx.offer(64) == 0 && atomicTx.buffer().stored() == 128,
                "step-up TransformerNode rejects sub-packet extraction");
        check(atomicTx.offer(128) == 128 && atomicTx.buffer().stored() == 0,
                "step-up TransformerNode emits full packet atomically");

        // HIGH-2 regression: directed edges are not reversed and blocked nodes do not conduct in EnergyGridSolver.
        EnergyGridSolver solver = new EnergyGridSolver();
        java.util.List<String> gNodes = java.util.Arrays.asList("src", "mid", "sinkA", "sinkB", "blocked");
        java.util.Map<String, java.util.List<EnergyGridSolver.Edge>> gAdj = new java.util.HashMap<String, java.util.List<EnergyGridSolver.Edge>>();
        gAdj.put("src", java.util.Arrays.asList(
                new EnergyGridSolver.Edge("mid", 100L, false),
                new EnergyGridSolver.Edge("blocked", 100L, false)));
        gAdj.put("mid", java.util.Arrays.asList(
                new EnergyGridSolver.Edge("sinkA", 100L, true),
                new EnergyGridSolver.Edge("sinkB", 1000L, true)));
        gAdj.put("blocked", java.util.Collections.singletonList(
                new EnergyGridSolver.Edge("sinkB", 10L, false)));
        gAdj.put("sinkA", java.util.Collections.singletonList(
                new EnergyGridSolver.Edge("sinkB", 10L, true)));
        java.util.Map<String, Double> gWeights = solver.sinkWeights(
                1L, "src", gNodes, gAdj,
                java.util.Arrays.asList("sinkA", "sinkB"),
                java.util.Collections.singleton("blocked"));
        check(gWeights.get("sinkA") > gWeights.get("sinkB") * 5.0,
                "EnergyGridSolver excludes blocked nodes and does not reverse directed edges");

        // MED-4 regression: weightedSplit detects overvoltage before draining source into higher-weight safe sink.
        GeneratorNode ovSplitGen = new GeneratorNode(VoltageTier.HV, 512, 512);
        BufferedEnergyNode safeHvSink = new BufferedEnergyNode(VoltageTier.HV, 1000);
        BufferedEnergyNode unsafeLvSink = new BufferedEnergyNode(VoltageTier.LV, 1000);
        EnergyNetwork ovSplitNet = new EnergyNetwork();
        ovSplitNet.setOvervoltageTracking(true);
        ovSplitNet.register("src", ovSplitGen, EnergyNetwork.Role.PRODUCER);
        ovSplitNet.register("safe_hv", safeHvSink, EnergyNetwork.Role.CONSUMER);
        ovSplitNet.register("unsafe_lv", unsafeLvSink, EnergyNetwork.Role.CONSUMER);
        ovSplitNet.connect("src", "safe_hv", EnergyNetwork.Link.cable(CableTypes.GLASS_FIBER, 1));
        ovSplitNet.connect("src", "unsafe_lv", EnergyNetwork.Link.cable(CableTypes.COPPER, 5));
        ovSplitGen.tick();
        EnergyNetwork.TickResult ovSplitRes = ovSplitNet.tick();
        check(ovSplitRes.overvoltageEvents().size() == 1 && ovSplitRes.accepted() == 0
                        && safeHvSink.buffer().stored() == 0 && unsafeLvSink.buffer().stored() == 0,
                "weightedSplit flags overvoltage before delivering EU to safe sink");

        // LOW-1 regression: SteamBoilerState caps dry temperature and returns 0 when heatBuffer is full.
        SteamBoilerState dryBoiler = new SteamBoilerState();
        for (int i = 0; i < 3000; i++) dryBoiler.tick(1200, 0, false);
        check(dryBoiler.temperature() <= 1000.0, "dry boiler temperature capped at 1000C");
        dryBoiler.restore(150.0, 0, 10, 0, 2000.0, false);
        check(dryBoiler.maxUsefulHeatInputHu(100) == 0, "full heatBuffer requests 0 hU");

        System.out.println("EnergyNetworkTest: OK");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    private static void checkThrows(Runnable action) {
        try { action.run(); throw new AssertionError("expected exception"); }
        catch (IllegalArgumentException expected) { }
    }
}
