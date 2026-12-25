package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.special.NukeBlockEntity1201;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Screen handler aligned to original nuke.xml (1 core slot + 8 ring slots mirroring 1 shared iTNT slot). */
public final class NukeScreenHandler1201 extends AbstractContainerMenu {
    private static final int[][] RING_COORDS = {
            {52, 8}, {106, 8}, {26, 35}, {133, 35},
            {26, 89}, {133, 89}, {52, 116}, {106, 116}
    };
    private static final int CONTAINER_SLOTS = 1 + RING_COORDS.length;

    private final Container inventory;
    private final ContainerData properties;

    public NukeScreenHandler1201(int syncId, Inventory playerInv) {
        this(syncId, playerInv, new SimpleContainer(NukeBlockEntity1201.SIZE), new SimpleContainerData(2));
    }

    public NukeScreenHandler1201(int syncId, Inventory playerInv,
            Container inventory, ContainerData properties) {
        super(ModBlocks1201.NUKE_SCREEN, syncId);
        checkContainerSize(inventory, NukeBlockEntity1201.SIZE);
        checkContainerDataCount(properties, 1);
        this.inventory = inventory;
        this.properties = properties;
        inventory.startOpen(playerInv.player);

        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, NukeBlockEntity1201.FUEL_SLOT, 79, 62) {
            @Override public boolean mayPlace(ItemStack stack) {
                return NukeBlockEntity1201.isNuclearFuel(stack);
            }
        });
        for (int i = 0; i < RING_COORDS.length; i++) {
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, NukeBlockEntity1201.EXPLOSIVE_SLOT, RING_COORDS[i][0], RING_COORDS[i][1]) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return NukeBlockEntity1201.isExplosiveItem(stack);
                }
            });
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col + row * 9 + 9, 8 + col * 18, 137 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col, 8 + col * 18, 195));
        }
        addDataSlots(properties);
    }

    public int blastPower() { return properties.get(0); }
    public int radiationRange() { return properties.getCount() > 1 ? properties.get(1) : 0; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < CONTAINER_SLOTS) {
            if (!moveItemStackTo(stack, CONTAINER_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (NukeBlockEntity1201.isNuclearFuel(stack)) {
            if (!moveItemStackTo(stack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (NukeBlockEntity1201.isExplosiveItem(stack)) {
            if (!moveItemStackTo(stack, 1, 2, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        if (slot.index > 1 && slot.index < CONTAINER_SLOTS) return false;
        return super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean canDragTo(Slot slot) {
        if (slot.index > 1 && slot.index < CONTAINER_SLOTS) return false;
        return super.canDragTo(slot);
    }

    @Override public boolean stillValid(Player player) { return inventory.stillValid(player); }
    @Override public void removed(Player player) { super.removed(player); inventory.stopOpen(player); }
}
