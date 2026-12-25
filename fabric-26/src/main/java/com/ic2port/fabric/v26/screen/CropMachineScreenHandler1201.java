package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.crop.CropMachineBlockEntity1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Screen handler for Crop Harvester and Crop Matron (16 slots + water/EU gauges). */
public final class CropMachineScreenHandler1201 extends AbstractContainerMenu {
    public static final int SLOTS = CropMachineBlockEntity1201.INVENTORY_SIZE;
    private final Container inventory;
    private final ContainerData properties;
    private final boolean matron;

    public CropMachineScreenHandler1201(int syncId, Inventory playerInv) {
        this(syncId, playerInv, new SimpleContainer(SLOTS), new SimpleContainerData(7), false);
    }

    public CropMachineScreenHandler1201(int syncId, Inventory playerInv, boolean matron) {
        this(syncId, playerInv, new SimpleContainer(SLOTS), defaultProps(matron), false, true);
    }

    public CropMachineScreenHandler1201(int syncId, Inventory playerInv,
            Container inventory, ContainerData properties) {
        this(syncId, playerInv, inventory, properties, properties.get(3) != 0);
    }

    public CropMachineScreenHandler1201(int syncId, Inventory playerInv,
            Container inventory, ContainerData properties, boolean matron) {
        this(syncId, playerInv, inventory, properties, matron, false);
    }

    private static ContainerData defaultProps(boolean isMatron) {
        var props = new SimpleContainerData(7);
        props.set(3, isMatron ? 1 : 0);
        return props;
    }

    private CropMachineScreenHandler1201(int syncId, Inventory playerInv,
            Container inventory, ContainerData properties, boolean matron, boolean fromBuf) {
        super(ModBlocks1201.CROP_MACHINE_SCREEN, syncId);
        checkContainerSize(inventory, SLOTS);
        checkContainerDataCount(properties, 4);
        this.inventory = inventory;
        this.properties = properties;
        this.matron = fromBuf ? (properties.get(3) != 0) : matron;
        inventory.startOpen(playerInv.player);

        if (this.matron) {
            // Exact guicropmatron.png layout (176x192): 7 supply row + 4 cell + 4 right col + 1 top-right
            int[][] matronCoords = {
                    {8, 80}, {26, 80}, {44, 80}, {62, 80}, {80, 80}, {98, 80}, {116, 80},
                    {49, 27}, {67, 27}, {57, 56}, {75, 56},
                    {152, 26}, {152, 44}, {152, 62}, {152, 80},
                    {152, 8}
            };
            for (int idx = 0; idx < SLOTS; idx++) {
                final int slotIdx = idx;
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, slotIdx, matronCoords[idx][0], matronCoords[idx][1]) {
                    @Override public boolean mayPlace(ItemStack stack) {
                        if (container instanceof SimpleContainer) {
                            return CropMachineBlockEntity1201.isSupplyItem(stack);
                        }
                        return container.canPlaceItem(slotIdx, stack);
                    }
                });
            }
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 9; col++) {
                    addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col + row * 9 + 9, 8 + col * 18, 110 + row * 18));
                }
            }
            for (int col = 0; col < 9; col++) {
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col, 8 + col * 18, 168));
            }
        } else {
            // Exact guicropharvester.png layout (176x166): 5x3 output grid + slot 15 at (16,53)
            for (int idx = 0; idx < 15; idx++) {
                final int slotIdx = idx;
                int c = idx % 5;
                int r = idx / 5;
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, slotIdx, 48 + c * 18, 17 + r * 18) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                });
            }
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, 15, 16, 53) {
                @Override public boolean mayPlace(ItemStack stack) {
                    if (container instanceof SimpleContainer) {
                        return ChargeableItem1201.isDischargeable(stack)
                                && (ChargeableItem1201.capacityOf(stack) <= 0L
                                || ChargeableItem1201.tierOf(stack).level() <= 1);
                    }
                    return container.canPlaceItem(15, stack);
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
        }
        addDataSlots(properties);
    }

    public long energy() {
        return properties.getCount() > 4
                ? EnergyProperties1201.read32(properties, 0, 4)
                : (properties.get(0) & 0xFFFFL);
    }
    public long energyCapacity() {
        return properties.getCount() > 6
                ? Math.max(1L, EnergyProperties1201.read32(properties, 5, 6))
                : 4000L;
    }
    public int waterMb() { return properties.get(1); }
    public int waterCapMb() { return Math.max(1, properties.get(2)); }
    public boolean isMatron() { return matron || properties.get(3) != 0; }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < SLOTS) {
            if (!moveItemStackTo(stack, SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!isMatron()) {
            Slot discharge = slots.get(CropMachineBlockEntity1201.HARVESTER_DISCHARGE_SLOT);
            if (!discharge.mayPlace(stack)
                    || !moveItemStackTo(stack, CropMachineBlockEntity1201.HARVESTER_DISCHARGE_SLOT,
                    CropMachineBlockEntity1201.HARVESTER_DISCHARGE_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            boolean moved = false;
            for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
                for (int i = 0; i < SLOTS && !stack.isEmpty(); i++) {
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
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override public boolean stillValid(Player player) { return inventory.stillValid(player); }
    @Override public void removed(Player player) { super.removed(player); inventory.stopOpen(player); }
}
