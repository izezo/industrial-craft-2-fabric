package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModItems1201;
import com.ic2port.fabric.v26.item.FluidCellItem1201;
import com.ic2port.core.recipe.ReplicationRecipes;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class MatterScreenHandler1201 extends AbstractContainerMenu
        implements Ic2Packets1201.ScreenActionTarget {
    private final Container inventory;
    private final ContainerData properties;
    private final int initialKind;

    public MatterScreenHandler1201(int syncId, Inventory playerInventory) {
        this(syncId, playerInventory, new SimpleContainer(7), new SimpleContainerData(12), 0);
    }

    public MatterScreenHandler1201(int syncId, Inventory playerInventory, int kind) {
        this(syncId, playerInventory, new SimpleContainer(7), new SimpleContainerData(12), kind);
    }

    public MatterScreenHandler1201(int syncId, Inventory playerInventory,
            Container inventory, ContainerData properties) {
        this(syncId, playerInventory, inventory, properties, properties.getCount() > 6 ? properties.get(6) : 0);
    }

    public MatterScreenHandler1201(int syncId, Inventory playerInventory,
            Container inventory, ContainerData properties, int kind) {
        super(ModBlocks1201.MATTER_SCREEN, syncId);
        checkContainerSize(inventory, 3);
        checkContainerDataCount(properties, 5);
        this.inventory = inventory;
        this.properties = properties;
        this.initialKind = kind;
        if (properties instanceof SimpleContainerData && properties.getCount() > 6) {
            properties.set(6, kind);
        }
        inventory.startOpen(playerInventory.player);
        // Exact slot coordinates matching guimatter.png, guiscanner.png, and guireplicator.png
        int[] slotX = kind == 1 ? new int[]{55, 8, 152} : (kind == 2 ? new int[]{91, 91, 8} : new int[]{72, 125, 125});
        int[] slotY = kind == 1 ? new int[]{35, 43, 65} : (kind == 2 ? new int[]{17, 59, 27} : new int[]{40, 23, 59});
        for (int i = 0; i < 3; i++) {
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(inventory, i, slotX[i], slotY[i]) {
                @Override public boolean mayPlace(ItemStack stack) {
                    if (!canInsertSlot(machineKind(), getContainerSlot(), stack)) return false;
                    return (container instanceof SimpleContainer) || container.canPlaceItem(getContainerSlot(), stack);
                }
            });
        }
        Container upgradeInv = inventory.getContainerSize() >= 7 ? inventory : new SimpleContainer(4);
        for (int i = 0; i < 4; i++) {
            int slotIdx = inventory.getContainerSize() >= 7 ? (3 + i) : i;
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(upgradeInv, slotIdx, 152, 8 + i * 18) {
                @Override public boolean isActive() { return machineKind() == 0 || machineKind() == 2; }
                @Override public int getMaxStackSize() { return 16; }
                @Override public boolean mayPlace(ItemStack stack) {
                    if (!isActive() || stack.isEmpty()) return false;
                    Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
                    if (!Ic2PortFabric1201.MOD_ID.equals(id.getNamespace())) return false;
                    var spec = UpgradeCatalog.find(id.getPath());
                    if (spec == null) return false;
                    if (upgradeInv instanceof SimpleContainer && machineKind() == 0) {
                        return spec.type() == UpgradeCatalog.Type.TRANSFORMER
                                || spec.type() == UpgradeCatalog.Type.ENERGY_STORAGE
                                || spec.type() == UpgradeCatalog.Type.REDSTONE_INVERTER
                                || spec.type() == UpgradeCatalog.Type.FLUID_EJECTOR
                                || spec.type() == UpgradeCatalog.Type.ADVANCED_FLUID_EJECTOR;
                    }
                    if (upgradeInv instanceof SimpleContainer && machineKind() == 2) {
                        return spec.type() == UpgradeCatalog.Type.OVERCLOCKER
                                || spec.type() == UpgradeCatalog.Type.TRANSFORMER
                                || spec.type() == UpgradeCatalog.Type.ENERGY_STORAGE
                                || spec.type() == UpgradeCatalog.Type.REDSTONE_INVERTER;
                    }
                    return upgradeInv.canPlaceItem(getContainerSlot(), stack);
                }
            });
        }
        int invY = kind == 2 ? 102 : 84;
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) {
            addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInventory, col + row * 9 + 9, 8 + col * 18, invY + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new com.ic2port.fabric.v26.util.Ic2Slot1201(playerInventory, col, 8 + col * 18, invY + 58));
        addDataSlots(properties);
    }

    public long energy() { return (properties.get(0) & 0xffffL) | ((properties.get(1) & 0xffffL) << 16); }
    public long energyCapacity() {
        return properties.getCount() > 8
                ? Math.max(1L, EnergyProperties1201.read32(properties, 7, 8))
                : 1_000_000L;
    }
    public int progress() { return properties.get(2) & 0xffff; }
    public int duration() { return properties.get(3) & 0xffff; }
    public int matter() { return properties.get(4) & 0xffff; }
    public int extraMetric() {
        if (properties.getCount() > 9) return (int) EnergyProperties1201.read32(properties, 5, 9);
        return properties.getCount() > 5 ? (properties.get(5) & 0xffff) : 0;
    }
    public int machineKind() { return properties.getCount() > 6 ? properties.get(6) : initialKind; }
    public static boolean canInsertSlot(int kind, int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (kind == 0) {
            if (slot == 0) {
                String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                return "scrap".equals(path) || "scrap_box".equals(path);
            }
            if (slot == 1) {
                if (stack.is(ModItems1201.byId("empty_cell")) || stack.is(Items.BUCKET)) return true;
                if (FluidCellItem1201.isUniversalCell(stack)) {
                    var fv = FluidCellItem1201.fluid(stack);
                    return fv.isBlank()
                            || ("ic2port:uu_matter".equals(BuiltInRegistries.FLUID.getKey(fv.getFluid()).toString())
                                    && FluidCellItem1201.amountMb(stack) < 1000);
                }
                return false;
            }
            return false;
        }
        if (kind == 1) {
            if (slot == 0) return com.ic2port.fabric.v26.recipe.ModernVanillaCompat26.canReplicate(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            if (slot == 1) {
                return stack.is(ModItems1201.MEMORY_CRYSTAL)
                        && (com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null || !com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).contains("scanned"));
            }
            return false;
        }
        if (kind == 2) {
            if (slot == 0) {
                return stack.is(ModItems1201.MEMORY_CRYSTAL) && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null
                        && com.ic2port.fabric.v26.recipe.ModernVanillaCompat26.canReplicate(com.ic2port.fabric.v26.util.Nbt121.getString(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "scanned"));
            }
            if (slot == 2) {
                if (stack.is(ModItems1201.UU_MATTER) || stack.is(ModItems1201.byId("uu_matter_bucket"))) return true;
                if (stack.getItem() instanceof FluidCellItem1201) {
                    var fv = FluidCellItem1201.fluid(stack);
                    return !fv.isBlank() && "ic2port:uu_matter".equals(BuiltInRegistries.FLUID.getKey(fv.getFluid()).toString());
                }
                return false;
            }
            return false;
        }
        return true;
    }

    public int selectedItemRawId() {
        if (properties.getCount() > 11) return (int) EnergyProperties1201.read32(properties, 10, 11);
        return properties.getCount() > 10 ? (properties.get(10) & 0xFFFF) : 0;
    }

    @Override
    public void handleScreenAction(ServerPlayer player, int actionId, int arg) {
        if (inventory instanceof Ic2Packets1201.MachineActionHandler handler
                && stillValid(player)) {
            handler.handleMachineAction(player, actionId, arg);
        }
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack moving = slot.getItem();
        ItemStack original = moving.copy();
        if (index < 7) {
            if (!moveItemStackTo(moving, 7, slots.size(), true)) return ItemStack.EMPTY;
        } else if ((machineKind() == 0 || machineKind() == 2) && slots.get(3).mayPlace(moving)) {
            if (!insertRespectingSlotLimit(moving, 3, 7)) return ItemStack.EMPTY;
        } else if (slots.get(0).mayPlace(moving)) {
            if (!moveItemStackTo(moving, 0, 1, false)) return ItemStack.EMPTY;
        } else if (slots.get(1).mayPlace(moving)) {
            if (!moveItemStackTo(moving, 1, 2, false)) return ItemStack.EMPTY;
        } else if (slots.get(2).mayPlace(moving)) {
            if (!moveItemStackTo(moving, 2, 3, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (moving.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    private boolean insertRespectingSlotLimit(ItemStack stack, int startIndex, int endIndex) {
        boolean moved = false;
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = startIndex; i < endIndex && !stack.isEmpty(); i++) {
                Slot dst = slots.get(i);
                if (!dst.isActive() || !dst.mayPlace(stack)) continue;
                int limit = Math.min(dst.getMaxStackSize(stack), stack.getMaxStackSize());
                if (limit <= 0) continue;
                ItemStack cur = dst.getItem();
                if (pass == 0 && !cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, stack) && cur.getCount() < limit) {
                    int add = Math.min(stack.getCount(), limit - cur.getCount());
                    cur.grow(add);
                    stack.shrink(add);
                    dst.setChanged();
                    moved = true;
                } else if (pass == 1 && cur.isEmpty()) {
                    int add = Math.min(stack.getCount(), limit);
                    dst.setByPlayer(stack.split(add));
                    dst.setChanged();
                    moved = true;
                }
            }
        }
        return moved;
    }

    @Override public boolean stillValid(Player player) { return inventory.stillValid(player); }
    @Override public void removed(Player player) {
        super.removed(player);
        inventory.stopOpen(player);
    }
}
