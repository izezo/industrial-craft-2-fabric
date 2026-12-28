package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.ModBlocks1201;
import com.ic2port.fabric.v115.ModItems1201;
import com.ic2port.fabric.v115.machine.PatternStorageBlockEntity1201;
import com.ic2port.fabric.v115.network.Ic2Packets1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.container.ArrayPropertyDelegate;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.container.Container;
import net.minecraft.container.Slot;
import net.minecraft.server.network.ServerPlayerEntity;

/** Screen handler for Pattern Storage with crystal import/export and pattern cycling. */
public final class PatternStorageScreenHandler1201 extends Container implements Ic2Packets1201.ScreenActionTarget {
    private final Inventory inventory;
    private final PropertyDelegate properties;
    private final PatternStorageBlockEntity1201 storage;

    public PatternStorageScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new BasicInventory(PatternStorageBlockEntity1201.SIZE),
                new ArrayPropertyDelegate(6), null);
    }

    public PatternStorageScreenHandler1201(int syncId, PlayerInventory playerInv,
            Inventory inventory, PropertyDelegate properties, PatternStorageBlockEntity1201 storage) {
        super(ModBlocks1201.PATTERN_STORAGE_SCREEN, syncId);
        checkContainerSize(inventory, PatternStorageBlockEntity1201.SIZE);
        checkContainerDataCount(properties, 4);
        this.inventory = inventory;
        this.properties = properties;
        this.storage = storage;
        inventory.onInvOpen(playerInv.player);

        // Exact guipatternstorage.png crystal slot [17,19] + secondary export slot [152,19]
        addSlot(new Slot(inventory, 0, 18, 20) {
            @Override public boolean canInsert(ItemStack stack) {
                return !stack.isEmpty() && com.ic2port.fabric.v115.util.Misc116.isOf(stack, ModItems1201.MEMORY_CRYSTAL);
            }
        });
        addSlot(new Slot(inventory, 1, 152, 20) {
            @Override public boolean canInsert(ItemStack stack) { return false; }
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

    public int patternCount() { return properties.get(0); }
    public int selectedIndex() { return properties.get(1); }
    public int selectedUuMb() { return properties.get(2); }
    public int selectedEuK() { return properties.get(3); }
    public int selectedItemRawId() {
        if (properties.size() > 5) return (int) EnergyProperties1201.read32(properties, 4, 5);
        return properties.size() > 4 ? (properties.get(4) & 0xFFFF) : 0;
    }

    @Override
    public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (storage != null && canUse(player)) {
            storage.handleMachineAction(player, actionId, arg);
        }
    }

    @Override
    public ItemStack transferSlot(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        if (index < 2) {
            if (!insertItem(stack, 2, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!slots.get(0).canInsert(stack)) return ItemStack.EMPTY;
            if (!insertItem(stack, 0, 1, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return copy;
    }

    @Override public boolean canUse(PlayerEntity player) { return inventory.canPlayerUseInv(player); }
    @Override public void close(PlayerEntity player) { super.close(player); inventory.onInvClose(player); }
}
