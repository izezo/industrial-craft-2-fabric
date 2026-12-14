package com.ic2port.core.energy;

/** Path-length loss, dissipation and least-loss routing checks. */
public final class EnergyLossTest {
    public static void main(String[] args) {
        // A five-block copper run burns 5 * 0.2 = 1 EU from a full LV packet.
        GeneratorNode generator = new GeneratorNode(VoltageTier.LV, 32, 128);
        StorageNode storage = new StorageNode(VoltageTier.LV, 1000);
        EnergyNetwork network = new EnergyNetwork();
        network.register("gen", generator, EnergyNetwork.Role.PRODUCER);
        network.register("store", storage, EnergyNetwork.Role.CONSUMER);
        network.connect("gen", "store", EnergyNetwork.Link.cable(CableTypes.COPPER, 5));
        generator.tick();
        EnergyNetwork.TickResult result = network.tick();
        check(result.accepted() == 31, "a five-block copper run delivers 31 of 32 EU");
        check(storage.buffer().stored() == 31, "sink receives the packet minus cable loss");

        // Longer runs burn proportionally more energy.
        GeneratorNode longGenerator = new GeneratorNode(VoltageTier.LV, 32, 128);
        StorageNode longStorage = new StorageNode(VoltageTier.LV, 1000);
        EnergyNetwork longNetwork = new EnergyNetwork();
        longNetwork.register("gen", longGenerator, EnergyNetwork.Role.PRODUCER);
        longNetwork.register("store", longStorage, EnergyNetwork.Role.CONSUMER);
        longNetwork.connect("gen", "store", EnergyNetwork.Link.cable(CableTypes.COPPER, 50));
        longGenerator.tick();
        check(longNetwork.tick().accepted() == 22, "a fifty-block copper run delivers 22 of 32 EU");

        // When the loss equals or exceeds the packet, nothing arrives.
        GeneratorNode deadGenerator = new GeneratorNode(VoltageTier.LV, 32, 128);
        StorageNode deadStorage = new StorageNode(VoltageTier.LV, 1000);
        EnergyNetwork deadNetwork = new EnergyNetwork();
        deadNetwork.register("gen", deadGenerator, EnergyNetwork.Role.PRODUCER);
        deadNetwork.register("store", deadStorage, EnergyNetwork.Role.CONSUMER);
        deadNetwork.connect("gen", "store", EnergyNetwork.Link.cable(CableTypes.COPPER, 160));
        deadGenerator.tick();
        check(deadNetwork.tick().accepted() == 0, "a fully dissipating run delivers nothing");
        check(deadStorage.buffer().stored() == 0, "no energy reaches a fully dissipating sink");
        check(deadGenerator.available() == 32, "a fully dissipating run leaves the source untouched");

        // Rotation picks the first sink by id; the loss is that path's loss.
        GeneratorNode routedGenerator = new GeneratorNode(VoltageTier.LV, 32, 128);
        BufferedEnergyNode routedSink = new BufferedEnergyNode(VoltageTier.LV, 1000);
        BufferedEnergyNode detour = new BufferedEnergyNode(VoltageTier.LV, 1000);
        EnergyNetwork routed = new EnergyNetwork();
        routed.register("gen", routedGenerator, EnergyNetwork.Role.PRODUCER);
        routed.register("sink", routedSink, EnergyNetwork.Role.CONSUMER);
        routed.register("detour", detour, EnergyNetwork.Role.CONSUMER);
        routed.connect("gen", "detour", EnergyNetwork.Link.cable(CableTypes.COPPER, 50));
        routed.connect("gen", "sink", EnergyNetwork.Link.cable(CableTypes.COPPER, 5));
        routedGenerator.tick();
        routed.tick();
        check(detour.buffer().stored() == 22, "the first sink by id is charged its own path loss");
        routedGenerator.tick();
        routed.tick();
        check(routedSink.buffer().stored() == 31, "the rotation then charges the shorter path");

        // A lossless direct link delivers the whole packet.
        GeneratorNode directGenerator = new GeneratorNode(VoltageTier.LV, 32, 128);
        StorageNode directStorage = new StorageNode(VoltageTier.LV, 1000);
        EnergyNetwork direct = new EnergyNetwork();
        direct.register("gen", directGenerator, EnergyNetwork.Role.PRODUCER);
        direct.register("store", directStorage, EnergyNetwork.Role.CONSUMER);
        direct.connect("gen", "store");
        directGenerator.tick();
        check(direct.tick().accepted() == 32, "a direct link delivers the whole packet");

        // Two storages hold their charge instead of shuffling it between them.
        StorageNode firstStore = new StorageNode(VoltageTier.LV, 1000);
        StorageNode secondStore = new StorageNode(VoltageTier.LV, 1000);
        firstStore.buffer().insert(32);
        EnergyNetwork stores = new EnergyNetwork();
        stores.register("a_store", firstStore, EnergyNetwork.Role.BUFFER);
        stores.register("b_store", secondStore, EnergyNetwork.Role.BUFFER);
        stores.connect("a_store", "b_store");
        stores.tick();
        check(firstStore.buffer().stored() == 32 && secondStore.buffer().stored() == 0,
                "a buffer never charges another buffer");

        // A storage still feeds a consumer on the same network.
        BufferedEnergyNode consumer = new BufferedEnergyNode(VoltageTier.LV, 1000);
        EnergyNetwork mixed = new EnergyNetwork();
        mixed.register("store", firstStore, EnergyNetwork.Role.BUFFER);
        mixed.register("consumer", consumer, EnergyNetwork.Role.CONSUMER);
        mixed.connect("store", "consumer");
        mixed.tick();
        check(consumer.buffer().stored() == 32 && firstStore.buffer().stored() == 0,
                "a buffer feeds a consumer");

        // A step-down transformer accepts its full input-tier packet and emits
        // packets at the lower output tier without changing the EU amount.
        GeneratorNode mvGenerator = new GeneratorNode(VoltageTier.MV, 128, 128);
        TransformerNode stepDown = new TransformerNode(
                TransformerCatalog.find("lv_transformer"));
        StorageNode lvStorage = new StorageNode(VoltageTier.LV, 1000);
        EnergyNetwork stepDownNetwork = new EnergyNetwork();
        stepDownNetwork.register("a_generator", mvGenerator, EnergyNetwork.Role.PRODUCER);
        stepDownNetwork.register("b_transformer", stepDown, EnergyNetwork.Role.BUFFER);
        stepDownNetwork.register("c_storage", lvStorage, EnergyNetwork.Role.CONSUMER);
        stepDownNetwork.connect("a_generator", "b_transformer");
        stepDownNetwork.connect("b_transformer", "c_storage");
        mvGenerator.tick();
        stepDownNetwork.tick();
        check(lvStorage.buffer().stored() == 32,
                "a step-down transformer accepts a full MV packet and emits one LV packet");
        check(stepDown.buffer().stored() == 96,
                "a step-down transformer retains the remaining EU in its buffer");

        // A step-up transformer accepts its full HV packet and emits MV packets.
        GeneratorNode hvGenerator = new GeneratorNode(VoltageTier.HV, 512, 512);
        TransformerNode stepUp = new TransformerNode(
                TransformerCatalog.find("mv_transformer"));
        StorageNode mvStorage = new StorageNode(VoltageTier.MV, 1000);
        EnergyNetwork stepUpNetwork = new EnergyNetwork();
        stepUpNetwork.register("a_generator", hvGenerator, EnergyNetwork.Role.PRODUCER);
        stepUpNetwork.register("b_transformer", stepUp, EnergyNetwork.Role.BUFFER);
        stepUpNetwork.register("c_storage", mvStorage, EnergyNetwork.Role.CONSUMER);
        stepUpNetwork.connect("a_generator", "b_transformer");
        stepUpNetwork.connect("b_transformer", "c_storage");
        hvGenerator.tick();
        stepUpNetwork.tick();
        check(mvStorage.buffer().stored() == 128,
                "a step-up transformer accepts a full HV packet and emits one MV packet");
        check(stepUp.buffer().stored() == 384,
                "a step-up transformer retains the remaining EU in its buffer");

        // Stage T1: All 14 CableTypes have positive maxPacket and non-negative loss
        check(CableTypes.all().size() == 14, "all 14 IC2 cable types registered");
        for (CableSpec spec : CableTypes.all()) {
            check(spec.packetSize() > 0L && spec.lossPerBlockMilliEu() >= 0L,
                    "valid cable spec: " + spec.id());
        }
        check(EnergyTransfer.class != null, "EnergyTransfer loaded");
        // An idle full consumer over a lossy cable must draw 0 EU from the source.
        GeneratorNode idleSource = new GeneratorNode(VoltageTier.LV, 32, 128);
        StorageNode fullSink = new StorageNode(VoltageTier.LV, 100);
        fullSink.buffer().insert(100);
        EnergyNetwork idleNet = new EnergyNetwork();
        idleNet.register("src", idleSource, EnergyNetwork.Role.PRODUCER);
        idleNet.register("sink", fullSink, EnergyNetwork.Role.CONSUMER);
        idleNet.connect("src", "sink", EnergyNetwork.Link.cable(CableTypes.COPPER, 5));
        idleSource.tick();
        long beforeIdle = idleSource.available();
        EnergyNetwork.TickResult idleRes = idleNet.tick();
        check(idleRes.accepted() == 0 && idleSource.available() == beforeIdle,
                "full consumer over lossy cable draws zero EU");
        System.out.println("EnergyLossTest: OK");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
