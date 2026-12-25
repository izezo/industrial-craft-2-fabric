package com.ic2port.fabric.v1202.screen;

import com.ic2port.fabric.v1202.ModBlocks1201;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;

/** One input, three outputs and four upgrade slots on both sides of the network. */
public final class MultiOutputScreenHandler1201 extends OreProcessorScreenHandler1201 {
    public MultiOutputScreenHandler1201(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(9), new ArrayPropertyDelegate(11), "ore_washer");
    }

    public MultiOutputScreenHandler1201(int syncId, PlayerInventory playerInventory, PacketByteBuf buf) {
        this(syncId, playerInventory, new SimpleInventory(9), new ArrayPropertyDelegate(11), buf.readString(64));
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
