package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import com.ic2port.fabric.v26.item.CropnalyzerItem1201;

/**
 * Interactive Cropnalyzer GUI: place a crop_seed_bag + battery and scan levels 1..4 for EU.
 */
public final class CropnalyzerScreenHandler1201 extends AbstractContainerMenu implements Ic2Packets1201.ScreenActionTarget {
    public static final int SEED_SLOT = 0;
    public static final int BATTERY_SLOT = 1;
    public static final int ACTION_SCAN = 1;

    private final SimpleContainer analyzerInv;
    private final ContainerData properties;
    private final ItemStack hostStack;
    private final boolean clientProxy;

    public CropnalyzerScreenHandler1201(int syncId, Inventory playerInv) {
        this(syncId, playerInv, new SimpleContainer(2), new SimpleContainerData(6), ItemStack.EMPTY, true);
    }

    public CropnalyzerScreenHandler1201(int syncId, Inventory playerInv,
            SimpleContainer analyzerInv, ContainerData properties) {
        this(syncId, playerInv, analyzerInv, properties, ItemStack.EMPTY);
    }

    public CropnalyzerScreenHandler1201(int syncId, Inventory playerInv,
            SimpleContainer analyzerInv, ContainerData properties, ItemStack hostStack) {
        this(syncId, playerInv, analyzerInv, properties, hostStack,
                playerInv.player != null && com.ic2port.fabric.v26.util.World121.entityWorld(playerInv.player).isClientSide());
    }

