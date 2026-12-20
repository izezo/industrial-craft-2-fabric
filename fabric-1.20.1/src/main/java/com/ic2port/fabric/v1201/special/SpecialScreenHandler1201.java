package com.ic2port.fabric.v1201.special;

import com.ic2port.fabric.v1201.ModBlocks1201;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.*;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;

/** Owner-only shop configuration, or a single program slot for terraforming. */
public final class SpecialScreenHandler1201 extends ScreenHandler {
    private final Inventory inventory;
    private final Inventory distanceAnchor;
    private final PropertyDelegate properties;
    public SpecialScreenHandler1201(int id, PlayerInventory player) { this(id, player, new SimpleInventory(27), new ArrayPropertyDelegate(3)); }
    public SpecialScreenHandler1201(int id, PlayerInventory player, SpecialMachineBlockEntity1201 machine) {
        this(id, player, machine, (Inventory) null);
    }
    public SpecialScreenHandler1201(int id, PlayerInventory player, SpecialMachineBlockEntity1201 machine, Inventory distanceAnchor) {
        this(id, player, machine, distanceAnchor, new PropertyDelegate() {
            public int size() { return 3; }
            public int get(int index) {
                if (index == 0) {
                    if (machine.isTrade()) return machine.ownedBy(player.player) ? 1 : 2;
                    return machine.isSafe() ? 3 : 0;
                }
                return index == 1
                        ? (int)(machine.energy.buffer().stored() & 65535) : (int)(machine.energy.buffer().stored() >>> 16);
            }
            public void set(int index, int value) { }
        });
    }
    public SpecialScreenHandler1201(int id, PlayerInventory player, Inventory inventory, PropertyDelegate properties) {
        this(id, player, inventory, null, properties);
    }
    private SpecialScreenHandler1201(int id, PlayerInventory player, Inventory inventory, Inventory distanceAnchor, PropertyDelegate properties) {
        super(ModBlocks1201.SPECIAL_SCREEN, id); this.inventory = inventory; this.distanceAnchor = distanceAnchor; this.properties = properties;
        inventory.onOpen(player.player);
        for (int i = 0; i < 27; i++) { final int slot = i;
            addSlot(new Slot(inventory, i, 8 + i % 9 * 18, 36 + i / 9 * 18) {
                @Override public boolean isEnabled() { return isCustomer() ? slot < 2 : (isTrade() || isSafe() || slot == 0); }
                @Override public boolean canInsert(ItemStack stack) { return !isCustomer() && isEnabled() && inventory.isValid(slot, stack); }
                @Override public boolean canTakeItems(PlayerEntity player) { return !isCustomer(); }
            });
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(player, col + row * 9 + 9, 8 + col * 18, 130 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(player, col, 8 + col * 18, 188));
        addProperties(properties);
    }
    public boolean isTrade() { return properties.get(0) == 1 || properties.get(0) == 2; }
    public boolean isCustomer() { return properties.get(0) == 2; }
    public boolean isSafe() { return properties.get(0) == 3; }
    public long energy() { return (properties.get(1) & 65535L) | ((properties.get(2) & 65535L) << 16); }
    @Override public boolean canUse(PlayerEntity player) {
        if (distanceAnchor == null) return inventory.canPlayerUse(player);
        if (!distanceAnchor.canPlayerUse(player)) return false;
        if (inventory instanceof SpecialMachineBlockEntity1201 remote) {
            return !remote.isRemoved() && remote.getWorld() != null
                    && remote.getWorld().isChunkLoaded(remote.getPos())
                    && remote.getWorld().getBlockEntity(remote.getPos()) == remote;
        }
        return inventory.canPlayerUse(player);
    }
    @Override public boolean onButtonClick(PlayerEntity player, int id) {
        if (player.isSpectator() || id != 0 || !isCustomer() || !canUse(player) || !(inventory instanceof SpecialMachineBlockEntity1201 machine)) return false;
        player.sendMessage(Text.translatable(machine.trade(player, distanceAnchor != null) ? "message.ic2port.trade_ok" : "message.ic2port.trade_failed"), true);
        sendContentUpdates(); return true;
    }
    @Override public ItemStack quickMove(PlayerEntity player, int index) {
        if (isCustomer() || !canUse(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index); if (!slot.hasStack() || !slot.isEnabled()) return ItemStack.EMPTY;
        ItemStack moving = slot.getStack(), original = moving.copy();
        if (index < 27) {
            if (!insertItem(moving, 27, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int start = isTrade() ? 2 : 0;
            int maxEnd = isTrade() ? 14 : (isSafe() ? 27 : 1);
            boolean moved = false;
            for (int pass = 0; pass < 2 && !moving.isEmpty(); pass++) {
                for (int i = start; i < maxEnd && !moving.isEmpty(); i++) {
                    Slot dst = slots.get(i);
                    if (!dst.isEnabled() || !dst.canInsert(moving)) continue;
                    ItemStack cur = dst.getStack();
                    int limit = Math.min(dst.getMaxItemCount(moving), moving.getMaxCount());
                    if (pass == 0 && !cur.isEmpty() && ItemStack.canCombine(cur, moving) && cur.getCount() < limit) {
                        int add = Math.min(moving.getCount(), limit - cur.getCount());
                        cur.increment(add);
                        moving.decrement(add);
                        dst.markDirty();
                        moved = true;
                    } else if (pass == 1 && cur.isEmpty()) {
                        int add = Math.min(moving.getCount(), limit);
                        dst.setStack(moving.split(add));
                        moved = true;
                    }
                }
            }
            if (!moved) return ItemStack.EMPTY;
        }
        if (moving.isEmpty()) slot.setStack(ItemStack.EMPTY); else slot.markDirty();
        return original;
    }
    @Override public void onClosed(PlayerEntity player) { super.onClosed(player); inventory.onClose(player); }
}
