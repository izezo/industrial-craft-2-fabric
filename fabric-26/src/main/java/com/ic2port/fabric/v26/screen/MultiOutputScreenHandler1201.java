package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.ModBlocks1201;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;

/** One input, three outputs and four upgrade slots on both sides of the network. */
public final class MultiOutputScreenHandler1201 extends OreProcessorScreenHandler1201 {
    public MultiOutputScreenHandler1201(int syncId, Inventory playerInventory) {
        this(syncId, playerInventory, new SimpleContainer(9), new SimpleContainerData(11), "ore_washer");
    }

    public MultiOutputScreenHandler1201(int syncId, Inventory playerInventory, String machineId) {
        this(syncId, playerInventory, new SimpleContainer(9), new SimpleContainerData(11), machineId);
    }

    public MultiOutputScreenHandler1201(int syncId, Inventory playerInventory,
            Container inventory, ContainerData properties) {
        super(ModBlocks1201.MULTI_OUTPUT_SCREEN, syncId, playerInventory, inventory, properties, 3);
    }

    public MultiOutputScreenHandler1201(int syncId, Inventory playerInventory,
            Container inventory, ContainerData properties, String machineId) {
        super(ModBlocks1201.MULTI_OUTPUT_SCREEN, syncId, playerInventory, inventory, properties, 3, machineId);
    }
}
