package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.ModBlocks1201;
import com.ic2port.fabric.v1201.item.ChargeableItem1201;
import com.ic2port.fabric.v1201.network.Ic2Packets1201;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;

public final class StorageScreenHandler1201 extends ScreenHandler implements Ic2Packets1201.ScreenActionTarget {
    private final PropertyDelegate properties;
    private final ScreenHandlerContext context;
    private final long fallbackCapacity;
    private final Inventory blockInventory;
    private final boolean isTransformer;

    public StorageScreenHandler1201(int syncId, PlayerInventory inventory) {
        this(syncId, inventory, new SimpleInventory(6), new ArrayPropertyDelegate(10),
                ScreenHandlerContext.EMPTY, 40_000L, false);
    }

    public StorageScreenHandler1201(int syncId, PlayerInventory inventory, PropertyDelegate properties,
            ScreenHandlerContext context) {
        this(syncId, inventory, new SimpleInventory(6), properties, context, 40_000L, false);
    }

    public StorageScreenHandler1201(int syncId, PlayerInventory inventory, PropertyDelegate properties,
            ScreenHandlerContext context, long capacity) {
        this(syncId, inventory, new SimpleInventory(6), properties, context, capacity, false);
    }

    public StorageScreenHandler1201(int syncId, PlayerInventory inventory, Inventory blockInventory,
            PropertyDelegate properties, ScreenHandlerContext context, long capacity, boolean isTransformer) {
        super(ModBlocks1201.STORAGE_SCREEN, syncId);
        this.properties = properties;
        this.context = context;
        this.fallbackCapacity = capacity;
        this.blockInventory = blockInventory != null ? blockInventory : new SimpleInventory(6);
        this.isTransformer = isTransformer;
        checkDataCount(properties, 1);
        addProperties(properties);
        this.blockInventory.onOpen(inventory.player);

        // Charge (0) & Discharge (1) slots matching guielectricblock.png
        addSlot(new Slot(this.blockInventory, 0, 56, 17) {
            @Override public boolean canInsert(ItemStack stack) {
                return ChargeableItem1201.capacityOf(stack) > 0
                        && ChargeableItem1201.tierOf(stack).level() <= maxTierLevel()
                        && StorageScreenHandler1201.this.blockInventory.isValid(0, stack);
            }
            @Override public int getMaxItemCount() { return 1; }
        });
        addSlot(new Slot(this.blockInventory, 1, 56, 53) {
            @Override public boolean canInsert(ItemStack stack) {
                return ChargeableItem1201.isDischargeable(stack)
                        && (ChargeableItem1201.consumableEnergyOf(stack) > 0
                        || ChargeableItem1201.tierOf(stack).level() <= maxTierLevel())
                        && StorageScreenHandler1201.this.blockInventory.isValid(1, stack);
            }
        });
        // Armor charging slots (2..5) matching guielectricblock.png
        for (int a = 0; a < 4; a++) {
            final int slotIdx = 2 + a;
            addSlot(new Slot(this.blockInventory, slotIdx, 8 + a * 18, 84) {
                @Override public boolean canInsert(ItemStack stack) {
                    return stack.getItem() instanceof ArmorItem && ChargeableItem1201.capacityOf(stack) > 0
                            && ChargeableItem1201.tierOf(stack).level() <= maxTierLevel()
                            && StorageScreenHandler1201.this.blockInventory.isValid(slotIdx, stack);
                }
                @Override public int getMaxItemCount() { return 1; }
            });
        }
        addPlayerInventory(inventory);
    }

    private void addPlayerInventory(PlayerInventory inv) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 114 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 8 + col * 18, 172));
    }

    public long stored() {
        return properties.size() >= EnergyProperties1201.SIZE
                ? EnergyProperties1201.read(properties, 0) : properties.get(0);
    }

    public long capacity() {
        if (properties.size() >= EnergyProperties1201.SIZE) {
            long read = EnergyProperties1201.read(properties, 4);
            if (read > 0) return read;
        }
        return fallbackCapacity;
    }

    public int modeOrdinal() {
        return properties.size() >= 9 ? properties.get(8) : 0;
    }

    public int outputRate() {
        return properties.size() >= 10 ? properties.get(9) : 0;
    }

    public boolean isTransformer() { return isTransformer; }

    private int maxTierLevel() {
        long cap = capacity();
        if (cap <= 40_000L) return 1;
        if (cap <= 300_000L) return 2;
        if (cap <= 4_000_000L) return 3;
        return 4;
    }

    @Override public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (!canUse(player) || player.isSpectator()) return;
        context.run((world, pos) -> {
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof Ic2Packets1201.MachineActionHandler handler) {
                handler.handleMachineAction(player, actionId, arg);
                sendContentUpdates();
            }
        });
    }

    @Override public ItemStack quickMove(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        int containerSlots = 6;
        if (index < containerSlots) {
            if (!insertItem(stack, containerSlots, slots.size(), true)) return ItemStack.EMPTY;
        } else if (ChargeableItem1201.consumableEnergyOf(stack) > 0) {
            if (!slots.get(1).canInsert(stack) || !insertItem(stack, 1, 2, false)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ArmorItem && ChargeableItem1201.capacityOf(stack) > 0) {
            boolean moved = slots.get(2).canInsert(stack) && insertItem(stack, 2, containerSlots, false);
            if (!moved && (!slots.get(0).canInsert(stack) || !insertItem(stack, 0, 1, false))) return ItemStack.EMPTY;
        } else if (ChargeableItem1201.capacityOf(stack) > 0) {
            boolean full = ChargeableItem1201.charge(stack) >= ChargeableItem1201.capacityOf(stack);
            int first = full ? 1 : 0;
            int second = full ? 0 : 1;
            boolean moved = slots.get(first).canInsert(stack) && insertItem(stack, first, first + 1, false);
            if (!moved && (!slots.get(second).canInsert(stack) || !insertItem(stack, second, second + 1, false))) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return copy;
    }

    @Override public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        this.blockInventory.onClose(player);
    }

    @Override public boolean canUse(PlayerEntity player) {
        return blockInventory.canPlayerUse(player) && context.get((world, pos) -> !world.getBlockState(pos).isAir()
                && player.squaredDistanceTo(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64, true);
    }
}
