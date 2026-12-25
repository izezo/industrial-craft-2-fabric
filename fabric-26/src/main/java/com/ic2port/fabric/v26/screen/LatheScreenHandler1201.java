package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.machine.TurningTableBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Screen handler for Turning Table (Lathe) minigame. */
public final class LatheScreenHandler1201 extends AbstractContainerMenu implements Ic2Packets1201.ScreenActionTarget {
    private final Container inventory;
    private final ContainerData properties;
    private final TurningTableBlockEntity1201 lathe;

    public LatheScreenHandler1201(int syncId, Inventory playerInv) {
        this(syncId, playerInv, new SimpleContainer(TurningTableBlockEntity1201.SIZE),
                new SimpleContainerData(7), null);
    }

    public LatheScreenHandler1201(int syncId, Inventory playerInv,
            Container inventory, ContainerData properties, TurningTableBlockEntity1201 lathe) {
        super(ModBlocks1201.LATHE_SCREEN, syncId);
        checkContainerSize(inventory, TurningTableBlockEntity1201.SIZE);
        checkContainerDataCount(properties, 7);
        this.inventory = inventory;
        this.properties = properties;
        this.lathe = lathe;
        inventory.startOpen(playerInv.player);

        // Exact guilathe.png slots: [9,11], [9,29], [9,56]
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, TurningTableBlockEntity1201.BLANK_SLOT, 10, 12) {
            @Override public boolean mayPlace(ItemStack stack) {
                return container instanceof SimpleContainer
                        ? TurningTableBlockEntity1201.isBlankItem(stack)
                        : container.canPlaceItem(TurningTableBlockEntity1201.BLANK_SLOT, stack);
            }
        });
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, TurningTableBlockEntity1201.TOOL_SLOT, 10, 57) {
            @Override public boolean mayPlace(ItemStack stack) {
                return container instanceof SimpleContainer
                        ? TurningTableBlockEntity1201.isLatheTool(stack)
                        : container.canPlaceItem(TurningTableBlockEntity1201.TOOL_SLOT, stack);
            }
        });
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, TurningTableBlockEntity1201.OUTPUT_SLOT, 10, 30) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col, 8 + col * 18, 142));
        }
        addDataSlots(properties);
    }

    public int profileSegment(int index) {
        return index >= 0 && index < 5 ? properties.get(index) : 5;
    }

    public int kineticBuffer() { return properties.get(5); }
    public int targetRecipe() { return properties.get(6); }

    @Override
    public void handleScreenAction(ServerPlayer player, int actionId, int arg) {
        if (lathe != null && stillValid(player)) {
            lathe.handleMachineAction(player, actionId, arg);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < 3) {
            if (!moveItemStackTo(stack, 3, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            if (slots.get(0).mayPlace(stack) && moveItemStackTo(stack, 0, 1, false)) moved = true;
            else if (slots.get(1).mayPlace(stack) && moveItemStackTo(stack, 1, 2, false)) moved = true;
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override public boolean stillValid(Player player) { return inventory.stillValid(player); }
    @Override public void removed(Player player) { super.removed(player); inventory.stopOpen(player); }
}
