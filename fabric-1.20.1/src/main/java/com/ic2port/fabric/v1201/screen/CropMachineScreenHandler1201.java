package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.ModBlocks1201;
import com.ic2port.fabric.v1201.crop.CropMachineBlockEntity1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

/** Screen handler for Crop Harvester and Crop Matron (16 slots + water/EU gauges). */
public final class CropMachineScreenHandler1201 extends ScreenHandler {
    public static final int SLOTS = CropMachineBlockEntity1201.INVENTORY_SIZE;
    private final Inventory inventory;
    private final PropertyDelegate properties;

    public CropMachineScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new SimpleInventory(SLOTS), new ArrayPropertyDelegate(7));
    }

    public CropMachineScreenHandler1201(int syncId, PlayerInventory playerInv,
            Inventory inventory, PropertyDelegate properties) {
        super(ModBlocks1201.CROP_MACHINE_SCREEN, syncId);
        checkSize(inventory, SLOTS);
        checkDataCount(properties, 4);
        this.inventory = inventory;
        this.properties = properties;
        inventory.onOpen(playerInv.player);

        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 8; c++) {
                int idx = r * 8 + c;
                addSlot(new Slot(inventory, idx, 16 + c * 18, 28 + r * 18) {
                    @Override public boolean canInsert(ItemStack stack) {
                        if (!isMatron()) return false;
                        if (inventory instanceof SimpleInventory) {
                            return CropMachineBlockEntity1201.isSupplyItem(stack);
                        }
                        return inventory.isValid(idx, stack);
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

    public long energy() {
        return properties.size() > 4
                ? EnergyProperties1201.read32(properties, 0, 4)
                : (properties.get(0) & 0xFFFFL);
    }
    public long energyCapacity() {
        return properties.size() > 6
                ? Math.max(1L, EnergyProperties1201.read32(properties, 5, 6))
                : 4000L;
    }
    public int waterMb() { return properties.get(1); }
    public int waterCapMb() { return Math.max(1, properties.get(2)); }
    public boolean isMatron() { return properties.get(3) != 0; }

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
            for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
                for (int i = 0; i < SLOTS && !stack.isEmpty(); i++) {
                    Slot dst = slots.get(i);
                    if (!dst.isEnabled() || !dst.canInsert(stack)) continue;
                    ItemStack cur = dst.getStack();
                    int limit = Math.min(dst.getMaxItemCount(stack), stack.getMaxCount());
                    if (pass == 0 && !cur.isEmpty() && ItemStack.canCombine(cur, stack) && cur.getCount() < limit) {
                        int add = Math.min(stack.getCount(), limit - cur.getCount());
                        cur.increment(add);
                        stack.decrement(add);
                        dst.markDirty();
                        moved = true;
                    } else if (pass == 1 && cur.isEmpty()) {
                        int add = Math.min(stack.getCount(), limit);
                        dst.setStack(stack.split(add));
                        moved = true;
                    }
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
