package com.ic2port.fabric.v114.machine;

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
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v114.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v114.inventory.SidedAccessPolicy1201;
import com.ic2port.fabric.v114.recipe.TagRecipeResolver1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.container.PropertyDelegate;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.energy.HeatSourceProvider1201;
import com.ic2port.fabric.v114.item.ChargeableItem1201;
import com.ic2port.fabric.v114.item.UpgradeItem1201;
import com.ic2port.fabric.v114.screen.EnergyProperties1201;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import com.ic2port.fabric.v114.fluid.compat.FluidStorage;
import com.ic2port.fabric.v114.fluid.compat.FluidVariant;
import com.ic2port.fabric.v114.fluid.compat.SingleFluidStorage;
import com.ic2port.fabric.v114.fluid.compat.Storage;
import com.ic2port.fabric.v114.fluid.compat.StorageUtil;
import com.ic2port.fabric.v114.fluid.compat.FilteringStorage;
import com.ic2port.fabric.v114.fluid.compat.Transaction;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.ItemScatterer;

/**
 * Multi-output processing machine (Ore Washing Plant, Thermal Centrifuge).
 * Slots: 0 input, 1-3 outputs, 4-7 upgrades.
 */
public final class MultiOutputMachineBlockEntity1201 extends BlockEntity implements SidedInventory, EnergyNodeProvider1201, net.minecraft.util.Tickable{
    @Override public void tick() {
        if (world == null || world.isClient) return;
        tick(world, pos, getCachedState(), this);
    }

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

    private String machineId;
    private MachineSpec spec;
    private MultiOutputRecipeBook recipes;
    private MultiOutputMachineNode machine;
    private ItemStack input = ItemStack.EMPTY;
    private ItemStack primaryOutput = ItemStack.EMPTY;
    private ItemStack secondaryOutput1 = ItemStack.EMPTY;
    private ItemStack secondaryOutput2 = ItemStack.EMPTY;
    private ItemStack dischargeSlot = ItemStack.EMPTY;
    private final ItemStack[] upgrades = new ItemStack[UPGRADE_SLOTS];
    private final SingleFluidStorage waterTank =
            SingleFluidStorage.withFixedCapacity(
                    FluidConstants.BUCKET * 8, this::markDirty);
    private int heat;
    private int ejectorRange;
    private int pullingRange;
    private int fluidPullingRange;
    private Direction itemEjectDir;
    private Direction itemPullDir;
    private Direction fluidPullDir;
    private boolean redstoneInverter;
    private final PropertyDelegate properties = new PropertyDelegate() {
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
        @Override public int size() { return 11; }
    };

    private void initFromState(BlockState state) {
        if (state == null) return;
        String nextId = ModBlocks1201.machineId(state);
        if (nextId == null || nextId.equals(this.machineId)) return;
        MachineSpec nextSpec = MachineCatalog.find(nextId);
        if (nextSpec == null) throw new IllegalStateException("unknown machine block: " + nextId);
        this.machineId = nextId;
        this.spec = nextSpec;
        this.recipes = loadRecipes(nextId);
        this.machine = new MultiOutputMachineNode(nextSpec.tier(), nextSpec.energyCapacity(), this.recipes);
    }

    public MultiOutputMachineBlockEntity1201() { this(ModBlocks1201.blockById("ore_washer").getDefaultState()); }
    public MultiOutputMachineBlockEntity1201(BlockState state) {
        super(ModBlocks1201.MULTI_OUTPUT_PROCESSING_ENTITY);
        initFromState(state);
        for (int i = 0; i < UPGRADE_SLOTS; i++) upgrades[i] = ItemStack.EMPTY;
    }

