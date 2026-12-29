package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.reactor.ReactorBlockEntity1201;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.ic2port.core.reactor.ComponentState;
import com.ic2port.core.reactor.ReactorComponents;
import com.ic2port.fabric.v26.Ic2PortFabric1201;

/** Reactor screen: 6x3..6x9 component grid plus the player inventory. */
public final class ReactorScreenHandler1201 extends AbstractContainerMenu {
    private final ReactorBlockEntity1201 reactor;
    private final ContainerData properties;

    public ReactorScreenHandler1201(int syncId, Inventory inventory) {
        this(syncId, inventory, null, new SimpleContainerData(14));
    }

    public ReactorScreenHandler1201(int syncId, Inventory inventory,
            ReactorBlockEntity1201 reactor, ContainerData properties) {
        super(ModBlocks1201.REACTOR_SCREEN, syncId);
        this.reactor = reactor;
        this.properties = properties;
        checkContainerDataCount(properties, 6);
        addDataSlots(properties);
        for (int slot = 0; slot < ReactorBlockEntity1201.SLOTS; slot++) {
            int column = slot % 9;
            int row = slot / 9;
            addSlot(new ReactorSlot(reactor, slot, 26 + column * 18, 25 + row * 18));
        }
        addPlayerInventory(inventory);
    }

    private void addPlayerInventory(Inventory inv) {
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inv, col + row * 9 + 9, 26 + col * 18, 161 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inv, col, 26 + col * 18, 219));
    }

    public int heat() {
        return properties.getCount() > 9 ? (int) EnergyProperties1201.read32(properties, 0, 9) : (properties.get(0) & 0xFFFF);
    }
    public int maxHeat() {
        return properties.getCount() > 10 ? (int) EnergyProperties1201.read32(properties, 1, 10) : (properties.get(1) & 0xFFFF);
    }
    public int energy() {
        return properties.getCount() > 11 ? (int) EnergyProperties1201.read32(properties, 2, 11) : (properties.get(2) & 0xFFFF);
    }
    public boolean melted() { return properties.get(3) != 0; }
    public int chambers() { return properties.get(4); }
    public boolean fluidMode() { return properties.get(5) != 0; }
    public int outputRate() {
        if (properties.getCount() > 12) return (int) EnergyProperties1201.read32(properties, 6, 12);
        return properties.getCount() > 6 ? (properties.get(6) & 0xFFFF) : 0;
    }
    public int coolantMb() { return properties.getCount() > 7 ? properties.get(7) : 0; }
    public int hotCoolantMb() { return properties.getCount() > 8 ? properties.get(8) : 0; }

    @Override public ItemStack quickMoveStack(Player player, int slotIndex) {
        if (slotIndex < 0 || slotIndex >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(slotIndex);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int reactorSlots = ReactorBlockEntity1201.SLOTS;
        if (slotIndex < reactorSlots) {
            if (!moveItemStackTo(stack, reactorSlots, slots.size(), true)) return ItemStack.EMPTY;
            slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
            return copy;
        }
        int activeCols = Math.max(3, Math.min(9, 3 + chambers()));
        for (int row = 0; row < 6; row++) {
            for (int col = 0; col < activeCols; col++) {
                int targetIdx = row * 9 + col;
                Slot target = slots.get(targetIdx);
                if (!target.hasItem() && target.mayPlace(stack)) {
                    target.setByPlayer(stack.split(1));
                    if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
                    return copy;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    @Override public boolean stillValid(Player player) {
        return reactor != null && reactor.getLevel() != null
                && !reactor.isRemoved() && com.ic2port.fabric.v26.util.World121.entityWorld(player) == reactor.getLevel() && reactor.getLevel().getBlockEntity(reactor.getBlockPos()) == reactor
                && player.distanceToSqr(reactor.getBlockPos().getX() + 0.5,
                        reactor.getBlockPos().getY() + 0.5, reactor.getBlockPos().getZ() + 0.5) <= 64.0;
    }

    /** Slot view over the reactor grid; the grid stores component ids, not stacks. */
    private final class ReactorSlot extends com.ic2port.fabric.v26.util.Ic2Slot1201 {
        private final ReactorBlockEntity1201 reactor;
        private final int gridSlot;

        ReactorSlot(ReactorBlockEntity1201 reactor, int gridSlot, int x, int y) {
            super(new SimpleContainer(1), 0, x, y);
            this.reactor = reactor;
            this.gridSlot = gridSlot;
        }

        @Override public boolean isActive() {
            int activeCols = Math.max(3, Math.min(9, 3 + chambers()));
            return (gridSlot % 9) < activeCols;
        }

        @Override public ItemStack getItem() {
            if (reactor == null) return super.getItem();
            String id = reactor.layout().get(gridSlot);
            if (id == null) return ItemStack.EMPTY;
            Item item = BuiltInRegistries.ITEM.getValue(
                    Identifier.fromNamespaceAndPath(
                            Ic2PortFabric1201.MOD_ID, id));
            if (item == Items.AIR) return ItemStack.EMPTY;
            ItemStack stack = new ItemStack(item);
            ComponentState cs = reactor.layout().getState(gridSlot);
            if (cs != null && (cs.damage() > 0 || cs.storedHeat() > 0)) {
                com.ic2port.fabric.v26.util.ItemNbt1206.update(stack, nbt -> {
                    if (cs.damage() > 0) nbt.putInt("reactorDamage", cs.damage());
                    if (cs.storedHeat() > 0) nbt.putLong("reactorHeat", cs.storedHeat());
                });
            }
            return stack;
        }

        @Override public void setByPlayer(ItemStack stack) {
            if (reactor == null) {
                super.setByPlayer(stack);
                return;
            }
            if (stack.isEmpty()) {
                reactor.layout().clear(gridSlot);
            } else {
                var itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
                String id = itemId.getPath();
                if (Ic2PortFabric1201.MOD_ID.equals(itemId.getNamespace())
                        && ReactorComponents.find(id) != null) {
                    reactor.layout().set(gridSlot, id);
                    CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack);
                    if (nbt != null) reactor.layout().restoreComponentState(gridSlot,
                            Math.max(0, Math.min(1_000_000, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "reactorDamage"))),
                            Math.max(0, Math.min(1_000_000, com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "reactorHeat"))));
                }
            }
            reactor.setChanged();
        }

        @Override public ItemStack remove(int amount) {
            if (reactor == null) return super.remove(amount);
            ItemStack current = getItem();
            setByPlayer(ItemStack.EMPTY);
            return current;
        }

        @Override public boolean mayPlace(ItemStack stack) {
            if (!isActive()) return false;
            var itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (!Ic2PortFabric1201.MOD_ID.equals(itemId.getNamespace())) return false;
            String id = itemId.getPath();
            if (reactor == null) {
                return ReactorComponents.find(id) != null;
            }
            int col = gridSlot % 9;
            if (col >= reactor.layout().activeColumns()) return false;
            return ReactorComponents.find(id) != null;
        }

        @Override public int getMaxStackSize() { return 1; }
    }
}
