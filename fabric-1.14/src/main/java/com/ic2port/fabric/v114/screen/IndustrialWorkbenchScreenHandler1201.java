package com.ic2port.fabric.v114.screen;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v114.network.Ic2Packets1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.CraftingResultInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.RecipeType;
import net.minecraft.container.Container;
import net.minecraft.container.Slot;
import net.minecraft.container.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;

import java.util.Optional;

/** Persistent 3x3 grid + 18-slot buffer + Forge Hammer & Cutters workbench screen handler. */
public final class IndustrialWorkbenchScreenHandler1201 extends Container implements Ic2Packets1201.ScreenActionTarget {
    public static final int GRID_START = 0;
    public static final int GRID_SIZE = 9;
    public static final int BUFFER_START = 9;
    public static final int BUFFER_SIZE = 18;
    public static final int HAMMER_SLOT = 27;
    public static final int CUTTER_SLOT = 28;
    public static final int MACHINE_SLOTS = LogisticsBlockEntity1201.SIZE;

    private final Inventory inventory;
    private final LogisticsBlockEntity1201 entity;
    private final World world;
    private final CraftingResultInventory resultInv = new CraftingResultInventory();

    public IndustrialWorkbenchScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new BasicInventory(MACHINE_SLOTS), null);
    }

    public IndustrialWorkbenchScreenHandler1201(int syncId, PlayerInventory playerInv,
            Inventory inventory, LogisticsBlockEntity1201 entity) {
        super(ModBlocks1201.INDUSTRIAL_WORKBENCH_SCREEN, syncId);
        checkContainerSize(inventory, MACHINE_SLOTS);
        this.inventory = inventory;
        this.entity = entity;
        this.world = playerInv.player != null ? playerInv.player.world : null;
        inventory.onInvOpen(playerInv.player);

        // 3x3 crafting grid (0..8) matching guiindustrialworkbench.png
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                int idx = r * 3 + c;
                addSlot(new Slot(inventory, idx, 30 + c * 18, 43 + r * 18) {
                    @Override public void markDirty() {
                        super.markDirty();
                        updateResultPreview();
                    }
                });
            }
        }
        // 18-slot buffer (9..26)
        for (int r = 0; r < 2; r++) {
            for (int c = 0; c < 9; c++) {
                int idx = BUFFER_START + r * 9 + c;
                addSlot(new Slot(inventory, idx, 8 + c * 18, 106 + r * 18));
            }
        }
        // Hammer (27) & Cutters (28) tool slots
        addSlot(new Slot(inventory, HAMMER_SLOT, 7, 17) {
            @Override public int getMaxStackAmount() { return 1; }
            @Override public boolean canInsert(ItemStack stack) {
                return !stack.isEmpty() && com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("forge_hammer"));
            }
        });
        addSlot(new Slot(inventory, CUTTER_SLOT, 91, 17) {
            @Override public int getMaxStackAmount() { return 1; }
            @Override public boolean canInsert(ItemStack stack) {
                return !stack.isEmpty() && com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("cutter"));
            }
        });
        // Result preview slot (handler index 29) centered inside 26x26 large well (119,56)
        addSlot(new Slot(resultInv, 0, 124, 61) {
            @Override public boolean canInsert(ItemStack stack) { return false; }
            @Override public boolean canTakeItems(PlayerEntity player) {
                updateResultPreview();
                return !resultInv.getInvStack(0).isEmpty();
            }
            @Override public ItemStack takeStack(int amount) {
                ItemStack cur = resultInv.getInvStack(0);
                if (cur.isEmpty()) return ItemStack.EMPTY;
                return super.takeStack(cur.getCount());
            }
            @Override public ItemStack onTakeItem(PlayerEntity player, ItemStack stack) {
                if (player instanceof ServerPlayerEntity && entity != null) {
                    if (!entity.consumeWorkbenchGridOnce()) {
                        stack.setCount(0);
                        updateResultPreview();
                        return stack;
                    }
                    updateResultPreview();
                }
                return super.onTakeItem(player, stack);
            }
        });

        // Player inventory (handler indices 30..65)
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 146 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, 204));
        }
        updateResultPreview();
    }

    @Override
    public boolean canInsertIntoSlot(ItemStack stack, Slot slot) {
        return slot.inventory != this.resultInv && super.canInsertIntoSlot(stack, slot);
    }

    @Override
    public ItemStack onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        if (slotIndex == MACHINE_SLOTS && actionType == SlotActionType.PICKUP_ALL) {
            return ItemStack.EMPTY;
        }
        if (slotIndex == MACHINE_SLOTS && actionType == SlotActionType.PICKUP) {
            updateResultPreview();
            ItemStack cursor = player.inventory.getCursorStack();
            ItemStack preview = resultInv.getInvStack(0);
            if (!cursor.isEmpty()) {
                if (preview.isEmpty() || !com.ic2port.fabric.v114.util.Misc116.canCombine(cursor, preview)
                        || cursor.getCount() + preview.getCount() > cursor.getMaxCount()) {
                    return ItemStack.EMPTY;
                }
                if (player instanceof ServerPlayerEntity && entity != null) {
                    if (!entity.consumeWorkbenchGridOnce()) {
                        updateResultPreview();
                        return ItemStack.EMPTY;
                    }
                    cursor.increment(preview.getCount());
                    updateResultPreview();
                }
                return ItemStack.EMPTY;
            }
        }
        return super.onSlotClick(slotIndex, button, actionType, player);
    }

    public void updateResultPreview() {
        if (world == null) return;
        CraftingInventory grid = new CraftingInventory(new Container(null, 0) {
            @Override public ItemStack transferSlot(PlayerEntity player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean canUse(PlayerEntity player) { return true; }
        }, 3, 3);
        for (int i = 0; i < 9; i++) {
            grid.setInvStack(i, inventory.getInvStack(i));
        }
        Optional<CraftingRecipe> match = world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, grid, world);
        resultInv.setInvStack(0, match.map(r -> r.craft(grid/* rm-wrm */)).orElse(ItemStack.EMPTY));
    }

    @Override
    public void sendContentUpdates() {
        updateResultPreview();
        super.sendContentUpdates();
    }

    @Override
    public void onContentChanged(Inventory inv) {
        super.onContentChanged(inv);
        updateResultPreview();
    }

    @Override
    public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (entity != null && canUse(player)) {
            entity.handleMachineAction(player, actionId, arg);
            updateResultPreview();
        }
    }

    @Override
    public ItemStack transferSlot(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        int playerStart = MACHINE_SLOTS + 1;
        if (index == MACHINE_SLOTS) {
            // Shift-click result slot: craft batch via entity if recipe still valid
            updateResultPreview();
            if (resultInv.getInvStack(0).isEmpty()) return ItemStack.EMPTY;
            if (entity != null && player instanceof ServerPlayerEntity) { ServerPlayerEntity sp = (ServerPlayerEntity) (player); 
                entity.craftWorkbenchToPlayer(sp, true);
                updateResultPreview();
            }
            return ItemStack.EMPTY;
        } else if (index < MACHINE_SLOTS) {
            if (!insertItem(stack, playerStart, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (slots.get(HAMMER_SLOT).canInsert(stack)) {
                if (insertItem(stack, HAMMER_SLOT, HAMMER_SLOT + 1, false)) {
                    if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY); else slot.markDirty();
                    updateResultPreview();
                    return copy;
                }
            }
            if (slots.get(CUTTER_SLOT).canInsert(stack)) {
                if (insertItem(stack, CUTTER_SLOT, CUTTER_SLOT + 1, false)) {
                    if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY); else slot.markDirty();
                    updateResultPreview();
                    return copy;
                }
            }
            if (!insertItem(stack, BUFFER_START, BUFFER_START + BUFFER_SIZE, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        updateResultPreview();
        return copy;
    }

    @Override public boolean canUse(PlayerEntity player) { return inventory.canPlayerUseInv(player); }
    @Override public void close(PlayerEntity player) { super.close(player); inventory.onInvClose(player); }
}
