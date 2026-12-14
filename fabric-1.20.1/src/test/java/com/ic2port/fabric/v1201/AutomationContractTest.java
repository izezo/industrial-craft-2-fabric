package com.ic2port.fabric.v1201;

import com.ic2port.core.energy.CableTypes;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyTransfer;
import com.ic2port.core.energy.GeneratorNode;
import com.ic2port.core.energy.StorageNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.fabric.v1201.inventory.SidedAccessPolicy1201;

/**
 * Plain-JVM contract checks. Minecraft classes are deliberately not touched:
 * running the game registries outside Fabric's loader fails, so this test
 * covers the Minecraft-free policy and energy rules the adapter relies on.
 */
public final class AutomationContractTest {
    private static final int DOWN = 0;
    private static final int UP = 1;
    private static final int NORTH = 2;

    public static void main(String[] args) {
        sidedAutomation();
        upgradeCatalog();
        energyGraph();
        System.out.println("AutomationContractTest: OK");
    }

    private static void sidedAutomation() {
        check(SidedAccessPolicy1201.slotsFor(DOWN).length == 1
                        && SidedAccessPolicy1201.slotsFor(DOWN)[0] == SidedAccessPolicy1201.OUTPUT_SLOT,
                "bottom exposes output only");
        check(SidedAccessPolicy1201.slotsFor(NORTH).length == 2,
                "horizontal side exposes input and output");
        check(SidedAccessPolicy1201.slotsFor(-1).length == 0, "null side exposes nothing");
        check(!SidedAccessPolicy1201.canInsert(NORTH, SidedAccessPolicy1201.OUTPUT_SLOT),
                "output rejects insertion");
        check(!SidedAccessPolicy1201.canInsert(DOWN, SidedAccessPolicy1201.INPUT_SLOT),
                "bottom rejects input");
        check(SidedAccessPolicy1201.canInsert(UP, SidedAccessPolicy1201.INPUT_SLOT),
                "top accepts input");
        check(SidedAccessPolicy1201.canExtract(DOWN, SidedAccessPolicy1201.OUTPUT_SLOT),
                "bottom extracts output");
        check(!SidedAccessPolicy1201.canExtract(NORTH, SidedAccessPolicy1201.INPUT_SLOT),
                "input is not extractable");
    }

    private static void energyGraph() {
        // The adapter and the core share one loss model: a packet crossing a
        // cable run is reduced by the run's per-block loss.
        GeneratorNode generator = new GeneratorNode(VoltageTier.LV, 10, 4_000);
        StorageNode storage = new StorageNode(VoltageTier.LV, 40_000);
        EnergyNetwork network = new EnergyNetwork();
        network.register("generator", generator, EnergyNetwork.Role.PRODUCER);
        network.register("storage", storage, EnergyNetwork.Role.BUFFER);
        network.connect("generator", "storage", EnergyNetwork.Link.cable(CableTypes.COPPER, 10));
        for (int tick = 0; tick < 20; tick++) {
            generator.tick();
            network.tick();
        }
        check(storage.buffer().stored() == 160,
                "twenty ten-EU packets over a ten-block copper run deliver 160 EU");

        generator.restoreAvailable(32);
        check(EnergyTransfer.transfer(generator, storage, 32, 32) == 0,
                "a loss equal to the packet delivers nothing");
        check(generator.available() == 32, "an undeliverable packet is refunded to the source");

        generator.restoreAvailable(32);
        long before = storage.buffer().stored();
        check(EnergyTransfer.transfer(generator, storage, 32, 2) == 30,
                "a two-EU loss leaves thirty EU for the destination");
        check(storage.buffer().stored() == before + 30, "the remainder reaches the sink");
    }

    private static void upgradeCatalog() {
        check(UpgradeCatalog.find("ejector_upgrade") != null,
                "item ejector upgrade is registered");
        check(UpgradeCatalog.find("pulling_upgrade") != null,
                "item pulling upgrade is registered");
        check(UpgradeCatalog.find("redstone_signal_inverter_upgrade") != null,
                "redstone signal inverter upgrade is registered");
        check(UpgradeCatalog.find("advanced_fluid_ejector_upgrade") != null,
                "advanced fluid ejector upgrade is registered");
        check(UpgradeCatalog.find("advanced_fluid_pulling_upgrade") != null,
                "advanced fluid pulling upgrade is registered");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
