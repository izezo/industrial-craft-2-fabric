package com.ic2port.fabric.v114.screen;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.machine.PumpBlockEntity1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.item.ItemStack;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.container.ArrayPropertyDelegate;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.container.Container;
import net.minecraft.container.Slot;
import com.ic2port.fabric.v114.item.ChargeableItem1201;

/** Screen handler for IC2 Pump (cell input/output, 4 upgrades, 8-bucket fluid gauge). */
public final class PumpScreenHandler1201 extends Container {
    public static final int SLOTS = PumpBlockEntity1201.SIZE;
    private final Inventory inventory;
    private final PropertyDelegate properties;

    public PumpScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new BasicInventory(SLOTS), new ArrayPropertyDelegate(8));
    }

    public PumpScreenHandler1201(int syncId, PlayerInventory playerInv, Inventory inventory, PropertyDelegate properties) {
        super(ModBlocks1201.PUMP_SCREEN, syncId);
        checkContainerSize(inventory, SLOTS);
        checkContainerDataCount(properties, 3);
        this.inventory = inventory;
        this.properties = properties;
        inventory.onInvOpen(playerInv.player);

        // Exact pump.xml layout (176x166): tank (70,16), input (98,16), output (131,33), discharge (7,43), upgrades (151,7)
        addSlot(new Slot(inventory, PumpBlockEntity1201.CELL_INPUT_SLOT, 99, 17) {
            @Override public boolean canInsert(ItemStack stack) {
                return inventory instanceof BasicInventory
                        ? PumpBlockEntity1201.isSlotValid(PumpBlockEntity1201.CELL_INPUT_SLOT, stack)
                        : inventory.isValidInvStack(PumpBlockEntity1201.CELL_INPUT_SLOT, stack);
            }
        });
        addSlot(new Slot(inventory, PumpBlockEntity1201.CELL_OUTPUT_SLOT, 132, 34) {
            @Override public boolean canInsert(ItemStack stack) { return false; }
        });
        for (int i = 0; i < PumpBlockEntity1201.UPGRADE_SLOTS; i++) {
            int slotIndex = PumpBlockEntity1201.UPGRADE_START + i;
            addSlot(new Slot(inventory, slotIndex, 152, 8 + i * 18) {
                @Override public int getMaxStackAmount() { return 16; }
                @Override public boolean canInsert(ItemStack stack) {
                    return inventory instanceof BasicInventory
                            ? PumpBlockEntity1201.isSlotValid(slotIndex, stack)
                            : inventory.isValidInvStack(slotIndex, stack);
                }
            });
        }
        addSlot(new Slot(inventory, PumpBlockEntity1201.DISCHARGE_SLOT, 8, 44) {
            @Override public boolean canInsert(ItemStack stack) {
                return inventory instanceof BasicInventory
                        ? canClientDischargeTier(stack)
                        : inventory.isValidInvStack(PumpBlockEntity1201.DISCHARGE_SLOT, stack);
            }
        });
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
        return properties.size() > 3
                ? EnergyProperties1201.read32(properties, 0, 3)
                : (properties.get(0) & 0xFFFFL);
    }
    public long energyCapacity() {
        return properties.size() > 5
                ? Math.max(1L, EnergyProperties1201.read32(properties, 4, 5))
                : 800L;
    }
    public int fluidMb() { return properties.get(1); }
    public int capacityMb() { return Math.max(1, properties.get(2)); }
    public boolean isPumping() { return properties.size() > 6 && properties.get(6) != 0; }
    public Fluid fluid() {
        int rawId = properties.size() > 7 ? properties.get(7) : -1;
        if (rawId < 0) return Fluids.WATER;
        Fluid f = Reg119.FLUID.get(rawId);
        return f == Fluids.EMPTY ? Fluids.WATER : f;
    }

    @Override
    public ItemStack transferSlot(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        if (index < SLOTS) {
            if (!insertItem(stack, SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            boolean moved = false;
            if (ChargeableItem1201.isDischargeable(stack)
                    && slots.get(SLOTS - 1).canInsert(stack)
                    && insertItem(stack, SLOTS - 1, SLOTS, false)) {
                moved = true;
            } else {
                for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
                    for (int i = 0; i < SLOTS - 1 && !stack.isEmpty(); i++) {
                        Slot dst = slots.get(i);
                        if (!com.ic2port.fabric.v114.util.Misc116.slotEnabled(dst) || !dst.canInsert(stack)) continue;
                        ItemStack cur = dst.getStack();
                        int limit = Math.min(dst.getMaxStackAmount(stack), stack.getMaxCount());
                        if (pass == 0 && !cur.isEmpty() && com.ic2port.fabric.v114.util.Misc116.canCombine(cur, stack) && cur.getCount() < limit) {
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
            }
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return copy;
    }

    private boolean canClientDischargeTier(ItemStack stack) {
        if (!ChargeableItem1201.isDischargeable(stack)) return false;
        if (ChargeableItem1201.capacityOf(stack) <= 0L) return true;
        int transformers = 0;
        for (int i = 0; i < PumpBlockEntity1201.UPGRADE_SLOTS; i++) {
            int idx = PumpBlockEntity1201.UPGRADE_START + i;
            if (idx >= slots.size()) continue;
            ItemStack upg = slots.get(idx).getStack();
            if (upg.isEmpty()) continue;
            com.ic2port.core.machine.UpgradeCatalog.UpgradeSpec us =
                    com.ic2port.core.machine.UpgradeCatalog.find(net.minecraft.util.registry.Registry.ITEM.getId(upg.getItem()).getPath());
            if (us != null && us.type() == com.ic2port.core.machine.UpgradeCatalog.Type.TRANSFORMER) {
                transformers += upg.getCount();
            }
        }
        int maxLevel = Math.min(com.ic2port.core.energy.VoltageTier.IV.level(),
                com.ic2port.core.energy.VoltageTier.LV.level() + Math.min(4, transformers));
        return ChargeableItem1201.tierOf(stack).level() <= maxLevel;
    }
    @Override public boolean canUse(PlayerEntity player) { return inventory.canPlayerUseInv(player); }
    @Override public void close(PlayerEntity player) { super.close(player); inventory.onInvClose(player); }
}
