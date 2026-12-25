package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Screen handler for IC2 logistics, batch crafter, fluid distributor/regulator, Energy-O-Mat and Chunk Loader. */
public final class LogisticsScreenHandler1201 extends AbstractContainerMenu implements Ic2Packets1201.ScreenActionTarget {
    public static final int SLOTS = LogisticsBlockEntity1201.SIZE;
    public static final int DISPLAY_SLOTS = 27;
    private final Container inventory;
    private final ContainerData properties;
    private final LogisticsBlockEntity1201 entity;
    private final String machineId;

    public LogisticsScreenHandler1201(int syncId, Inventory playerInv) {
        this(syncId, playerInv, new SimpleContainer(SLOTS), new SimpleContainerData(13), null, "item_buffer");
    }

    public LogisticsScreenHandler1201(int syncId, Inventory playerInv, String machineId) {
        this(syncId, playerInv, new SimpleContainer(SLOTS), machineId);
    }

    private LogisticsScreenHandler1201(int syncId, Inventory playerInv, Container inv, String machineId) {
        this(syncId, playerInv, inv, defaultPropsFor(machineId), null, machineId);
    }

    private static ContainerData defaultPropsFor(String machineId) {
        SimpleContainerData d = new SimpleContainerData(13);
        d.set(9, idToKind(machineId));
        return d;
    }

    public LogisticsScreenHandler1201(int syncId, Inventory playerInv,
            Container inventory, ContainerData properties, LogisticsBlockEntity1201 entity) {
        this(syncId, playerInv, inventory, properties, entity,
                entity != null ? entity.machineId() : kindToId(properties.getCount() > 9 ? properties.get(9) : 0));
    }

