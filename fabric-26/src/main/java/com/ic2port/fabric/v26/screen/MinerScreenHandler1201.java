package com.ic2port.fabric.v26.screen;

import com.ic2port.core.energy.VoltageTier;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.machine.MinerBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/** Screen handler for standard Miner and Advanced Miner (28 slots + mode toggles). */
public final class MinerScreenHandler1201 extends AbstractContainerMenu implements Ic2Packets1201.ScreenActionTarget {
    public static final int SLOTS = MinerBlockEntity1201.SIZE;
    private final Container inventory;
    private final ContainerData properties;
    private final MinerBlockEntity1201 miner;
    private final boolean initialAdvanced;

    public MinerScreenHandler1201(int syncId, Inventory playerInv) {
        this(syncId, playerInv, new SimpleContainer(SLOTS), new SimpleContainerData(8), null, false);
    }

    public MinerScreenHandler1201(int syncId, Inventory playerInv, boolean advanced) {
        this(syncId, playerInv, new SimpleContainer(SLOTS), new SimpleContainerData(8), null, advanced);
    }

    public MinerScreenHandler1201(int syncId, Inventory playerInv,
            Container inventory, ContainerData properties, MinerBlockEntity1201 miner) {
        this(syncId, playerInv, inventory, properties, miner, properties.getCount() > 4 && properties.get(4) != 0);
    }

