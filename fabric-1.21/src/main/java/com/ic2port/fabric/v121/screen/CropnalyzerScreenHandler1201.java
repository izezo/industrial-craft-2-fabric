package com.ic2port.fabric.v121.screen;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.item.ChargeableItem1201;
import com.ic2port.fabric.v121.network.Ic2Packets1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import com.ic2port.fabric.v121.item.CropnalyzerItem1201;
import net.minecraft.screen.slot.SlotActionType;

/**
 * Interactive Cropnalyzer GUI: place a crop_seed_bag + battery and scan levels 1..4 for EU.
 */
public final class CropnalyzerScreenHandler1201 extends ScreenHandler implements Ic2Packets1201.ScreenActionTarget {
    public static final int SEED_SLOT = 0;
    public static final int BATTERY_SLOT = 1;
    public static final int ACTION_SCAN = 1;

    private final SimpleInventory analyzerInv;
    private final PropertyDelegate properties;
    private final ItemStack hostStack;
    private final boolean clientProxy;

    public CropnalyzerScreenHandler1201(int syncId, PlayerInventory playerInv) {
        this(syncId, playerInv, new SimpleInventory(2), new ArrayPropertyDelegate(6), ItemStack.EMPTY, true);
    }

    public CropnalyzerScreenHandler1201(int syncId, PlayerInventory playerInv,
            SimpleInventory analyzerInv, PropertyDelegate properties) {
        this(syncId, playerInv, analyzerInv, properties, ItemStack.EMPTY);
    }

    public CropnalyzerScreenHandler1201(int syncId, PlayerInventory playerInv,
            SimpleInventory analyzerInv, PropertyDelegate properties, ItemStack hostStack) {
        this(syncId, playerInv, analyzerInv, properties, hostStack,
                playerInv.player != null && com.ic2port.fabric.v121.util.World121.entityWorld(playerInv.player).isClient);
    }

