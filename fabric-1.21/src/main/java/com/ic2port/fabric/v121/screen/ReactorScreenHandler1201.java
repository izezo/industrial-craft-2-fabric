package com.ic2port.fabric.v121.screen;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.reactor.ReactorBlockEntity1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import com.ic2port.core.reactor.ComponentState;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.fabric.v121.Ic2PortFabric1201;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.util.Identifier;

/** Reactor screen: 6x3..6x9 component grid plus the player inventory. */
public final class ReactorScreenHandler1201 extends ScreenHandler {
    private final ReactorBlockEntity1201 reactor;
    private final PropertyDelegate properties;

    public ReactorScreenHandler1201(int syncId, PlayerInventory inventory) {
        this(syncId, inventory, null, new ArrayPropertyDelegate(14));
    }

    public ReactorScreenHandler1201(int syncId, PlayerInventory inventory,
            ReactorBlockEntity1201 reactor, PropertyDelegate properties) {
        super(ModBlocks1201.REACTOR_SCREEN, syncId);
        this.reactor = reactor;
        this.properties = properties;
        checkDataCount(properties, 6);
        addProperties(properties);
        for (int slot = 0; slot < ReactorBlockEntity1201.SLOTS; slot++) {
            int column = slot % 9;
            int row = slot / 9;
            addSlot(new ReactorSlot(reactor, slot, 26 + column * 18, 25 + row * 18));
        }
        addPlayerInventory(inventory);
    }

    private void addPlayerInventory(PlayerInventory inv) {
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inv, col + row * 9 + 9, 26 + col * 18, 161 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 26 + col * 18, 219));
    }

    public int heat() {
        return properties.size() > 9 ? (int) EnergyProperties1201.read32(properties, 0, 9) : (properties.get(0) & 0xFFFF);
    }
    public int maxHeat() {
        return properties.size() > 10 ? (int) EnergyProperties1201.read32(properties, 1, 10) : (properties.get(1) & 0xFFFF);
    }
    public int energy() {
        return properties.size() > 11 ? (int) EnergyProperties1201.read32(properties, 2, 11) : (properties.get(2) & 0xFFFF);
    }
    public boolean melted() { return properties.get(3) != 0; }
    public int chambers() { return properties.get(4); }
    public boolean fluidMode() { return properties.get(5) != 0; }
    public int outputRate() {
        if (properties.size() > 12) return (int) EnergyProperties1201.read32(properties, 6, 12);
        return properties.size() > 6 ? (properties.get(6) & 0xFFFF) : 0;
    }
    public int coolantMb() { return properties.size() > 7 ? properties.get(7) : 0; }
    public int hotCoolantMb() { return properties.size() > 8 ? properties.get(8) : 0; }

    @Override public ItemStack quickMove(PlayerEntity player, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(slotIndex);
        if (slot == null || !slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        int reactorSlots = ReactorBlockEntity1201.SLOTS;
        if (slotIndex < reactorSlots) {
            if (!insertItem(stack, reactorSlots, slots.size(), true)) return ItemStack.EMPTY;
            slot.setStack(stack.isEmpty() ? ItemStack.EMPTY : stack);
            return copy;
        }
        int activeCols = Math.max(3, Math.min(9, 3 + chambers()));
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < activeCols; col++) {
                int targetIdx = row * 9 + col;
                Slot target = slots.get(targetIdx);
                if (!target.hasStack() && target.canInsert(stack)) {
                    target.setStack(stack.split(1));
                    if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY); else slot.markDirty();
                    return copy;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    @Override public boolean canUse(PlayerEntity player) {
        return reactor != null && reactor.getWorld() != null
                && !reactor.isRemoved() && com.ic2port.fabric.v121.util.World121.entityWorld(player) == reactor.getWorld() && reactor.getWorld().getBlockEntity(reactor.getPos()) == reactor
                && player.squaredDistanceTo(reactor.getPos().getX() + 0.5,
                        reactor.getPos().getY() + 0.5, reactor.getPos().getZ() + 0.5) <= 64.0;
    }

    /** Slot view over the reactor grid; the grid stores component ids, not stacks. */
    private final class ReactorSlot extends Slot {
        private final ReactorBlockEntity1201 reactor;
        private final int gridSlot;

        ReactorSlot(ReactorBlockEntity1201 reactor, int gridSlot, int x, int y) {
            super(new SimpleInventory(1), 0, x, y);
            this.reactor = reactor;
            this.gridSlot = gridSlot;
        }

        @Override public boolean isEnabled() {
            int activeCols = Math.max(3, Math.min(9, 3 + chambers()));
            return (gridSlot % 9) < activeCols;
        }

        @Override public ItemStack getStack() {
            if (reactor == null) return super.getStack();
            String id = reactor.layout().get(gridSlot);
            if (id == null) return ItemStack.EMPTY;
            Item item = Registries.ITEM.get(
                    Identifier.of(
                            Ic2PortFabric1201.MOD_ID, id));
            if (item == Items.AIR) return ItemStack.EMPTY;
            ItemStack stack = new ItemStack(item);
            ComponentState cs = reactor.layout().getState(gridSlot);
            if (cs != null && (cs.damage() > 0 || cs.storedHeat() > 0)) {
                com.ic2port.fabric.v121.util.ItemNbt1206.update(stack, nbt -> {
                    if (cs.damage() > 0) nbt.putInt("reactorDamage", cs.damage());
                    if (cs.storedHeat() > 0) nbt.putLong("reactorHeat", cs.storedHeat());
                });
            }
            return stack;
        }

        @Override public void setStack(ItemStack stack) {
            if (reactor == null) {
                super.setStack(stack);
                return;
            }
            if (stack.isEmpty()) {
                reactor.layout().clear(gridSlot);
            } else {
                var itemId = Registries.ITEM.getId(stack.getItem());
                String id = itemId.getPath();
                if (Ic2PortFabric1201.MOD_ID.equals(itemId.getNamespace())
                        && ReactorComponents.find(id) != null) {
                    reactor.layout().set(gridSlot, id);
                    NbtCompound nbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack);
                    if (nbt != null) reactor.layout().restoreComponentState(gridSlot,
                            Math.max(0, Math.min(1_000_000, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "reactorDamage"))),
                            Math.max(0, Math.min(1_000_000, com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "reactorHeat"))));
                }
            }
            reactor.markDirty();
        }

        @Override public ItemStack takeStack(int amount) {
            if (reactor == null) return super.takeStack(amount);
            ItemStack current = getStack();
            setStack(ItemStack.EMPTY);
            return current;
        }

        @Override public boolean canInsert(ItemStack stack) {
            if (!isEnabled()) return false;
            var itemId = Registries.ITEM.getId(stack.getItem());
            if (!Ic2PortFabric1201.MOD_ID.equals(itemId.getNamespace())) return false;
            String id = itemId.getPath();
            if (reactor == null) {
                return ReactorComponents.find(id) != null;
            }
            int col = gridSlot % 9;
            if (col >= reactor.layout().activeColumns()) return false;
            return ReactorComponents.find(id) != null;
        }

        @Override public int getMaxItemCount() { return 1; }
    }
}