    public MinerScreenHandler1201(int syncId, Inventory playerInv,
            Container inventory, ContainerData properties, MinerBlockEntity1201 miner, boolean advanced) {
        super(ModBlocks1201.MINER_SCREEN, syncId);
        checkContainerSize(inventory, SLOTS);
        checkContainerDataCount(properties, 5);
        this.inventory = inventory;
        this.properties = properties;
        this.miner = miner;
        this.initialAdvanced = advanced;
        if (properties instanceof SimpleContainerData && properties.getCount() > 4) {
            properties.set(4, advanced ? 1 : 0);
        }
        inventory.startOpen(playerInv.player);

        // Exact guiminer.png (176x166) and guiadvminer.png (176x203) slot layouts
        int[] toolX = advanced ? new int[]{8, 8, 8, 8} : new int[]{8, 8, 8, 152};
        int[] toolY = advanced ? new int[]{26, 26, 26, 26} : new int[]{22, 58, 40, 22};
        for (int i = 0; i < 4; i++) {
            int slotIndex = i;
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, slotIndex, toolX[i], toolY[i]) {
                @Override public boolean isActive() {
                    return !isAdvanced() || slotIndex == MinerBlockEntity1201.SCANNER_SLOT;
                }
                @Override public boolean mayPlace(ItemStack stack) {
                    return isActive() && isSlotValid(slotIndex, stack, isAdvanced());
                }
            });
        }
        // Output slots (4..12): guiminer 3x3 inside 3x5 grid [44..116, 22..58]; guiadvminer 4 right + 5 bottom bar
        for (int i = 0; i < 9; i++) {
            int ox = advanced ? (i < 4 ? 152 : (8 + (i - 4) * 18)) : (44 + (i % 3) * 18);
            int oy = advanced ? (i < 4 ? (26 + i * 18) : 100) : (22 + (i / 3) * 18);
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, 4 + i, ox, oy) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
        // Filter slots (13..27): exact 3x5 grid on guiadvminer.png [36..108, 44..80]
        for (int i = 0; i < MinerBlockEntity1201.FILTER_COUNT; i++) {
            int slotIndex = MinerBlockEntity1201.FILTER_START + i;
            int row = i / 5;
            int col = i % 5;
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, slotIndex, 36 + col * 18, 44 + row * 18) {
                @Override public boolean isActive() { return isAdvanced(); }
                @Override public int getMaxStackSize() { return 1; }
                @Override public boolean mayPlace(ItemStack stack) {
                    return isActive() && isSlotValid(slotIndex, stack, isAdvanced());
                }
            });
        }
        // Battery/discharge slot (28): guiminer.png (152,58), guiadvminer.png (8,80)
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, MinerBlockEntity1201.DISCHARGE_SLOT,
                advanced ? 8 : 152, advanced ? 80 : 58) {
            @Override public boolean mayPlace(ItemStack stack) {
                return container instanceof SimpleContainer
                        ? isSlotValid(MinerBlockEntity1201.DISCHARGE_SLOT, stack, isAdvanced())
                        : container.canPlaceItem(MinerBlockEntity1201.DISCHARGE_SLOT, stack);
            }
        });

        int invY = advanced ? 121 : 84;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col + row * 9 + 9, 8 + col * 18, invY + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col, 8 + col * 18, invY + 58));
        }
        addDataSlots(properties);
    }

    public long energy() {
        return properties.getCount() > 5
                ? EnergyProperties1201.read32(properties, 0, 5)
                : (properties.get(0) & 0xFFFFL);
    }
    public long energyCapacity() {
        return properties.getCount() > 7
                ? Math.max(1L, EnergyProperties1201.read32(properties, 6, 7))
                : (isAdvanced() ? 4000L : 800L);
    }
    public int currentY() { return properties.get(1); }
    public boolean silkTouch() { return properties.get(2) != 0; }
    public boolean blacklist() { return properties.get(3) != 0; }
    public boolean isAdvanced() { return properties.getCount() > 4 ? properties.get(4) != 0 : initialAdvanced; }

    @Override
    public void handleScreenAction(ServerPlayer player, int actionId, int arg) {
        if (miner != null && stillValid(player)) {
            miner.handleMachineAction(player, actionId, arg);
        }
    }

    public static boolean isSlotValid(int slot, ItemStack stack, boolean advanced) {
        if (stack.isEmpty()) return false;
        net.minecraft.resources.Identifier itemId = BuiltInRegistries.ITEM.getKey(stack.getItem());
        boolean isIc2 = "ic2port".equals(itemId.getNamespace());
        String path = itemId.getPath();
        if (slot == MinerBlockEntity1201.DRILL_SLOT) return !advanced && isIc2 && path.contains("drill");
        if (slot == MinerBlockEntity1201.SCANNER_SLOT) {
            return isIc2 && (path.equals("od_scanner") || path.equals("ov_scanner") || path.equals("advanced_scanner"));
        }
        if (slot == MinerBlockEntity1201.PIPE_SLOT) return !advanced && isIc2 && path.equals("mining_pipe");
        if (slot == MinerBlockEntity1201.FILLER_SLOT) {
            return !advanced && stack.getItem() instanceof BlockItem;
        }
        if (slot >= MinerBlockEntity1201.FILTER_START
                && slot < MinerBlockEntity1201.FILTER_START + MinerBlockEntity1201.FILTER_COUNT) {
            return advanced && stack.getItem() instanceof BlockItem;
        }
        if (slot == MinerBlockEntity1201.DISCHARGE_SLOT) {
            if (!ChargeableItem1201.isDischargeable(stack)) return false;
            if (ChargeableItem1201.capacityOf(stack) <= 0L) return true;
            int maxTier = advanced ? VoltageTier.HV.level() : VoltageTier.LV.level();
            return ChargeableItem1201.tierOf(stack).level() <= maxTier;
        }
        return false;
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
            // MED-9: route tool/scanner slots before discharge slot so drills do not enter discharge.
            if (isAdvanced() && slots.get(MinerBlockEntity1201.SCANNER_SLOT).mayPlace(stack)
                    && moveItemStackTo(stack, MinerBlockEntity1201.SCANNER_SLOT, MinerBlockEntity1201.SCANNER_SLOT + 1, false)) {
                moved = true;
            } else if (!isAdvanced()) {
                // Keep FILLER_SLOT (3) after DISCHARGE_SLOT so redstone (AliasedBlockItem) enters discharge.
                for (int target = 0; target < 3; target++) {
                    if (slots.get(target).mayPlace(stack) && moveItemStackTo(stack, target, target + 1, false)) {
                        moved = true;
                        break;
                    }
                }
            }
            if (!moved && ChargeableItem1201.isDischargeable(stack)
                    && slots.get(MinerBlockEntity1201.DISCHARGE_SLOT).mayPlace(stack)
                    && moveItemStackTo(stack, MinerBlockEntity1201.DISCHARGE_SLOT, MinerBlockEntity1201.DISCHARGE_SLOT + 1, false)) {
                moved = true;
            }
            if (!moved && !isAdvanced()
                    && slots.get(MinerBlockEntity1201.FILLER_SLOT).mayPlace(stack)
                    && moveItemStackTo(stack, MinerBlockEntity1201.FILLER_SLOT, MinerBlockEntity1201.FILLER_SLOT + 1, false)) {
                moved = true;
            }
            if (!moved && isAdvanced()) {
                int start = MinerBlockEntity1201.FILTER_START;
                int end = MinerBlockEntity1201.FILTER_START + MinerBlockEntity1201.FILTER_COUNT;
                boolean alreadyFiltered = false;
                for (int target = start; target < end; target++) {
                    if (slots.get(target).getItem().is(stack.getItem())) {
                        alreadyFiltered = true;
                        break;
                    }
                }
                if (!alreadyFiltered) {
                    for (int target = start; target < end; target++) {
                        Slot dst = slots.get(target);
                        if (!dst.hasItem() && dst.mayPlace(stack)) {
                            dst.setByPlayer(stack.split(1));
                            dst.setChanged();
                            moved = true;
                            break;
                        }
                    }
                }
            } else if (!moved) {
                for (int target = 0; target < 4; target++) {
                    if (slots.get(target).mayPlace(stack) && moveItemStackTo(stack, target, target + 1, false)) {
                        moved = true;
                        break;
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
