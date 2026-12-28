package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.ModBlocks1201;
import com.ic2port.fabric.v115.item.ContainmentBoxItem1201;
import com.ic2port.fabric.v115.radiation.RadiationStatusEffect1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.container.Container;
import net.minecraft.container.Slot;
import net.minecraft.container.SlotActionType;

/** Screen handler for the 12-slot portable Containment Box. */
public final class ContainmentBoxScreenHandler1201 extends Container {
    private final Inventory inventory;
    private final ItemStack hostStack;

    public ContainmentBoxScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new BasicInventory(ContainmentBoxItem1201.SLOTS), ItemStack.EMPTY);
    }

    public ContainmentBoxScreenHandler1201(int syncId, PlayerInventory playerInv, Inventory inventory) {
        this(syncId, playerInv, inventory, ItemStack.EMPTY);
    }

    public ContainmentBoxScreenHandler1201(int syncId, PlayerInventory playerInv, Inventory inventory, ItemStack hostStack) {
        super(ModBlocks1201.CONTAINMENT_BOX_SCREEN, syncId);
        checkContainerSize(inventory, ContainmentBoxItem1201.SLOTS);
        this.inventory = inventory;
        this.hostStack = hostStack == null ? ItemStack.EMPTY : hostStack;
        inventory.onInvOpen(playerInv.player);

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 4; col++) {
                addSlot(new Slot(inventory, col + row * 4, 53 + col * 18, 19 + row * 18) {
                    @Override public boolean canInsert(ItemStack stack) {
                        return !(stack.getItem() instanceof ContainmentBoxItem1201)
                                && RadiationStatusEffect1201.isRadioactiveItem(stack);
                    }
                });
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18) {
                    @Override public boolean canTakeItems(PlayerEntity player) {
                        return !isHeldHost(player, getStack());
                    }
                });
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, 142) {
                @Override public boolean canTakeItems(PlayerEntity player) {
                    return !isHeldHost(player, getStack());
                }
            });
        }
    }

    private boolean isHeldHost(PlayerEntity player, ItemStack stack) {
        if (stack.isEmpty() || player == null) return false;
        if (!hostStack.isEmpty()) return stack == hostStack;
        return stack.getItem() instanceof ContainmentBoxItem1201
                && (stack == player.getMainHandStack() || stack == player.getOffHandStack());
    }

    @Override
    public ItemStack onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        if (actionType == SlotActionType.SWAP) {
            if (button == 40 && isHeldHost(player, player.getOffHandStack())) {
                return ItemStack.EMPTY;
            }
            if (button >= 0 && button < 9 && isHeldHost(player, player.inventory.getInvStack(button))) {
                return ItemStack.EMPTY;
            }
        }
        if (slotIndex >= 0 && slotIndex < slots.size()
                && isHeldHost(player, slots.get(slotIndex).getStack())) {
            return ItemStack.EMPTY;
        }
        return super.onSlotClick(slotIndex, button, actionType, player);
    }

    @Override
    public ItemStack transferSlot(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        if (index >= ContainmentBoxItem1201.SLOTS && isHeldHost(player, stack)) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = stack.copy();
        if (index < ContainmentBoxItem1201.SLOTS) {
            if (!insertItem(stack, ContainmentBoxItem1201.SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!slots.get(0).canInsert(stack)) return ItemStack.EMPTY;
            if (!insertItem(stack, 0, ContainmentBoxItem1201.SLOTS, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return copy;
    }

    @Override public boolean canUse(PlayerEntity player) {
        if (player == null || !player.isAlive() || !inventory.canPlayerUseInv(player)) return false;
        if (!hostStack.isEmpty()) {
            return player.getMainHandStack() == hostStack || player.getOffHandStack() == hostStack;
        }
        return player.getMainHandStack().getItem() instanceof ContainmentBoxItem1201
                || player.getOffHandStack().getItem() instanceof ContainmentBoxItem1201;
    }
    @Override public void close(PlayerEntity player) { super.close(player); inventory.onInvClose(player); }
}