    private CropnalyzerScreenHandler1201(int syncId, Inventory playerInv,
            SimpleContainer analyzerInv, ContainerData properties, ItemStack hostStack, boolean clientProxy) {
        super(ModBlocks1201.CROPNALYZER_SCREEN, syncId);
        checkContainerSize(analyzerInv, 2);
        checkContainerDataCount(properties, 5);
        this.analyzerInv = analyzerInv;
        this.properties = properties;
        this.hostStack = hostStack != null ? hostStack : ItemStack.EMPTY;
        this.clientProxy = clientProxy;

        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(analyzerInv, SEED_SLOT, 8, 7) {
            @Override public boolean mayPlace(ItemStack stack) {
                return stack.is(ModItems1201.byId("crop_seed_bag"));
            }
            @Override public int getMaxStackSize() { return 1; }
            @Override public void setChanged() { super.setChanged(); syncStats(); }
        });
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(analyzerInv, BATTERY_SLOT, 152, 7) {
            @Override public boolean mayPlace(ItemStack stack) {
                return !(stack.getItem() instanceof CropnalyzerItem1201)
                        && ChargeableItem1201.capacityOf(stack) > 0;
            }
            @Override public void setChanged() { super.setChanged(); syncStats(); }
        });

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col + row * 9 + 9, 8 + col * 18, 141 + row * 18) {
                    @Override public boolean mayPickup(Player player) {
                        return !isHeldHost(player, getItem());
                    }
                });
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInv, col, 8 + col * 18, 199) {
                @Override public boolean mayPickup(Player player) {
                    return !isHeldHost(player, getItem());
                }
            });
        }
        addDataSlots(properties);
        syncStats();
    }

    public int scanLevel() { return properties.get(0); }
    public int growth() { return properties.get(1); }
    public int gain() { return properties.get(2); }
    public int resistance() { return properties.get(3); }
    public long batteryEu() {
        return properties.getCount() > 5
                ? EnergyProperties1201.read32(properties, 4, 5)
                : (properties.get(4) & 0xFFFFL);
    }

    public ItemStack seedStack() { return analyzerInv.getItem(SEED_SLOT); }

    public boolean scanOnce() {
        ItemStack seed = analyzerInv.getItem(SEED_SLOT);
        ItemStack battery = analyzerInv.getItem(BATTERY_SLOT);
        if (seed.isEmpty() || !seed.is(ModItems1201.byId("crop_seed_bag"))) return false;
        CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(seed);
        if (nbt == null || !nbt.contains("crop") || com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "crop").isEmpty()) return false;
        int level = Math.max(0, Math.min(4, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "scan")));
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
        com.ic2port.fabric.v26.util.ItemNbt1206.putInt(seed, "scan", level + 1);
        analyzerInv.setChanged();
        syncStats();
        return true;
    }

    private void syncStats() {
        if (clientProxy) return;
        ItemStack seed = analyzerInv.getItem(SEED_SLOT);
        ItemStack battery = analyzerInv.getItem(BATTERY_SLOT);
        if (!seed.isEmpty() && com.ic2port.fabric.v26.util.ItemNbt1206.get(seed) != null) {
            CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(seed);
            properties.set(0, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "scan"));
            properties.set(1, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "growth"));
            properties.set(2, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "gain"));
            properties.set(3, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "resistance"));
        } else {
            properties.set(0, 0);
            properties.set(1, 0);
            properties.set(2, 0);
            properties.set(3, 0);
        }
        long bat = !battery.isEmpty()
                ? ChargeableItem1201.charge(battery) + ChargeableItem1201.charge(hostStack)
                : ChargeableItem1201.charge(hostStack);
        if (properties.getCount() > 5) {
            EnergyProperties1201.write32(properties, 4, 5, bat);
        } else {
            properties.set(4, (int) Math.min(Short.MAX_VALUE, bat));
        }
    }

    @Override
    public void handleScreenAction(ServerPlayer player, int actionId, int arg) {
        if (!stillValid(player) || player.isSpectator()) return;
        if (actionId == ACTION_SCAN) {
            scanOnce();
            broadcastChanges();
        }
    }

    private boolean isHeldHost(Player player, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (!hostStack.isEmpty()) return stack == hostStack;
        return stack.getItem() instanceof CropnalyzerItem1201
                && (stack == player.getMainHandItem() || stack == player.getOffhandItem());
    }

    @Override
    public void clicked(int slotIndex, int button, ContainerInput actionType, Player player) {
        if (actionType == ContainerInput.SWAP) {
            if (button == 40 && isHeldHost(player, player.getOffhandItem())) {
                return;
            }
            if (button >= 0 && button < 9 && isHeldHost(player, player.getInventory().getItem(button))) {
                return;
            }
        }
        if (slotIndex >= 0 && slotIndex < slots.size()
                && isHeldHost(player, slots.get(slotIndex).getItem())) {
            return;
        }
        super.clicked(slotIndex, button, actionType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        if (isHeldHost(player, stack)) return ItemStack.EMPTY;
        ItemStack copy = stack.copy();
        if (index < 2) {
            if (!moveItemStackTo(stack, 2, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.is(ModItems1201.byId("crop_seed_bag"))) {
            Slot seedSlot = slots.get(SEED_SLOT);
            if (seedSlot.hasItem()) return ItemStack.EMPTY;
            seedSlot.setByPlayer(stack.split(1));
        } else if (!(stack.getItem() instanceof CropnalyzerItem1201)
                && ChargeableItem1201.capacityOf(stack) > 0) {
            if (!moveItemStackTo(stack, 1, 2, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        syncStats();
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!hostStack.isEmpty()) {
            CropnalyzerItem1201.writeInventory(hostStack, analyzerInv);
        } else if (!com.ic2port.fabric.v26.util.World121.entityWorld(player).isClientSide()) {
            clearContainer(player, analyzerInv);
        }
    }

    @Override public boolean stillValid(Player player) {
        if (player == null || !player.isAlive()) return false;
        if (!hostStack.isEmpty()) {
            return player.getMainHandItem() == hostStack || player.getOffhandItem() == hostStack;
        }
        return player.getMainHandItem().is(ModItems1201.byId("cropnalyzer"))
                || player.getOffhandItem().is(ModItems1201.byId("cropnalyzer"));
    }
}
