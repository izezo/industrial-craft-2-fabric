package com.ic2port.fabric.v121.screen;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.item.FluidCellItem1201;
import com.ic2port.core.recipe.ReplicationRecipes;
import net.minecraft.item.Items;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.fabric.v121.Ic2PortFabric1201;
import com.ic2port.fabric.v121.network.Ic2Packets1201;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public final class MatterScreenHandler1201 extends ScreenHandler
        implements Ic2Packets1201.ScreenActionTarget {
    private final Inventory inventory;
    private final PropertyDelegate properties;
    private final int initialKind;

    public MatterScreenHandler1201(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(7), new ArrayPropertyDelegate(12), 0);
    }

    public MatterScreenHandler1201(int syncId, PlayerInventory playerInventory, int kind) {
        this(syncId, playerInventory, new SimpleInventory(7), new ArrayPropertyDelegate(12), kind);
    }

    public MatterScreenHandler1201(int syncId, PlayerInventory playerInventory,
            Inventory inventory, PropertyDelegate properties) {
        this(syncId, playerInventory, inventory, properties, properties.size() > 6 ? properties.get(6) : 0);
    }

    public MatterScreenHandler1201(int syncId, PlayerInventory playerInventory,
            Inventory inventory, PropertyDelegate properties, int kind) {
        super(ModBlocks1201.MATTER_SCREEN, syncId);
        checkSize(inventory, 3);
        checkDataCount(properties, 5);
        this.inventory = inventory;
        this.properties = properties;
        this.initialKind = kind;
        if (properties instanceof ArrayPropertyDelegate && properties.size() > 6) {
            properties.set(6, kind);
        }
        inventory.onOpen(playerInventory.player);
        // Exact slot coordinates matching guimatter.png, guiscanner.png, and guireplicator.png
        int[] slotX = kind == 1 ? new int[]{55, 8, 152} : (kind == 2 ? new int[]{91, 91, 8} : new int[]{72, 125, 125});
        int[] slotY = kind == 1 ? new int[]{35, 43, 65} : (kind == 2 ? new int[]{17, 59, 27} : new int[]{40, 23, 59});
        for (int i = 0; i < 3; i++) {
            addSlot(new Slot(inventory, i, slotX[i], slotY[i]) {
                @Override public boolean canInsert(ItemStack stack) {
                    if (!canInsertSlot(machineKind(), getIndex(), stack)) return false;
                    return (inventory instanceof SimpleInventory) || inventory.isValid(getIndex(), stack);
                }
            });
        }
        Inventory upgradeInv = inventory.size() >= 7 ? inventory : new SimpleInventory(4);
        for (int i = 0; i < 4; i++) {
            int slotIdx = inventory.size() >= 7 ? (3 + i) : i;
            addSlot(new Slot(upgradeInv, slotIdx, 152, 8 + i * 18) {
                @Override public boolean isEnabled() { return machineKind() == 0 || machineKind() == 2; }
                @Override public int getMaxItemCount() { return 16; }
                @Override public boolean canInsert(ItemStack stack) {
                    if (!isEnabled() || stack.isEmpty()) return false;
                    Identifier id = Registries.ITEM.getId(stack.getItem());
                    if (!Ic2PortFabric1201.MOD_ID.equals(id.getNamespace())) return false;
                    var spec = UpgradeCatalog.find(id.getPath());
                    if (spec == null) return false;
                    if (upgradeInv instanceof SimpleInventory && machineKind() == 0) {
                        return spec.type() == UpgradeCatalog.Type.TRANSFORMER
                                || spec.type() == UpgradeCatalog.Type.ENERGY_STORAGE
                                || spec.type() == UpgradeCatalog.Type.REDSTONE_INVERTER
                                || spec.type() == UpgradeCatalog.Type.FLUID_EJECTOR
                                || spec.type() == UpgradeCatalog.Type.ADVANCED_FLUID_EJECTOR;
                    }
                    if (upgradeInv instanceof SimpleInventory && machineKind() == 2) {
                        return spec.type() == UpgradeCatalog.Type.OVERCLOCKER
                                || spec.type() == UpgradeCatalog.Type.TRANSFORMER
                                || spec.type() == UpgradeCatalog.Type.ENERGY_STORAGE
                                || spec.type() == UpgradeCatalog.Type.REDSTONE_INVERTER;
                    }
                    return upgradeInv.isValid(getIndex(), stack);
                }
            });
        }
        int invY = kind == 2 ? 102 : 84;
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, invY + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(playerInventory, col, 8 + col * 18, invY + 58));
        addProperties(properties);
    }

    public long energy() { return (properties.get(0) & 0xffffL) | ((properties.get(1) & 0xffffL) << 16); }
    public long energyCapacity() {
        return properties.size() > 8
                ? Math.max(1L, EnergyProperties1201.read32(properties, 7, 8))
                : 1_000_000L;
    }
    public int progress() { return properties.get(2) & 0xffff; }
    public int duration() { return properties.get(3) & 0xffff; }
    public int matter() { return properties.get(4) & 0xffff; }
    public int extraMetric() {
        if (properties.size() > 9) return (int) EnergyProperties1201.read32(properties, 5, 9);
        return properties.size() > 5 ? (properties.get(5) & 0xffff) : 0;
    }
    public int machineKind() { return properties.size() > 6 ? properties.get(6) : initialKind; }
    public static boolean canInsertSlot(int kind, int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (kind == 0) {
            if (slot == 0) {
                String path = Registries.ITEM.getId(stack.getItem()).getPath();
                return "scrap".equals(path) || "scrap_box".equals(path);
            }
            if (slot == 1) {
                if (stack.isOf(ModItems1201.byId("empty_cell")) || stack.isOf(Items.BUCKET)) return true;
                if (FluidCellItem1201.isUniversalCell(stack)) {
                    var fv = FluidCellItem1201.fluid(stack);
                    return fv.isBlank()
                            || ("ic2port:uu_matter".equals(Registries.FLUID.getId(fv.getFluid()).toString())
                                    && FluidCellItem1201.amountMb(stack) < 1000);
                }
                return false;
            }
            return false;
        }
        if (kind == 1) {
            if (slot == 0) return com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.canReplicate(Registries.ITEM.getId(stack.getItem()).toString());
            if (slot == 1) {
                return stack.isOf(ModItems1201.MEMORY_CRYSTAL)
                        && (com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null || !com.ic2port.fabric.v121.util.ItemNbt1206.get(stack).contains("scanned"));
            }
            return false;
        }
        if (kind == 2) {
            if (slot == 0) {
                return stack.isOf(ModItems1201.MEMORY_CRYSTAL) && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null
                        && com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.canReplicate(com.ic2port.fabric.v121.util.Nbt121.getString(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "scanned"));
            }
            if (slot == 2) {
                if (stack.isOf(ModItems1201.UU_MATTER) || stack.isOf(ModItems1201.byId("uu_matter_bucket"))) return true;
                if (stack.getItem() instanceof FluidCellItem1201) {
                    var fv = FluidCellItem1201.fluid(stack);
                    return !fv.isBlank() && "ic2port:uu_matter".equals(Registries.FLUID.getId(fv.getFluid()).toString());
                }
                return false;
            }
            return false;
        }
        return true;
    }

    public int selectedItemRawId() {
        if (properties.size() > 11) return (int) EnergyProperties1201.read32(properties, 10, 11);
        return properties.size() > 10 ? (properties.get(10) & 0xFFFF) : 0;
    }

    @Override
    public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (inventory instanceof Ic2Packets1201.MachineActionHandler handler
                && canUse(player)) {
            handler.handleMachineAction(player, actionId, arg);
        }
    }

    @Override public ItemStack quickMove(PlayerEntity player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack moving = slot.getStack();
        ItemStack original = moving.copy();
        if (index < 7) {
            if (!insertItem(moving, 7, slots.size(), true)) return ItemStack.EMPTY;
        } else if ((machineKind() == 0 || machineKind() == 2) && slots.get(3).canInsert(moving)) {
            if (!insertRespectingSlotLimit(moving, 3, 7)) return ItemStack.EMPTY;
        } else if (slots.get(0).canInsert(moving)) {
            if (!insertItem(moving, 0, 1, false)) return ItemStack.EMPTY;
        } else if (slots.get(1).canInsert(moving)) {
            if (!insertItem(moving, 1, 2, false)) return ItemStack.EMPTY;
        } else if (slots.get(2).canInsert(moving)) {
            if (!insertItem(moving, 2, 3, false)) return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
        if (moving.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return original;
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
                if (pass == 0 && !cur.isEmpty() && ItemStack.areItemsAndComponentsEqual(cur, stack) && cur.getCount() < limit) {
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

    @Override public boolean canUse(PlayerEntity player) { return inventory.canPlayerUse(player); }
    @Override public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        inventory.onClose(player);
    }
}
