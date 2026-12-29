package com.ic2port.fabric.v26.special;

import com.ic2port.fabric.v26.ModBlocks1201;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.*;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Owner-only shop configuration, or a single program slot for terraforming. */
public final class SpecialScreenHandler1201 extends AbstractContainerMenu {
    private final Container inventory;
    private final Container distanceAnchor;
    private final ContainerData properties;
    private final int initialMode;

    public SpecialScreenHandler1201(int id, Inventory player) {
        this(id, player, new SimpleContainer(27), null, defaultProps(0));
    }

    public SpecialScreenHandler1201(int id, Inventory player, int mode) {
        this(id, player, new SimpleContainer(27), null, defaultProps(mode));
    }

    private static ContainerData defaultProps(int mode) {
        var props = new SimpleContainerData(3);
        props.set(0, mode);
        return props;
    }

    public SpecialScreenHandler1201(int id, Inventory player, SpecialMachineBlockEntity1201 machine) {
        this(id, player, machine, (Container) null);
    }
    public SpecialScreenHandler1201(int id, Inventory player, SpecialMachineBlockEntity1201 machine, Container distanceAnchor) {
        this(id, player, machine, distanceAnchor, new ContainerData() {
            public int getCount() { return 3; }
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
    public SpecialScreenHandler1201(int id, Inventory player, Container inventory, ContainerData properties) {
        this(id, player, inventory, null, properties);
    }
    private SpecialScreenHandler1201(int id, Inventory player, Container inventory, Container distanceAnchor, ContainerData properties) {
        super(ModBlocks1201.SPECIAL_SCREEN, id);
        this.inventory = inventory;
        this.distanceAnchor = distanceAnchor;
        this.properties = properties;
        this.initialMode = properties.get(0);
        inventory.startOpen(player.player);
        int invY = initialMode == 1 ? 110 : 84;
        for (int i = 0; i < 27; i++) {
            final int slot = i;
            int sx;
            int sy;
            if (initialMode == 0) {
                sx = slot == 0 ? 80 : 8 + (i % 9) * 18;
                sy = slot == 0 ? 35 : 18 + (i / 9) * 18;
            } else if (initialMode == 2) {
                sx = slot == 0 ? 50 : (slot == 1 ? 80 : 8 + (i % 9) * 18);
                sy = (slot < 2) ? 19 : 18 + (i / 9) * 18;
            } else if (initialMode == 1) {
                sx = 8 + (i % 9) * 18;
                sy = 30 + (i / 9) * 18;
            } else {
                sx = 8 + (i % 9) * 18;
                sy = 18 + (i / 9) * 18;
            }
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, i, sx, sy) {
                @Override public boolean isActive() { return isCustomer() ? slot < 2 : (isTrade() || isSafe() || slot == 0); }
                @Override public boolean mayPlace(ItemStack stack) {
                    if (isCustomer() || !isActive()) return false;
                    if (container instanceof SimpleContainer) {
                        if (initialMode == 0) {
                            var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                            return slot == 0 && id.getNamespace().equals("ic2port")
                                    && id.getPath().matches("tfbp_(cultivation|irrigation|chilling|desertification|flatification|mushroom|freezing|heating)");
                        }
                        if (initialMode == 1) {
                            return slot >= 0 && slot < 14;
                        }
                    }
                    if (isSafe() && !stack.getItem().canFitInsideContainerItems()) return false;
                    return container.canPlaceItem(slot, stack);
                }
                @Override public boolean mayPickup(Player player) { return !isCustomer(); }
            });
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(player, col + row * 9 + 9, 8 + col * 18, invY + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(player, col, 8 + col * 18, invY + 58));
        addDataSlots(properties);
    }
    public int mode() { return properties.get(0); }
    public int panelHeight() { return initialMode == 1 ? 192 : 166; }
    public boolean isTrade() { return properties.get(0) == 1 || properties.get(0) == 2; }
    public boolean isCustomer() { return properties.get(0) == 2; }
    public boolean isSafe() { return properties.get(0) == 3; }
    public long energy() { return (properties.get(1) & 65535L) | ((properties.get(2) & 65535L) << 16); }
    @Override public boolean stillValid(Player player) {
        if (distanceAnchor == null) return inventory.stillValid(player);
        if (!distanceAnchor.stillValid(player)) return false;
        if (inventory instanceof SpecialMachineBlockEntity1201 remote) {
            if (distanceAnchor instanceof SpecialMachineBlockEntity1201 relay
                    && (relay.isRemoved() || !remote.getBlockPos().equals(relay.target()))) {
                return false;
            }
            return !remote.isRemoved() && remote.getLevel() != null && remote.getLevel() == com.ic2port.fabric.v26.util.World121.entityWorld(player)
                    && remote.getLevel().hasChunkAt(remote.getBlockPos())
                    && remote.getLevel().getBlockEntity(remote.getBlockPos()) == remote;
        }
        return inventory.stillValid(player);
    }
    @Override public boolean clickMenuButton(Player player, int id) {
        if (player.isSpectator() || id != 0 || !isCustomer() || !stillValid(player) || !(inventory instanceof SpecialMachineBlockEntity1201 machine)) return false;
        player.sendOverlayMessage(Component.translatable(machine.trade(player, distanceAnchor != null) ? "message.ic2port.trade_ok" : "message.ic2port.trade_failed"));
        broadcastChanges(); return true;
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (isCustomer() || !stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index); if (!slot.hasItem() || !slot.isActive()) return ItemStack.EMPTY;
        ItemStack moving = slot.getItem(), original = moving.copy();
        if (index < 27) {
            if (!moveItemStackTo(moving, 27, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int start = isTrade() ? 2 : 0;
            int maxEnd = isTrade() ? 14 : (isSafe() ? 27 : 1);
            boolean moved = false;
            for (int pass = 0; pass < 2 && !moving.isEmpty(); pass++) {
                for (int i = start; i < maxEnd && !moving.isEmpty(); i++) {
                    Slot dst = slots.get(i);
                    if (!dst.isActive() || !dst.mayPlace(moving)) continue;
                    ItemStack cur = dst.getItem();
                    int limit = Math.min(dst.getMaxStackSize(moving), moving.getMaxStackSize());
                    if (pass == 0 && !cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, moving) && cur.getCount() < limit) {
                        int add = Math.min(moving.getCount(), limit - cur.getCount());
                        cur.grow(add);
                        moving.shrink(add);
                        dst.setChanged();
                        moved = true;
                    } else if (pass == 1 && cur.isEmpty()) {
                        int add = Math.min(moving.getCount(), limit);
                        dst.setByPlayer(moving.split(add));
                        moved = true;
                    }
                }
            }
            if (!moved) return ItemStack.EMPTY;
        }
        if (moving.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        return original;
    }
    @Override public void removed(Player player) { super.removed(player); inventory.stopOpen(player); }
}
