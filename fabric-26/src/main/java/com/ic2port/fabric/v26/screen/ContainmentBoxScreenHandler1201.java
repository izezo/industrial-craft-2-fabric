package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.item.ContainmentBoxItem1201;
import com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Screen handler for the 12-slot portable Containment Box. */
public final class ContainmentBoxScreenHandler1201 extends AbstractContainerMenu {
    private final Container inventory;
    private final ItemStack hostStack;

    public ContainmentBoxScreenHandler1201(int syncId, Inventory playerInv) {
        this(syncId, playerInv, new SimpleContainer(ContainmentBoxItem1201.SLOTS), ItemStack.EMPTY);
    }

    public ContainmentBoxScreenHandler1201(int syncId, Inventory playerInv, Container inventory) {
        this(syncId, playerInv, inventory, ItemStack.EMPTY);
    }

    public ContainmentBoxScreenHandler1201(int syncId, Inventory playerInv, Container inventory, ItemStack hostStack) {
        super(ModBlocks1201.CONTAINMENT_BOX_SCREEN, syncId);
        checkContainerSize(inventory, ContainmentBoxItem1201.SLOTS);
        this.inventory = inventory;
        this.hostStack = hostStack == null ? ItemStack.EMPTY : hostStack;
        inventory.startOpen(playerInv.player);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 4; col++) {
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, col + row * 4, 53 + col * 18, 19 + row * 18) {
                    @Override public boolean mayPlace(ItemStack stack) {
                        return !(stack.getItem() instanceof ContainmentBoxItem1201)
                                && RadiationStatusEffect1201.isRadioactiveItem(stack);
                    }
                });
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18) {
                    @Override public boolean mayPickup(Player player) {
                        return !isHeldHost(player, getItem());
                    }
                });
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col, 8 + col * 18, 142) {
                @Override public boolean mayPickup(Player player) {
                    return !isHeldHost(player, getItem());
                }
            });
        }
    }

    private boolean isHeldHost(Player player, ItemStack stack) {
        if (stack.isEmpty() || player == null) return false;
        if (!hostStack.isEmpty()) return stack == hostStack;
        return stack.getItem() instanceof ContainmentBoxItem1201
                && (stack == player.getMainHandItem() || stack == player.getOffhandItem());
    }

    @Override
    public void clicked(int slotIndex, int button, ContainerInput actionType, Player player) {
        if (actionType == ContainerInput.SWAP) {
            if (button == 40 && isHeldHost(player, player.getOffhandItem())) {
                return;
            }
            if (button >= 0 && button < 9 && isHeldHost(player, player.getInventory().getItem(button))) {
                return;
            }
        }
        if (slotIndex >= 0 && slotIndex < slots.size()
                && isHeldHost(player, slots.get(slotIndex).getItem())) {
            return;
        }
        super.clicked(slotIndex, button, actionType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        if (index >= ContainmentBoxItem1201.SLOTS && isHeldHost(player, stack)) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = stack.copy();
        if (index < ContainmentBoxItem1201.SLOTS) {
            if (!moveItemStackTo(stack, ContainmentBoxItem1201.SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!slots.get(0).mayPlace(stack)) return ItemStack.EMPTY;
            if (!moveItemStackTo(stack, 0, ContainmentBoxItem1201.SLOTS, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override public boolean stillValid(Player player) {
        if (player == null || !player.isAlive() || !inventory.stillValid(player)) return false;
        if (!hostStack.isEmpty()) {
            return player.getMainHandItem() == hostStack || player.getOffhandItem() == hostStack;
        }
        return player.getMainHandItem().getItem() instanceof ContainmentBoxItem1201
                || player.getOffhandItem().getItem() instanceof ContainmentBoxItem1201;
    }
    @Override public void removed(Player player) { super.removed(player); inventory.stopOpen(player); }
}
