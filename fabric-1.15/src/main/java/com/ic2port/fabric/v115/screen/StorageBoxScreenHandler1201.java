package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.ModBlocks1201;
import com.ic2port.fabric.v115.network.Ic2Packets1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.container.ArrayPropertyDelegate;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.container.Container;
import net.minecraft.container.Slot;
import net.minecraft.server.network.ServerPlayerEntity;

/** Paginated screen handler supporting all 5 IC2 Storage Box capacities (27..126 slots). */
public final class StorageBoxScreenHandler1201 extends Container implements Ic2Packets1201.ScreenActionTarget {
    public static final int PAGE_SIZE = 54;
    public static final int ACTION_PREV_PAGE = 1;
    public static final int ACTION_NEXT_PAGE = 2;

    private final Inventory backing;
    private final PropertyDelegate properties;
    private final boolean clientProxy;
    private int page;

    public StorageBoxScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new BasicInventory(126), true);
    }

    public StorageBoxScreenHandler1201(int syncId, PlayerInventory playerInv, Inventory backing) {
        this(syncId, playerInv, backing, false);
    }

    private StorageBoxScreenHandler1201(int syncId, PlayerInventory playerInv, Inventory backing, boolean clientProxy) {
        super(ModBlocks1201.STORAGE_BOX_SCREEN, syncId);
        this.backing = backing;
        this.clientProxy = clientProxy;
        int totalSlots = Math.max(1, backing.getInvSize());
        int pageCount = (totalSlots + PAGE_SIZE - 1) / PAGE_SIZE;
        this.properties = new ArrayPropertyDelegate(3);
        this.properties.set(0, 0);
        this.properties.set(1, pageCount);
        this.properties.set(2, totalSlots);
        backing.onInvOpen(playerInv.player);

        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < 9; col++) {
                final int local = row * 9 + col;
                addSlot(new Slot(backing, 0, 8 + col * 18, 18 + row * 18) {
                    private int backingIndex() { return properties.get(0) * PAGE_SIZE + local; }
                    private int actualIndex() { return clientProxy ? local : backingIndex(); }
                    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT) @Override public boolean doDrawHoveringEffect() { return isEnabled(); }
                    public boolean isEnabled() {
                        int logicalIdx = backingIndex();
                        return logicalIdx < totalSlots() && (clientProxy || logicalIdx < backing.getInvSize());
                    }
                    @Override public ItemStack getStack() {
                        int idx = actualIndex();
                        return idx < backing.getInvSize() ? backing.getInvStack(idx) : ItemStack.EMPTY;
                    }
                    //? if >=1.19 {
                    /*@Override public void setStackNoCallbacks(ItemStack stack) {
                    *///?} else {
                    @Override public void setStack(ItemStack stack) {
                    //?}
                        int idx = actualIndex();
                        if (idx < backing.getInvSize()) backing.setInvStack(idx, stack);
                        markDirty();
                    }
                    @Override public ItemStack takeStack(int amount) {
                        int idx = actualIndex();
                        return idx < backing.getInvSize() ? backing.takeInvStack(idx, amount) : ItemStack.EMPTY;
                    }
                    @Override public boolean canInsert(ItemStack stack) { return isEnabled(); }
                });
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 140 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, 198));
        }
        addProperties(this.properties);
    }

    public int currentPage() { return properties.get(0); }
    public int pageCount() { return Math.max(1, properties.get(1)); }
    public int totalSlots() { return properties.get(2); }

    @Override
    public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (!canUse(player) || player.isSpectator()) return;
        int pages = pageCount();
        if (actionId == ACTION_PREV_PAGE) page = (page - 1 + pages) % pages;
        else if (actionId == ACTION_NEXT_PAGE) page = (page + 1) % pages;
        properties.set(0, page);
        sendContentUpdates();
    }

    @Override
    public ItemStack transferSlot(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        if (index < PAGE_SIZE) {
            if (!insertItem(stack, PAGE_SIZE, slots.size(), true)) return ItemStack.EMPTY;
        } else if (clientProxy) {
            return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            int total = Math.min(totalSlots(), backing.getInvSize());
            int maxPerSlot = backing.getInvMaxStackAmount();
            // Pass 1: merge into existing matching stacks across all pages
            for (int i = 0; i < total && !stack.isEmpty(); i++) {
                ItemStack existing = backing.getInvStack(i);
                int limit = Math.min(maxPerSlot, existing.getMaxCount());
                if (!existing.isEmpty() && com.ic2port.fabric.v115.util.Misc116.canCombine(existing, stack) && existing.getCount() < limit) {
                    int add = Math.min(stack.getCount(), limit - existing.getCount());
                    existing.increment(add);
                    stack.decrement(add);
                    moved = true;
                }
            }
            // Pass 2: fill empty slots across all pages
            for (int i = 0; i < total && !stack.isEmpty(); i++) {
                if (backing.getInvStack(i).isEmpty()) {
                    int add = Math.min(stack.getCount(), Math.min(maxPerSlot, stack.getMaxCount()));
                    backing.setInvStack(i, stack.split(add));
                    moved = true;
                }
            }
            if (!moved) return ItemStack.EMPTY;
            backing.markDirty();
            sendContentUpdates();
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return copy;
    }

    @Override public boolean canUse(PlayerEntity player) { return backing.canPlayerUseInv(player); }
    @Override public void close(PlayerEntity player) { super.close(player); backing.onInvClose(player); }
}
