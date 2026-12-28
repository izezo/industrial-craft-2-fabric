package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.ModBlocks1201;
import com.ic2port.fabric.v115.machine.TurningTableBlockEntity1201;
import com.ic2port.fabric.v115.network.Ic2Packets1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.container.ArrayPropertyDelegate;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.container.Container;
import net.minecraft.container.Slot;
import net.minecraft.server.network.ServerPlayerEntity;

/** Screen handler for Turning Table (Lathe) minigame. */
public final class LatheScreenHandler1201 extends Container implements Ic2Packets1201.ScreenActionTarget {
    private final Inventory inventory;
    private final PropertyDelegate properties;
    private final TurningTableBlockEntity1201 lathe;

    public LatheScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new BasicInventory(TurningTableBlockEntity1201.SIZE),
                new ArrayPropertyDelegate(7), null);
    }

    public LatheScreenHandler1201(int syncId, PlayerInventory playerInv,
            Inventory inventory, PropertyDelegate properties, TurningTableBlockEntity1201 lathe) {
        super(ModBlocks1201.LATHE_SCREEN, syncId);
        checkContainerSize(inventory, TurningTableBlockEntity1201.SIZE);
        checkContainerDataCount(properties, 7);
        this.inventory = inventory;
        this.properties = properties;
        this.lathe = lathe;
        inventory.onInvOpen(playerInv.player);

        // Exact guilathe.png slots: [9,11], [9,29], [9,56]
        addSlot(new Slot(inventory, TurningTableBlockEntity1201.BLANK_SLOT, 10, 12) {
            @Override public boolean canInsert(ItemStack stack) {
                return inventory instanceof BasicInventory
                        ? TurningTableBlockEntity1201.isBlankItem(stack)
                        : inventory.isValidInvStack(TurningTableBlockEntity1201.BLANK_SLOT, stack);
            }
        });
        addSlot(new Slot(inventory, TurningTableBlockEntity1201.TOOL_SLOT, 10, 57) {
            @Override public boolean canInsert(ItemStack stack) {
                return inventory instanceof BasicInventory
                        ? TurningTableBlockEntity1201.isLatheTool(stack)
                        : inventory.isValidInvStack(TurningTableBlockEntity1201.TOOL_SLOT, stack);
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
    public ItemStack transferSlot(PlayerEntity player, int index) {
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

    @Override public boolean canUse(PlayerEntity player) { return inventory.canPlayerUseInv(player); }
    @Override public void close(PlayerEntity player) { super.close(player); inventory.onInvClose(player); }
}