    private static MultiOutputRecipeBook loadRecipes(String machineId) {
        MultiOutputRecipeBook book = MultiOutputRecipeBooks.book(machineId);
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
        return new FilteringStorage<FluidVariant>(waterTank) {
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

    public static void tick(World world, BlockPos pos, BlockState state, MultiOutputMachineBlockEntity1201 entity) {
        if (world.isClient) return;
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
        if (!"thermal_centrifuge".equals(entity.machineId) && entity.redstoneInverter && world.isReceivingRedstonePower(pos)) {
            entity.pushItems();
            entity.updateLitState(world, pos, state, false);
            if (dirty) entity.markDirty();
            return;
        }
        boolean heating = false;
        if ("thermal_centrifuge".equals(entity.machineId)) {
            int prevHeat = entity.heat;
            boolean rsSignal = entity.redstoneInverter != world.isReceivingRedstonePower(pos);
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
                    entity.input.decrement(required);
                    if (entity.input.isEmpty()) entity.input = ItemStack.EMPTY;
                    id = candidate;
                    dirty = true;
                }
            }
        }
        if (id == null || !entity.canAcceptRecipeOutput(id) || !entity.meetsMachineRequirements(id)) {
            entity.pushItems();
            entity.updateLitState(world, pos, state, heating);
            if (dirty) entity.markDirty();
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
        if (dirty) entity.markDirty();
    }

    private void updateLitState(World world, BlockPos pos, BlockState state, boolean lit) {
        if (state.contains(MultiOutputMachineBlock1201.LIT)
                && state.get(MultiOutputMachineBlock1201.LIT) != lit) {
            world.setBlockState(pos, state.with(MultiOutputMachineBlock1201.LIT, lit),
                    2);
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
        if (fluidPullingRange == 0 || world == null || !"ore_washer".equals(machineId)) return;
        Direction[] dirs = fluidPullDir != null ? new Direction[]{fluidPullDir} : Direction.values();
        for (Direction direction : dirs) {
            for (int distance = 1; distance <= fluidPullingRange; distance++) {
                BlockPos adjPos = pos.offset(direction, distance);
                if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adjPos)) continue;
                com.ic2port.fabric.v114.fluid.compat.Storage<com.ic2port.fabric.v114.fluid.compat.FluidVariant> source = FluidStorage.SIDED.find(
                        world, adjPos, direction.getOpposite());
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
            String id = Reg119.ITEM.getId(stack.getItem()).getPath();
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
        BlockState state = world.getBlockState(pos);
        return state.contains(ProcessingMachineBlock1201.FACING)
                ? state.get(ProcessingMachineBlock1201.FACING) : Direction.NORTH;
    }

    private void pullItems() {
        if (pullingRange == 0 || world == null) return;
        int inputMax = input.isEmpty() ? getInvMaxStackAmount() : Math.min(getInvMaxStackAmount(), input.getMaxCount());
        if (!input.isEmpty() && input.getCount() >= inputMax) return;
        Direction[] dirs = itemPullDir != null ? new Direction[]{itemPullDir} : Direction.values();
        for (Direction direction : dirs) {
            for (int distance = 1; distance <= pullingRange && (input.isEmpty() || input.getCount() < inputMax); distance++) {
                BlockPos adjPos = pos.offset(direction, distance);
                if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adjPos)) continue;
                Inventory source = com.ic2port.fabric.v114.inventory.BlockInventoryHelper1201.getBlockInventory(world, adjPos);
                if (source == null) continue;
                Direction side = direction.getOpposite();
                int[] slots = source instanceof SidedInventory ? ((SidedInventory) source).getInvAvailableSlots(side) : allSlots(source);
                for (int slot : slots) {
                    ItemStack candidate = source.getInvStack(slot);
                    if (candidate.isEmpty() || !isValidInvStack(INPUT_SLOT, candidate)
                            || (source instanceof SidedInventory && !((SidedInventory) source).canExtractInvStack(slot, candidate, side))) continue;
                    if (!input.isEmpty() && !com.ic2port.fabric.v114.util.Misc116.canCombine(input, candidate)) continue;
                    int maxAllowed = Math.min(getInvMaxStackAmount(), candidate.getMaxCount());
                    int space = maxAllowed - (input.isEmpty() ? 0 : input.getCount());
                    int amount = Math.min(candidate.getCount(), space);
                    if (amount <= 0) continue;
                    ItemStack taken = source.takeInvStack(slot, amount); /* BUG-38 */
                    if (taken.isEmpty()) continue;
                    int actual = taken.getCount();
                    if (input.isEmpty()) input = com.ic2port.fabric.v114.util.Misc119.copyWithCount(taken, actual); else input.increment(actual);
                    markDirty();
                    inputMax = maxAllowed;
                    if (input.getCount() >= inputMax) break;
                }
            }
        }
    }

