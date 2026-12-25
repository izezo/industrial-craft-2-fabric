package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Paginated screen handler supporting all 5 IC2 Storage Box capacities (27..126 slots). */
public final class StorageBoxScreenHandler1201 extends AbstractContainerMenu implements Ic2Packets1201.ScreenActionTarget {
    public static final int PAGE_SIZE = 54;
    public static final int ACTION_PREV_PAGE = 1;
    public static final int ACTION_NEXT_PAGE = 2;

    private final Container backing;
    private final ContainerData properties;
    private final boolean clientProxy;
    private int page;

    public StorageBoxScreenHandler1201(int syncId, Inventory playerInv) {
        this(syncId, playerInv, new SimpleContainer(126), true);
    }

    public StorageBoxScreenHandler1201(int syncId, Inventory playerInv, Container backing) {
        this(syncId, playerInv, backing, false);
    }

    private StorageBoxScreenHandler1201(int syncId, Inventory playerInv, Container backing, boolean clientProxy) {
        super(ModBlocks1201.STORAGE_BOX_SCREEN, syncId);
        this.backing = backing;
        this.clientProxy = clientProxy;
        int totalSlots = Math.max(1, backing.getContainerSize());
        int pageCount = (totalSlots + PAGE_SIZE - 1) / PAGE_SIZE;
        this.properties = new SimpleContainerData(3);
        this.properties.set(0, 0);
        this.properties.set(1, pageCount);
        this.properties.set(2, totalSlots);
        backing.startOpen(playerInv.player);

        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 9; col++) {
                final int local = row * 9 + col;
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(backing, 0, 8 + col * 18, 18 + row * 18) {
                    private int backingIndex() { return properties.get(0) * PAGE_SIZE + local; }
                    private int actualIndex() { return clientProxy ? local : backingIndex(); }
                    @Override public boolean isActive() {
                        int logicalIdx = backingIndex();
                        return logicalIdx < totalSlots() && (clientProxy || logicalIdx < backing.getContainerSize());
                    }
                    @Override public ItemStack getItem() {
                        int idx = actualIndex();
                        return idx < backing.getContainerSize() ? backing.getItem(idx) : ItemStack.EMPTY;
                    }
                    @Override public void set(ItemStack stack) {
                        int idx = actualIndex();
                        if (idx < backing.getContainerSize()) backing.setItem(idx, stack);
                        setChanged();
                    }
                    @Override public ItemStack remove(int amount) {
                        int idx = actualIndex();
                        return idx < backing.getContainerSize() ? backing.removeItem(idx, amount) : ItemStack.EMPTY;
                    }
                    @Override public boolean mayPlace(ItemStack stack) { return isActive(); }
                });
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col, 8 + col * 18, 198));
        }
        addDataSlots(this.properties);
    }

    public int currentPage() { return properties.get(0); }
    public int pageCount() { return Math.max(1, properties.get(1)); }
    public int totalSlots() { return properties.get(2); }

    @Override
    public void handleScreenAction(ServerPlayer player, int actionId, int arg) {
        if (!stillValid(player) || player.isSpectator()) return;
        int pages = pageCount();
        if (actionId == ACTION_PREV_PAGE) page = (page - 1 + pages) % pages;
        else if (actionId == ACTION_NEXT_PAGE) page = (page + 1) % pages;
        properties.set(0, page);
        sendAllDataToRemote();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < PAGE_SIZE) {
            if (!moveItemStackTo(stack, PAGE_SIZE, slots.size(), true)) return ItemStack.EMPTY;
        } else if (clientProxy) {
            return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            int total = Math.min(totalSlots(), backing.getContainerSize());
            int maxPerSlot = backing.getMaxStackSize();
            // Pass 1: merge into existing matching stacks across all pages
            for (int i = 0; i < total && !stack.isEmpty(); i++) {
                ItemStack existing = backing.getItem(i);
                int limit = Math.min(maxPerSlot, existing.getMaxStackSize());
                if (!existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, stack) && existing.getCount() < limit) {
                    int add = Math.min(stack.getCount(), limit - existing.getCount());
                    existing.grow(add);
                    stack.shrink(add);
                    moved = true;
                }
            }
            // Pass 2: fill empty slots across all pages
            for (int i = 0; i < total && !stack.isEmpty(); i++) {
                if (backing.getItem(i).isEmpty()) {
                    int add = Math.min(stack.getCount(), Math.min(maxPerSlot, stack.getMaxStackSize()));
                    backing.setItem(i, stack.split(add));
                    moved = true;
                }
            }
            if (!moved) return ItemStack.EMPTY;
            backing.setChanged();
            broadcastChanges();
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override public boolean stillValid(Player player) { return backing.stillValid(player); }
    @Override public void removed(Player player) { super.removed(player); backing.stopOpen(player); }
}
