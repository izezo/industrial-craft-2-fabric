package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.ModBlocks1201;
import com.ic2port.fabric.v1201.machine.LogisticsBlockEntity1201;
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
import net.minecraft.screen.slot.SlotActionType;

/** Screen handler for IC2 logistics, batch crafter, fluid distributor/regulator, Energy-O-Mat and Chunk Loader. */
public final class LogisticsScreenHandler1201 extends ScreenHandler implements Ic2Packets1201.ScreenActionTarget {
    public static final int SLOTS = LogisticsBlockEntity1201.SIZE;
    public static final int DISPLAY_SLOTS = 27;
    private final Inventory inventory;
    private final PropertyDelegate properties;
    private final LogisticsBlockEntity1201 entity;

    public LogisticsScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new SimpleInventory(SLOTS), new ArrayPropertyDelegate(13), null);
    }

    public LogisticsScreenHandler1201(int syncId, PlayerInventory playerInv,
            Inventory inventory, PropertyDelegate properties, LogisticsBlockEntity1201 entity) {
        super(ModBlocks1201.LOGISTICS_SCREEN, syncId);
        checkSize(inventory, DISPLAY_SLOTS);
        checkDataCount(properties, 5);
        this.inventory = inventory;
        this.properties = properties;
        this.entity = entity;
        inventory.onOpen(playerInv.player);

        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                int idx = r * 9 + c;
                addSlot(new Slot(inventory, idx, 8 + c * 18, 20 + r * 18) {
                    @Override public boolean isEnabled() {
                        int k = machineKind();
                        if (k == 4 || k == 5) return false;
                        if (k == 1) return idx < 19;
                        if (k == 2) return idx < 2;
                        if (k == 3) return idx < 9 || (idx >= 18 && idx < 25);
                        if (k == 6) return idx < 9;
                        return true;
                    }
                    @Override public boolean canInsert(ItemStack stack) {
                        return isEnabled() && (machineKind() != 3 || idx < 9) && inventory.isValid(idx, stack);
                    }
                    @Override public boolean canTakeItems(PlayerEntity player) {
                        return machineKind() != 3 || idx < 9;
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 104 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, 162));
        }
        addProperties(properties);
    }

    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        if (machineKind() == 3 && slotIndex >= 18 && slotIndex < 25) {
            ItemStack cursor = getCursorStack();
            if (entity != null) {
                entity.setSortFilter(selectedSortDir(), slotIndex - 18, cursor);
            } else {
                inventory.setStack(slotIndex, cursor.isEmpty() ? ItemStack.EMPTY : cursor.copyWithCount(1));
            }
            return;
        }
        super.onSlotClick(slotIndex, button, actionType, player);
    }

    public long energy() {
        return properties.size() > 5
                ? EnergyProperties1201.read32(properties, 0, 5)
                : (properties.get(0) & 0xFFFFL);
    }
    public long energyCapacity() {
        return properties.size() > 7
                ? Math.max(1L, EnergyProperties1201.read32(properties, 6, 7))
                : 800L;
    }
    public int fluidMb() { return properties.get(1); }
    public boolean concentrateMode() { return properties.get(2) != 0; }
    public int regulatorRateMb() { return properties.get(3); }
    public int chunkRadius() { return properties.get(4); }
    public int fluidRawId() { return properties.size() > 8 ? properties.get(8) : 0; }
    public int machineKind() { return properties.size() > 9 ? properties.get(9) : 0; }
    public int selectedSortDir() { return properties.size() > 10 ? properties.get(10) : 0; }
    public int defaultSortDir() { return properties.size() > 11 ? properties.get(11) : 0; }
    public int euPerTradeK() { return properties.size() > 12 ? Math.max(1, properties.get(12)) : 10; }

    @Override
    public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (entity != null && canUse(player)) {
            entity.handleMachineAction(player, actionId, arg);
        }
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        if (index < DISPLAY_SLOTS) {
            if (machineKind() == 3 && index >= 18) return ItemStack.EMPTY;
            if (!insertItem(stack, DISPLAY_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int k = machineKind();
            int start = k == 1 ? 9 : 0;
            int end = k == 1 ? 18 : (k == 2 ? 2 : ((k == 3 || k == 6) ? 9 : ((k == 4 || k == 5) ? 0 : DISPLAY_SLOTS)));
            boolean moved = false;
            for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
                for (int i = start; i < end && !stack.isEmpty(); i++) {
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