    public LogisticsScreenHandler1201(int syncId, Inventory playerInv,
            Container inventory, ContainerData properties, LogisticsBlockEntity1201 entity, String machineId) {
        super(ModBlocks1201.LOGISTICS_SCREEN, syncId);
        checkContainerSize(inventory, DISPLAY_SLOTS);
        checkContainerDataCount(properties, 5);
        this.inventory = inventory;
        this.properties = properties;
        this.entity = entity;
        this.machineId = machineId == null || machineId.isEmpty() ? "item_buffer" : machineId;
        inventory.startOpen(playerInv.player);

        int[] invPos = playerInvPos(this.machineId);
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                final int idx = r * 9 + c;
                int[] xy = slotPos(this.machineId, idx);
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, idx, xy[0], xy[1]) {
                    @Override public boolean isActive() {
                        int k = machineKind();
                        if (k == 4 || k == 5) return false;
                        if (k == 1) return idx < 19;
                        if (k == 2) return idx < 2;
                        if (k == 3) return idx < 9 || (idx >= 18 && idx < 25);
                        if (k == 6) return idx < 9;
                        return true;
                    }
                    @Override public boolean mayPlace(ItemStack stack) {
                        int k = machineKind();
                        if (!isActive()) return false;
                        if (k == 1 && idx >= 18) return false;
                        if (k == 3 && idx >= 9) return false;
                        return container.canPlaceItem(idx, stack);
                    }
                    @Override public boolean mayPickup(Player player) {
                        return machineKind() != 3 || idx < 9;
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col + row * 9 + 9, invPos[0] + col * 18, invPos[1] + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col, invPos[0] + col * 18, invPos[1] + 58));
        }
        addDataSlots(properties);
    }

    public static int idToKind(String id) {
        if (id == null) return 0;
        return switch (id) {
            case "batch_crafter" -> 1;
            case "energy_o_mat" -> 2;
            case "sorting_machine" -> 3;
            case "fluid_regulator" -> 4;
            case "fluid_distributor", "weighted_fluid_distributor", "chunk_loader" -> 5;
            case "weighted_item_distributor" -> 6;
            default -> 0;
        };
    }

    public static String kindToId(int kind) {
        return switch (kind) {
            case 1 -> "batch_crafter";
            case 2 -> "energy_o_mat";
            case 3 -> "sorting_machine";
            case 4 -> "fluid_regulator";
            case 5 -> "fluid_distributor";
            case 6 -> "weighted_item_distributor";
            default -> "item_buffer";
        };
    }

    public String machineId() { return machineId; }

    public int panelWidth() {
        return "sorting_machine".equals(machineId) ? 212 : 176;
    }

    public int panelHeight() {
        return switch (machineId) {
            case "batch_crafter" -> 206;
            case "sorting_machine" -> 243;
            case "fluid_distributor", "fluid_regulator" -> 184;
            case "weighted_item_distributor", "weighted_fluid_distributor" -> 211;
            case "chunk_loader" -> 250;
            default -> 166;
        };
    }

    private static int[] playerInvPos(String id) {
        return switch (id) {
            case "batch_crafter" -> new int[]{8, 124};
            case "sorting_machine" -> new int[]{8, 161};
            case "fluid_distributor", "fluid_regulator" -> new int[]{8, 102};
            case "weighted_item_distributor", "weighted_fluid_distributor" -> new int[]{8, 129};
            case "chunk_loader" -> new int[]{8, 168};
            default -> new int[]{8, 84};
        };
    }

    private static int[] slotPos(String id, int idx) {
        return switch (id) {
            case "batch_crafter" -> {
                if (idx < 9) yield new int[]{30 + (idx % 3) * 18, 17 + (idx / 3) * 18};
                if (idx < 18) yield new int[]{8 + (idx - 9) * 18, 84};
                if (idx == 18) yield new int[]{124, 35};
                yield new int[]{8 + (idx - 19) * 18, 102};
            }
            case "energy_o_mat" -> {
                if (idx == 0) yield new int[]{24, 17};
                if (idx == 1) yield new int[]{60, 17};
                yield new int[]{8 + (idx % 9) * 18, 20 + (idx / 9) * 18};
            }
            case "sorting_machine" -> {
                if (idx < 9) yield new int[]{8 + idx * 18, 141};
                if (idx >= 18 && idx < 25) yield new int[]{80 + (idx - 18) * 18, 19};
                yield new int[]{8 + (idx % 9) * 18, 19 + (idx / 9) * 18};
            }
            case "weighted_item_distributor" -> {
                if (idx < 9) yield new int[]{8 + idx * 18, 108};
                yield new int[]{8 + (idx % 9) * 18, 20 + (idx / 9) * 18};
            }
            default -> new int[]{8 + (idx % 9) * 18, 18 + (idx / 9) * 18};
        };
    }

    @Override
    public void clicked(int slotIndex, int button, ContainerInput actionType, Player player) {
        if (machineKind() == 3 && slotIndex >= 18 && slotIndex < 25) {
            if (actionType == ContainerInput.PICKUP) {
                ItemStack cursor = getCarried();
                if (entity != null) {
                    entity.setSortFilter(selectedSortDir(), slotIndex - 18, cursor);
                } else {
                    inventory.setItem(slotIndex, cursor.isEmpty() ? ItemStack.EMPTY : cursor.copyWithCount(1));
                }
            }
            return;
        }
        super.clicked(slotIndex, button, actionType, player);
    }

    public long energy() {
        return properties.getCount() > 5
                ? EnergyProperties1201.read32(properties, 0, 5)
                : (properties.get(0) & 0xFFFFL);
    }
    public long energyCapacity() {
        return properties.getCount() > 7
                ? Math.max(1L, EnergyProperties1201.read32(properties, 6, 7))
                : 800L;
    }
    public int fluidMb() { return properties.get(1); }
    public boolean concentrateMode() { return properties.get(2) != 0; }
    public int regulatorRateMb() { return properties.get(3); }
    public int chunkRadius() { return properties.get(4); }
    public int fluidRawId() { return properties.getCount() > 8 ? properties.get(8) : 0; }
    public int machineKind() { return properties.getCount() > 9 ? properties.get(9) : 0; }
    public int selectedSortDir() { return properties.getCount() > 10 ? properties.get(10) : 0; }
    public int defaultSortDir() { return properties.getCount() > 11 ? properties.get(11) : 0; }
    public int euPerTradeK() { return properties.getCount() > 12 ? Math.max(1, properties.get(12)) : 10; }

    @Override
    public void handleScreenAction(ServerPlayer player, int actionId, int arg) {
        if (entity != null && stillValid(player)) {
            entity.handleMachineAction(player, actionId, arg);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < DISPLAY_SLOTS) {
            if (machineKind() == 3 && index >= 18) return ItemStack.EMPTY;
            if (!moveItemStackTo(stack, DISPLAY_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int k = machineKind();
            int start = k == 1 ? 9 : 0;
            int end = k == 1 ? 18 : (k == 2 ? 2 : ((k == 3 || k == 6) ? 9 : ((k == 4 || k == 5) ? 0 : DISPLAY_SLOTS)));
            boolean moved = false;
            for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
                for (int i = start; i < end && !stack.isEmpty(); i++) {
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
