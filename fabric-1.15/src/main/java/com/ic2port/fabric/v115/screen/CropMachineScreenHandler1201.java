package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.ModBlocks1201;
import com.ic2port.fabric.v115.crop.CropMachineBlockEntity1201;
import com.ic2port.fabric.v115.item.ChargeableItem1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.PacketByteBuf;
import net.minecraft.container.ArrayPropertyDelegate;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.container.Container;
import net.minecraft.container.Slot;

/** Screen handler for Crop Harvester and Crop Matron (16 slots + water/EU gauges). */
public final class CropMachineScreenHandler1201 extends Container {
    public static final int SLOTS = CropMachineBlockEntity1201.INVENTORY_SIZE;
    private final Inventory inventory;
    private final PropertyDelegate properties;
    private final boolean matron;

    public CropMachineScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new BasicInventory(SLOTS), new ArrayPropertyDelegate(7), false);
    }

    public CropMachineScreenHandler1201(int syncId, PlayerInventory playerInv, PacketByteBuf buf) {
        this(syncId, playerInv, new BasicInventory(SLOTS), defaultProps(buf.readBoolean()), false, true);
    }

    public CropMachineScreenHandler1201(int syncId, PlayerInventory playerInv,
            Inventory inventory, PropertyDelegate properties) {
        this(syncId, playerInv, inventory, properties, properties.get(3) != 0);
    }

    public CropMachineScreenHandler1201(int syncId, PlayerInventory playerInv,
            Inventory inventory, PropertyDelegate properties, boolean matron) {
        this(syncId, playerInv, inventory, properties, matron, false);
    }

    private static PropertyDelegate defaultProps(boolean isMatron) {
        net.minecraft.container.ArrayPropertyDelegate props = new ArrayPropertyDelegate(7);
        props.set(3, isMatron ? 1 : 0);
        return props;
    }

    private CropMachineScreenHandler1201(int syncId, PlayerInventory playerInv,
            Inventory inventory, PropertyDelegate properties, boolean matron, boolean fromBuf) {
        super(ModBlocks1201.CROP_MACHINE_SCREEN, syncId);
        checkContainerSize(inventory, SLOTS);
        checkContainerDataCount(properties, 4);
        this.inventory = inventory;
        this.properties = properties;
        this.matron = fromBuf ? (properties.get(3) != 0) : matron;
        inventory.onInvOpen(playerInv.player);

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
                addSlot(new Slot(inventory, slotIdx, matronCoords[idx][0], matronCoords[idx][1]) {
                    @Override public boolean canInsert(ItemStack stack) {
                        if (inventory instanceof BasicInventory) {
                            return CropMachineBlockEntity1201.isSupplyItem(stack);
                        }
                        return inventory.isValidInvStack(slotIdx, stack);
                    }
                });
            }
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 9; col++) {
                    addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 110 + row * 18));
                }
            }
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col, 8 + col * 18, 168));
            }
        } else {
            // Exact guicropharvester.png layout (176x166): 5x3 output grid + slot 15 at (16,53)
            for (int idx = 0; idx < 15; idx++) {
                final int slotIdx = idx;
                int c = idx % 5;
                int r = idx / 5;
                addSlot(new Slot(inventory, slotIdx, 48 + c * 18, 17 + r * 18) {
                    @Override public boolean canInsert(ItemStack stack) { return false; }
                });
            }
            addSlot(new Slot(inventory, 15, 16, 53) {
                @Override public boolean canInsert(ItemStack stack) {
                    if (inventory instanceof BasicInventory) {
                        return ChargeableItem1201.isDischargeable(stack)
                                && (ChargeableItem1201.capacityOf(stack) <= 0L
                                || ChargeableItem1201.tierOf(stack).level() <= 1);
                    }
                    return inventory.isValidInvStack(15, stack);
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
        }
        addProperties(properties);
    }

    public long energy() {
        return properties.size() > 4
                ? EnergyProperties1201.read32(properties, 0, 4)
                : (properties.get(0) & 0xFFFFL);
    }
    public long energyCapacity() {
        return properties.size() > 6
                ? Math.max(1L, EnergyProperties1201.read32(properties, 5, 6))
                : 4000L;
    }
    public int waterMb() { return properties.get(1); }
    public int waterCapMb() { return Math.max(1, properties.get(2)); }
    public boolean isMatron() { return matron || properties.get(3) != 0; }

    @Override
    public ItemStack transferSlot(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        if (index < SLOTS) {
            if (!insertItem(stack, SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!isMatron()) {
            Slot discharge = slots.get(CropMachineBlockEntity1201.HARVESTER_DISCHARGE_SLOT);
            if (!discharge.canInsert(stack)
                    || !insertItem(stack, CropMachineBlockEntity1201.HARVESTER_DISCHARGE_SLOT,
                    CropMachineBlockEntity1201.HARVESTER_DISCHARGE_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            boolean moved = false;
            for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
                for (int i = 0; i < SLOTS && !stack.isEmpty(); i++) {
                    Slot dst = slots.get(i);
                    if (!com.ic2port.fabric.v115.util.Misc116.slotEnabled(dst) || !dst.canInsert(stack)) continue;
                    ItemStack cur = dst.getStack();
                    int limit = Math.min(dst.getMaxStackAmount(stack), stack.getMaxCount());
                    if (pass == 0 && !cur.isEmpty() && com.ic2port.fabric.v115.util.Misc116.canCombine(cur, stack) && cur.getCount() < limit) {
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

    @Override public boolean canUse(PlayerEntity player) { return inventory.canPlayerUseInv(player); }
    @Override public void close(PlayerEntity player) { super.close(player); inventory.onInvClose(player); }
}
