package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.machine.PatternStorageBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Screen handler for Pattern Storage with crystal import/export and pattern cycling. */
public final class PatternStorageScreenHandler1201 extends AbstractContainerMenu implements Ic2Packets1201.ScreenActionTarget {
    private final Container inventory;
    private final ContainerData properties;
    private final PatternStorageBlockEntity1201 storage;

    public PatternStorageScreenHandler1201(int syncId, Inventory playerInv) {
        this(syncId, playerInv, new SimpleContainer(PatternStorageBlockEntity1201.SIZE),
                new SimpleContainerData(6), null);
    }

    public PatternStorageScreenHandler1201(int syncId, Inventory playerInv,
            Container inventory, ContainerData properties, PatternStorageBlockEntity1201 storage) {
        super(ModBlocks1201.PATTERN_STORAGE_SCREEN, syncId);
        checkContainerSize(inventory, PatternStorageBlockEntity1201.SIZE);
        checkContainerDataCount(properties, 4);
        this.inventory = inventory;
        this.properties = properties;
        this.storage = storage;
        inventory.startOpen(playerInv.player);

        // Exact guipatternstorage.png crystal slot [17,19] + secondary export slot [152,19]
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, 0, 18, 20) {
            @Override public boolean mayPlace(ItemStack stack) {
                return !stack.isEmpty() && stack.is(ModItems1201.MEMORY_CRYSTAL);
            }
        });
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, 1, 152, 20) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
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

    public int patternCount() { return properties.get(0); }
    public int selectedIndex() { return properties.get(1); }
    public int selectedUuMb() { return properties.get(2); }
    public int selectedEuK() { return properties.get(3); }
    public int selectedItemRawId() {
        if (properties.getCount() > 5) return (int) EnergyProperties1201.read32(properties, 4, 5);
        return properties.getCount() > 4 ? (properties.get(4) & 0xFFFF) : 0;
    }

    @Override
    public void handleScreenAction(ServerPlayer player, int actionId, int arg) {
        if (storage != null && stillValid(player)) {
            storage.handleMachineAction(player, actionId, arg);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < 2) {
            if (!moveItemStackTo(stack, 2, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!slots.get(0).mayPlace(stack)) return ItemStack.EMPTY;
            if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override public boolean stillValid(Player player) { return inventory.stillValid(player); }
    @Override public void removed(Player player) { super.removed(player); inventory.stopOpen(player); }
}
