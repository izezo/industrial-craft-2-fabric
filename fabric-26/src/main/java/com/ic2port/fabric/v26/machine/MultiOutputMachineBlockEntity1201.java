package com.ic2port.fabric.v26.machine;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.machine.MachineSpec;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.core.recipe.MachineOutput;
import com.ic2port.core.recipe.MultiMachineOutput;
import com.ic2port.core.recipe.MultiOutputMachineNode;
import com.ic2port.core.recipe.MultiOutputRecipe;
import com.ic2port.core.recipe.MultiOutputRecipeBook;
import com.ic2port.core.machine.MultiOutputRecipeBooks;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v26.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v26.inventory.SidedAccessPolicy1201;
import com.ic2port.fabric.v26.recipe.ModernVanillaCompat26;
import com.ic2port.fabric.v26.recipe.TagRecipeResolver1201;
import com.ic2port.fabric.v26.energy.HeatSourceProvider1201;
import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.item.UpgradeItem1201;
import com.ic2port.fabric.v26.screen.EnergyProperties1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.base.SingleFluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Multi-output processing machine (Ore Washing Plant, Thermal Centrifuge).
 * Slots: 0 input, 1-3 outputs, 4-7 upgrades.
 */
public final class MultiOutputMachineBlockEntity1201 extends BlockEntity
        implements WorldlyContainer, EnergyNodeProvider1201 {
    public static final int INPUT_SLOT = 0;
    public static final int PRIMARY_OUTPUT = 1;
    public static final int SECONDARY_OUTPUT_1 = 2;
    public static final int SECONDARY_OUTPUT_2 = 3;
    public static final int UPGRADE_SLOT_START = 4;
    public static final int UPGRADE_SLOTS = 4;
    public static final int DISCHARGE_SLOT = 8;
    public static final int SIZE = 9;
    private static final int[] NO_SLOTS = new int[0];
    private static final int[] OUTPUT_SLOTS = {PRIMARY_OUTPUT, SECONDARY_OUTPUT_1, SECONDARY_OUTPUT_2};
    private static final int[] INPUT_OUTPUT_SLOTS = {INPUT_SLOT, PRIMARY_OUTPUT, SECONDARY_OUTPUT_1, SECONDARY_OUTPUT_2};

    private final String machineId;
    private final MachineSpec spec;
    private final MultiOutputRecipeBook recipes;
    private final MultiOutputMachineNode machine;
    private ItemStack input = ItemStack.EMPTY;
    private ItemStack primaryOutput = ItemStack.EMPTY;
    private ItemStack secondaryOutput1 = ItemStack.EMPTY;
    private ItemStack secondaryOutput2 = ItemStack.EMPTY;
    private ItemStack dischargeSlot = ItemStack.EMPTY;
    private final ItemStack[] upgrades = new ItemStack[UPGRADE_SLOTS];
    private final SingleFluidStorage waterTank =
            SingleFluidStorage.withFixedCapacity(
                    FluidConstants.BUCKET * 8, this::setChanged);
    private int heat;
    private int ejectorRange;
    private int pullingRange;
    private int fluidPullingRange;
    private Direction itemEjectDir;
    private Direction itemPullDir;
    private Direction fluidPullDir;
    private boolean redstoneInverter;
    private final ContainerData properties = new ContainerData() {
        @Override public int get(int index) {
            if (index == 0) return EnergyProperties1201.low16(machine.storedEnergy());
            if (index == 1) return machine.progress();
            if (index == 2) return machine.activeDuration();
            if (index == 3) return machine.overclockLevel();
            if (index == 4) return heat;
            if (index == 5) return 0;
            if (index == 6) return (int) (waterTank.getAmount() * 1000L
                    / FluidConstants.BUCKET);
            if (index == 7) return 0;
            if (index == 8) return EnergyProperties1201.high16(machine.storedEnergy());
            if (index == 9) return EnergyProperties1201.low16(machine.energyCapacity());
            if (index == 10) return EnergyProperties1201.high16(machine.energyCapacity());
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 11; }
    };

    public MultiOutputMachineBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.MULTI_OUTPUT_PROCESSING_ENTITY, pos, state);
        this.machineId = ModBlocks1201.machineId(state);
        this.spec = MachineCatalog.find(machineId);
        if (spec == null) throw new IllegalStateException("unknown machine block: " + machineId);
        // Load multi-output recipes
        this.recipes = loadRecipes(machineId);
        this.machine = new MultiOutputMachineNode(spec.tier(), spec.energyCapacity(), recipes);
        for (int i = 0; i < UPGRADE_SLOTS; i++) upgrades[i] = ItemStack.EMPTY;
    }

    private static MultiOutputRecipeBook loadRecipes(String machineId) {
        MultiOutputRecipeBook book = ModernVanillaCompat26.multiBook(machineId);
        if (book != null) return book;
        throw new IllegalStateException("no multi-output recipes for: " + machineId);
    }

    public String machineId() { return machineId; }
    public MachineSpec spec() { return spec; }
    public int heat() { return heat; }
    public SingleFluidStorage waterTank() { return waterTank; }
    public Storage<FluidVariant> waterStorage() {
        if (!"ore_washer".equals(machineId)) {
            return Storage.empty();
        }
        return new FilteringStorage<>(waterTank) {
            @Override protected boolean canInsert(FluidVariant resource) {
                return TagRecipeResolver1201.isWater(resource);
            }
            @Override protected boolean canExtract(FluidVariant resource) {
                return false;
            }
            @Override public boolean supportsExtraction() {
                return false;
            }
        };
    }

    public static void tick(Level world, BlockPos pos, BlockState state, MultiOutputMachineBlockEntity1201 entity) {
        if (world.isClientSide()) return;
        WorldEnergyNetworks1201.get(world).networkFor(pos);
        entity.applyUpgrades();
        boolean dirty = false;
        if (!entity.dischargeSlot.isEmpty()
                && (ChargeableItem1201.capacityOf(entity.dischargeSlot) <= 0L
                || ChargeableItem1201.tierOf(entity.dischargeSlot).level() <= entity.machine.effectiveTier().level())) {
            long room = Math.max(0L, entity.machine.energyCapacity() - entity.machine.storedEnergy());
            if (room > 0L) {
                long pull = ChargeableItem1201.discharge(
                        entity.dischargeSlot, entity.machine.packetLimit(), room, entity.machine.energyCapacity());
                if (pull > 0L) {
                    entity.machine.restoreEnergy(entity.machine.storedEnergy() + pull);
                    if (entity.dischargeSlot.isEmpty()) entity.dischargeSlot = ItemStack.EMPTY;
                    dirty = true;
                }
            }
        }
        entity.pullItems();
        entity.pullWater();
        if (!"thermal_centrifuge".equals(entity.machineId) && entity.redstoneInverter && world.hasNeighborSignal(pos)) {
            entity.pushItems();
            entity.updateLitState(world, pos, state, false);
            if (dirty) entity.setChanged();
            return;
        }
        boolean heating = false;
        if ("thermal_centrifuge".equals(entity.machineId)) {
            int prevHeat = entity.heat;
            boolean rsSignal = entity.redstoneInverter != world.hasNeighborSignal(pos);
            boolean hasProcessableWork;
            if (entity.machine.active()) {
                hasProcessableWork = entity.canAcceptRecipeOutput(entity.machine.activeInput());
            } else if (!entity.input.isEmpty()) {
                String cand = TagRecipeResolver1201.resolveMultiOutputInputId(entity.input, entity.recipes);
                hasProcessableWork = cand != null
                        && entity.input.getCount() >= entity.machine.requiredInputCount(cand)
                        && entity.canAcceptRecipeOutput(cand);
            } else {
                hasProcessableWork = false;
            }
            boolean wantsHeat = rsSignal || hasProcessableWork;
            int needHu = Math.max(0, 5000 - entity.heat);
            if (wantsHeat && needHu > 0) {
                int pulledHu = HeatSourceProvider1201.pullAdjacentHeat(
                        world, pos, Math.min(50, needHu));
                if (pulledHu > 0) {
                    entity.heat = Math.min(5000, entity.heat + pulledHu);
                    heating = true;
                }
            } else if (wantsHeat && (HeatSourceProvider1201.pullAdjacentHeat(world, pos, 1) > 0
                    || entity.machine.consumeEnergy(1))) {
                heating = true;
                dirty = true;
            }
            if (wantsHeat && !heating && entity.heat < 5000 && entity.machine.consumeEnergy(1)) {
                entity.heat = Math.min(5000, entity.heat + 2);
                heating = true;
            }
            if (!heating && entity.heat > 0) {
                entity.heat = Math.max(0, entity.heat - 1);
            }
            if (entity.heat != prevHeat) dirty = true;
        }
        String id = entity.machine.activeInput();
        if (id == null && !entity.input.isEmpty()) {
            String candidate = TagRecipeResolver1201.resolveMultiOutputInputId(entity.input, entity.recipes);
            if (candidate != null) {
                int required = entity.machine.requiredInputCount(candidate);
                if (entity.input.getCount() >= required && entity.machine.canStart(candidate)
                        && entity.canAcceptRecipeOutput(candidate)
                        && entity.meetsMachineRequirements(candidate)) {
                    entity.input.shrink(required);
                    if (entity.input.isEmpty()) entity.input = ItemStack.EMPTY;
                    id = candidate;
                    dirty = true;
                }
            }
        }
        if (id == null || !entity.canAcceptRecipeOutput(id) || !entity.meetsMachineRequirements(id)) {
            entity.pushItems();
            entity.updateLitState(world, pos, state, heating);
            if (dirty) entity.setChanged();
            return;
        }
        int prevProgress = entity.machine.progress();
        MultiMachineOutput result = entity.machine.tick(id);
        boolean progressed = result != null || entity.machine.progress() != prevProgress;
        if (result != null) {
            if (entity.insertOutputs(result, id, entity.machine.requiredInputCount(id))) {
                entity.consumeFluidForRecipe(id);
            }
            dirty = true;
        } else if (progressed) {
            dirty = true;
        }
        entity.pushItems();
        entity.updateLitState(world, pos, state, progressed || heating);
        if (dirty) entity.setChanged();
    }

    private void updateLitState(Level world, BlockPos pos, BlockState state, boolean lit) {
        if (state.hasProperty(MultiOutputMachineBlock1201.LIT)
                && state.getValue(MultiOutputMachineBlock1201.LIT) != lit) {
            world.setBlock(pos, state.setValue(MultiOutputMachineBlock1201.LIT, lit),
                    Block.UPDATE_CLIENTS);
        }
    }

    private boolean meetsMachineRequirements(String inputId) {
        MultiOutputRecipe recipe = recipes.find(inputId);
        if (recipe == null) return false;
        if ("thermal_centrifuge".equals(machineId)) {
            return heat >= recipe.minHeat();
        }
        if ("ore_washer".equals(machineId)) {
            long needed = requiredWaterAmount(recipe);
            return TagRecipeResolver1201.isWater(waterTank.getResource())
                    && waterTank.getAmount() >= needed;
        }
        return true;
    }

    private long requiredWaterAmount(MultiOutputRecipe recipe) {
        long mb = recipe != null && recipe.fluidRequired() > 0 ? recipe.fluidRequired() : 1000L;
        return mb * FluidConstants.BUCKET / 1000L;
    }

    private void consumeFluidForRecipe(String inputId) {
        if (!"ore_washer".equals(machineId)) return;
        MultiOutputRecipe recipe = recipes.find(inputId);
        long needed = requiredWaterAmount(recipe);
        try (Transaction tx =
                Transaction.openOuter()) {
            waterTank.extract(waterTank.getResource(), needed, tx);
            tx.commit();
        }
    }

    private void pullWater() {
        if (fluidPullingRange == 0 || level == null || !"ore_washer".equals(machineId)) return;
        Direction[] dirs = fluidPullDir != null ? new Direction[]{fluidPullDir} : Direction.values();
        for (Direction direction : dirs) {
            for (int distance = 1; distance <= fluidPullingRange; distance++) {
                BlockPos adjPos = worldPosition.relative(direction, distance);
                if (!level.hasChunkAt(adjPos)) continue;
                var source = FluidStorage.SIDED.find(
                        level, adjPos, direction.getOpposite());
                if (source == null) continue;
                if (StorageUtil.move(
                        source, waterTank, TagRecipeResolver1201::isWater,
                        FluidConstants.BUCKET * 4, null) > 0) {
                    return;
                }
            }
        }
    }

    private void applyUpgrades() {
        int overclocks = 0;
        int transformers = 0;
        int storage = 0;
        int ejectors = 0;
        int advancedEjectors = 0;
        int pullers = 0;
        int advancedPullers = 0;
        int fluidPullers = 0;
        int advancedFluidPullers = 0;
        boolean inverter = false;
        Direction ejDir = null;
        Direction pullDir = null;
        Direction fPullDir = null;
        for (ItemStack stack : upgrades) {
            if (stack.isEmpty()) continue;
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            UpgradeCatalog.UpgradeSpec upgrade = UpgradeCatalog.find(id);
            if (upgrade == null) continue;
            int count = stack.getCount();
            switch (upgrade.type()) {
                case OVERCLOCKER: overclocks += count; break;
                case TRANSFORMER: transformers += count; break;
                case ENERGY_STORAGE: storage += count; break;
                case EJECTOR:
                    ejectors += count;
                    ejDir = UpgradeItem1201.configuredDirection(stack, ejDir);
                    break;
                case ADVANCED_EJECTOR:
                    advancedEjectors += count;
                    ejDir = UpgradeItem1201.configuredDirection(stack, ejDir);
                    break;
                case PULLING:
                    pullers += count;
                    pullDir = UpgradeItem1201.configuredDirection(stack, pullDir);
                    break;
                case ADVANCED_PULLING:
                    advancedPullers += count;
                    pullDir = UpgradeItem1201.configuredDirection(stack, pullDir);
                    break;
                case FLUID_PULLING:
                    fluidPullers += count;
                    fPullDir = UpgradeItem1201.configuredDirection(stack, fPullDir);
                    break;
                case ADVANCED_FLUID_PULLING:
                    advancedFluidPullers += count;
                    fPullDir = UpgradeItem1201.configuredDirection(stack, fPullDir);
                    break;
                case REDSTONE_INVERTER: inverter = true; break;
                default: break;
            }
        }
        machine.setOverclockLevel(Math.min(16, overclocks));
        machine.setTierBonus(Math.min(4, transformers));
        machine.setCapacityBonus(10_000L * storage);
        ejectorRange = advancedEjectors > 0 ? 2 : (ejectors > 0 ? 1 : 0);
        pullingRange = advancedPullers > 0 ? 2 : (pullers > 0 ? 1 : 0);
        fluidPullingRange = advancedFluidPullers > 0 ? 2 : (fluidPullers > 0 ? 1 : 0);
        itemEjectDir = ejDir;
        itemPullDir = pullDir;
        fluidPullDir = fPullDir;
        redstoneInverter = inverter;
    }

    private Direction automationDirection() {
        BlockState state = level.getBlockState(worldPosition);
        return state.hasProperty(ProcessingMachineBlock1201.FACING)
                ? state.getValue(ProcessingMachineBlock1201.FACING) : Direction.NORTH;
    }

    private void pullItems() {
        if (pullingRange == 0 || level == null) return;
        int inputMax = input.isEmpty() ? getMaxStackSize() : Math.min(getMaxStackSize(), input.getMaxStackSize());
        if (!input.isEmpty() && input.getCount() >= inputMax) return;
        Direction[] dirs = itemPullDir != null ? new Direction[]{itemPullDir} : Direction.values();
        for (Direction direction : dirs) {
            for (int distance = 1; distance <= pullingRange && (input.isEmpty() || input.getCount() < inputMax); distance++) {
                BlockPos adjPos = worldPosition.relative(direction, distance);
                if (!level.hasChunkAt(adjPos)) continue;
                Container source = com.ic2port.fabric.v26.inventory.BlockInventoryHelper1201.getBlockInventory(level, adjPos);
                if (source == null) continue;
                Direction side = direction.getOpposite();
                int[] slots = source instanceof WorldlyContainer ? ((WorldlyContainer) source).getSlotsForFace(side) : allSlots(source);
                for (int slot : slots) {
                    ItemStack candidate = source.getItem(slot);
                    if (candidate.isEmpty() || !canPlaceItem(INPUT_SLOT, candidate)
                            || (source instanceof WorldlyContainer && !((WorldlyContainer) source).canTakeItemThroughFace(slot, candidate, side))) continue;
                    if (!input.isEmpty() && !ItemStack.isSameItemSameComponents(input, candidate)) continue;
                    int maxAllowed = Math.min(getMaxStackSize(), candidate.getMaxStackSize());
                    int space = maxAllowed - (input.isEmpty() ? 0 : input.getCount());
                    int amount = Math.min(candidate.getCount(), space);
                    if (amount <= 0) continue;
                    ItemStack taken = source.removeItem(slot, amount); /* BUG-38 */
                    if (taken.isEmpty()) continue;
                    int actual = taken.getCount();
                    if (input.isEmpty()) input = taken.copyWithCount(actual); else input.grow(actual);
                    setChanged();
                    inputMax = maxAllowed;
                    if (input.getCount() >= inputMax) break;
                }
            }
        }
    }

    private void pushItems() {
        if (ejectorRange == 0 || level == null) return;
        Direction[] dirs = itemEjectDir != null ? new Direction[]{itemEjectDir} : Direction.values();
        for (Direction direction : dirs) {
            for (int distance = 1; distance <= ejectorRange; distance++) {
                BlockPos adjPos = worldPosition.relative(direction, distance);
                if (!level.hasChunkAt(adjPos)) continue;
                Container target = com.ic2port.fabric.v26.inventory.BlockInventoryHelper1201.getBlockInventory(level, adjPos);
                if (target == null) continue;
                Direction side = direction.getOpposite();
                for (int outputSlot : OUTPUT_SLOTS) {
                    ItemStack source = getItem(outputSlot);
                    if (source.isEmpty()) continue;
                    ItemStack moving = source.copy();
                    int moved = insertIntoInventory(target, side, moving);
                    if (moved > 0) {
                        source.shrink(moved);
                        if (source.isEmpty()) setItem(outputSlot, ItemStack.EMPTY);
                        setChanged();
                    }
                }
            }
        }
    }

    private static int[] allSlots(Container inventory) {
        int[] slots = new int[inventory.getContainerSize()];
        for (int i = 0; i < slots.length; i++) slots[i] = i;
        return slots;
    }

    private static int insertIntoInventory(Container target, Direction side, ItemStack moving) {
        int moved = 0;
        int[] slots = target instanceof WorldlyContainer ? ((WorldlyContainer) target).getSlotsForFace(side) : allSlots(target);
        for (int slot : slots) {
            if (moving.isEmpty()) break;
            if (target instanceof WorldlyContainer && !((WorldlyContainer) target).canPlaceItemThroughFace(slot, moving, side)) continue;
            if (!target.canPlaceItem(slot, moving)) continue;
            ItemStack existing = target.getItem(slot);
            if (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, moving)) continue;
            int limit = Math.min(target.getMaxStackSize(), moving.getMaxStackSize());
            int space = limit - (existing.isEmpty() ? 0 : existing.getCount());
            if (space <= 0) continue;
            int amount = Math.min(space, moving.getCount());
            if (existing.isEmpty()) target.setItem(slot, moving.copyWithCount(amount)); else existing.grow(amount);
            moving.shrink(amount);
            moved += amount;
        }
        if (moved > 0) target.setChanged();
        return moved;
    }

    private boolean insertOutputs(MultiMachineOutput result, String consumedInputId, int consumedInputCount) {
        // Validate all outputs first
        Item[] items = new Item[result.outputs().size()];
        for (int i = 0; i < result.outputs().size(); i++) {
            MachineOutput output = result.outputs().get(i);
            Identifier id = Identifier.tryParse(output.itemId());
            Item item = id == null ? null : BuiltInRegistries.ITEM.getValue(id);
            if (item == null || item == Items.AIR) {
                restoreInput(consumedInputId, consumedInputCount);
                return false;
            }
            items[i] = item;
        }

        // Check if we can fit all outputs
        boolean canFit = true;
        for (int i = 0; i < result.outputs().size(); i++) {
            MachineOutput output = result.outputs().get(i);
            ItemStack targetSlot = getOutputSlot(i);
            if (!targetSlot.isEmpty() && (!targetSlot.is(items[i])
                    || targetSlot.getCount() + output.count() > targetSlot.getMaxStackSize())) {
                canFit = false;
                break;
            }
        }

        if (!canFit) {
            restoreInput(consumedInputId, consumedInputCount);
            return false;
        }

        // Insert all outputs
        for (int i = 0; i < result.outputs().size(); i++) {
            MachineOutput output = result.outputs().get(i);
            int remaining = output.count();
            int maxStack = items[i].getDefaultMaxStackSize();
            ItemStack targetSlot = getOutputSlot(i);
            if (targetSlot.isEmpty()) {
                int add = Math.min(remaining, maxStack);
                setOutputSlot(i, new ItemStack(items[i], add));
                remaining -= add;
            } else {
                int space = maxStack - targetSlot.getCount();
                int add = Math.min(remaining, Math.max(0, space));
                targetSlot.grow(add);
                remaining -= add;
            }
            if (remaining > 0 && level != null) {
                while (remaining > 0) {
                    int drop = Math.min(remaining, maxStack);
                    Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                            new ItemStack(items[i], drop));
                    remaining -= drop;
                }
            }
        }
        return true;
    }

    private ItemStack getOutputSlot(int index) {
        if (index == 0) return primaryOutput;
        if (index == 1) return secondaryOutput1;
        if (index == 2) return secondaryOutput2;
        return ItemStack.EMPTY;
    }

    private void setOutputSlot(int index, ItemStack stack) {
        if (index == 0) primaryOutput = stack;
        else if (index == 1) secondaryOutput1 = stack;
        else if (index == 2) secondaryOutput2 = stack;
    }

    private void restoreInput(String inputId, int count) {
        if (count <= 0) return;
        Item inputItem = inputId == null ? null : BuiltInRegistries.ITEM.getValue(Identifier.tryParse(inputId));
        if (inputItem == null || inputItem == Items.AIR) return;
        if (input.isEmpty()) {
            input = new ItemStack(inputItem, count);
        } else if (ItemStack.isSameItemSameComponents(input, new ItemStack(inputItem)) && input.getCount() + count <= input.getMaxStackSize()) {
            input.grow(count);
        } else if (level != null) {
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                    new ItemStack(inputItem, count));
        }
    }

    private boolean canAcceptRecipeOutput(String inputId) {
        Identifier id = Identifier.tryParse(inputId);
        if (id == null) return false;
        MultiOutputRecipe recipe = recipes.find(inputId);
        if (recipe == null) return false;

        // Check all outputs can fit
        for (int i = 0; i < recipe.outputs().size(); i++) {
            MachineOutput output = recipe.outputs().get(i);
            Item item = BuiltInRegistries.ITEM.getValue(Identifier.tryParse(output.itemId()));
            if (item == null || item == Items.AIR) return false;

            ItemStack targetSlot = getOutputSlot(i);
            if (!targetSlot.isEmpty() && (!ItemStack.isSameItemSameComponents(targetSlot, new ItemStack(item))
                    || targetSlot.getCount() + output.count() > targetSlot.getMaxStackSize())) {
                return false;
            }
        }
        return true;
    }

    public MultiOutputMachineNode machine() { return machine; }
    public ContainerData properties() { return properties; }

    public void dropInventory() {
        if (level == null || level.isClientSide()) return;
        if (machine.active()) {
            MultiOutputRecipe recipe = recipes.find(machine.activeInput());
            if (recipe != null) {
                Identifier parsed = Identifier.tryParse(machine.activeInput());
                Item item = parsed == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(parsed);
                if (item != Items.AIR) {
                    Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                            new ItemStack(item, recipe.inputCount()));
                }
            }
            machine.restoreProgress(null, 0);
        }
        Containers.dropContents(level, worldPosition, this);
        clearContent();
    }

    @Override public EnergyNode energyNode() { return machine; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean canEmitTo(Direction side) { return false; }

    // Inventory implementation
    @Override public int[] getSlotsForFace(Direction side) {
        if (side == null) return NO_SLOTS;
        return SidedAccessPolicy1201.isBottom(side.ordinal()) ? OUTPUT_SLOTS : INPUT_OUTPUT_SLOTS;
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != null && SidedAccessPolicy1201.canInsert(side.ordinal(), slot) && canPlaceItem(INPUT_SLOT, stack);
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side != null && (slot == PRIMARY_OUTPUT || slot == SECONDARY_OUTPUT_1 || slot == SECONDARY_OUTPUT_2);
    }

    @Override public int getContainerSize() { return SIZE; }
    @Override public boolean isEmpty() {
        if (!input.isEmpty() || !primaryOutput.isEmpty()
                || !secondaryOutput1.isEmpty() || !secondaryOutput2.isEmpty() || !dischargeSlot.isEmpty()) return false;
        for (ItemStack upgrade : upgrades) if (!upgrade.isEmpty()) return false;
        return true;
    }

    @Override public ItemStack getItem(int slot) {
        if (slot == INPUT_SLOT) return input;
        if (slot == PRIMARY_OUTPUT) return primaryOutput;
        if (slot == SECONDARY_OUTPUT_1) return secondaryOutput1;
        if (slot == SECONDARY_OUTPUT_2) return secondaryOutput2;
        if (slot == DISCHARGE_SLOT) return dischargeSlot;
        int index = slot - UPGRADE_SLOT_START;
        return index >= 0 && index < UPGRADE_SLOTS ? upgrades[index] : ItemStack.EMPTY;
    }

    @Override public ItemStack removeItem(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0) return ItemStack.EMPTY;
        ItemStack current = getItem(slot);
        if (current.isEmpty()) return ItemStack.EMPTY;
        ItemStack removed = current.split(amount);
        if (current.isEmpty()) setItem(slot, ItemStack.EMPTY);
        else setChanged();
        return removed;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack removed = getItem(slot).copy();
        setItem(slot, ItemStack.EMPTY);
        return removed;
    }

    @Override public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        if (slot == INPUT_SLOT) input = stack;
        else if (slot == PRIMARY_OUTPUT) primaryOutput = stack;
        else if (slot == SECONDARY_OUTPUT_1) secondaryOutput1 = stack;
        else if (slot == SECONDARY_OUTPUT_2) secondaryOutput2 = stack;
        else if (slot == DISCHARGE_SLOT) dischargeSlot = stack;
        else upgrades[slot - UPGRADE_SLOT_START] = stack;
        if (!stack.isEmpty() && stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }

    @Override public boolean stillValid(Player player) {
        return level != null && player.level() == level && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5) <= 64.0;
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (slot == INPUT_SLOT) {
            return TagRecipeResolver1201.resolveMultiOutputInputId(stack, recipes) != null;
        }
        if (slot == DISCHARGE_SLOT) {
            return ChargeableItem1201.isDischargeable(stack)
                    && (ChargeableItem1201.capacityOf(stack) <= 0L
                    || ChargeableItem1201.tierOf(stack).level() <= machine.effectiveTier().level());
        }
        if (slot >= UPGRADE_SLOT_START && slot < UPGRADE_SLOT_START + UPGRADE_SLOTS) {
            return UpgradeCatalog.find(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()) != null;
        }
        return false;
    }

    @Override public void clearContent() {
        input = ItemStack.EMPTY;
        primaryOutput = ItemStack.EMPTY;
        secondaryOutput1 = ItemStack.EMPTY;
        secondaryOutput2 = ItemStack.EMPTY;
        dischargeSlot = ItemStack.EMPTY;
        for (int i = 0; i < UPGRADE_SLOTS; i++) upgrades[i] = ItemStack.EMPTY;
        setChanged();
    }

    @Override public int getMaxStackSize() { return 64; }

    @Override protected void saveAdditional(net.minecraft.world.level.storage.ValueOutput view) {
        super.saveAdditional(view);
        CompoundTag _ic2Nbt = new CompoundTag();
        writeIc2Nbt(_ic2Nbt, getLevel() != null ? getLevel().registryAccess() : com.ic2port.fabric.v26.util.ItemNbt1206.registries());
        com.ic2port.fabric.v26.util.View121.putAll(view, _ic2Nbt);
    }
    private void writeIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {nbt.putString("machine", machineId);
        nbt.putLong("energy", machine.storedEnergy());
        nbt.putInt("heat", heat);
        CompoundTag waterNbt = new CompoundTag();
        com.ic2port.fabric.v26.util.View121.writeTank(waterTank, waterNbt, registryLookup);
        nbt.put("waterTank", waterNbt);
        if (machine.active()) {
            nbt.putString("activeInput", machine.activeInput());
            nbt.putInt("progress", machine.progress());
        }
        if (!input.isEmpty()) nbt.put("input", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(input, registryLookup));
        if (!primaryOutput.isEmpty()) nbt.put("primary", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(primaryOutput, registryLookup));
        if (!secondaryOutput1.isEmpty()) nbt.put("secondary1", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(secondaryOutput1, registryLookup));
        if (!secondaryOutput2.isEmpty()) nbt.put("secondary2", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(secondaryOutput2, registryLookup));
        if (!dischargeSlot.isEmpty()) nbt.put("discharge", com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(dischargeSlot, registryLookup));
        ListTag upgradeList = new ListTag();
        for (ItemStack upgrade : upgrades) {
            upgradeList.add(upgrade.isEmpty() ? new CompoundTag() : com.ic2port.fabric.v26.util.ItemNbt1206.toNbtAllowEmpty(upgrade, registryLookup));
        }
        nbt.put("upgrades", upgradeList);
    }

    @Override protected void loadAdditional(net.minecraft.world.level.storage.ValueInput view) {
        super.loadAdditional(view);
        readIc2Nbt(com.ic2port.fabric.v26.util.View121.toNbt(view), view.lookup());
    }
    //? if <26.4 {
    private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderLookup.Provider registryLookup) {input = nbt.contains("input") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "input")) : ItemStack.EMPTY;
    //? } else {
    /*private void readIc2Nbt(CompoundTag nbt, net.minecraft.core.HolderGetter.Provider registryLookup) {input = nbt.contains("input") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "input")) : ItemStack.EMPTY;*///? }
        primaryOutput = nbt.contains("primary") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "primary")) : ItemStack.EMPTY;
        secondaryOutput1 = nbt.contains("secondary1") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "secondary1")) : ItemStack.EMPTY;
        secondaryOutput2 = nbt.contains("secondary2") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "secondary2")) : ItemStack.EMPTY;
        dischargeSlot = nbt.contains("discharge") ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "discharge")) : ItemStack.EMPTY;
        ListTag upgradeList = com.ic2port.fabric.v26.util.Nbt121.getList(nbt, "upgrades", 10);
        for (int i = 0; i < UPGRADE_SLOTS; i++) {
            upgrades[i] = i < upgradeList.size() && !com.ic2port.fabric.v26.util.Nbt121.listCompound(upgradeList, i).isEmpty()
                    ? com.ic2port.fabric.v26.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, com.ic2port.fabric.v26.util.Nbt121.listCompound(upgradeList, i)) : ItemStack.EMPTY;
        }
        applyUpgrades();
        String activeInput = nbt.contains("activeInput") ? com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "activeInput") : null;
        try {
            machine.restoreProgress(activeInput, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "progress"));
        } catch (IllegalArgumentException ignored) {
            machine.restoreProgress(null, 0);
        }
        machine.restoreEnergy(com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "energy"));
        heat = Math.max(0, Math.min(5000, com.ic2port.fabric.v26.util.Nbt121.getInt(nbt, "heat")));
        if (nbt.contains("waterTank")) {
            com.ic2port.fabric.v26.util.View121.readTank(waterTank, com.ic2port.fabric.v26.util.Nbt121.getCompound(nbt, "waterTank"), registryLookup);
            waterTank.amount = Math.max(0, Math.min(
                    FluidConstants.BUCKET * 8, waterTank.amount)); /* LOW-MO-NBT */
            if (waterTank.amount == 0L || waterTank.variant.isBlank()) {
                waterTank.amount = 0L;
                waterTank.variant = FluidVariant.blank();
            }
        }
    }

    @Override public void preRemoveSideEffects(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState oldState) {
        if (level != null && !level.isClientSide() && !oldState.is(level.getBlockState(pos).getBlock())) {
            dropInventory();
        }
        super.preRemoveSideEffects(pos, oldState);
    }
}
