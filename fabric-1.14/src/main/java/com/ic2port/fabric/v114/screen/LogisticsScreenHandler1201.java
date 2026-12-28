package com.ic2port.fabric.v114.screen;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.machine.LogisticsBlockEntity1201;
import com.ic2port.fabric.v114.network.Ic2Packets1201;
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
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.container.SlotActionType;

/** Screen handler for IC2 logistics, batch crafter, fluid distributor/regulator, Energy-O-Mat and Chunk Loader. */
public final class LogisticsScreenHandler1201 extends Container implements Ic2Packets1201.ScreenActionTarget {
    public static final int SLOTS = LogisticsBlockEntity1201.SIZE;
    public static final int DISPLAY_SLOTS = 27;
    private final Inventory inventory;
    private final PropertyDelegate properties;
    private final LogisticsBlockEntity1201 entity;
    private final String machineId;

    public LogisticsScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new BasicInventory(SLOTS), new ArrayPropertyDelegate(13), null, "item_buffer");
    }

    public LogisticsScreenHandler1201(int syncId, PlayerInventory playerInv, PacketByteBuf buf) {
        this(syncId, playerInv, new BasicInventory(SLOTS), buf.readString(64));
    }

    private LogisticsScreenHandler1201(int syncId, PlayerInventory playerInv, Inventory inv, String machineId) {
        this(syncId, playerInv, inv, defaultPropsFor(machineId), null, machineId);
    }

    private static PropertyDelegate defaultPropsFor(String machineId) {
        ArrayPropertyDelegate d = new ArrayPropertyDelegate(13);
        d.set(9, idToKind(machineId));
        return d;
    }

    public LogisticsScreenHandler1201(int syncId, PlayerInventory playerInv,
            Inventory inventory, PropertyDelegate properties, LogisticsBlockEntity1201 entity) {
        this(syncId, playerInv, inventory, properties, entity,
                entity != null ? entity.machineId() : kindToId(properties.size() > 9 ? properties.get(9) : 0));
    }

    public LogisticsScreenHandler1201(int syncId, PlayerInventory playerInv,
            Inventory inventory, PropertyDelegate properties, LogisticsBlockEntity1201 entity, String machineId) {
        super(ModBlocks1201.LOGISTICS_SCREEN, syncId);
        checkContainerSize(inventory, DISPLAY_SLOTS);
        checkContainerDataCount(properties, 5);
        this.inventory = inventory;
        this.properties = properties;
        this.entity = entity;
        this.machineId = machineId == null || machineId.isEmpty() ? "item_buffer" : machineId;
        inventory.onInvOpen(playerInv.player);

        int[] invPos = playerInvPos(this.machineId);
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                final int idx = r * 9 + c;
                int[] xy = slotPos(this.machineId, idx);
                addSlot(new Slot(inventory, idx, xy[0], xy[1]) {
                    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT) @Override public boolean doDrawHoveringEffect() { return isEnabled(); }
                    public boolean isEnabled() {
                        int k = machineKind();
                        if (k == 4 || k == 5) return false;
                        if (k == 1) return idx < 19;
                        if (k == 2) return idx < 2;
                        if (k == 3) return idx < 9 || (idx >= 18 && idx < 25);
                        if (k == 6) return idx < 9;
                        return true;
                    }
                    @Override public boolean canInsert(ItemStack stack) {
                        int k = machineKind();
                        if (!isEnabled()) return false;
                        if (k == 1 && idx >= 18) return false;
                        if (k == 3 && idx >= 9) return false;
                        return inventory.isValidInvStack(idx, stack);
                    }
                    @Override public boolean canTakeItems(PlayerEntity player) {
                        return machineKind() != 3 || idx < 9;
                    }
                });
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, invPos[0] + col * 18, invPos[1] + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, invPos[0] + col * 18, invPos[1] + 58));
        }
        addProperties(properties);
    }

    public static int idToKind(String id) {
        if (id == null) return 0;
        switch (id) {
    case "batch_crafter":
return 1;
    case "energy_o_mat":
return 2;
    case "sorting_machine":
return 3;
    case "fluid_regulator":
return 4;
    case "fluid_distributor":
    case "weighted_fluid_distributor":
    case "chunk_loader":
return 5;
    case "weighted_item_distributor":
return 6;
    default:
return 0;
}
    }

    public static String kindToId(int kind) {
        switch (kind) {
    case 1:
return "batch_crafter";
    case 2:
return "energy_o_mat";
    case 3:
return "sorting_machine";
    case 4:
return "fluid_regulator";
    case 5:
return "fluid_distributor";
    case 6:
return "weighted_item_distributor";
    default:
return "item_buffer";
}
    }

    public String machineId() { return machineId; }

    public int panelWidth() {
        return "sorting_machine".equals(machineId) ? 212 : 176;
    }

    public int panelHeight() {
        switch (machineId) {
    case "batch_crafter":
return 206;
    case "sorting_machine":
return 243;
    case "fluid_distributor":
    case "fluid_regulator":
return 184;
    case "weighted_item_distributor":
    case "weighted_fluid_distributor":
return 211;
    case "chunk_loader":
return 250;
    default:
return 166;
}
    }

    private static int[] playerInvPos(String id) {
        switch (id) {
    case "batch_crafter":
return new int[]{8, 124};
    case "sorting_machine":
return new int[]{8, 161};
    case "fluid_distributor":
    case "fluid_regulator":
return new int[]{8, 102};
    case "weighted_item_distributor":
    case "weighted_fluid_distributor":
return new int[]{8, 129};
    case "chunk_loader":
return new int[]{8, 168};
    default:
return new int[]{8, 84};
}
    }

    private static int[] slotPos(String id, int idx) {
        switch (id) {
    case "batch_crafter":
if (idx < 9) return new int[]{30 + (idx % 3) * 18, 17 + (idx / 3) * 18};
if (idx < 18) return new int[]{8 + (idx - 9) * 18, 84};
if (idx == 18) return new int[]{124, 35};
return new int[]{8 + (idx - 19) * 18, 102};
    case "energy_o_mat":
if (idx == 0) return new int[]{24, 17};
if (idx == 1) return new int[]{60, 17};
return new int[]{8 + (idx % 9) * 18, 20 + (idx / 9) * 18};
    case "sorting_machine":
if (idx < 9) return new int[]{8 + idx * 18, 141};
if (idx >= 18 && idx < 25) return new int[]{80 + (idx - 18) * 18, 19};
return new int[]{8 + (idx % 9) * 18, 19 + (idx / 9) * 18};
    case "weighted_item_distributor":
if (idx < 9) return new int[]{8 + idx * 18, 108};
return new int[]{8 + (idx % 9) * 18, 20 + (idx / 9) * 18};
    default:
return new int[]{8 + (idx % 9) * 18, 18 + (idx / 9) * 18};
}
    }

    @Override
    public ItemStack onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        if (machineKind() == 3 && slotIndex >= 18 && slotIndex < 25) {
            if (actionType == SlotActionType.PICKUP) {
                ItemStack cursor = player.inventory.getCursorStack();
                if (entity != null) {
                    entity.setSortFilter(selectedSortDir(), slotIndex - 18, cursor);
                } else {
                    inventory.setInvStack(slotIndex, cursor.isEmpty() ? ItemStack.EMPTY : com.ic2port.fabric.v114.util.Misc119.copyWithCount(cursor, 1));
                }
            }
            return ItemStack.EMPTY;
        }
        return super.onSlotClick(slotIndex, button, actionType, player);
    }

    public long energy() {
        return properties.size() > 5
                ? EnergyProperties1201.read32(properties, 0, 5)
                : (properties.get(0) & 0xFFFFL);
    }
    public long energyCapacity() {
        return properties.size() > 7
                ? Math.max(1L, EnergyProperties1201.read32(properties, 6, 7))
                : 800L;
    }
    public int fluidMb() { return properties.get(1); }
    public boolean concentrateMode() { return properties.get(2) != 0; }
    public int regulatorRateMb() { return properties.get(3); }
    public int chunkRadius() { return properties.get(4); }
    public int fluidRawId() { return properties.size() > 8 ? properties.get(8) : 0; }
    public int machineKind() { return properties.size() > 9 ? properties.get(9) : 0; }
    public int selectedSortDir() { return properties.size() > 10 ? properties.get(10) : 0; }
    public int defaultSortDir() { return properties.size() > 11 ? properties.get(11) : 0; }
    public int euPerTradeK() { return properties.size() > 12 ? Math.max(1, properties.get(12)) : 10; }

    @Override
    public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (entity != null && canUse(player)) {
            entity.handleMachineAction(player, actionId, arg);
        }
    }

    @Override
    public ItemStack transferSlot(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        if (index < DISPLAY_SLOTS) {
            if (machineKind() == 3 && index >= 18) return ItemStack.EMPTY;
            if (!insertItem(stack, DISPLAY_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int k = machineKind();
            int start = k == 1 ? 9 : 0;
            int end = k == 1 ? 18 : (k == 2 ? 2 : ((k == 3 || k == 6) ? 9 : ((k == 4 || k == 5) ? 0 : DISPLAY_SLOTS)));
            boolean moved = false;
            for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
                for (int i = start; i < end && !stack.isEmpty(); i++) {
                    Slot dst = slots.get(i);
                    if (!com.ic2port.fabric.v114.util.Misc116.slotEnabled(dst) || !dst.canInsert(stack)) continue;
                    ItemStack cur = dst.getStack();
                    int limit = Math.min(dst.getMaxStackAmount(stack), stack.getMaxCount());
                    if (pass == 0 && !cur.isEmpty() && com.ic2port.fabric.v114.util.Misc116.canCombine(cur, stack) && cur.getCount() < limit) {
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
