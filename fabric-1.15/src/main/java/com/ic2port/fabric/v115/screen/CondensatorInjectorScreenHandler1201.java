package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.ModBlocks1201;
import com.ic2port.fabric.v115.reactor.CondensatorInjectorBlockEntity1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.container.ArrayPropertyDelegate;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.container.Container;
import net.minecraft.container.Slot;

/** Screen handler for Reactor Condensator Injectors (rci_rsh / rci_lzh). */
public final class CondensatorInjectorScreenHandler1201 extends Container {
    private final Inventory inventory;
    private final PropertyDelegate properties;

    public CondensatorInjectorScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new BasicInventory(CondensatorInjectorBlockEntity1201.SIZE),
                new ArrayPropertyDelegate(5));
    }

    public CondensatorInjectorScreenHandler1201(int syncId, PlayerInventory playerInv,
            Inventory inventory, PropertyDelegate properties) {
        super(ModBlocks1201.RCI_SCREEN, syncId);
        checkContainerSize(inventory, CondensatorInjectorBlockEntity1201.SIZE);
        checkContainerDataCount(properties, 2);
        this.inventory = inventory;
        this.properties = properties;
        inventory.onInvOpen(playerInv.player);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                final int slotIdx = row * 3 + col;
                addSlot(new Slot(inventory, slotIdx, 62 + col * 18, 17 + row * 18) {
                    @Override public boolean canInsert(ItemStack stack) {
                        return inventory instanceof BasicInventory
                                ? CondensatorInjectorBlockEntity1201.isRepairItem(isLzh(), stack)
                                : inventory.isValidInvStack(slotIdx, stack);
                    }
                });
            }
        }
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

    public int repairedTotal() {
        return properties.size() > 2
                ? (int) EnergyProperties1201.read32(properties, 0, 2)
                : (properties.get(0) & 0xFFFF);
    }
    public boolean isLzh() { return properties.get(1) != 0; }
    public long energy() {
        return properties.size() > 4 ? EnergyProperties1201.read32(properties, 3, 4) : 0L;
    }
    public long energyCapacity() { return CondensatorInjectorBlockEntity1201.EU_CAPACITY; }

    @Override
    public ItemStack transferSlot(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        if (index < CondensatorInjectorBlockEntity1201.SIZE) {
            if (!insertItem(stack, CondensatorInjectorBlockEntity1201.SIZE, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!slots.get(0).canInsert(stack)) return ItemStack.EMPTY;
            if (!insertItem(stack, 0, CondensatorInjectorBlockEntity1201.SIZE, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return copy;
    }

    @Override public boolean canUse(PlayerEntity player) { return inventory.canPlayerUseInv(player); }
    @Override public void close(PlayerEntity player) { super.close(player); inventory.onInvClose(player); }
}
