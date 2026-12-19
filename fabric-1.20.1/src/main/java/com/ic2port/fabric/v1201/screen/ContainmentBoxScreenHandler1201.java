package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.ModBlocks1201;
import com.ic2port.fabric.v1201.item.ContainmentBoxItem1201;
import com.ic2port.fabric.v1201.radiation.RadiationStatusEffect1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

/** Screen handler for the 12-slot portable Containment Box. */
public final class ContainmentBoxScreenHandler1201 extends ScreenHandler {
    private final Inventory inventory;

    public ContainmentBoxScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new SimpleInventory(ContainmentBoxItem1201.SLOTS));
    }

    public ContainmentBoxScreenHandler1201(int syncId, PlayerInventory playerInv, Inventory inventory) {
        super(ModBlocks1201.CONTAINMENT_BOX_SCREEN, syncId);
        checkSize(inventory, ContainmentBoxItem1201.SLOTS);
        this.inventory = inventory;
        inventory.onOpen(playerInv.player);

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
                        ItemStack s = getStack();
                        return !(s.getItem() instanceof ContainmentBoxItem1201
                                && (s == player.getMainHandStack() || s == player.getOffHandStack()));
                    }
                });
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, 142) {
                @Override public boolean canTakeItems(PlayerEntity player) {
                    ItemStack s = getStack();
                    return !(s.getItem() instanceof ContainmentBoxItem1201
                            && (s == player.getMainHandStack() || s == player.getOffHandStack()));
                }
            });
        }
    }

    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        if (actionType == SlotActionType.SWAP) {
            if (button == 40 && player.getOffHandStack().getItem() instanceof ContainmentBoxItem1201) {
                return;
            }
            if (button >= 0 && button < 9) {
                ItemStack hotbar = player.getInventory().getStack(button);
                if (hotbar.getItem() instanceof ContainmentBoxItem1201
                        && (hotbar == player.getMainHandStack() || hotbar == player.getOffHandStack())) {
                    return;
                }
            }
        }
        if (slotIndex >= 0 && slotIndex < slots.size()) {
            ItemStack s = slots.get(slotIndex).getStack();
            if (s.getItem() instanceof ContainmentBoxItem1201
                    && (s == player.getMainHandStack() || s == player.getOffHandStack())) {
                return;
            }
        }
        super.onSlotClick(slotIndex, button, actionType, player);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        if (index >= ContainmentBoxItem1201.SLOTS && stack.getItem() instanceof ContainmentBoxItem1201
                && player != null && (stack == player.getMainHandStack() || stack == player.getOffHandStack())) {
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
        return player != null && player.isAlive() && inventory.canPlayerUse(player)
                && (player.getMainHandStack().getItem() instanceof ContainmentBoxItem1201
                || player.getOffHandStack().getItem() instanceof ContainmentBoxItem1201);
    }
    @Override public void onClosed(PlayerEntity player) { super.onClosed(player); inventory.onClose(player); }
}
