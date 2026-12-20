package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.ModBlocks1201;
import com.ic2port.fabric.v1201.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v1201.network.Ic2Packets1201;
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
import net.minecraft.item.BlockItem;
import net.minecraft.registry.Registries;

/** Screen handler for standard Miner and Advanced Miner (28 slots + mode toggles). */
public final class MinerScreenHandler1201 extends ScreenHandler implements Ic2Packets1201.ScreenActionTarget {
    public static final int SLOTS = MinerBlockEntity1201.SIZE;
    private final Inventory inventory;
    private final PropertyDelegate properties;
    private final MinerBlockEntity1201 miner;

    public MinerScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new SimpleInventory(SLOTS), new ArrayPropertyDelegate(8), null);
    }

    public MinerScreenHandler1201(int syncId, PlayerInventory playerInv,
            Inventory inventory, PropertyDelegate properties, MinerBlockEntity1201 miner) {
        super(ModBlocks1201.MINER_SCREEN, syncId);
        checkSize(inventory, SLOTS);
        checkDataCount(properties, 5);
        this.inventory = inventory;
        this.properties = properties;
        this.miner = miner;
        inventory.onOpen(playerInv.player);

        // Tool/supply slots (0..3): drill, scanner, pipes, filler
        for (int i = 0; i < 4; i++) {
            int slotIndex = i;
            int sx = 8 + i * 18;
            addSlot(new Slot(inventory, slotIndex, sx, 22) {
                @Override public boolean isEnabled() {
                    return !isAdvanced() || slotIndex == MinerBlockEntity1201.SCANNER_SLOT;
                }
                @Override public boolean canInsert(ItemStack stack) {
                    return isEnabled() && isSlotValid(slotIndex, stack, isAdvanced());
                }
            });
        }
        // Output slots (4..12) in 3x3 grid
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                addSlot(new Slot(inventory, 4 + r * 3 + c, 116 + c * 18, 20 + r * 18) {
                    @Override public boolean canInsert(ItemStack stack) { return false; }
                });
            }
        }
        // Filter slots (13..27): row 1 (8) at y=76, row 2 (7) at y=94
        for (int i = 0; i < MinerBlockEntity1201.FILTER_COUNT; i++) {
            int slotIndex = MinerBlockEntity1201.FILTER_START + i;
            int row = i < 8 ? 0 : 1;
            int col = i < 8 ? i : (i - 8);
            addSlot(new Slot(inventory, slotIndex, 8 + col * 18, 76 + row * 18) {
                @Override public boolean isEnabled() { return isAdvanced(); }
                @Override public boolean canInsert(ItemStack stack) {
                    return isEnabled() && isSlotValid(slotIndex, stack, isAdvanced());
                }
            });
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 123 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, 181));
        }
        addProperties(properties);
    }

    public long energy() {
        return properties.size() > 5
                ? EnergyProperties1201.read32(properties, 0, 5)
                : (properties.get(0) & 0xFFFFL);
    }
    public long energyCapacity() {
        return properties.size() > 7
                ? Math.max(1L, EnergyProperties1201.read32(properties, 6, 7))
                : (isAdvanced() ? 4000L : 800L);
    }
    public int currentY() { return properties.get(1); }
    public boolean silkTouch() { return properties.get(2) != 0; }
    public boolean blacklist() { return properties.get(3) != 0; }
    public boolean isAdvanced() { return properties.get(4) != 0; }

    @Override
    public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (miner != null && canUse(player)) {
            miner.handleMachineAction(player, actionId, arg);
        }
    }

    public static boolean isSlotValid(int slot, ItemStack stack, boolean advanced) {
        if (stack.isEmpty()) return false;
        String path = Registries.ITEM.getId(stack.getItem()).getPath();
        if (slot == MinerBlockEntity1201.DRILL_SLOT) return !advanced && path.contains("drill");
        if (slot == MinerBlockEntity1201.SCANNER_SLOT) {
            return path.equals("od_scanner") || path.equals("ov_scanner") || path.equals("advanced_scanner");
        }
        if (slot == MinerBlockEntity1201.PIPE_SLOT) return !advanced && path.equals("mining_pipe");
        if (slot == MinerBlockEntity1201.FILLER_SLOT) {
            return !advanced && stack.getItem() instanceof BlockItem;
        }
        if (slot >= MinerBlockEntity1201.FILTER_START
                && slot < MinerBlockEntity1201.FILTER_START + MinerBlockEntity1201.FILTER_COUNT) {
            return advanced && stack.getItem() instanceof BlockItem;
        }
        return false;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        if (index < SLOTS) {
            if (!insertItem(stack, SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            if (isAdvanced() && slots.get(MinerBlockEntity1201.SCANNER_SLOT).canInsert(stack)
                    && insertItem(stack, MinerBlockEntity1201.SCANNER_SLOT, MinerBlockEntity1201.SCANNER_SLOT + 1, false)) {
                moved = true;
            }
            int start = isAdvanced() ? MinerBlockEntity1201.FILTER_START : 0;
            int end = isAdvanced() ? MinerBlockEntity1201.FILTER_START + MinerBlockEntity1201.FILTER_COUNT : 4;
            for (int target = start; !moved && target < end; target++) {
                if (slots.get(target).canInsert(stack) && insertItem(stack, target, target + 1, false)) {
                    moved = true;
                    break;
                }
            }
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return copy;
    }

    @Override public boolean canUse(PlayerEntity player) { return inventory.canPlayerUse(player); }
    @Override public void onClosed(PlayerEntity player) { super.onClosed(player); inventory.onClose(player); }
}
