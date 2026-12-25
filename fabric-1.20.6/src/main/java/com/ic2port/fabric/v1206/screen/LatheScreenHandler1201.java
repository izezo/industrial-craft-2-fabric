package com.ic2port.fabric.v1206.screen;

import com.ic2port.fabric.v1206.ModBlocks1201;
import com.ic2port.fabric.v1206.machine.TurningTableBlockEntity1201;
import com.ic2port.fabric.v1206.network.Ic2Packets1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;

/** Screen handler for Turning Table (Lathe) minigame. */
public final class LatheScreenHandler1201 extends ScreenHandler implements Ic2Packets1201.ScreenActionTarget {
    private final Inventory inventory;
    private final PropertyDelegate properties;
    private final TurningTableBlockEntity1201 lathe;

    public LatheScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new SimpleInventory(TurningTableBlockEntity1201.SIZE),
                new ArrayPropertyDelegate(7), null);
    }

    public LatheScreenHandler1201(int syncId, PlayerInventory playerInv,
            Inventory inventory, PropertyDelegate properties, TurningTableBlockEntity1201 lathe) {
        super(ModBlocks1201.LATHE_SCREEN, syncId);
        checkSize(inventory, TurningTableBlockEntity1201.SIZE);
        checkDataCount(properties, 7);
        this.inventory = inventory;
        this.properties = properties;
        this.lathe = lathe;
        inventory.onOpen(playerInv.player);

        // Exact guilathe.png slots: [9,11], [9,29], [9,56]
        addSlot(new Slot(inventory, TurningTableBlockEntity1201.BLANK_SLOT, 10, 12) {
            @Override public boolean canInsert(ItemStack stack) {
                return inventory instanceof SimpleInventory
                        ? TurningTableBlockEntity1201.isBlankItem(stack)
                        : inventory.isValid(TurningTableBlockEntity1201.BLANK_SLOT, stack);
            }
        });
        addSlot(new Slot(inventory, TurningTableBlockEntity1201.TOOL_SLOT, 10, 57) {
            @Override public boolean canInsert(ItemStack stack) {
                return inventory instanceof SimpleInventory
                        ? TurningTableBlockEntity1201.isLatheTool(stack)
                        : inventory.isValid(TurningTableBlockEntity1201.TOOL_SLOT, stack);
            }
        });
        addSlot(new Slot(inventory, TurningTableBlockEntity1201.OUTPUT_SLOT, 10, 30) {
            @Override public boolean canInsert(ItemStack stack) { return false; }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, 142));
        }
        addProperties(properties);
    }

    public int profileSegment(int index) {
        return index >= 0 && index < 5 ? properties.get(index) : 5;
    }

    public int kineticBuffer() { return properties.get(5); }
    public int targetRecipe() { return properties.get(6); }

    @Override
    public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (lathe != null && canUse(player)) {
            lathe.handleMachineAction(player, actionId, arg);
        }
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        if (index < 3) {
            if (!insertItem(stack, 3, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            if (slots.get(0).canInsert(stack) && insertItem(stack, 0, 1, false)) moved = true;
            else if (slots.get(1).canInsert(stack) && insertItem(stack, 1, 2, false)) moved = true;
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return copy;
    }

    @Override public boolean canUse(PlayerEntity player) { return inventory.canPlayerUse(player); }
    @Override public void onClosed(PlayerEntity player) { super.onClosed(player); inventory.onClose(player); }
}
