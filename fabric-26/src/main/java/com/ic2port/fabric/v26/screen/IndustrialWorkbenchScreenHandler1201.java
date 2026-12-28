package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.Level;

/** Persistent 3x3 grid + 18-slot buffer + Forge Hammer & Cutters workbench screen handler. */
public final class IndustrialWorkbenchScreenHandler1201 extends AbstractContainerMenu implements Ic2Packets1201.ScreenActionTarget {
    public static final int GRID_START = 0;
    public static final int GRID_SIZE = 9;
    public static final int BUFFER_START = 9;
    public static final int BUFFER_SIZE = 18;
    public static final int HAMMER_SLOT = 27;
    public static final int CUTTER_SLOT = 28;
    public static final int MACHINE_SLOTS = LogisticsBlockEntity1201.SIZE;

    private final Container inventory;
    private final LogisticsBlockEntity1201 entity;
    private final Level world;
    private final ResultContainer resultInv = new ResultContainer();

    public IndustrialWorkbenchScreenHandler1201(int syncId, Inventory playerInv) {
        this(syncId, playerInv, new SimpleContainer(MACHINE_SLOTS), null);
    }

    public IndustrialWorkbenchScreenHandler1201(int syncId, Inventory playerInv,
            Container inventory, LogisticsBlockEntity1201 entity) {
        super(ModBlocks1201.INDUSTRIAL_WORKBENCH_SCREEN, syncId);
        checkContainerSize(inventory, MACHINE_SLOTS);
        this.inventory = inventory;
        this.entity = entity;
        this.world = playerInv.player != null ? com.ic2port.fabric.v26.util.World121.entityWorld(playerInv.player) : null;
        inventory.startOpen(playerInv.player);

        // 3x3 crafting grid (0..8) matching guiindustrialworkbench.png
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                int idx = r * 3 + c;
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, idx, 30 + c * 18, 43 + r * 18) {
                    @Override public void setChanged() {
                        super.setChanged();
                        updateResultPreview();
                    }
                });
            }
        }
        // 18-slot buffer (9..26)
        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 9; c++) {
                int idx = BUFFER_START + r * 9 + c;
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, idx, 8 + c * 18, 106 + r * 18));
            }
        }
        // Hammer (27) & Cutters (28) tool slots
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, HAMMER_SLOT, 7, 17) {
            @Override public int getMaxStackSize() { return 1; }
            @Override public boolean mayPlace(ItemStack stack) {
                return !stack.isEmpty() && stack.is(ModItems1201.byId("forge_hammer"));
            }
        });
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, CUTTER_SLOT, 91, 17) {
            @Override public int getMaxStackSize() { return 1; }
            @Override public boolean mayPlace(ItemStack stack) {
                return !stack.isEmpty() && stack.is(ModItems1201.byId("cutter"));
            }
        });
        // Result preview slot (handler index 29) centered inside 26x26 large well (119,56)
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(resultInv, 0, 124, 61) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) {
                updateResultPreview();
                return !resultInv.getItem(0).isEmpty();
            }
            @Override public ItemStack remove(int amount) {
                ItemStack cur = resultInv.getItem(0);
                if (cur.isEmpty()) return ItemStack.EMPTY;
                return super.remove(cur.getCount());
            }
            @Override public void onTake(Player player, ItemStack stack) {
                if (player instanceof ServerPlayer && entity != null) {
                    if (!entity.consumeWorkbenchGridOnce()) {
                        stack.setCount(0);
                        updateResultPreview();
                        return;
                    }
                    updateResultPreview();
                }
                super.onTake(player, stack);
            }
        });

        // Player inventory (handler indices 30..65)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col + row * 9 + 9, 8 + col * 18, 146 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col, 8 + col * 18, 204));
        }
        updateResultPreview();
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != this.resultInv && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public void clicked(int slotIndex, int button, ContainerInput actionType, Player player) {
        if (slotIndex == MACHINE_SLOTS && actionType == ContainerInput.PICKUP_ALL) {
            return;
        }
        if (slotIndex == MACHINE_SLOTS && actionType == ContainerInput.PICKUP) {
            updateResultPreview();
            ItemStack cursor = getCarried();
            ItemStack preview = resultInv.getItem(0);
            if (!cursor.isEmpty()) {
                if (preview.isEmpty() || !ItemStack.isSameItemSameComponents(cursor, preview)
                        || cursor.getCount() + preview.getCount() > cursor.getMaxStackSize()) {
                    return;
                }
                if (player instanceof ServerPlayer && entity != null) {
                    if (!entity.consumeWorkbenchGridOnce()) {
                        updateResultPreview();
                        return;
                    }
                    cursor.grow(preview.getCount());
                    updateResultPreview();
                }
                return;
            }
        }
        super.clicked(slotIndex, button, actionType, player);
    }

    public void updateResultPreview() {
        if (world == null || world.isClientSide()) return;
        TransientCraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
            @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player player) { return true; }
        }, 3, 3);
        for (int i = 0; i < 9; i++) {
            grid.setItem(i, inventory.getItem(i));
        }
        var gridInput = com.ic2port.fabric.v26.util.Recipe121.craftingInput(grid);
        Optional<CraftingRecipe> match = com.ic2port.fabric.v26.util.Recipe121.matchCrafting(world, gridInput)
                .map(net.minecraft.world.item.crafting.RecipeHolder::value);
        resultInv.setItem(0, match.map(r -> r.assemble(gridInput)).orElse(ItemStack.EMPTY));
    }

    @Override
    public void broadcastChanges() {
        updateResultPreview();
        super.broadcastChanges();
    }

    @Override
    public void slotsChanged(Container inv) {
        super.slotsChanged(inv);
        updateResultPreview();
    }

    @Override
    public void handleScreenAction(ServerPlayer player, int actionId, int arg) {
        if (entity != null && stillValid(player)) {
            entity.handleMachineAction(player, actionId, arg);
            updateResultPreview();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int playerStart = MACHINE_SLOTS + 1;
        if (index == MACHINE_SLOTS) {
            // Shift-click result slot: craft batch via entity if recipe still valid
            updateResultPreview();
            if (resultInv.getItem(0).isEmpty()) return ItemStack.EMPTY;
            if (entity != null && player instanceof ServerPlayer sp) {
                entity.craftWorkbenchToPlayer(sp, true);
                updateResultPreview();
            }
            return ItemStack.EMPTY;
        } else if (index < MACHINE_SLOTS) {
            if (!moveItemStackTo(stack, playerStart, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (slots.get(HAMMER_SLOT).mayPlace(stack)) {
                if (moveItemStackTo(stack, HAMMER_SLOT, HAMMER_SLOT + 1, false)) {
                    if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
                    updateResultPreview();
                    return copy;
                }
            }
            if (slots.get(CUTTER_SLOT).mayPlace(stack)) {
                if (moveItemStackTo(stack, CUTTER_SLOT, CUTTER_SLOT + 1, false)) {
                    if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
                    updateResultPreview();
                    return copy;
                }
            }
            if (!moveItemStackTo(stack, BUFFER_START, BUFFER_START + BUFFER_SIZE, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        updateResultPreview();
        return copy;
    }

    @Override public boolean stillValid(Player player) { return inventory.stillValid(player); }
    @Override public void removed(Player player) { super.removed(player); inventory.stopOpen(player); }
}
