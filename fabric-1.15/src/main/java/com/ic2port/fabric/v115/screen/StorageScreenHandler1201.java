package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.ModBlocks1201;
import com.ic2port.fabric.v115.item.ChargeableItem1201;
import com.ic2port.fabric.v115.network.Ic2Packets1201;
import com.mojang.datafixers.util.Pair;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.container.ArrayPropertyDelegate;
import net.minecraft.container.PlayerContainer;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.container.Container;
import net.minecraft.container.BlockContext;
import net.minecraft.container.Slot;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class StorageScreenHandler1201 extends Container implements Ic2Packets1201.ScreenActionTarget {
    private static final EquipmentSlot[] ARMOR_EQUIPMENT_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final Identifier[] EMPTY_ARMOR_TEXTURES = {
            PlayerContainer.EMPTY_BOOTS_SLOT_TEXTURE,
            PlayerContainer.EMPTY_LEGGINGS_SLOT_TEXTURE,
            PlayerContainer.EMPTY_CHESTPLATE_SLOT_TEXTURE,
            PlayerContainer.EMPTY_HELMET_SLOT_TEXTURE
    };

    private final PropertyDelegate properties;
    private final BlockContext context;
    private final long fallbackCapacity;
    private final Inventory blockInventory;
    private final boolean isTransformer;

    public StorageScreenHandler1201(int syncId, PlayerInventory inventory) {
        this(syncId, inventory, new BasicInventory(2), new ArrayPropertyDelegate(10),
                BlockContext.EMPTY, 40_000L, false);
    }

    public StorageScreenHandler1201(int syncId, PlayerInventory inventory, PropertyDelegate properties,
            BlockContext context) {
        this(syncId, inventory, new BasicInventory(2), properties, context, 40_000L, false);
    }

    public StorageScreenHandler1201(int syncId, PlayerInventory inventory, PropertyDelegate properties,
            BlockContext context, long capacity) {
        this(syncId, inventory, new BasicInventory(2), properties, context, capacity, false);
    }

    public StorageScreenHandler1201(int syncId, PlayerInventory inventory, Inventory blockInventory,
            PropertyDelegate properties, BlockContext context, long capacity, boolean isTransformer) {
        super(ModBlocks1201.STORAGE_SCREEN, syncId);
        this.properties = properties;
        this.context = context;
        this.fallbackCapacity = capacity;
        this.blockInventory = blockInventory != null ? blockInventory : new BasicInventory(2);
        this.isTransformer = isTransformer;
        checkContainerDataCount(properties, 1);
        addProperties(properties);
        this.blockInventory.onInvOpen(inventory.player);

        // Charge (0) & Discharge (1) slots matching guielectricblock.png
        addSlot(new Slot(this.blockInventory, 0, 56, 17) {
            @Override public boolean canInsert(ItemStack stack) {
                return ChargeableItem1201.capacityOf(stack) > 0
                        && ChargeableItem1201.tierOf(stack).level() <= maxTierLevel()
                        && StorageScreenHandler1201.this.blockInventory.isValidInvStack(0, stack);
            }
            @Override public int getMaxStackAmount() { return 1; }
        });
        addSlot(new Slot(this.blockInventory, 1, 56, 53) {
            @Override public boolean canInsert(ItemStack stack) {
                return ChargeableItem1201.isDischargeable(stack)
                        && (ChargeableItem1201.consumableEnergyOf(stack) > 0
                        || ChargeableItem1201.tierOf(stack).level() <= maxTierLevel())
                        && StorageScreenHandler1201.this.blockInventory.isValidInvStack(1, stack);
            }
        });
        // Player equipped armor slots (2..5) matching guielectricblock.png & IC2 ContainerElectricBlock
        final PlayerEntity owner = inventory.player;
        for (int a = 0; a < 4; a++) {
            final EquipmentSlot equipmentSlot = ARMOR_EQUIPMENT_SLOTS[a];
            addSlot(new Slot(inventory, 39 - a, 8 + a * 18, 84) {
                @Override public void setStack(ItemStack stack) {
                    ItemStack old = getStack();
                    super.setStack(stack);
                    //? if >=1.19 {
                    /*owner.onEquipStack(equipmentSlot, old, stack);
                    *///?}
                }
                @Override public int getMaxStackAmount() { return 1; }
                @Override public boolean canInsert(ItemStack stack) {
                    return equipmentSlot == MobEntity.getPreferredEquipmentSlot(stack);
                }
                @Override public boolean canTakeItems(PlayerEntity playerEntity) {
                    ItemStack stack = getStack();
                    return (stack.isEmpty() || playerEntity.isCreative() || !EnchantmentHelper.hasBindingCurse(stack))
                            && super.canTakeItems(playerEntity);
                }
                @Override public Pair<Identifier, Identifier> getBackgroundSprite() {
                    return Pair.of(PlayerContainer.BLOCK_ATLAS_TEXTURE,
                            EMPTY_ARMOR_TEXTURES[equipmentSlot.getEntitySlotId()]);
                }
            });
        }
        addPlayerInventory(inventory);
    }

    private void addPlayerInventory(PlayerInventory inv) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, 114 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 8 + col * 18, 172));
    }

    public long stored() {
        return properties.size() >= EnergyProperties1201.SIZE
                ? EnergyProperties1201.read(properties, 0) : properties.get(0);
    }

    public long capacity() {
        if (properties.size() >= EnergyProperties1201.SIZE) {
            long read = EnergyProperties1201.read(properties, 4);
            if (read > 0) return read;
        }
        return fallbackCapacity;
    }

    public int modeOrdinal() {
        return properties.size() >= 9 ? properties.get(8) : 0;
    }

    public int outputRate() {
        return properties.size() >= 10 ? properties.get(9) : 0;
    }

    public boolean isTransformer() { return isTransformer; }

    private int maxTierLevel() {
        long cap = capacity();
        if (cap <= 40_000L) return 1;
        if (cap <= 300_000L) return 2;
        if (cap <= 4_000_000L) return 3;
        return 4;
    }

    @Override public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (!canUse(player) || player.isSpectator()) return;
        context.run((world, pos) -> {
            BlockEntity be = world.getBlockEntity(pos);
            if (be instanceof Ic2Packets1201.MachineActionHandler) { Ic2Packets1201.MachineActionHandler handler = (Ic2Packets1201.MachineActionHandler) (be); 
                handler.handleMachineAction(player, actionId, arg);
                sendContentUpdates();
            }
        });
    }

    @Override public ItemStack transferSlot(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        int containerSlots = 6;
        if (index < 2) {
            boolean moved = false;
            EquipmentSlot eq = MobEntity.getPreferredEquipmentSlot(stack);
            if (eq.getType() == EquipmentSlot.Type.ARMOR) {
                int armorSlotIdx = 2 + (3 - eq.getEntitySlotId());
                moved = slots.get(armorSlotIdx).canInsert(stack)
                        && !slots.get(armorSlotIdx).hasStack()
                        && insertItem(stack, armorSlotIdx, armorSlotIdx + 1, false);
            }
            if (!moved && !insertItem(stack, containerSlots, slots.size(), true)) return ItemStack.EMPTY;
        } else if (index < containerSlots) {
            if (!slot.canTakeItems(player)) return ItemStack.EMPTY;
            boolean moved = ChargeableItem1201.capacityOf(stack) > 0
                    && slots.get(0).canInsert(stack)
                    && insertItem(stack, 0, 1, false);
            if (!moved && !insertItem(stack, containerSlots, slots.size(), false)) return ItemStack.EMPTY;
        } else if (ChargeableItem1201.consumableEnergyOf(stack) > 0) {
            if (!slots.get(1).canInsert(stack) || !insertItem(stack, 1, 2, false)) return ItemStack.EMPTY;
        } else if (ChargeableItem1201.capacityOf(stack) > 0) {
            boolean full = ChargeableItem1201.charge(stack) >= ChargeableItem1201.capacityOf(stack);
            int first = full ? 1 : 0;
            int second = full ? 0 : 1;
            boolean moved = slots.get(first).canInsert(stack) && insertItem(stack, first, first + 1, false);
            if (!moved) {
                moved = slots.get(second).canInsert(stack) && insertItem(stack, second, second + 1, false);
            }
            if (!moved) {
                EquipmentSlot eq = MobEntity.getPreferredEquipmentSlot(stack);
                if (eq.getType() == EquipmentSlot.Type.ARMOR) {
                    int armorSlotIdx = 2 + (3 - eq.getEntitySlotId());
                    moved = slots.get(armorSlotIdx).canInsert(stack)
                            && !slots.get(armorSlotIdx).hasStack()
                            && insertItem(stack, armorSlotIdx, armorSlotIdx + 1, false);
                }
            }
            if (!moved) return ItemStack.EMPTY;
        } else {
            EquipmentSlot eq = MobEntity.getPreferredEquipmentSlot(stack);
            if (eq.getType() != EquipmentSlot.Type.ARMOR) return ItemStack.EMPTY;
            int armorSlotIdx = 2 + (3 - eq.getEntitySlotId());
            if (!slots.get(armorSlotIdx).canInsert(stack)
                    || slots.get(armorSlotIdx).hasStack()
                    || !insertItem(stack, armorSlotIdx, armorSlotIdx + 1, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return copy;
    }

    @Override public void close(PlayerEntity player) {
        super.close(player);
        this.blockInventory.onInvClose(player);
    }

    @Override public boolean canUse(PlayerEntity player) {
        return blockInventory.canPlayerUseInv(player) && context.run((world, pos) -> !world.getBlockState(pos).isAir()
                && player.squaredDistanceTo(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64, true);
    }
}
