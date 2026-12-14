package com.ic2port.core.energy;

/** Minimal dependency-free smoke test; also runnable with plain javac/java. */
public final class EnergyBufferTest {
    public static void main(String[] args) {
        EnergyBuffer buffer = new EnergyBuffer(100);
        check(buffer.insert(120) == 100, "insert is capped");
        check(buffer.stored() == 100, "stored amount");
        check(buffer.extract(40) == 40, "extract amount");
        check(buffer.space() == 40, "free space");
        buffer.extract(100);
        check(buffer.stored() == 0, "empty after extraction");
        buffer.setCapacity(200);
        check(buffer.capacity() == 200, "setCapacity can grow buffer");
        buffer.insert(150);
        buffer.setCapacity(50);
        check(buffer.capacity() == 50 && buffer.stored() == 50, "setCapacity shrinks buffer and clamps stored");

        BufferedEnergyNode node = new BufferedEnergyNode(VoltageTier.LV, 1000);
        check(node.accept(100) == 32, "node respects tier packet limit");
        check(node.offer(100) == 32, "node offer respects tier packet limit");

        GeneratorNode generator = new GeneratorNode(VoltageTier.LV, 20);
        StorageNode storage = new StorageNode(VoltageTier.LV, 1000);
        generator.tick(false);
        check(generator.available() == 0, "disabled generator does not produce");
        generator.tick();
        check(EnergyTransfer.transfer(generator, storage, 100) == 20, "generator transfers production");
        check(storage.buffer().stored() == 20, "storage receives production");

        StorageNode nearlyFull = new StorageNode(VoltageTier.LV, 5);
        generator.tick();
        check(EnergyTransfer.transfer(generator, nearlyFull, 100) == 5, "partial destination acceptance");
        check(generator.available() == 15, "partial transfer refunds the source");

        generator.restoreAvailable(Long.MAX_VALUE);
        check(generator.available() == generator.packetLimit(), "restored generator energy is bounded");
        generator.restoreAvailable(-10);
        check(generator.available() == 0, "negative restored energy is clamped");

        GeneratorNode bufferedGenerator = new GeneratorNode(VoltageTier.LV, 20, 1000);
        bufferedGenerator.tick();
        bufferedGenerator.tick();
        check(bufferedGenerator.available() == 40, "generator stores energy above one packet");
        check(bufferedGenerator.offer(100) == 32, "generator still emits one packet");
        GeneratorNode saturatingGenerator = new GeneratorNode(VoltageTier.LV, Long.MAX_VALUE, Long.MAX_VALUE);
        saturatingGenerator.tick();
        check(saturatingGenerator.available() == Long.MAX_VALUE, "generator production saturates without overflow");

        StorageNode receiver = new StorageNode(VoltageTier.LV, 1000);
        generator.restoreAvailable(32);
        check(EnergyTransfer.transfer(generator, receiver, 8) == 8, "requested transfer is capped by request");
        check(generator.available() == 24 && receiver.buffer().stored() == 8, "requested transfer preserves remainder");
        checkThrows(() -> node.offer(-1), "negative offer is rejected");
        checkThrows(() -> node.accept(-1), "negative acceptance is rejected");
        System.out.println("EnergyBufferTest: OK");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void checkThrows(Runnable action, String message) {
        try {
            action.run();
            throw new AssertionError(message);
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }
}
