package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.ModBlocks1201;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.util.PacketByteBuf;
import net.minecraft.container.ArrayPropertyDelegate;
import net.minecraft.container.PropertyDelegate;

/** One input, three outputs and four upgrade slots on both sides of the network. */
public final class MultiOutputScreenHandler1201 extends OreProcessorScreenHandler1201 {
    public MultiOutputScreenHandler1201(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new BasicInventory(9), new ArrayPropertyDelegate(11), "ore_washer");
    }

    public MultiOutputScreenHandler1201(int syncId, PlayerInventory playerInventory, PacketByteBuf buf) {
        this(syncId, playerInventory, new BasicInventory(9), new ArrayPropertyDelegate(11), buf.readString(64));
    }

    public MultiOutputScreenHandler1201(int syncId, PlayerInventory playerInventory,
            Inventory inventory, PropertyDelegate properties) {
        super(ModBlocks1201.MULTI_OUTPUT_SCREEN, syncId, playerInventory, inventory, properties, 3);
    }

    public MultiOutputScreenHandler1201(int syncId, PlayerInventory playerInventory,
            Inventory inventory, PropertyDelegate properties, String machineId) {
        super(ModBlocks1201.MULTI_OUTPUT_SCREEN, syncId, playerInventory, inventory, properties, 3, machineId);
    }
}