    private void pushItems() {
        if (ejectorRange == 0 || world == null) return;
        Direction[] dirs = itemEjectDir != null ? new Direction[]{itemEjectDir} : Direction.values();
        for (Direction direction : dirs) {
            for (int distance = 1; distance <= ejectorRange; distance++) {
                BlockPos adjPos = pos.offset(direction, distance);
                if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adjPos)) continue;
                Inventory target = com.ic2port.fabric.v114.inventory.BlockInventoryHelper1201.getBlockInventory(world, adjPos);
                if (target == null) continue;
                Direction side = direction.getOpposite();
                for (int outputSlot : OUTPUT_SLOTS) {
                    ItemStack source = getInvStack(outputSlot);
                    if (source.isEmpty()) continue;
                    ItemStack moving = source.copy();
                    int moved = insertIntoInventory(target, side, moving);
                    if (moved > 0) {
                        source.decrement(moved);
                        if (source.isEmpty()) setInvStack(outputSlot, ItemStack.EMPTY);
                        markDirty();
                    }
                }
            }
        }
    }

    private static int[] allSlots(Inventory inventory) {
        int[] slots = new int[inventory.getInvSize()];
        for (int i = 0; i < slots.length; i++) slots[i] = i;
        return slots;
    }

    private static int insertIntoInventory(Inventory target, Direction side, ItemStack moving) {
        int moved = 0;
        int[] slots = target instanceof SidedInventory ? ((SidedInventory) target).getInvAvailableSlots(side) : allSlots(target);
        for (int slot : slots) {
            if (moving.isEmpty()) break;
            if (target instanceof SidedInventory && !((SidedInventory) target).canInsertInvStack(slot, moving, side)) continue;
            if (!target.isValidInvStack(slot, moving)) continue;
            ItemStack existing = target.getInvStack(slot);
            if (!existing.isEmpty() && !com.ic2port.fabric.v114.util.Misc116.canCombine(existing, moving)) continue;
            int limit = Math.min(target.getInvMaxStackAmount(), moving.getMaxCount());
            int space = limit - (existing.isEmpty() ? 0 : existing.getCount());
            if (space <= 0) continue;
            int amount = Math.min(space, moving.getCount());
            if (existing.isEmpty()) target.setInvStack(slot, com.ic2port.fabric.v114.util.Misc119.copyWithCount(moving, amount)); else existing.increment(amount);
            moving.decrement(amount);
            moved += amount;
        }
        if (moved > 0) target.markDirty();
        return moved;
    }

    private boolean insertOutputs(MultiMachineOutput result, String consumedInputId, int consumedInputCount) {
        // Validate all outputs first
        Item[] items = new Item[result.outputs().size()];
        for (int i = 0; i < result.outputs().size(); i++) {
            MachineOutput output = result.outputs().get(i);
            Identifier id = Identifier.tryParse(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(output.itemId()));
            Item item = id == null ? null : Reg119.ITEM.get(id);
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
            if (!targetSlot.isEmpty() && (!com.ic2port.fabric.v114.util.Misc116.isOf(targetSlot, items[i])
                    || targetSlot.getCount() + output.count() > targetSlot.getMaxCount())) {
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
            int maxStack = items[i].getMaxCount();
            ItemStack targetSlot = getOutputSlot(i);
            if (targetSlot.isEmpty()) {
                int add = Math.min(remaining, maxStack);
                setOutputSlot(i, new ItemStack(items[i], add));
                remaining -= add;
            } else {
                int space = maxStack - targetSlot.getCount();
                int add = Math.min(remaining, Math.max(0, space));
                targetSlot.increment(add);
                remaining -= add;
            }
            if (remaining > 0 && world != null) {
                while (remaining > 0) {
                    int drop = Math.min(remaining, maxStack);
                    ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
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
        Item inputItem = inputId == null ? null : Reg119.ITEM.get(Identifier.tryParse(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(inputId)));
        if (inputItem == null || inputItem == Items.AIR) return;
        if (input.isEmpty()) {
            input = new ItemStack(inputItem, count);
        } else if (com.ic2port.fabric.v114.util.Misc116.canCombine(input, new ItemStack(inputItem)) && input.getCount() + count <= input.getMaxCount()) {
            input.increment(count);
        } else if (world != null) {
            ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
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
            Item item = Reg119.ITEM.get(Identifier.tryParse(com.ic2port.fabric.v114.util.Misc116.remap116ItemId(output.itemId())));
            if (item == null || item == Items.AIR) return false;

            ItemStack targetSlot = getOutputSlot(i);
            if (!targetSlot.isEmpty() && (!com.ic2port.fabric.v114.util.Misc116.canCombine(targetSlot, new ItemStack(item))
                    || targetSlot.getCount() + output.count() > targetSlot.getMaxCount())) {
                return false;
            }
        }
        return true;
    }

    public MultiOutputMachineNode machine() { return machine; }
    public PropertyDelegate properties() { return properties; }

    public void dropInventory() {
        if (world == null || world.isClient) return;
        if (machine.active()) {
            MultiOutputRecipe recipe = recipes.find(machine.activeInput());
            if (recipe != null) {
                Identifier parsed = Identifier.tryParse(machine.activeInput());
                Item item = parsed == null ? Items.AIR : Reg119.ITEM.get(parsed);
                if (item != Items.AIR) {
                    ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(),
                            new ItemStack(item, recipe.inputCount()));
                }
            }
            machine.restoreProgress(null, 0);
        }
        ItemScatterer.spawn(world, pos, this);
        clear();
    }

    @Override public EnergyNode energyNode() { return machine; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean canEmitTo(Direction side) { return false; }

    // Inventory implementation
    @Override public int[] getInvAvailableSlots(Direction side) {
        if (side == null) return NO_SLOTS;
        return SidedAccessPolicy1201.isBottom(side.ordinal()) ? OUTPUT_SLOTS : INPUT_OUTPUT_SLOTS;
    }

    @Override public boolean canInsertInvStack(int slot, ItemStack stack, Direction side) {
        return side != null && SidedAccessPolicy1201.canInsert(side.ordinal(), slot) && isValidInvStack(INPUT_SLOT, stack);
    }

    @Override public boolean canExtractInvStack(int slot, ItemStack stack, Direction side) {
        return side != null && (slot == PRIMARY_OUTPUT || slot == SECONDARY_OUTPUT_1 || slot == SECONDARY_OUTPUT_2);
    }

    @Override public int getInvSize() { return SIZE; }
    @Override public boolean isInvEmpty() {
        if (!input.isEmpty() || !primaryOutput.isEmpty()
                || !secondaryOutput1.isEmpty() || !secondaryOutput2.isEmpty() || !dischargeSlot.isEmpty()) return false;
        for (ItemStack upgrade : upgrades) if (!upgrade.isEmpty()) return false;
        return true;
    }

    @Override public ItemStack getInvStack(int slot) {
        if (slot == INPUT_SLOT) return input;
        if (slot == PRIMARY_OUTPUT) return primaryOutput;
        if (slot == SECONDARY_OUTPUT_1) return secondaryOutput1;
        if (slot == SECONDARY_OUTPUT_2) return secondaryOutput2;
        if (slot == DISCHARGE_SLOT) return dischargeSlot;
        int index = slot - UPGRADE_SLOT_START;
        return index >= 0 && index < UPGRADE_SLOTS ? upgrades[index] : ItemStack.EMPTY;
    }

    @Override public ItemStack takeInvStack(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0) return ItemStack.EMPTY;
        ItemStack current = getInvStack(slot);
        if (current.isEmpty()) return ItemStack.EMPTY;
        ItemStack removed = current.split(amount);
        if (current.isEmpty()) setInvStack(slot, ItemStack.EMPTY);
        else markDirty();
        return removed;
    }

    @Override public ItemStack removeInvStack(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack removed = getInvStack(slot).copy();
        setInvStack(slot, ItemStack.EMPTY);
        return removed;
    }

    @Override public void setInvStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        if (slot == INPUT_SLOT) input = stack;
        else if (slot == PRIMARY_OUTPUT) primaryOutput = stack;
        else if (slot == SECONDARY_OUTPUT_1) secondaryOutput1 = stack;
        else if (slot == SECONDARY_OUTPUT_2) secondaryOutput2 = stack;
        else if (slot == DISCHARGE_SLOT) dischargeSlot = stack;
        else upgrades[slot - UPGRADE_SLOT_START] = stack;
        if (!stack.isEmpty() && stack.getCount() > getInvMaxStackAmount()) stack.setCount(getInvMaxStackAmount());
        markDirty();
    }

    @Override public boolean canPlayerUseInv(PlayerEntity player) {
        return world != null && player.world == world && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    @Override public boolean isValidInvStack(int slot, ItemStack stack) {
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
            return UpgradeCatalog.find(Reg119.ITEM.getId(stack.getItem()).getPath()) != null;
        }
        return false;
    }

    @Override public void clear() {
        input = ItemStack.EMPTY;
        primaryOutput = ItemStack.EMPTY;
        secondaryOutput1 = ItemStack.EMPTY;
        secondaryOutput2 = ItemStack.EMPTY;
        dischargeSlot = ItemStack.EMPTY;
        for (int i = 0; i < UPGRADE_SLOTS; i++) upgrades[i] = ItemStack.EMPTY;
        markDirty();
    }

    @Override public int getInvMaxStackAmount() { return 64; }

    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt);
        nbt.putString("machine", machineId);
        nbt.putLong("energy", machine.storedEnergy());
        nbt.putInt("heat", heat);
        CompoundTag waterNbt = new CompoundTag();
        waterTank.toTag(waterNbt);
        nbt.put("waterTank", waterNbt);
        if (machine.active()) {
            nbt.putString("activeInput", machine.activeInput());
            nbt.putInt("progress", machine.progress());
        }
        if (!input.isEmpty()) nbt.put("input", input.toTag(new CompoundTag()));
        if (!primaryOutput.isEmpty()) nbt.put("primary", primaryOutput.toTag(new CompoundTag()));
        if (!secondaryOutput1.isEmpty()) nbt.put("secondary1", secondaryOutput1.toTag(new CompoundTag()));
        if (!secondaryOutput2.isEmpty()) nbt.put("secondary2", secondaryOutput2.toTag(new CompoundTag()));
        if (!dischargeSlot.isEmpty()) nbt.put("discharge", dischargeSlot.toTag(new CompoundTag()));
        ListTag upgradeList = new ListTag();
        for (ItemStack upgrade : upgrades) {
            upgradeList.add(upgrade.isEmpty() ? new CompoundTag() : upgrade.toTag(new CompoundTag()));
        }
        nbt.put("upgrades", upgradeList);
    

        return nbt;

    }

    @Override public void fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        if (hasWorld()) initFromState(getCachedState());
        else if (nbt.contains("machine")) {
            net.minecraft.block.Block b = ModBlocks1201.blockById(nbt.getString("machine"));
            if (b != null) initFromState(b.getDefaultState());
        }
        input = nbt.contains("input") ? ItemStack.fromTag(nbt.getCompound("input")) : ItemStack.EMPTY;
        primaryOutput = nbt.contains("primary") ? ItemStack.fromTag(nbt.getCompound("primary")) : ItemStack.EMPTY;
        secondaryOutput1 = nbt.contains("secondary1") ? ItemStack.fromTag(nbt.getCompound("secondary1")) : ItemStack.EMPTY;
        secondaryOutput2 = nbt.contains("secondary2") ? ItemStack.fromTag(nbt.getCompound("secondary2")) : ItemStack.EMPTY;
        dischargeSlot = nbt.contains("discharge") ? ItemStack.fromTag(nbt.getCompound("discharge")) : ItemStack.EMPTY;
        ListTag upgradeList = nbt.getList("upgrades", 10);
        for (int i = 0; i < UPGRADE_SLOTS; i++) {
            upgrades[i] = i < upgradeList.size() && !upgradeList.getCompound(i).isEmpty()
                    ? ItemStack.fromTag(upgradeList.getCompound(i)) : ItemStack.EMPTY;
        }
        applyUpgrades();
        String activeInput = nbt.contains("activeInput") ? nbt.getString("activeInput") : null;
        try {
            machine.restoreProgress(activeInput, nbt.getInt("progress"));
        } catch (IllegalArgumentException ignored) {
            machine.restoreProgress(null, 0);
        }
        machine.restoreEnergy(nbt.getLong("energy"));
        heat = Math.max(0, Math.min(5000, nbt.getInt("heat")));
        if (nbt.contains("waterTank")) {
            waterTank.readNbt(nbt.getCompound("waterTank"));
            waterTank.amount = Math.max(0, Math.min(
                    FluidConstants.BUCKET * 8, waterTank.amount)); /* LOW-MO-NBT */
            if (waterTank.amount == 0L || waterTank.variant.isBlank()) {
                waterTank.amount = 0L;
                waterTank.variant = FluidVariant.blank();
            }
        }
    }
}
