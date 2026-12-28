package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.machine.PumpBlockEntity1201;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import com.ic2port.fabric.v26.item.ChargeableItem1201;

/** Screen handler for IC2 Pump (cell input/output, 4 upgrades, 8-bucket fluid gauge). */
public final class PumpScreenHandler1201 extends AbstractContainerMenu {
    public static final int SLOTS = PumpBlockEntity1201.SIZE;
    private final Container inventory;
    private final ContainerData properties;

    public PumpScreenHandler1201(int syncId, Inventory playerInv) {
        this(syncId, playerInv, new SimpleContainer(SLOTS), new SimpleContainerData(8));
    }

    public PumpScreenHandler1201(int syncId, Inventory playerInv, Container inventory, ContainerData properties) {
        super(ModBlocks1201.PUMP_SCREEN, syncId);
        checkContainerSize(inventory, SLOTS);
        checkContainerDataCount(properties, 3);
        this.inventory = inventory;
        this.properties = properties;
        inventory.startOpen(playerInv.player);

        // Exact pump.xml layout (176x166): tank (70,16), input (98,16), output (131,33), discharge (7,43), upgrades (151,7)
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, PumpBlockEntity1201.CELL_INPUT_SLOT, 99, 17) {
            @Override public boolean mayPlace(ItemStack stack) {
                return container instanceof SimpleContainer
                        ? PumpBlockEntity1201.isSlotValid(PumpBlockEntity1201.CELL_INPUT_SLOT, stack)
                        : container.canPlaceItem(PumpBlockEntity1201.CELL_INPUT_SLOT, stack);
            }
        });
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, PumpBlockEntity1201.CELL_OUTPUT_SLOT, 132, 34) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        for (int i = 0; i < PumpBlockEntity1201.UPGRADE_SLOTS; i++) {
            int slotIndex = PumpBlockEntity1201.UPGRADE_START + i;
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, slotIndex, 152, 8 + i * 18) {
                @Override public int getMaxStackSize() { return 16; }
                @Override public boolean mayPlace(ItemStack stack) {
                    return container instanceof SimpleContainer
                            ? PumpBlockEntity1201.isSlotValid(slotIndex, stack)
                            : container.canPlaceItem(slotIndex, stack);
                }
            });
        }
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, PumpBlockEntity1201.DISCHARGE_SLOT, 8, 44) {
            @Override public boolean mayPlace(ItemStack stack) {
                return container instanceof SimpleContainer
                        ? canClientDischargeTier(stack)
                        : container.canPlaceItem(PumpBlockEntity1201.DISCHARGE_SLOT, stack);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col, 8 + col * 18, 142));
        }
        addDataSlots(properties);
    }

    public long energy() {
        return properties.getCount() > 3
                ? EnergyProperties1201.read32(properties, 0, 3)
                : (properties.get(0) & 0xFFFFL);
    }
    public long energyCapacity() {
        return properties.getCount() > 5
                ? Math.max(1L, EnergyProperties1201.read32(properties, 4, 5))
                : 800L;
    }
    public int fluidMb() { return properties.get(1); }
    public int capacityMb() { return Math.max(1, properties.get(2)); }
    public boolean isPumping() { return properties.getCount() > 6 && properties.get(6) != 0; }
    public Fluid fluid() {
        int rawId = properties.getCount() > 7 ? properties.get(7) : -1;
        if (rawId < 0) return Fluids.WATER;
        Fluid f = BuiltInRegistries.FLUID.byId(rawId);
        return f == Fluids.EMPTY ? Fluids.WATER : f;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < SLOTS) {
            if (!moveItemStackTo(stack, SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            if (ChargeableItem1201.isDischargeable(stack)
                    && slots.get(SLOTS - 1).mayPlace(stack)
                    && moveItemStackTo(stack, SLOTS - 1, SLOTS, false)) {
                moved = true;
            } else {
                for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
                    for (int i = 0; i < SLOTS - 1 && !stack.isEmpty(); i++) {
                        Slot dst = slots.get(i);
                        if (!dst.isActive() || !dst.mayPlace(stack)) continue;
                        ItemStack cur = dst.getItem();
                        int limit = Math.min(dst.getMaxStackSize(stack), stack.getMaxStackSize());
                        if (pass == 0 && !cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, stack) && cur.getCount() < limit) {
                            int add = Math.min(stack.getCount(), limit - cur.getCount());
                            cur.grow(add);
                            stack.shrink(add);
                            dst.setChanged();
                            moved = true;
                        } else if (pass == 1 && cur.isEmpty()) {
                            int add = Math.min(stack.getCount(), limit);
                            dst.setByPlayer(stack.split(add));
                            moved = true;
                        }
                    }
                }
            }
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    private boolean canClientDischargeTier(ItemStack stack) {
        if (!ChargeableItem1201.isDischargeable(stack)) return false;
        if (ChargeableItem1201.capacityOf(stack) <= 0L) return true;
        int transformers = 0;
        for (int i = 0; i < PumpBlockEntity1201.UPGRADE_SLOTS; i++) {
            int idx = PumpBlockEntity1201.UPGRADE_START + i;
            if (idx >= slots.size()) continue;
            ItemStack upg = slots.get(idx).getItem();
            if (upg.isEmpty()) continue;
            com.ic2port.core.machine.UpgradeCatalog.UpgradeSpec us =
                    com.ic2port.core.machine.UpgradeCatalog.find(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(upg.getItem()).getPath());
            if (us != null && us.type() == com.ic2port.core.machine.UpgradeCatalog.Type.TRANSFORMER) {
                transformers += upg.getCount();
            }
        }
        int maxLevel = Math.min(com.ic2port.core.energy.VoltageTier.IV.level(),
                com.ic2port.core.energy.VoltageTier.LV.level() + Math.min(4, transformers));
        return ChargeableItem1201.tierOf(stack).level() <= maxLevel;
    }
    @Override public boolean stillValid(Player player) { return inventory.stillValid(player); }
    @Override public void removed(Player player) { super.removed(player); inventory.stopOpen(player); }
}
