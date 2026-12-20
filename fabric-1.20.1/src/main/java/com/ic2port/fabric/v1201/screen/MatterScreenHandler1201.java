package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.ModBlocks1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.fabric.v1201.Ic2PortFabric1201;
import com.ic2port.fabric.v1201.network.Ic2Packets1201;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class MatterScreenHandler1201 extends ScreenHandler
        implements Ic2Packets1201.ScreenActionTarget {
    private final Inventory inventory;
    private final PropertyDelegate properties;

    public MatterScreenHandler1201(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(7), new ArrayPropertyDelegate(12));
    }

    public MatterScreenHandler1201(int syncId, PlayerInventory playerInventory,
            Inventory inventory, PropertyDelegate properties) {
        super(ModBlocks1201.MATTER_SCREEN, syncId);
        checkSize(inventory, 3);
        checkDataCount(properties, 5);
        this.inventory = inventory;
        this.properties = properties;
        inventory.onOpen(playerInventory.player);
        int[] slotX = {72, 125, 125};
        int[] slotY = {40, 23, 59};
        for (int i = 0; i < 3; i++) {
            addSlot(new Slot(inventory, i, slotX[i], slotY[i]) {
                @Override public boolean canInsert(ItemStack stack) {
                    if ((getIndex() == 2 && machineKind() != 2) || (getIndex() == 1 && machineKind() == 2)) {
                        return false;
                    }
                    return inventory.isValid(getIndex(), stack);
                }
            });
        }
        Inventory upgradeInv = inventory.size() >= 7 ? inventory : new SimpleInventory(4);
        for (int i = 0; i < 4; i++) {
            int slotIdx = inventory.size() >= 7 ? (3 + i) : i;
            addSlot(new Slot(upgradeInv, slotIdx, 152, 8 + i * 18) {
                @Override public boolean isEnabled() { return machineKind() == 0 || machineKind() == 2; }
                @Override public int getMaxItemCount() { return 16; }
                @Override public boolean canInsert(ItemStack stack) {
                    if (!isEnabled() || stack.isEmpty()) return false;
                    Identifier id = Registries.ITEM.getId(stack.getItem());
                    return Ic2PortFabric1201.MOD_ID.equals(id.getNamespace())
                            && UpgradeCatalog.find(id.getPath()) != null
                            && upgradeInv.isValid(getIndex(), stack);
                }
            });
        }
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        addProperties(properties);
    }

    public long energy() { return (properties.get(0) & 0xffffL) | ((properties.get(1) & 0xffffL) << 16); }
    public long energyCapacity() {
        return properties.size() > 8
                ? Math.max(1L, EnergyProperties1201.read32(properties, 7, 8))
                : 1_000_000L;
    }
    public int progress() { return properties.get(2) & 0xffff; }
    public int duration() { return properties.get(3) & 0xffff; }
    public int matter() { return properties.get(4) & 0xffff; }
    public int extraMetric() {
        if (properties.size() > 9) return (int) EnergyProperties1201.read32(properties, 5, 9);
        return properties.size() > 5 ? (properties.get(5) & 0xffff) : 0;
    }
    public int machineKind() { return properties.size() > 6 ? properties.get(6) : 0; }
    public int selectedItemRawId() {
        if (properties.size() > 11) return (int) EnergyProperties1201.read32(properties, 10, 11);
        return properties.size() > 10 ? (properties.get(10) & 0xFFFF) : 0;
    }

    @Override
    public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (inventory instanceof Ic2Packets1201.MachineActionHandler handler
                && canUse(player)) {
            handler.handleMachineAction(player, actionId, arg);
        }
    }

    @Override public ItemStack quickMove(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack moving = slot.getStack();
        ItemStack original = moving.copy();
        if (index < 7) {
            if (!insertItem(moving, 7, slots.size(), true)) return ItemStack.EMPTY;
        } else if ((machineKind() == 0 || machineKind() == 2) && slots.get(3).canInsert(moving)) {
            if (!insertItem(moving, 3, 7, false)) return ItemStack.EMPTY;
        } else if (slots.get(0).canInsert(moving)) {
            if (!insertItem(moving, 0, 1, false)) return ItemStack.EMPTY;
        } else if (slots.get(1).canInsert(moving)) {
            if (!insertItem(moving, 1, 2, false)) return ItemStack.EMPTY;
        } else if (slots.get(2).canInsert(moving)) {
            if (!insertItem(moving, 2, 3, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (moving.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return original;
    }

    @Override public boolean canUse(PlayerEntity player) { return inventory.canPlayerUse(player); }
    @Override public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        inventory.onClose(player);
    }
}
