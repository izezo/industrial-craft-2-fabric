package com.ic2port.fabric.v1206.screen;

import com.ic2port.fabric.v1206.ModBlocks1201;
import com.ic2port.fabric.v1206.special.NukeBlockEntity1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

/** Screen handler aligned to original nuke.xml (1 core slot + 8 ring slots mirroring 1 shared iTNT slot). */
public final class NukeScreenHandler1201 extends ScreenHandler {
    private static final int[][] RING_COORDS = {
            {52, 8}, {106, 8}, {26, 35}, {133, 35},
            {26, 89}, {133, 89}, {52, 116}, {106, 116}
    };
    private static final int CONTAINER_SLOTS = 1 + RING_COORDS.length;

    private final Inventory inventory;
    private final PropertyDelegate properties;

    public NukeScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new SimpleInventory(NukeBlockEntity1201.SIZE), new ArrayPropertyDelegate(2));
    }

    public NukeScreenHandler1201(int syncId, PlayerInventory playerInv,
            Inventory inventory, PropertyDelegate properties) {
        super(ModBlocks1201.NUKE_SCREEN, syncId);
        checkSize(inventory, NukeBlockEntity1201.SIZE);
        checkDataCount(properties, 1);
        this.inventory = inventory;
        this.properties = properties;
        inventory.onOpen(playerInv.player);

        addSlot(new Slot(inventory, NukeBlockEntity1201.FUEL_SLOT, 79, 62) {
            @Override public boolean canInsert(ItemStack stack) {
                return NukeBlockEntity1201.isNuclearFuel(stack);
            }
        });
        for (int i = 0; i < RING_COORDS.length; i++) {
            addSlot(new Slot(inventory, NukeBlockEntity1201.EXPLOSIVE_SLOT, RING_COORDS[i][0], RING_COORDS[i][1]) {
                @Override public boolean canInsert(ItemStack stack) {
                    return NukeBlockEntity1201.isExplosiveItem(stack);
                }
            });
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 137 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, 195));
        }
        addProperties(properties);
    }

    public int blastPower() { return properties.get(0); }
    public int radiationRange() { return properties.size() > 1 ? properties.get(1) : 0; }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        if (index < CONTAINER_SLOTS) {
            if (!insertItem(stack, CONTAINER_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (NukeBlockEntity1201.isNuclearFuel(stack)) {
            if (!insertItem(stack, 0, 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (NukeBlockEntity1201.isExplosiveItem(stack)) {
            if (!insertItem(stack, 1, 2, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return copy;
    }

    @Override
    public boolean canInsertIntoSlot(ItemStack stack, Slot slot) {
        if (slot.id > 1 && slot.id < CONTAINER_SLOTS) return false;
        return super.canInsertIntoSlot(stack, slot);
    }

    @Override
    public boolean canInsertIntoSlot(Slot slot) {
        if (slot.id > 1 && slot.id < CONTAINER_SLOTS) return false;
        return super.canInsertIntoSlot(slot);
    }

    @Override public boolean canUse(PlayerEntity player) { return inventory.canPlayerUse(player); }
    @Override public void onClosed(PlayerEntity player) { super.onClosed(player); inventory.onClose(player); }
}
