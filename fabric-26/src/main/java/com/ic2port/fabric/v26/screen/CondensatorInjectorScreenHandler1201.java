package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.reactor.CondensatorInjectorBlockEntity1201;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Screen handler for Reactor Condensator Injectors (rci_rsh / rci_lzh). */
public final class CondensatorInjectorScreenHandler1201 extends AbstractContainerMenu {
    private final Container inventory;
    private final ContainerData properties;

    public CondensatorInjectorScreenHandler1201(int syncId, Inventory playerInv) {
        this(syncId, playerInv, new SimpleContainer(CondensatorInjectorBlockEntity1201.SIZE),
                new SimpleContainerData(5));
    }

    public CondensatorInjectorScreenHandler1201(int syncId, Inventory playerInv,
            Container inventory, ContainerData properties) {
        super(ModBlocks1201.RCI_SCREEN, syncId);
        checkContainerSize(inventory, CondensatorInjectorBlockEntity1201.SIZE);
        checkContainerDataCount(properties, 2);
        this.inventory = inventory;
        this.properties = properties;
        inventory.startOpen(playerInv.player);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                final int slotIdx = row * 3 + col;
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, slotIdx, 62 + col * 18, 17 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) {
                        return container instanceof SimpleContainer
                                ? CondensatorInjectorBlockEntity1201.isRepairItem(isLzh(), stack)
                                : container.canPlaceItem(slotIdx, stack);
                    }
                });
            }
        }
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

    public int repairedTotal() {
        return properties.getCount() > 2
                ? (int) EnergyProperties1201.read32(properties, 0, 2)
                : (properties.get(0) & 0xFFFF);
    }
    public boolean isLzh() { return properties.get(1) != 0; }
    public long energy() {
        return properties.getCount() > 4 ? EnergyProperties1201.read32(properties, 3, 4) : 0L;
    }
    public long energyCapacity() { return CondensatorInjectorBlockEntity1201.EU_CAPACITY; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < CondensatorInjectorBlockEntity1201.SIZE) {
            if (!moveItemStackTo(stack, CondensatorInjectorBlockEntity1201.SIZE, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!slots.get(0).mayPlace(stack)) return ItemStack.EMPTY;
            if (!moveItemStackTo(stack, 0, CondensatorInjectorBlockEntity1201.SIZE, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override public boolean stillValid(Player player) { return inventory.stillValid(player); }
    @Override public void removed(Player player) { super.removed(player); inventory.stopOpen(player); }
}
