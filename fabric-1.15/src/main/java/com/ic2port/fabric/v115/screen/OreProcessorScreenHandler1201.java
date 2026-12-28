package com.ic2port.fabric.v115.screen;

import com.ic2port.fabric.v115.ModBlocks1201;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.container.ArrayPropertyDelegate;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.container.Container;
import net.minecraft.container.Slot;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.fabric.v115.Ic2PortFabric1201;
import com.ic2port.fabric.v115.ModItems1201;
import com.ic2port.fabric.v115.item.ChargeableItem1201;
import com.ic2port.fabric.v115.machine.MultiOutputMachineBlockEntity1201;
import com.ic2port.fabric.v115.machine.ProcessingMachineBlockEntity1201;
import com.ic2port.fabric.v115.network.Ic2Packets1201;
import net.minecraft.inventory.BasicInventory;
import net.minecraft.util.PacketByteBuf;
import com.ic2port.fabric.v115.util.Reg119;
import net.minecraft.container.ContainerType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import java.util.function.BooleanSupplier;

/** Shared machine screen: input, output and four upgrade slots. */
public class OreProcessorScreenHandler1201 extends Container
        implements Ic2Packets1201.ScreenActionTarget {
    public static final int MACHINE_SLOTS = 10;
    private final Inventory inventory;
    private final PropertyDelegate properties;
    private final int machineSlots;
    private final int outputCount;
    private final String machineId;
    private final MachineGuiLayout1201.Layout layout;
    private final net.minecraft.world.World viewerWorld;

    public OreProcessorScreenHandler1201(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new BasicInventory(MACHINE_SLOTS),
                defaultPropsFor("macerator"), "macerator");
    }

    public OreProcessorScreenHandler1201(int syncId, PlayerInventory playerInventory, PacketByteBuf buf) {
        this(syncId, playerInventory, new BasicInventory(MACHINE_SLOTS), buf.readString(64));
    }

    private OreProcessorScreenHandler1201(int syncId, PlayerInventory playerInventory,
            Inventory inventory, String machineId) {
        this(syncId, playerInventory, inventory, defaultPropsFor(machineId), machineId);
    }

    private static PropertyDelegate defaultPropsFor(String machineId) {
        ArrayPropertyDelegate d = new ArrayPropertyDelegate(19);
        d.set(11, ProcessingMachineBlockEntity1201.auxSlotFlagsFor(machineId));
        return d;
    }

    public OreProcessorScreenHandler1201(int syncId, PlayerInventory playerInventory,
            Inventory inventory, PropertyDelegate properties) {
        this(syncId, playerInventory, inventory, properties,
                inventory instanceof ProcessingMachineBlockEntity1201 ? ((ProcessingMachineBlockEntity1201) inventory).machineId() : "macerator");
    }

    public OreProcessorScreenHandler1201(int syncId, PlayerInventory playerInventory,
            Inventory inventory, PropertyDelegate properties, String machineId) {
        this(ModBlocks1201.ORE_PROCESSOR_SCREEN, syncId, playerInventory, inventory, properties, 1, machineId);
    }

    protected OreProcessorScreenHandler1201(ContainerType<?> type,
            int syncId, PlayerInventory playerInventory, Inventory inventory,
            PropertyDelegate properties, int outputCount) {
        this(type, syncId, playerInventory, inventory, properties, outputCount,
                inventory instanceof MultiOutputMachineBlockEntity1201 ? ((MultiOutputMachineBlockEntity1201) inventory).machineId()
                        : (inventory instanceof ProcessingMachineBlockEntity1201 ? ((ProcessingMachineBlockEntity1201) inventory).machineId()
                        : (outputCount == 3 ? "ore_washer" : "macerator")));
    }

    protected OreProcessorScreenHandler1201(ContainerType<?> type,
            int syncId, PlayerInventory playerInventory, Inventory inventory,
            PropertyDelegate properties, int outputCount, String machineId) {
        super(type, syncId);
        this.outputCount = outputCount;
        this.machineId = machineId == null || machineId.isEmpty() ? (outputCount == 3 ? "ore_washer" : "macerator") : machineId;
        this.layout = MachineGuiLayout1201.forId(this.machineId);
        this.machineSlots = outputCount == 1 ? MACHINE_SLOTS : (1 + outputCount + 4 + 1);
        this.viewerWorld = playerInventory.player != null ? playerInventory.player.world : null;
        int minInv = outputCount == 1 ? 10 : 9;
        checkContainerSize(inventory, minInv);
        checkContainerDataCount(properties, 4);
        this.inventory = inventory;
        this.properties = properties;
        inventory.onInvOpen(playerInventory.player);
        boolean hideNonEu = "blast_furnace".equals(this.machineId) || "fermenter".equals(this.machineId)
                || "coke_kiln".equals(this.machineId) || "crucible".equals(this.machineId)
                || "burning_box".equals(this.machineId) || "liquid_heat_exchanger".equals(this.machineId)
                || "solar_distiller".equals(this.machineId) || "steam_repressurizer".equals(this.machineId);
        boolean hideFluidOnlyIo = "liquid_heat_exchanger".equals(this.machineId)
                || "condenser".equals(this.machineId)
                || "electrolyzer".equals(this.machineId)
                || "solar_distiller".equals(this.machineId);
        boolean isSimple = inventory instanceof BasicInventory;
        addSlot(new InputSlot(inventory, 0, layout.input().x(), layout.input().y(),
                () -> outputCount != 1 || ((auxSlotFlags() & 32) == 0 && !(isSimple && hideFluidOnlyIo))));
        for (int i = 0; i < outputCount; i++) {
            MachineGuiLayout1201.Pos op = i < layout.outputs().length ? layout.outputs()[i] : new MachineGuiLayout1201.Pos(116, 17 + i * 18);
            addSlot(new OutputSlot(inventory, 1 + i, op.x(), op.y(),
                    () -> outputCount != 1 || ((auxSlotFlags() & 32) == 0 && !(isSimple && hideFluidOnlyIo))));
        }
        for (int i = 0; i < 4; i++) {
            MachineGuiLayout1201.Pos up = layout.upgrades()[i];
            addSlot(new UpgradeSlot(inventory, 1 + outputCount + i, up.x(), up.y(),
                    () -> outputCount != 1 || ((auxSlotFlags() & 16) == 0 && !(isSimple && hideNonEu))));
        }
        int dischargeIdx = outputCount == 1
                ? ProcessingMachineBlockEntity1201.DISCHARGE_SLOT
                : MultiOutputMachineBlockEntity1201.DISCHARGE_SLOT;
        addSlot(new DischargeSlot(inventory, dischargeIdx, layout.discharge().x(), layout.discharge().y(),
                () -> outputCount != 1 || ((auxSlotFlags() & 8) == 0 && !(isSimple && hideNonEu))));
        if (outputCount == 1) {
            addSlot(new ConditionalInputSlot(inventory,
                    ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT,
                    layout.auxInput().x(), layout.auxInput().y(), () -> (auxSlotFlags() & 1) != 0));
            addSlot(new ConditionalInputSlot(inventory,
                    ProcessingMachineBlockEntity1201.TOOL_SLOT,
                    layout.tool().x(), layout.tool().y(), () -> (auxSlotFlags() & 4) != 0));
            addSlot(new ConditionalOutputSlot(inventory,
                    ProcessingMachineBlockEntity1201.AUX_OUTPUT_SLOT,
                    layout.auxOutput().x(), layout.auxOutput().y(), () -> (auxSlotFlags() & 2) != 0));
        }
        addProperties(properties);
        addPlayerInventory(playerInventory, layout.invY());
    }

    public String machineId() { return machineId; }
    public MachineGuiLayout1201.Layout layout() { return layout; }

    private void addPlayerInventory(PlayerInventory inv, int inventoryY) {
        for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
            addSlot(new Slot(inv, col + row * 9 + 9, 8 + col * 18, inventoryY + row * 18));
        for (int col = 0; col < 9; col++) addSlot(new Slot(inv, col, 8 + col * 18, inventoryY + 58));
    }

    public long energy() {
        return properties.size() > 8
                ? EnergyProperties1201.read32(properties, 0, 8)
                : (properties.get(0) & 0xFFFFL);
    }
    public long energyCapacity() {
        return properties.size() > 10
                ? Math.max(1L, EnergyProperties1201.read32(properties, 9, 10))
                : 4000L;
    }
    public int progress() {
        return properties.size() > 18
                ? (int) EnergyProperties1201.read32(properties, 1, 17)
                : (properties.get(1) & 0xFFFF);
    }
    public int duration() {
        return properties.size() > 18
                ? (int) EnergyProperties1201.read32(properties, 2, 18)
                : (properties.get(2) & 0xFFFF);
    }
    public int overclock() { return properties.get(3); }
    public int heat() { return properties.size() > 4 ? (properties.get(4) & 0xFFFF) : 0; }
    public int machineMode() { return properties.size() > 5 && outputCount == 1 ? properties.get(5) : 0; }
    public int inputFluidMb() {
        return properties.size() > 6 ? properties.get(6) : 0;
    }
    public int outputFluidMb() { return properties.size() > 7 ? properties.get(7) : 0; }
    public int outputCount() { return outputCount; }
    public int auxSlotFlags() { return outputCount == 1 && properties.size() > 11 ? properties.get(11) : 0; }
    public int maxHeat() { return properties.size() > 12 && properties.get(12) > 0 ? properties.get(12) : 5000; }
    public int inputFluidRawId() { return properties.size() > 13 ? (properties.get(13) & 0xFFFF) : 0; }
    public int outputFluidRawId() { return properties.size() > 14 ? (properties.get(14) & 0xFFFF) : 0; }
    public int byproductFluidMb() { return properties.size() > 15 ? properties.get(15) : 0; }
    public int byproductFluidRawId() { return properties.size() > 16 ? (properties.get(16) & 0xFFFF) : 0; }

    @Override
    public void handleScreenAction(ServerPlayerEntity player, int actionId, int arg) {
        if (inventory instanceof Ic2Packets1201.MachineActionHandler
                && canUse(player)) { Ic2Packets1201.MachineActionHandler handler = (Ic2Packets1201.MachineActionHandler) (inventory); 
            handler.handleMachineAction(player, actionId, arg);
        }
    }

    @Override public ItemStack transferSlot(PlayerEntity player, int slotIndex) {
        ItemStack result = ItemStack.EMPTY;
        if (slotIndex < 0 || slotIndex >= slots.size()) return result;
        Slot slot = slots.get(slotIndex);
        if (slot == null || !slot.hasStack()) return result;
        ItemStack stack = slot.getStack();
        result = stack.copy();
        int dischargeSlotIdx = 1 + outputCount + 4;
        if (slotIndex < machineSlots) {
            if (!insertItem(stack, machineSlots, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof ChargeableItem1201.SingleUseBatteryItem1201
                && insertRespectingSlotLimit(stack, dischargeSlotIdx, dischargeSlotIdx + 1)) {
            // Single-use batteries always route to discharge slot (even in recycler)
        } else if (ChargeableItem1201.capacityOf(stack) > 0
                && insertRespectingSlotLimit(stack, dischargeSlotIdx, dischargeSlotIdx + 1)) {
            // Shifted rechargeable item into machine discharge slot
        } else if (ChargeableItem1201.consumableEnergyOf(stack) > 0
                && !(inventory instanceof BasicInventory
                        ? ("compressor".equals(machineId) || "recycler".equals(machineId))
                        : inventory.isValidInvStack(0, stack))
                && insertRespectingSlotLimit(stack, dischargeSlotIdx, dischargeSlotIdx + 1)) {
            // Shifted redstone/consumable EU item into machine discharge slot
        } else if (isUpgradeItem(stack)
                && insertRespectingSlotLimit(stack, 1 + outputCount, 1 + outputCount + 4)) {
            // Shifted IC2 upgrade into upgrade slots
        } else if (outputCount == 1 && com.ic2port.fabric.v115.util.Misc116.slotEnabled(slots.get(8)) && slots.get(8).canInsert(stack)
                && insertRespectingSlotLimit(stack, 8, 9)) {
            // Shifted blade / heat conductor into tool slot
        } else if (!insertRespectingSlotLimit(stack, 0, 1)) {
            if (!(outputCount == 1 && com.ic2port.fabric.v115.util.Misc116.slotEnabled(slots.get(7)) && slots.get(7).canInsert(stack)
                    && insertRespectingSlotLimit(stack, 7, 8))) {
                if (ChargeableItem1201.consumableEnergyOf(stack) <= 0
                        || !insertRespectingSlotLimit(stack, dischargeSlotIdx, dischargeSlotIdx + 1)) {
                    return ItemStack.EMPTY;
                }
            }
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY); else slot.markDirty();
        return result;
    }

    private static boolean isUpgradeItem(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Identifier id = Reg119.ITEM.getId(stack.getItem());
        return Ic2PortFabric1201.MOD_ID.equals(id.getNamespace())
                && UpgradeCatalog.find(id.getPath()) != null;
    }

    private boolean insertRespectingSlotLimit(ItemStack stack, int startIndex, int endIndex) {
        boolean moved = false;
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = startIndex; i < endIndex && !stack.isEmpty(); i++) {
                Slot dst = slots.get(i);
                if (!com.ic2port.fabric.v115.util.Misc116.slotEnabled(dst) || !dst.canInsert(stack)) continue;
                int limit = Math.min(dst.getMaxStackAmount(stack), stack.getMaxCount());
                if (limit <= 0) continue;
                ItemStack cur = dst.getStack();
                if (pass == 0 && !cur.isEmpty() && com.ic2port.fabric.v115.util.Misc116.canCombine(cur, stack) && cur.getCount() < limit) {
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
        return inventory.canPlayerUseInv(player);
    }

    @Override public void close(PlayerEntity player) {
        super.close(player);
        inventory.onInvClose(player);
    }

    private boolean canClientDischargeTier(ItemStack stack) {
        if (ChargeableItem1201.capacityOf(stack) <= 0L) return true;
        com.ic2port.core.machine.MachineSpec spec = com.ic2port.core.machine.MachineCatalog.find(machineId);
        int baseLevel = spec != null ? spec.tier().level() : com.ic2port.core.energy.VoltageTier.LV.level();
        int transformers = 0;
        for (int i = 0; i < 4; i++) {
            int idx = 1 + outputCount + i;
            if (idx >= slots.size()) continue;
            ItemStack upg = slots.get(idx).getStack();
            if (upg.isEmpty()) continue;
            com.ic2port.core.machine.UpgradeCatalog.UpgradeSpec us =
                    com.ic2port.core.machine.UpgradeCatalog.find(net.minecraft.util.registry.Registry.ITEM.getId(upg.getItem()).getPath());
            if (us != null && us.type() == com.ic2port.core.machine.UpgradeCatalog.Type.TRANSFORMER) {
                transformers += upg.getCount();
            }
        }
        int maxLevel = Math.min(com.ic2port.core.energy.VoltageTier.IV.level(), baseLevel + Math.min(4, transformers));
        return ChargeableItem1201.tierOf(stack).level() <= maxLevel;
    }

    private final class DischargeSlot extends Slot {
        private final int slotIndex;
        private final BooleanSupplier enabled;
        DischargeSlot(Inventory inventory, int index, int x, int y, BooleanSupplier enabled) {
            super(inventory, index, x, y);
            this.slotIndex = index;
            this.enabled = enabled;
        }
        @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT) @Override public boolean doDrawHoveringEffect() { return isEnabled(); }
        public boolean isEnabled() { return enabled.getAsBoolean(); }
        @Override public boolean canInsert(ItemStack stack) {
            return isEnabled() && ChargeableItem1201.isDischargeable(stack)
                    && (inventory instanceof BasicInventory ? canClientDischargeTier(stack) : inventory.isValidInvStack(this.slotIndex, stack));
        }
    }

    private static final class OutputSlot extends Slot {
        private final BooleanSupplier enabled;
        OutputSlot(Inventory inventory, int index, int x, int y, BooleanSupplier enabled) {
            super(inventory, index, x, y);
            this.enabled = enabled;
        }
        @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT) @Override public boolean doDrawHoveringEffect() { return isEnabled(); }
        public boolean isEnabled() { return enabled.getAsBoolean(); }
        @Override public boolean canInsert(ItemStack stack) { return false; }
    }

    private final class InputSlot extends Slot {
        private final int slotIndex;
        private final BooleanSupplier enabled;
        InputSlot(Inventory inventory, int index, int x, int y, BooleanSupplier enabled) {
            super(inventory, index, x, y);
            this.slotIndex = index;
            this.enabled = enabled;
        }
        @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT) @Override public boolean doDrawHoveringEffect() { return isEnabled(); }
        public boolean isEnabled() { return enabled.getAsBoolean(); }
        @Override public boolean canInsert(ItemStack stack) {
            if (!isEnabled()) return false;
            if (inventory instanceof BasicInventory) {
                if (outputCount == 1) {
                    com.ic2port.core.machine.MachineSpec spec = com.ic2port.core.machine.MachineCatalog.find(machineId);
                    return ProcessingMachineBlockEntity1201.isValidClientInput(
                            machineId, stack, spec != null ? spec.recipes() : null, viewerWorld);
                }
                return !stack.isEmpty();
            }
            return inventory.isValidInvStack(this.slotIndex, stack);
        }
    }

    private static final class UpgradeSlot extends Slot {
        private final int slotIndex;
        private final BooleanSupplier enabled;
        UpgradeSlot(Inventory inventory, int index, int x, int y, BooleanSupplier enabled) {
            super(inventory, index, x, y);
            this.slotIndex = index;
            this.enabled = enabled;
        }
        @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT) @Override public boolean doDrawHoveringEffect() { return isEnabled(); }
        public boolean isEnabled() { return enabled.getAsBoolean(); }
        @Override public boolean canInsert(ItemStack stack) {
            return isUpgradeItem(stack) && inventory.isValidInvStack(this.slotIndex, stack);
        }
        @Override public int getMaxStackAmount() { return 16; }
    }

    private final class ConditionalInputSlot extends Slot {
        private final int slotIndex;
        private final BooleanSupplier enabled;
        ConditionalInputSlot(Inventory inventory, int index, int x, int y, BooleanSupplier enabled) {
            super(inventory, index, x, y);
            this.slotIndex = index;
            this.enabled = enabled;
        }
        @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT) @Override public boolean doDrawHoveringEffect() { return isEnabled(); }
        public boolean isEnabled() { return enabled.getAsBoolean(); }
        @Override public boolean canInsert(ItemStack stack) {
            if (!isEnabled() || stack.isEmpty()) return false;
            if (inventory instanceof BasicInventory) {
                int idx = this.slotIndex;
                if (idx == ProcessingMachineBlockEntity1201.TOOL_SLOT) {
                    if ("block_cutter".equals(machineId)) {
                        return ProcessingMachineBlockEntity1201.cuttingBladeHardness(stack) > 0;
                    }
                    if ("liquid_heat_exchanger".equals(machineId)) {
                        return com.ic2port.fabric.v115.util.Misc116.isOf(stack, ModItems1201.byId("heat_conductor"));
                    }
                    if ("condenser".equals(machineId)) {
                        return com.ic2port.fabric.v115.util.Misc116.isOf(stack, ModItems1201.byId("heat_vent"));
                    }
                    return false;
                }
                if (idx == ProcessingMachineBlockEntity1201.AUX_INPUT_SLOT) {
                    if ("blast_furnace".equals(machineId)) {
                        return com.ic2port.fabric.v115.util.Misc116.isOf(stack, ModItems1201.byId("air_cell"))
                                || com.ic2port.fabric.v115.util.Misc116.isOf(stack, ModItems1201.byId("compressed_air_cell"));
                    }
                    if ("uu_assembly_bench".equals(machineId)) {
                        return com.ic2port.fabric.v115.util.Misc116.isOf(stack, ModItems1201.MEMORY_CRYSTAL)
                                || com.ic2port.fabric.v115.util.Misc116.isOf(stack, ModItems1201.PATTERN_STORAGE);
                    }
                    if ("canner".equals(machineId) || "solid_canner".equals(machineId)) {
                        return ProcessingMachineBlockEntity1201.isCannerAuxInput(machineId, stack);
                    }
                    if ("induction_furnace".equals(machineId)) {
                        com.ic2port.core.machine.MachineSpec spec = com.ic2port.core.machine.MachineCatalog.find(machineId);
                        return ProcessingMachineBlockEntity1201.isValidClientInput(
                                "electric_furnace", stack, spec != null ? spec.recipes() : null, viewerWorld);
                    }
                    return false;
                }
            }
            return inventory.isValidInvStack(this.slotIndex, stack);
        }
        @Override public int getMaxStackAmount(ItemStack stack) {
            if (this.slotIndex == ProcessingMachineBlockEntity1201.TOOL_SLOT) {
                if (com.ic2port.fabric.v115.util.Misc116.isOf(stack, ModItems1201.byId("heat_conductor"))) return 10;
                if (com.ic2port.fabric.v115.util.Misc116.isOf(stack, ModItems1201.byId("heat_vent"))) return 4;
            }
            return super.getMaxStackAmount(stack);
        }
    }

    private static final class ConditionalOutputSlot extends Slot {
        private final BooleanSupplier enabled;
        ConditionalOutputSlot(Inventory inventory, int index, int x, int y, BooleanSupplier enabled) {
            super(inventory, index, x, y);
            this.enabled = enabled;
        }
        @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT) @Override public boolean doDrawHoveringEffect() { return isEnabled(); }
        public boolean isEnabled() { return enabled.getAsBoolean(); }
        @Override public boolean canInsert(ItemStack stack) { return false; }
    }
}