    private CropnalyzerScreenHandler1201(int syncId, PlayerInventory playerInv,
            SimpleInventory analyzerInv, PropertyDelegate properties, ItemStack hostStack, boolean clientProxy) {
        super(ModBlocks1201.CROPNALYZER_SCREEN, syncId);
        checkSize(analyzerInv, 2);
        checkDataCount(properties, 5);
        this.analyzerInv = analyzerInv;
        this.properties = properties;
        this.hostStack = hostStack != null ? hostStack : ItemStack.EMPTY;
        this.clientProxy = clientProxy;

        addSlot(new Slot(analyzerInv, SEED_SLOT, 8, 7) {
            @Override public boolean canInsert(ItemStack stack) {
                return stack.isOf(ModItems1201.byId("crop_seed_bag"));
            }
            @Override public int getMaxItemCount() { return 1; }
            @Override public void markDirty() { super.markDirty(); syncStats(); }
        });
        addSlot(new Slot(analyzerInv, BATTERY_SLOT, 152, 7) {
            @Override public boolean canInsert(ItemStack stack) {
                return !(stack.getItem() instanceof CropnalyzerItem1201)
                        && ChargeableItem1201.capacityOf(stack) > 0;
            }
            @Override public void markDirty() { super.markDirty(); syncStats(); }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInv, col + row * 9 + 9, 8 + col * 18, 141 + row * 18) {
                    @Override public boolean canTakeItems(PlayerEntity player) {
                        return !isHeldHost(player, getStack());
                    }
                });
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInv, col, 8 + col * 18, 199) {
                @Override public boolean canTakeItems(PlayerEntity player) {
                    return !isHeldHost(player, getStack());
                }
            });
        }
        addProperties(properties);
        syncStats();
    }

    public int scanLevel() { return properties.get(0); }
    public int growth() { return properties.get(1); }
    public int gain() { return properties.get(2); }
    public int resistance() { return properties.get(3); }
    public long batteryEu() {
        return properties.size() > 5
                ? EnergyProperties1201.read32(properties, 4, 5)
                : (properties.get(4) & 0xFFFFL);
    }

    public ItemStack seedStack() { return analyzerInv.getStack(SEED_SLOT); }

    public boolean scanOnce() {
        ItemStack seed = analyzerInv.getStack(SEED_SLOT);
        ItemStack battery = analyzerInv.getStack(BATTERY_SLOT);
        if (seed.isEmpty() || !seed.isOf(ModItems1201.byId("crop_seed_bag"))) return false;
        NbtCompound nbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(seed);
        if (nbt == null || !nbt.contains("crop") || com.ic2port.fabric.v121.util.Nbt121.getString(nbt, "crop").isEmpty()) return false;
        int level = Math.max(0, Math.min(4, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "scan")));
        if (level >= 4) return false;
        long cost = 100L * (1L << level);
        long batAvail = ChargeableItem1201.charge(battery);
        long hostAvail = hostStack.isEmpty() ? 0L : ChargeableItem1201.charge(hostStack);
        if (batAvail + hostAvail < cost) {
            return false;
        }
        long fromBat = Math.min(batAvail, cost);
        if (fromBat > 0L) ChargeableItem1201.extract(battery, fromBat);
        long rem = cost - fromBat;
        if (rem > 0L && !hostStack.isEmpty()) ChargeableItem1201.extract(hostStack, rem);
        com.ic2port.fabric.v121.util.ItemNbt1206.putInt(seed, "scan", level + 1);
        analyzerInv.markDirty();
        syncStats();
        return true;
    }

    private void syncStats() {
        if (clientProxy) return;
        ItemStack seed = analyzerInv.getStack(SEED_SLOT);
        ItemStack battery = analyzerInv.getStack(BATTERY_SLOT);
        if (!seed.isEmpty() && com.ic2port.fabric.v121.util.ItemNbt1206.get(seed) != null) {
            NbtCompound nbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(seed);
            properties.set(0, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "scan"));
            properties.set(1, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "growth"));
            properties.set(2, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "gain"));
            properties.set(3, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "resistance"));
        } else {
            properties.set(0, 0);
            properties.set(1, 0);
            properties.set(2, 0);
            properties.set(3, 0);
        }
        long bat = !battery.isEmpty()
                ? ChargeableItem1201.charge(battery) + ChargeableItem1201.charge(hostStack)
                : ChargeableItem1201.charge(hostStack);
        if (properties.size() > 5) {
            EnergyProperties1201.write32(properties, 4, 5, bat);
        } else {
            properties.set(4, (int) Math.min(Short.MAX_VALUE, bat));
        }
    }

    @Override
    public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (!canUse(player) || player.isSpectator()) return;
        if (actionId == ACTION_SCAN) {
            scanOnce();
            sendContentUpdates();
        }
    }

    private boolean isHeldHost(PlayerEntity player, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (!hostStack.isEmpty()) return stack == hostStack;
        return stack.getItem() instanceof CropnalyzerItem1201
                && (stack == player.getMainHandStack() || stack == player.getOffHandStack());
    }

    @Override
    public void onSlotClick(int slotIndex, int button, SlotActionType actionType, PlayerEntity player) {
        if (actionType == SlotActionType.SWAP) {
            if (button == 40 && isHeldHost(player, player.getOffHandStack())) {
                return;
            }
            if (button >= 0 && button < 9 && isHeldHost(player, player.getInventory().getStack(button))) {
                return;
            }
        }
        if (slotIndex >= 0 && slotIndex < slots.size()
                && isHeldHost(player, slots.get(slotIndex).getStack())) {
            return;
        }
        super.onSlotClick(slotIndex, button, actionType, player);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        if (isHeldHost(player, stack)) return ItemStack.EMPTY;
        ItemStack copy = stack.copy();
        if (index < 2) {
            if (!insertItem(stack, 2, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.isOf(ModItems1201.byId("crop_seed_bag"))) {
            Slot seedSlot = slots.get(SEED_SLOT);
            if (seedSlot.hasStack()) return ItemStack.EMPTY;
            seedSlot.setStack(stack.split(1));
        } else if (!(stack.getItem() instanceof CropnalyzerItem1201)
                && ChargeableItem1201.capacityOf(stack) > 0) {
            if (!insertItem(stack, 1, 2, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        syncStats();
        return copy;
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        if (!hostStack.isEmpty()) {
            CropnalyzerItem1201.writeInventory(hostStack, analyzerInv);
        } else if (!com.ic2port.fabric.v121.util.World121.entityWorld(player).isClient) {
            dropInventory(player, analyzerInv);
        }
    }

    @Override public boolean canUse(PlayerEntity player) {
        if (player == null || !player.isAlive()) return false;
        if (!hostStack.isEmpty()) {
            return player.getMainHandStack() == hostStack || player.getOffHandStack() == hostStack;
        }
        return player.getMainHandStack().isOf(ModItems1201.byId("cropnalyzer"))
                || player.getOffHandStack().isOf(ModItems1201.byId("cropnalyzer"));
    }
}
