package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class StorageScreenHandler1201 extends AbstractContainerMenu implements Ic2Packets1201.ScreenActionTarget {
    private static final EquipmentSlot[] ARMOR_EQUIPMENT_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final Identifier[] EMPTY_ARMOR_TEXTURES = {
            InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS,
            InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,
            InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
            InventoryMenu.EMPTY_ARMOR_SLOT_HELMET
    };

    private final ContainerData properties;
    private final ContainerLevelAccess context;
    private final long fallbackCapacity;
    private final Container blockInventory;
    private final boolean isTransformer;

    public StorageScreenHandler1201(int syncId, Inventory inventory) {
        this(syncId, inventory, new SimpleContainer(2), new SimpleContainerData(10),
                ContainerLevelAccess.NULL, 40_000L, false);
    }

    public StorageScreenHandler1201(int syncId, Inventory inventory, ContainerData properties,
            ContainerLevelAccess context) {
        this(syncId, inventory, new SimpleContainer(2), properties, context, 40_000L, false);
    }

    public StorageScreenHandler1201(int syncId, Inventory inventory, ContainerData properties,
            ContainerLevelAccess context, long capacity) {
        this(syncId, inventory, new SimpleContainer(2), properties, context, capacity, false);
    }

    public StorageScreenHandler1201(int syncId, Inventory inventory, Container blockInventory,
            ContainerData properties, ContainerLevelAccess context, long capacity, boolean isTransformer) {
        super(ModBlocks1201.STORAGE_SCREEN, syncId);
        this.properties = properties;
        this.context = context;
        this.fallbackCapacity = capacity;
        this.blockInventory = blockInventory != null ? blockInventory : new SimpleContainer(2);
        this.isTransformer = isTransformer;
        checkContainerDataCount(properties, 1);
        addDataSlots(properties);
        this.blockInventory.startOpen(inventory.player);

        // Charge (0) & Discharge (1) slots matching guielectricblock.png
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(this.blockInventory, 0, 56, 17) {
            @Override public boolean mayPlace(ItemStack stack) {
                return ChargeableItem1201.capacityOf(stack) > 0
                        && ChargeableItem1201.tierOf(stack).level() <= maxTierLevel()
                        && StorageScreenHandler1201.this.blockInventory.canPlaceItem(0, stack);
            }
            @Override public int getMaxStackSize() { return 1; }
        });
        addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(this.blockInventory, 1, 56, 53) {
            @Override public boolean mayPlace(ItemStack stack) {
                return ChargeableItem1201.isDischargeable(stack)
                        && (ChargeableItem1201.consumableEnergyOf(stack) > 0
                        || ChargeableItem1201.tierOf(stack).level() <= maxTierLevel())
                        && StorageScreenHandler1201.this.blockInventory.canPlaceItem(1, stack);
            }
        });
        // Player equipped armor slots (2..5) matching guielectricblock.png & IC2 ContainerElectricBlock
        final Player owner = inventory.player;
        for (int a = 0; a < 4; a++) {
            final EquipmentSlot equipmentSlot = ARMOR_EQUIPMENT_SLOTS[a];
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, 39 - a, 8 + a * 18, 84) {
                @Override public void setByPlayer(ItemStack stack) {
                    ItemStack old = getItem();
                    super.setByPlayer(stack);
                    owner.onEquipItem(equipmentSlot, old, stack);
                }
                @Override public int getMaxStackSize() { return 1; }
                @Override public boolean mayPlace(ItemStack stack) {
                    return equipmentSlot == owner.getEquipmentSlotForItem(stack);
                }
                @Override public boolean mayPickup(Player playerEntity) {
                    ItemStack stack = getItem();
                    return (stack.isEmpty() || playerEntity.isCreative() || !EnchantmentHelper.has(stack, net.minecraft.world.item.enchantment.EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE))
                            && super.mayPickup(playerEntity);
                }
                @Override public Identifier getNoItemIcon() {
                    return EMPTY_ARMOR_TEXTURES[equipmentSlot.getIndex()];
                }
            });
        }
        addPlayerInventory(inventory);
    }

    private void addPlayerInventory(Inventory inv) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inv, col + row * 9 + 9, 8 + col * 18, 114 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inv, col, 8 + col * 18, 172));
    }

    public long stored() {
        return properties.getCount() >= EnergyProperties1201.SIZE
                ? EnergyProperties1201.read(properties, 0) : properties.get(0);
    }

    public long capacity() {
        if (properties.getCount() >= EnergyProperties1201.SIZE) {
            long read = EnergyProperties1201.read(properties, 4);
            if (read > 0) return read;
        }
        return fallbackCapacity;
    }

    public int modeOrdinal() {
        return properties.getCount() >= 9 ? properties.get(8) : 0;
    }

    public int outputRate() {
        return properties.getCount() >= 10 ? properties.get(9) : 0;
    }

    public boolean isTransformer() { return isTransformer; }

    private int maxTierLevel() {
        long cap = capacity();
        if (cap <= 40_000L) return 1;
        if (cap <= 300_000L) return 2;
        if (cap <= 4_000_000L) return 3;
        return 4;
    }

    @Override public void handleScreenAction(ServerPlayer player, int actionId, int arg) {
        if (!stillValid(player) || player.isSpectator()) return;
        context.execute((world, pos) -> {
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof Ic2Packets1201.MachineActionHandler handler) {
                handler.handleMachineAction(player, actionId, arg);
                broadcastChanges();
            }
        });
    }

    private static EquipmentSlot preferredSlot(Player player, ItemStack stack) {
        if (player != null) return player.getEquipmentSlotForItem(stack);
        var eq = stack.get(net.minecraft.core.component.DataComponents.EQUIPPABLE);
        if (eq != null) return eq.slot();
        return EquipmentSlot.MAINHAND;
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int containerSlots = 6;
        if (index < 2) {
            boolean moved = false;
            EquipmentSlot eq = preferredSlot(player, stack);
            if (eq.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                int armorSlotIdx = 2 + (3 - eq.getIndex());
                moved = slots.get(armorSlotIdx).mayPlace(stack)
                        && !slots.get(armorSlotIdx).hasItem()
                        && moveItemStackTo(stack, armorSlotIdx, armorSlotIdx + 1, false);
            }
            if (!moved && !moveItemStackTo(stack, containerSlots, slots.size(), true)) return ItemStack.EMPTY;
        } else if (index < containerSlots) {
            if (!slot.mayPickup(player)) return ItemStack.EMPTY;
            boolean moved = ChargeableItem1201.capacityOf(stack) > 0
                    && slots.get(0).mayPlace(stack)
                    && moveItemStackTo(stack, 0, 1, false);
            if (!moved && !moveItemStackTo(stack, containerSlots, slots.size(), false)) return ItemStack.EMPTY;
        } else if (ChargeableItem1201.consumableEnergyOf(stack) > 0) {
            if (!slots.get(1).mayPlace(stack) || !moveItemStackTo(stack, 1, 2, false)) return ItemStack.EMPTY;
        } else if (ChargeableItem1201.capacityOf(stack) > 0) {
            boolean full = ChargeableItem1201.charge(stack) >= ChargeableItem1201.capacityOf(stack);
            int first = full ? 1 : 0;
            int second = full ? 0 : 1;
            boolean moved = slots.get(first).mayPlace(stack) && moveItemStackTo(stack, first, first + 1, false);
            if (!moved) {
                moved = slots.get(second).mayPlace(stack) && moveItemStackTo(stack, second, second + 1, false);
            }
            if (!moved) {
                EquipmentSlot eq = preferredSlot(player, stack);
                if (eq.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
                    int armorSlotIdx = 2 + (3 - eq.getIndex());
                    moved = slots.get(armorSlotIdx).mayPlace(stack)
                            && !slots.get(armorSlotIdx).hasItem()
                            && moveItemStackTo(stack, armorSlotIdx, armorSlotIdx + 1, false);
                }
            }
            if (!moved) return ItemStack.EMPTY;
        } else {
            EquipmentSlot eq = preferredSlot(player, stack);
            if (eq.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) return ItemStack.EMPTY;
            int armorSlotIdx = 2 + (3 - eq.getIndex());
            if (!slots.get(armorSlotIdx).mayPlace(stack)
                    || slots.get(armorSlotIdx).hasItem()
                    || !moveItemStackTo(stack, armorSlotIdx, armorSlotIdx + 1, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override public void removed(Player player) {
        super.removed(player);
        this.blockInventory.stopOpen(player);
    }

    @Override public boolean stillValid(Player player) {
        return blockInventory.stillValid(player) && context.evaluate((world, pos) -> !world.getBlockState(pos).isAir()
                && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64, true);
    }
}
