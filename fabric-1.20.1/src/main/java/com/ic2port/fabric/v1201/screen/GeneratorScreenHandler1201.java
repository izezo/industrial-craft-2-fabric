package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.item.ChargeableItem1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.slot.Slot;
import com.ic2port.fabric.v1201.ModBlocks1201;
import com.ic2port.fabric.v1201.network.Ic2Packets1201;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.server.network.ServerPlayerEntity;

public final class GeneratorScreenHandler1201 extends ScreenHandler
        implements Ic2Packets1201.ScreenActionTarget {
    private final Inventory machineInventory;
    private final PropertyDelegate properties;
    private final ScreenHandlerContext context;
    public GeneratorScreenHandler1201(int syncId, PlayerInventory inventory) {
        this(syncId, inventory, new SimpleInventory(3), defaultProps(), ScreenHandlerContext.EMPTY);
    }

    private static PropertyDelegate defaultProps() {
        ArrayPropertyDelegate d = new ArrayPropertyDelegate(22);
        d.set(21, 7);
        return d;
    }
    public GeneratorScreenHandler1201(int syncId, PlayerInventory inventory, Inventory machineInventory, PropertyDelegate properties, ScreenHandlerContext context) {
        super(ModBlocks1201.GENERATOR_SCREEN, syncId);
        this.machineInventory = machineInventory;
        this.properties = properties;
        this.context = context;
        checkDataCount(properties, 2);
        addProperties(properties);
        machineInventory.onOpen(inventory.player);
        addSlot(new FuelSlot(machineInventory, 0, 80, 44));
        addSlot(new Slot(machineInventory, 1, 112, 44) {
            @Override public boolean isEnabled() { return (slotMask() & 2) != 0; }
            @Override public boolean canInsert(ItemStack stack) { return false; }
        });
        addSlot(new Slot(machineInventory, 2, 80, 18) {
            @Override public boolean isEnabled() { return (slotMask() & 4) != 0; }
            @Override public boolean canInsert(ItemStack stack) { return isEnabled() && machineInventory.isValid(2, stack); }
            @Override public int getMaxItemCount(ItemStack stack) {
                return ChargeableItem1201.capacityOf(stack) > 0 ? 1 : 64;
            }
        });
        addPlayerInventory(inventory);
    }
    private void addPlayerInventory(PlayerInventory inv) {
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 8 + col * 18, 142));
    }
    public int burnTicks() { return properties.get(0); }
    public int totalBurnTicks() { return properties.get(1); }
    public long energy() {
        if (properties.size() > 8) return EnergyProperties1201.read32(properties, 2, 8);
        return properties.size() > 2 ? (properties.get(2) & 0xFFFFL) : 0L;
    }
    public long energyCapacity() {
        return properties.size() > 10
                ? Math.max(1L, EnergyProperties1201.read32(properties, 9, 10))
                : 4000L;
    }
    public int heat() { return properties.size() > 3 ? properties.get(3) : 0; }
    public int kinetic() { return properties.size() > 4 ? properties.get(4) : 0; }
    public int boilerTemp() { return properties.size() > 5 ? properties.get(5) : 0; }
    public int fluidInMb() { return properties.size() > 6 ? properties.get(6) : 0; }
    public int fluidOutMb() { return properties.size() > 7 ? properties.get(7) : 0; }
    public int pressureSetting() { return properties.size() > 11 ? properties.get(11) : 0; }
    public int waterRateMb() { return properties.size() > 12 ? properties.get(12) : 10; }
    public boolean isLit() { return properties.size() > 13 && properties.get(13) != 0; }
    public int kineticRate() { return properties.size() > 14 ? properties.get(14) : 0; }
    public int windStrength() { return properties.size() > 15 ? properties.get(15) : 0; }
    public int kineticStatus() { return properties.size() > 16 ? properties.get(16) : 0; }
    public int requiredWind() { return properties.size() > 17 ? properties.get(17) : 0; }
    public int boilerCalcificationPct() { return properties.size() > 18 ? properties.get(18) : 0; }
    public int inputFluidRawId() { return properties.size() > 19 ? properties.get(19) : 0; }
    public int outputFluidRawId() { return properties.size() > 20 ? properties.get(20) : 0; }
    public int slotMask() { return properties.size() > 21 ? properties.get(21) : 7; }

    @Override
    public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (machineInventory instanceof Ic2Packets1201.MachineActionHandler handler
                && canUse(player)) {
            handler.handleMachineAction(player, actionId, arg);
        }
    }
    @Override public ItemStack quickMove(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasStack()) return ItemStack.EMPTY;
        ItemStack moving = slot.getStack(); ItemStack original = moving.copy();
        if (index < 3) {
            if (!insertItem(moving, 3, slots.size(), true)) return ItemStack.EMPTY;
        } else if (isSlot2PriorityItem(moving) && slots.get(2).isEnabled() && slots.get(2).canInsert(moving)) {
            if (!insertRespectingSlotLimit(moving, 2, 3)) return ItemStack.EMPTY;
        } else if (slots.get(0).isEnabled() && slots.get(0).canInsert(moving)) {
            if (!insertRespectingSlotLimit(moving, 0, 1)) return ItemStack.EMPTY;
        } else if (slots.get(2).isEnabled() && slots.get(2).canInsert(moving)) {
            if (!insertRespectingSlotLimit(moving, 2, 3)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (moving.isEmpty()) slot.setStack(ItemStack.EMPTY); else slot.markDirty(); return original;
    }

    private static boolean isSlot2PriorityItem(ItemStack stack) {
        return ChargeableItem1201.capacityOf(stack) > 0;
    }

    private boolean insertRespectingSlotLimit(ItemStack stack, int startIndex, int endIndex) {
        boolean moved = false;
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = startIndex; i < endIndex && !stack.isEmpty(); i++) {
                Slot dst = slots.get(i);
                if (!dst.isEnabled() || !dst.canInsert(stack)) continue;
                int limit = Math.min(dst.getMaxItemCount(stack), stack.getMaxCount());
                if (limit <= 0) continue;
                ItemStack cur = dst.getStack();
                if (pass == 0 && !cur.isEmpty() && ItemStack.canCombine(cur, stack) && cur.getCount() < limit) {
                    int add = Math.min(stack.getCount(), limit - cur.getCount());
                    cur.increment(add);
                    stack.decrement(add);
                    dst.markDirty();
                    moved = true;
                } else if (pass == 1 && cur.isEmpty()) {
                    int add = Math.min(stack.getCount(), limit);
                    dst.setStack(stack.split(add));
                    dst.markDirty();
                    moved = true;
                }
            }
        }
        return moved;
    }
    @Override public boolean canUse(PlayerEntity player) {
        return machineInventory.canPlayerUse(player);
    }
    @Override public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        machineInventory.onClose(player);
    }
    private final class FuelSlot extends Slot {
        FuelSlot(Inventory inventory, int index, int x, int y) { super(inventory, index, x, y); }
        @Override public boolean isEnabled() { return (slotMask() & 1) != 0; }
        @Override public boolean canInsert(ItemStack stack) { return isEnabled() && inventory.isValid(getIndex(), stack); }
        @Override public int getMaxItemCount(ItemStack stack) {
            String p = Registries.ITEM.getId(stack.getItem()).getPath();
            if ("radioisotope_heat_generator_pellet".equals(p)) return 6;
            if ("coil".equals(p) || "electric_motor".equals(p)) return 10;
            if ("steam_turbine".equals(p) || p.startsWith("rotor_") || p.endsWith("_rotor")) return 1;
            return 64;
        }
    }
}
