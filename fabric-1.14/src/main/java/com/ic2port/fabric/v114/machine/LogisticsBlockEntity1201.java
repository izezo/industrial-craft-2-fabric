package com.ic2port.fabric.v114.machine;

import com.ic2port.core.energy.EnergyBuffer;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.machine.MachineSpec;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.config.Ic2Config1201;
import com.ic2port.fabric.v114.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v114.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v114.network.Ic2Packets1201;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import com.ic2port.fabric.v114.fluid.compat.FluidStorage;
import com.ic2port.fabric.v114.fluid.compat.FluidVariant;
import com.ic2port.fabric.v114.fluid.compat.SingleFluidStorage;
import com.ic2port.fabric.v114.fluid.compat.Storage;
import com.ic2port.fabric.v114.fluid.compat.Transaction;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.RecipeType;
import net.minecraft.container.Container;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.Optional;
import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.fluid.compat.StorageUtil;
import com.ic2port.fabric.v114.fluid.compat.FilteringStorage;
import net.minecraft.item.Item;
import net.minecraft.util.DefaultedList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Modular implementation for IC2 automation, fluid distribution, batch crafting,
 * workbench, Energy-O-Mat, and Chunk Loader blocks.
 */
public final class LogisticsBlockEntity1201 extends BlockEntity implements SidedInventory, EnergyNodeProvider1201, Ic2Packets1201.MachineActionHandler, net.minecraft.util.Tickable{
    @Override public void tick() {
        if (world == null || world.isClient) return;
        tick(world, pos, getCachedState(), this);
    }

    public static final int SIZE = 29;
    public static final int ACTION_TOGGLE_MODE = 1;
    public static final int ACTION_SET_RATE = 2;
    public static final int ACTION_CYCLE_SORT_FACE = 3;
    public static final int ACTION_CYCLE_DEF_FACE = 4;
    public static final int ACTION_SET_EU_TRADE = 5;
    public static final int ACTION_WB_CRAFT = 6;
    public static final int ACTION_WB_CRAFT_ALL = 7;
    public static final int ACTION_WB_CLEAR = 8;
    public static final int ACTION_CYCLE_PRIORITY = 9;
    private static final Map<ServerWorld, Map<Long, Integer>> FORCED_CHUNK_REFS =
            Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<ServerWorld, Map<UUID, Map<Long, Integer>>> PLAYER_FORCED_CHUNK_REFS =
            Collections.synchronizedMap(new WeakHashMap<>());

    private String machineId;
    private MachineSpec spec;
    private BufferedEnergyNode energyNode;
    private final SingleFluidStorage tank = SingleFluidStorage.withFixedCapacity(
            FluidConstants.BUCKET * 8, this::markDirty);
    private final ItemStack[] slots = new ItemStack[SIZE];
    private final ItemStack[] directionFilters = new ItemStack[6];
    private final ItemStack[][] sortFilters = new ItemStack[6][7];
    private int selectedSortDir = Direction.NORTH.ordinal();
    private int defaultDirection = Direction.DOWN.ordinal();
    private int[] priorityOrder = {0, 1, 2, 3, 4, 5};
    private int roundRobinIndex;
    private int lastFluidInputSide = -1;
    private int lastFluidInputTicks;
    private boolean concentrateMode;
    private boolean fluidRegulatorPerSecond;
    private int regulatorRateMb = 1000;
    private long euPerTrade = 10_000L;
    private int cooldown;
    private boolean lastTickActive;
    private long creditedEu;
    private int chunkRadius;
    private boolean chunksForced;
    private int forcedChunkX;
    private int forcedChunkZ;
    private int forcedRadius;
    private boolean pendingForcedCleanup;
    private transient int reloadTicks;
    private UUID owner;
    private UUID forcedOwner;

    public static void clearAllStaticState() {
        FORCED_CHUNK_REFS.clear();
        PLAYER_FORCED_CHUNK_REFS.clear();
    }

    public static void clearWorld(ServerWorld world) {
        if (world != null) {
            FORCED_CHUNK_REFS.remove(world);
            PLAYER_FORCED_CHUNK_REFS.remove(world);
        }
    }

    private void initFromState(BlockState state) {
        if (state == null) return;
        String nextId = ModBlocks1201.logisticsId(state);
        if (nextId == null || nextId.equals(this.machineId)) return;
        this.machineId = nextId;
        this.spec = MachineCatalog.find(nextId);
        VoltageTier tier = spec != null ? spec.tier() : VoltageTier.LV;
        long cap = spec != null ? spec.energyCapacity() : 800;
        this.energyNode = new BufferedEnergyNode(tier, cap);
    }

    public LogisticsBlockEntity1201() { this(ModBlocks1201.blockById("item_buffer").getDefaultState()); }
    public LogisticsBlockEntity1201(BlockState state) {
        super(ModBlocks1201.LOGISTICS_ENTITY);
        initFromState(state);
        for (int i = 0; i < SIZE; i++) slots[i] = ItemStack.EMPTY;
        for (int i = 0; i < 6; i++) {
            directionFilters[i] = ItemStack.EMPTY;
            for (int f = 0; f < 7; f++) sortFilters[i][f] = ItemStack.EMPTY;
        }
    }

    public String machineId() { return machineId; }
    public SingleFluidStorage tank() { return tank; }
    public boolean concentrateMode() { return concentrateMode; }
    public void setConcentrateMode(boolean concentrate) { this.concentrateMode = concentrate; markDirty(); }
    public boolean fluidRegulatorPerSecond() { return fluidRegulatorPerSecond; }
    public int selectedSortDir() { return selectedSortDir; }
    public int defaultDirection() { return defaultDirection; }
    public long euPerTrade() { return euPerTrade; }
    public void setEuPerTrade(long eu) { this.euPerTrade = Math.max(1_000L, Math.min(100_000L, eu)); markDirty(); }
    public int regulatorRateMb() { return regulatorRateMb; }
    public void setRegulatorRateMb(int mb) { this.regulatorRateMb = Math.max(1, Math.min(8000, mb)); markDirty(); }
    public long creditedEu() { return creditedEu; }
    public void setDefaultDirection(Direction dir) { this.defaultDirection = dir.ordinal(); markDirty(); }
    public void setDirectionFilter(Direction dir, ItemStack filter) {
        ItemStack copy = filter.isEmpty() ? ItemStack.EMPTY : com.ic2port.fabric.v114.util.Misc119.copyWithCount(filter, 1);
        directionFilters[dir.ordinal()] = copy;
        sortFilters[dir.ordinal()][0] = copy.copy();
        markDirty();
    }
    public ItemStack getSortFilter(int dirIdx, int filterIdx) {
        if (dirIdx < 0 || dirIdx >= 6 || filterIdx < 0 || filterIdx >= 7) return ItemStack.EMPTY;
        return sortFilters[dirIdx][filterIdx];
    }
    public void setSortFilter(int dirIdx, int filterIdx, ItemStack stack) {
        if (dirIdx < 0 || dirIdx >= 6 || filterIdx < 0 || filterIdx >= 7) return;
        sortFilters[dirIdx][filterIdx] = stack.isEmpty() ? ItemStack.EMPTY : com.ic2port.fabric.v114.util.Misc119.copyWithCount(stack, 1);
        if (filterIdx == 0) directionFilters[dirIdx] = sortFilters[dirIdx][0].copy();
        markDirty();
    }
    public void setPriorityOrder(int[] order) {
        if (order != null && order.length == 6) {
            this.priorityOrder = order.clone();
            markDirty();
        }
    }
    public void setTemplate(int index, ItemStack stack) {
        if (index >= 0 && index < 9) {
            slots[index] = stack.isEmpty() ? ItemStack.EMPTY : com.ic2port.fabric.v114.util.Misc119.copyWithCount(stack, 1);
            markDirty();
        }
    }
    public boolean isChunksForced() { return chunksForced; }
    public int chunkRadius() { return chunkRadius; }
    public boolean ownedBy(PlayerEntity player) { return owner != null && player != null && owner.equals(player.getUuid()); }
    public void claim(PlayerEntity player) { if (owner == null && player != null) { owner = player.getUuid(); markDirty(); } }

    public Storage<FluidVariant> fluidStorage() {
        return fluidStorage(null);
    }

    public Storage<FluidVariant> fluidStorage(Direction side) {
        if ("fluid_regulator".equals(machineId)) {
            if (side == null) return tank;
            Direction outFace = hasWorld() ? facing(getCachedState()) : Direction.NORTH;
            return side == outFace
                    ? FilteringStorage.extractOnlyOf(tank)
                    : FilteringStorage.insertOnlyOf(tank);
        }
        if ("fluid_distributor".equals(machineId)) {
            if (side == null) return tank;
            Direction face = hasWorld() ? facing(getCachedState()) : Direction.NORTH;
            boolean isOut = concentrateMode ? (side == face) : (side != face);
            return isOut
                    ? FilteringStorage.extractOnlyOf(tank)
                    : FilteringStorage.insertOnlyOf(tank);
        }
        if ("weighted_fluid_distributor".equals(machineId)) {
            final Storage<FluidVariant> insertOnly = FilteringStorage.insertOnlyOf(tank);
            if (side == null) return insertOnly;
            return new Storage<FluidVariant>() {
                @Override public boolean supportsInsertion() { return insertOnly.supportsInsertion(); }
                @Override public boolean supportsExtraction() { return false; }
                @Override public long getVersion() { return insertOnly.getVersion(); }
                @Override public java.util.Iterator<com.ic2port.fabric.v114.fluid.compat.StorageView<FluidVariant>> iterator() { return insertOnly.iterator(); }
                @Override public long insert(FluidVariant resource, long maxAmount, com.ic2port.fabric.v114.fluid.compat.TransactionContext tx) {
                    long moved = insertOnly.insert(resource, maxAmount, tx);
                    if (moved > 0L && tx != null) {
                        tx.addOuterCloseCallback(res -> {
                            if (res.wasCommitted()) {
                                lastFluidInputSide = side.ordinal();
                                lastFluidInputTicks = 20;
                            }
                        });
                    }
                    return moved;
                }
                @Override public long extract(FluidVariant resource, long maxAmount, com.ic2port.fabric.v114.fluid.compat.TransactionContext tx) { return 0L; }
            };
        }
        return null;
    }

    public boolean usesEu() {
        switch (machineId) {
    case "sorting_machine":
    case "batch_crafter":
    case "chunk_loader":
    case "energy_o_mat":
    case "fluid_regulator":
return true;
    default:
return false;
}
    }

    @Override public void handleMachineAction(ServerPlayerEntity player, int actionId, int arg) {
        if (actionId == ACTION_TOGGLE_MODE) {
            if ("fluid_distributor".equals(machineId) || "weighted_item_distributor".equals(machineId)
                    || "weighted_fluid_distributor".equals(machineId)) {
                setConcentrateMode(arg >= 0 ? arg > 0 : !concentrateMode);
            } else if ("fluid_regulator".equals(machineId)) {
                fluidRegulatorPerSecond = arg >= 0 ? arg > 0 : !fluidRegulatorPerSecond;
                markDirty();
            } else if ("chunk_loader".equals(machineId)) {
                if (owner != null && !ownedBy(player) && !(player.isCreative() && player.allowsPermissionLevel(2))) return;
                releaseForcedChunks();
                chunkRadius = Math.max(0, Math.min(2, arg >= 0 ? arg : (chunkRadius + 1) % 3));
                markDirty();
            }
        } else if (actionId == ACTION_SET_RATE
                && ("fluid_regulator".equals(machineId) || "fluid_distributor".equals(machineId)
                || "weighted_fluid_distributor".equals(machineId))) {
            setRegulatorRateMb(arg);
        } else if (actionId == ACTION_CYCLE_SORT_FACE && "sorting_machine".equals(machineId)) {
            selectedSortDir = (arg >= 0 && arg < 6) ? arg : (selectedSortDir + 1) % 6;
            markDirty();
        } else if (actionId == ACTION_CYCLE_DEF_FACE && "sorting_machine".equals(machineId)) {
            defaultDirection = (arg >= 0 && arg < 6) ? arg : (defaultDirection + 1) % 6;
            markDirty();
        } else if (actionId == ACTION_CYCLE_PRIORITY
                && ("weighted_item_distributor".equals(machineId) || "weighted_fluid_distributor".equals(machineId))) {
            int first = priorityOrder[0];
            System.arraycopy(priorityOrder, 1, priorityOrder, 0, 5);
            priorityOrder[5] = first;
            markDirty();
        } else if (actionId == ACTION_SET_EU_TRADE && "energy_o_mat".equals(machineId)
                && (ownedBy(player) || (player.isCreative() && player.allowsPermissionLevel(2)))) {
            setEuPerTrade(arg * 1000L);
        } else if ("industrial_workbench".equals(machineId)) {
            if (actionId == ACTION_WB_CRAFT) craftWorkbenchToPlayer(player, false);
            else if (actionId == ACTION_WB_CRAFT_ALL) craftWorkbenchToPlayer(player, true);
            else if (actionId == ACTION_WB_CLEAR) clearWorkbenchGrid(player);
        }
    }

    public boolean consumeWorkbenchGridOnce() {
        if (world == null || !"industrial_workbench".equals(machineId)) return false;
        CraftingInventory grid = new CraftingInventory(new Container(null, 0) {
            @Override public ItemStack transferSlot(PlayerEntity p, int slot) { return ItemStack.EMPTY; }
            @Override public boolean canUse(PlayerEntity p) { return true; }
        }, 3, 3);
        for (int i = 0; i < 9; i++) grid.setInvStack(i, slots[i]);
        Optional<CraftingRecipe> match = world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, grid, world);
        if (!(match).isPresent()) return false;
        DefaultedList<ItemStack> remainders = world.getRecipeManager().getRemainingStacks(RecipeType.CRAFTING, grid, world);
        com.ic2port.fabric.v114.util.Misc116.applyCraftingToolRemainders(grid, remainders);
        for (int i = 0; i < 9; i++) {
            ItemStack st = slots[i];
            if (st.isEmpty()) continue;
            ItemStack origTemplate = com.ic2port.fabric.v114.util.Misc119.copyWithCount(st, 1);
            st.decrement(1);
            if (st.isEmpty()) slots[i] = ItemStack.EMPTY;
            ItemStack rem = i < remainders.size() ? remainders.get(i) : ItemStack.EMPTY;
            if (!rem.isEmpty()) {
                if (slots[i].isEmpty()) {
                    slots[i] = rem.copy();
                } else {
                    ItemStack leftover = insertIntoBuffer(rem.copy());
                    if (!leftover.isEmpty()) {
                        ItemScatterer.spawn(world, pos.getX(), pos.getY() + 1, pos.getZ(), leftover);
                    }
                }
            }
            if (slots[i].isEmpty()) {
                // Refill matching item (NBT-safe, allowing damageable crafting tools) from buffer (9..26) or tool slots (27..28)
                for (int b = 9; b < 29; b++) {
                    if (slots[b].isEmpty()) continue;
                    boolean slotMatch = (b >= 27)
                            ? com.ic2port.fabric.v114.util.Misc116.isOf(slots[b], origTemplate.getItem())
                            : (com.ic2port.fabric.v114.util.Misc116.canCombine(slots[b], origTemplate)
                                    || (origTemplate.getItem() instanceof com.ic2port.fabric.v114.item.CraftingToolItem1201
                                            && com.ic2port.fabric.v114.util.Misc116.isOf(slots[b], origTemplate.getItem())));
                    if (slotMatch) {
                        slots[i] = slots[b].split(1);
                        if (slots[b].isEmpty()) slots[b] = ItemStack.EMPTY;
                        break;
                    }
                }
            }
        }
        markDirty();
        return true;
    }

    private ItemStack insertIntoBuffer(ItemStack stack) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        for (int b = 9; b < 27 && !stack.isEmpty(); b++) {
            if (!slots[b].isEmpty() && com.ic2port.fabric.v114.util.Misc116.canCombine(slots[b], stack)) {
                int space = slots[b].getMaxCount() - slots[b].getCount();
                if (space > 0) {
                    int add = Math.min(space, stack.getCount());
                    slots[b].increment(add);
                    stack.decrement(add);
                }
            }
        }
        for (int b = 9; b < 27 && !stack.isEmpty(); b++) {
            if (slots[b].isEmpty()) {
                slots[b] = stack.copy();
                return ItemStack.EMPTY;
            }
        }
        return stack;
    }

    public void craftWorkbenchToPlayer(ServerPlayerEntity player, boolean craftAll) {
        if (world == null || !"industrial_workbench".equals(machineId)) return;
        int runs = craftAll ? 64 : 1;
        for (int step = 0; step < runs; step++) {
            CraftingInventory grid = new CraftingInventory(new Container(null, 0) {
                @Override public ItemStack transferSlot(PlayerEntity p, int slot) { return ItemStack.EMPTY; }
                @Override public boolean canUse(PlayerEntity p) { return true; }
            }, 3, 3);
            for (int i = 0; i < 9; i++) grid.setInvStack(i, slots[i]);
            Optional<CraftingRecipe> match = world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, grid, world);
            if (!(match).isPresent()) break;
            ItemStack out = match.get().craft(grid/* rm-wrm */);
            if (out.isEmpty()) break;
            DefaultedList<ItemStack> remainders = world.getRecipeManager().getRemainingStacks(RecipeType.CRAFTING, grid, world);
            com.ic2port.fabric.v114.util.Misc116.applyCraftingToolRemainders(grid, remainders);
            // Snapshot & consume 1 set (place remainder first, then NBT-safe refill from buffer)
            for (int i = 0; i < 9; i++) {
                ItemStack st = slots[i];
                if (st.isEmpty()) continue;
                ItemStack origTemplate = com.ic2port.fabric.v114.util.Misc119.copyWithCount(st, 1);
                st.decrement(1);
                if (st.isEmpty()) slots[i] = ItemStack.EMPTY;
                ItemStack rem = i < remainders.size() ? remainders.get(i) : ItemStack.EMPTY;
                if (!rem.isEmpty()) {
                    if (slots[i].isEmpty()) {
                        slots[i] = rem.copy();
                    } else {
                        ItemStack remCopy = rem.copy();
                        player.inventory.insertStack(remCopy);
                        if (!remCopy.isEmpty()) {
                            ItemScatterer.spawn(world, pos.getX(), pos.getY() + 1, pos.getZ(), remCopy);
                        }
                    }
                }
                if (slots[i].isEmpty()) {
                    for (int b = 9; b < 29; b++) {
                        if (slots[b].isEmpty()) continue;
                        boolean slotMatch = (b >= 27)
                                ? com.ic2port.fabric.v114.util.Misc116.isOf(slots[b], origTemplate.getItem())
                                : (com.ic2port.fabric.v114.util.Misc116.canCombine(slots[b], origTemplate)
                                        || (origTemplate.getItem() instanceof com.ic2port.fabric.v114.item.CraftingToolItem1201
                                                && com.ic2port.fabric.v114.util.Misc116.isOf(slots[b], origTemplate.getItem())));
                        if (slotMatch) {
                            slots[i] = slots[b].split(1);
                            if (slots[b].isEmpty()) slots[b] = ItemStack.EMPTY;
                            break;
                        }
                    }
                }
            }
            ItemStack toGive = out.copy();
            player.inventory.insertStack(toGive);
            if (!toGive.isEmpty()) {
                ItemScatterer.spawn(world, pos.getX(), pos.getY() + 1, pos.getZ(), toGive);
                if (craftAll) break;
            }
        }
        markDirty();
    }

    private void clearWorkbenchGrid(ServerPlayerEntity player) {
        if (world == null) return;
        for (int i = 0; i < 9; i++) {
            if (slots[i].isEmpty()) continue;
            ItemStack rem = slots[i];
            for (int b = 9; b < 27 && !rem.isEmpty(); b++) {
                if (slots[b].isEmpty()) {
                    slots[b] = rem.copy();
                    rem = ItemStack.EMPTY;
                } else if (com.ic2port.fabric.v114.util.Misc116.canCombine(slots[b], rem)) {
                    int add = Math.min(rem.getCount(), slots[b].getMaxCount() - slots[b].getCount());
                    if (add > 0) {
                        slots[b].increment(add);
                        rem.decrement(add);
                    }
                }
            }
            if (!rem.isEmpty()) {
                com.ic2port.fabric.v114.util.Misc116.offerOrDrop(player.inventory, rem);
            }
            slots[i] = ItemStack.EMPTY;
        }
        markDirty();
    }

    public boolean tryPurchase(PlayerEntity player, ItemStack payment) {
        ItemStack price = slots[0];
        if (price.isEmpty() || !com.ic2port.fabric.v114.util.Misc116.canCombine(price, payment) || payment.getCount() < price.getCount()) {
            return false;
        }
        ItemStack revenue = slots[1];
        if (!revenue.isEmpty() && (!com.ic2port.fabric.v114.util.Misc116.canCombine(revenue, payment)
                || revenue.getCount() + price.getCount() > revenue.getMaxCount())) {
            return false;
        }
        ItemStack paidCopy = com.ic2port.fabric.v114.util.Misc119.copyWithCount(payment, price.getCount());
        if (!player.abilities.creativeMode) { /* LOW-EOM */
            payment.decrement(price.getCount());
            if (revenue.isEmpty()) slots[1] = paidCopy;
            else revenue.increment(price.getCount());
        }
        creditedEu += euPerTrade;
        markDirty();
        return true;
    }

    public static void tick(World world, BlockPos pos, BlockState state, LogisticsBlockEntity1201 entity) {
        if (world.isClient) return;
        WorldEnergyNetworks1201.get(world).networkFor(pos);
        long prevEnergy = entity.energyNode.stored();
        long prevFluid = entity.tank.getAmount();
        long prevCredit = entity.creditedEu;
        if (entity.lastFluidInputTicks > 0 && --entity.lastFluidInputTicks == 0) entity.lastFluidInputSide = -1;
        int prevCooldown = entity.cooldown;
        boolean active = ((java.util.function.Supplier<Boolean>) (() -> { switch (entity.machineId) {
            case "item_buffer":
                return entity.tickItemBuffer(world);
            case "sorting_machine":
                return entity.tickSortingMachine(world);
            case "weighted_item_distributor":
                return entity.tickWeightedItemDistributor(world);
            case "fluid_distributor":
                return entity.tickFluidDistributor(world, state);
            case "fluid_regulator":
                return entity.tickFluidRegulator(world, state);
            case "weighted_fluid_distributor":
                return entity.tickWeightedFluidDistributor(world);
            case "batch_crafter":
                return entity.tickBatchCrafter(world);
            case "energy_o_mat":
                return entity.creditedEu > 0 && entity.energyNode.stored() > 0;
            case "chunk_loader":
                return entity.tickChunkLoader(world);
            default:
                return false;
        } })).get();
        boolean litChanged = state.contains(LogisticsBlock1201.LIT) && state.get(LogisticsBlock1201.LIT) != active;
        if (litChanged) {
            world.setBlockState(pos, state.with(LogisticsBlock1201.LIT, active), 2);
        }
        if (active || litChanged || entity.energyNode.stored() != prevEnergy
                || entity.tank.getAmount() != prevFluid || entity.creditedEu != prevCredit) {
            entity.markDirty();
        }
    }

    private Direction facing(BlockState state) {
        return state.contains(LogisticsBlock1201.FACING) ? state.get(LogisticsBlock1201.FACING) : Direction.NORTH;
    }

    private boolean tickItemBuffer(World world) {
        if (world.isReceivingRedstonePower(pos)) return false;
        Direction dir = facing(world.getBlockState(pos));
        return pushToAdjacent(world, dir, 0, SIZE) > 0;
    }

    private boolean tickSortingMachine(World world) {
        if (cooldown > 0) { cooldown--; return lastTickActive; }
        cooldown = 5;
        boolean moved = false;
        for (int i = 0; i < 9; i++) {
            ItemStack s = slots[i];
            if (s.isEmpty() || energyNode.stored() < 5) continue;
            Direction target = Direction.byId(defaultDirection);
            outer:
            for (int d = 0; d < 6; d++) {
                for (int f = 0; f < 7; f++) {
                    if (!sortFilters[d][f].isEmpty() && ItemStack.areItemsEqual(sortFilters[d][f], s) && ItemStack.areTagsEqual(sortFilters[d][f], s)) {
                        target = Direction.byId(d);
                        break outer;
                    }
                }
                if (!directionFilters[d].isEmpty() && ItemStack.areItemsEqual(directionFilters[d], s) && ItemStack.areTagsEqual(directionFilters[d], s)) {
                    target = Direction.byId(d);
                    break;
                }
            }
            if (insertIntoNeighbor(world, target, i) > 0) {
                energyNode.tryConsume(5);
                moved = true;
            }
        }
        lastTickActive = moved;
        return moved;
    }

    private boolean isFeedingHopper(World world, Direction dir) {
        if (dir == null) return false;
        BlockPos adjPos = pos.offset(dir);
        if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adjPos)) return false;
        BlockState adjState = world.getBlockState(adjPos);
        return adjState.getBlock() instanceof net.minecraft.block.HopperBlock
                && adjState.contains(net.minecraft.block.HopperBlock.FACING)
                && adjState.get(net.minecraft.block.HopperBlock.FACING) == dir.getOpposite();
    }

    private boolean tickWeightedItemDistributor(World world) {
        boolean moved = false;
        for (int i = 0; i < 9; i++) {
            if (slots[i].isEmpty()) continue;
            if (concentrateMode) {
                for (int idx = 0; idx < 6; idx++) {
                    Direction dir = Direction.byId(priorityOrder[idx]);
                    if (isFeedingHopper(world, dir)) continue;
                    if (insertIntoNeighbor(world, dir, i) > 0) {
                        moved = true;
                        break;
                    }
                }
            } else {
                for (int step = 0; step < 6; step++) {
                    int idx = (roundRobinIndex + step) % 6;
                    Direction dir = Direction.byId(priorityOrder[idx]);
                    if (isFeedingHopper(world, dir)) continue;
                    if (insertIntoNeighbor(world, dir, i) > 0) {
                        roundRobinIndex = (idx + 1) % 6;
                        moved = true;
                        break;
                    }
                }
            }
        }
        return moved;
    }

    private boolean tickFluidDistributor(World world, BlockState state) {
        if (tank.isResourceBlank() || tank.getAmount() <= 0) return false;
        Direction face = facing(state);
        FluidVariant res = tank.getResource();
        long totalBudget = Math.min(tank.getAmount(), (long) regulatorRateMb * FluidConstants.BUCKET / 1000L);
        if (totalBudget <= 0L) return false;
        boolean moved = false;
        if (concentrateMode) {
            moved |= pushFluidTo(world, face, res, totalBudget) > 0;
        } else {
            java.util.List<Direction> outputs = new java.util.ArrayList<Direction>(5);
            for (Direction d : Direction.values()) {
                if (d == face) continue;
                BlockPos adjPos = pos.offset(d);
                if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adjPos)) continue;
                Storage<FluidVariant> target = FluidStorage.SIDED.find(world, adjPos, d.getOpposite());
                if (target != null && target.supportsInsertion()
                        && StorageUtil.simulateInsert(target, res, totalBudget, null) > 0L) {
                    outputs.add(d);
                }
            }
            if (!outputs.isEmpty()) {
                long baseShare = totalBudget / outputs.size();
                long remainder = totalBudget % outputs.size();
                for (int i = 0; i < outputs.size(); i++) {
                    long share = baseShare + (i < remainder ? 1L : 0L);
                    if (share > 0L) {
                        moved |= pushFluidTo(world, outputs.get(i), res, share) > 0;
                    }
                }
            }
        }
        return moved;
    }

    private boolean tickFluidRegulator(World world, BlockState state) {
        if (fluidRegulatorPerSecond) {
            if (++cooldown < 20) return lastTickActive;
            cooldown = 0;
        }
        if (tank.isResourceBlank() || tank.getAmount() <= 0 || energyNode.stored() < 5) {
            lastTickActive = false;
            return false;
        }
        long droplets = regulatorRateMb * FluidConstants.BUCKET / 1000L;
        long moved = pushFluidTo(world, facing(state), tank.getResource(), Math.min(tank.getAmount(), droplets));
        if (moved > 0) {
            energyNode.tryConsume(5);
            lastTickActive = true;
            return true;
        }
        lastTickActive = false;
        return false;
    }

    private boolean tickWeightedFluidDistributor(World world) {
        if (tank.isResourceBlank() || tank.getAmount() <= 0) return false;
        FluidVariant res = tank.getResource();
        long rateCap = Math.min(tank.getAmount(), regulatorRateMb * FluidConstants.BUCKET / 1000L);
        if (concentrateMode) {
            for (int ord : priorityOrder) {
                if (ord == lastFluidInputSide) continue;
                if (pushFluidTo(world, Direction.byId(ord), res, rateCap) > 0) return true;
            }
        } else {
            for (int step = 0; step < 6; step++) {
                int idx = (roundRobinIndex + step) % 6;
                int ord = priorityOrder[idx];
                if (ord == lastFluidInputSide) continue;
                if (pushFluidTo(world, Direction.byId(ord), res, rateCap) > 0) {
                    roundRobinIndex = (idx + 1) % 6;
                    return true;
                }
            }
        }
        return false;
    }

    private long pushFluidTo(World world, Direction dir, FluidVariant variant, long amount) {
        if (dir == null || amount <= 0 || variant == null || variant.isBlank()) return 0;
        BlockPos adjPos = pos.offset(dir);
        if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adjPos)) return 0;
        com.ic2port.fabric.v114.fluid.compat.Storage<com.ic2port.fabric.v114.fluid.compat.FluidVariant> target = FluidStorage.SIDED.find(world, adjPos, dir.getOpposite());
        if (target == null) return 0;
        return StorageUtil.move(
                tank, target, fv -> fv.equals(variant), amount, null);
    }

    private boolean tickBatchCrafter(World world) {
        Direction outDir = facing(world.getBlockState(pos));
        int pushed = !slots[18].isEmpty() ? pushToAdjacent(world, outDir, 18, 19) : 0;
        if (cooldown > 0) { cooldown--; return pushed > 0; }
        cooldown = 20;
        CraftingInventory grid = new CraftingInventory(new Container(null, 0) {
            @Override public ItemStack transferSlot(PlayerEntity player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean canUse(PlayerEntity player) { return true; }
        }, 3, 3);
        boolean hasTemplate = false;
        for (int i = 0; i < 9; i++) {
            if (!slots[i].isEmpty()) {
                grid.setInvStack(i, com.ic2port.fabric.v114.util.Misc119.copyWithCount(slots[i], 1));
                hasTemplate = true;
            }
        }
        if (!hasTemplate) return pushed > 0;
        Optional<CraftingRecipe> match = world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, grid, world);
        if (!(match).isPresent()) return pushed > 0;
        // Verify buffer slots 9..17 contain required items before spending EU
        int[] takeFrom = new int[9];
        for (int i = 0; i < 9; i++) {
            if (slots[i].isEmpty()) { takeFrom[i] = -1; continue; }
            int neededCount = 1;
            int found = -1;
            for (int b = 9; b < 18; b++) {
                boolean matches = slots[i].isDamageable()
                        ? (!slots[b].isEmpty() && com.ic2port.fabric.v114.util.Misc116.isOf(slots[b], slots[i].getItem()))
                        : (!slots[b].isEmpty() && com.ic2port.fabric.v114.util.Misc116.canCombine(slots[b], slots[i]));
                if (matches) {
                    int alreadyReserved = 0;
                    for (int k = 0; k < i; k++) if (takeFrom[k] == b) alreadyReserved++;
                    if (slots[b].getCount() - alreadyReserved >= neededCount) {
                        found = b;
                        break;
                    }
                }
            }
            if (found < 0) return pushed > 0;
            takeFrom[i] = found;
        }
        CraftingInventory consumedGrid = new CraftingInventory(new Container(null, 0) {
            @Override public ItemStack transferSlot(PlayerEntity player, int slot) { return ItemStack.EMPTY; }
            @Override public boolean canUse(PlayerEntity player) { return true; }
        }, 3, 3);
        for (int i = 0; i < 9; i++) {
            int idx = takeFrom[i];
            consumedGrid.setInvStack(i, idx >= 0 ? com.ic2port.fabric.v114.util.Misc119.copyWithCount(slots[idx], 1) : ItemStack.EMPTY);
        }
        if (!match.get().matches(consumedGrid, world)) return pushed > 0;
        ItemStack result = match.get().craft(consumedGrid/* rm-wrm */);
        if (result.isEmpty()) return pushed > 0;
        ItemStack outSlot = slots[18];
        if (!outSlot.isEmpty() && (!com.ic2port.fabric.v114.util.Misc116.canCombine(outSlot, result)
                || outSlot.getCount() + result.getCount() > outSlot.getMaxCount())) {
            return pushed > 0;
        }
        if (!energyNode.tryConsume(40)) return pushed > 0;
        DefaultedList<ItemStack> remainders = world.getRecipeManager().getRemainingStacks(RecipeType.CRAFTING, consumedGrid, world);
        com.ic2port.fabric.v114.util.Misc116.applyCraftingToolRemainders(consumedGrid, remainders);
        for (int i = 0; i < takeFrom.length; i++) {
            int idx = takeFrom[i];
            if (idx < 0) continue;
            slots[idx].decrement(1);
            if (slots[idx].isEmpty()) slots[idx] = ItemStack.EMPTY;
            ItemStack rem = remainders.get(i);
            if (!rem.isEmpty()) {
                if (slots[idx].isEmpty()) {
                    slots[idx] = rem;
                } else {
                    boolean placed = false;
                    for (int b = 9; b < 18; b++) {
                        if (!slots[b].isEmpty() && com.ic2port.fabric.v114.util.Misc116.canCombine(slots[b], rem)
                                && slots[b].getCount() + rem.getCount() <= slots[b].getMaxCount()) {
                            slots[b].increment(rem.getCount());
                            placed = true;
                            break;
                        }
                    }
                    for (int b = 9; b < 18 && !placed; b++) {
                        if (slots[b].isEmpty()) {
                            slots[b] = rem;
                            placed = true;
                        }
                    }
                    if (!placed) ItemScatterer.spawn(world, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, rem);
                }
            }
        }
        if (outSlot.isEmpty()) slots[18] = result;
        else outSlot.increment(result.getCount());
        pushToAdjacent(world, outDir, 18, 19);
        return true;
    }

    private boolean tickChunkLoader(World world) {
        if (!(world instanceof ServerWorld)) return false; ServerWorld serverWorld = (ServerWorld) (world);
        int side = chunkRadius * 2 + 1;
        double euPerChunk = Ic2Config1201.get().chunkLoaderEuPerChunk();
        long cost = euPerChunk <= 0.0 ? 0L : Math.max(1L, Math.round(side * side * euPerChunk));
        if (cost == 0L || energyNode.tryConsume(cost)) {
            ChunkPos cp = new ChunkPos(pos);
            if (!chunksForced || forcedChunkX != cp.x || forcedChunkZ != cp.z || forcedRadius != chunkRadius) {
                java.util.Map<Long, Integer> refs = FORCED_CHUNK_REFS.computeIfAbsent(serverWorld, w -> new HashMap<>());
                java.util.Map<UUID, java.util.Map<Long, Integer>> allPlayerRefs = PLAYER_FORCED_CHUNK_REFS.computeIfAbsent(serverWorld, w -> new HashMap<>());
                java.util.Map<Long, Integer> playerRefs = owner != null ? allPlayerRefs.computeIfAbsent(owner, k -> new HashMap<>()) : null;
                java.util.Set<Long> oldKeys = new java.util.HashSet<>();
                if (chunksForced) {
                    for (int dx = -forcedRadius; dx <= forcedRadius; dx++) {
                        for (int dz = -forcedRadius; dz <= forcedRadius; dz++) {
                            int cx = forcedChunkX + dx;
                            int cz = forcedChunkZ + dz;
                            oldKeys.add(ChunkPos.toLong(cx, cz));
                        }
                    }
                }
                int newWorldAdded = 0;
                int newPlayerAdded = 0;
                int releasedWorld = 0;
                int releasedPlayer = 0;
                java.util.Set<Long> desiredKeys = new java.util.HashSet<>();
                for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
                    for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                        int cx = cp.x + dx;
                        int cz = cp.z + dz;
                        long key = ChunkPos.toLong(cx, cz);
                        desiredKeys.add(key);
                        int wCount = refs.getOrDefault(key, 0);
                        if (wCount == 0) newWorldAdded++;
                        if (playerRefs != null && playerRefs.getOrDefault(key, 0) == 0) newPlayerAdded++;
                    }
                }
                if (chunksForced) {
                    for (Long oldKey : oldKeys) {
                        if (desiredKeys.contains(oldKey)) continue;
                        if (refs.getOrDefault(oldKey, 0) <= 1) releasedWorld++;
                        if (forcedOwner != null && owner != null && forcedOwner.equals(owner) && playerRefs != null && playerRefs.getOrDefault(oldKey, 0) <= 1) releasedPlayer++;
                    }
                }
                int maxWorld = Ic2Config1201.get().maxForcedChunksPerWorld();
                int maxPlayer = Ic2Config1201.get().maxForcedChunksPerPlayer();
                if (refs.size() - releasedWorld + newWorldAdded > maxWorld) {
                    return false;
                }
                if (playerRefs != null && playerRefs.size() - releasedPlayer + newPlayerAdded > maxPlayer) {
                    return false;
                }
                releaseForcedChunks();
                refs = FORCED_CHUNK_REFS.computeIfAbsent(serverWorld, w -> new HashMap<>());
                if (owner != null) {
                    playerRefs = PLAYER_FORCED_CHUNK_REFS.computeIfAbsent(serverWorld, w -> new HashMap<>()).computeIfAbsent(owner, k -> new HashMap<>());
                }
                for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
                    for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                        int cx = cp.x + dx;
                        int cz = cp.z + dz;
                        long key = ChunkPos.toLong(cx, cz);
                        int prev = refs.getOrDefault(key, 0);
                        refs.put(key, prev + 1);
                        if (playerRefs != null) playerRefs.put(key, playerRefs.getOrDefault(key, 0) + 1);
                        if (prev == 0) {
                            serverWorld.setChunkForced(cx, cz, true);
                        }
                    }
                }
                chunksForced = true;
                pendingForcedCleanup = false;
                reloadTicks = 0;
                forcedChunkX = cp.x;
                forcedChunkZ = cp.z;
                forcedRadius = chunkRadius;
                forcedOwner = owner;
            }
            return true;
        }
        if (pendingForcedCleanup) {
            reloadTicks++;
            if (reloadTicks < 20) {
                return false;
            }
        }
        releaseForcedChunks();
        return false;
    }

    public void releaseForcedChunksFromBreak() {
        releaseForcedChunks();
    }

    public void releaseForcedChunks() {
        reloadTicks = 0;
        if (world instanceof ServerWorld) { ServerWorld serverWorld = (ServerWorld) (world);
            if (pendingForcedCleanup) {
                pendingForcedCleanup = false;
                java.util.Map<Long, Integer> refs = FORCED_CHUNK_REFS.get(serverWorld);
                for (int dx = -forcedRadius; dx <= forcedRadius; dx++) {
                    for (int dz = -forcedRadius; dz <= forcedRadius; dz++) {
                        int cx = forcedChunkX + dx;
                        int cz = forcedChunkZ + dz;
                        long key = ChunkPos.toLong(cx, cz);
                        if (refs == null || refs.getOrDefault(key, 0) <= 0) {
                            serverWorld.setChunkForced(cx, cz, false);
                        }
                    }
                }
            }
            if (chunksForced) {
                java.util.Map<Long, Integer> refs = FORCED_CHUNK_REFS.get(serverWorld);
                java.util.Map<UUID, java.util.Map<Long, Integer>> allPlayerRefs = PLAYER_FORCED_CHUNK_REFS.get(serverWorld);
                java.util.Map<Long, Integer> playerRefs = (allPlayerRefs != null && forcedOwner != null) ? allPlayerRefs.get(forcedOwner) : null;
                for (int dx = -forcedRadius; dx <= forcedRadius; dx++) {
                    for (int dz = -forcedRadius; dz <= forcedRadius; dz++) {
                        int cx = forcedChunkX + dx;
                        int cz = forcedChunkZ + dz;
                        long key = ChunkPos.toLong(cx, cz);
                        if (playerRefs != null) {
                            int pNext = Math.max(0, playerRefs.getOrDefault(key, 1) - 1);
                            if (pNext == 0) playerRefs.remove(key);
                            else playerRefs.put(key, pNext);
                        }
                        int next = refs == null ? 0 : Math.max(0, refs.getOrDefault(key, 1) - 1);
                        if (next == 0) {
                            if (refs != null) refs.remove(key);
                            serverWorld.setChunkForced(cx, cz, false);
                        } else {
                            refs.put(key, next);
                        }
                    }
                }
                if (playerRefs != null && playerRefs.isEmpty() && allPlayerRefs != null) allPlayerRefs.remove(forcedOwner);
                chunksForced = false;
                forcedOwner = null;
            }
        }
    }

    private int pushToAdjacent(World world, Direction dir, int startSlot, int endSlot) {
        int moved = 0;
        for (int i = startSlot; i < endSlot; i++) {
            moved += insertIntoNeighbor(world, dir, i);
        }
        return moved;
    }

    private int insertIntoNeighbor(World world, Direction dir, int slotIndex) {
        ItemStack stack = slots[slotIndex];
        if (stack.isEmpty()) return 0;
        BlockPos adjPos = pos.offset(dir);
        if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adjPos)) return 0;
        Inventory inv = com.ic2port.fabric.v114.inventory.BlockInventoryHelper1201.getBlockInventory(world, adjPos);
        if (inv == null) return 0;
        Direction targetSide = dir.getOpposite();
        int[] targetSlots;
        if (inv instanceof SidedInventory) { SidedInventory sided = (SidedInventory) (inv); 
            targetSlots = sided.getInvAvailableSlots(targetSide);
        } else {
            targetSlots = new int[inv.getInvSize()];
            for (int s = 0; s < targetSlots.length; s++) targetSlots[s] = s;
        }
        int moved = 0;
        for (int s : targetSlots) {
            if (s < 0 || s >= inv.getInvSize() || stack.isEmpty()) continue;
            if (inv instanceof SidedInventory && !((SidedInventory) (inv)).canInsertInvStack(s, stack, targetSide)) { SidedInventory sided = (SidedInventory) (inv); continue; }
            if (!inv.isValidInvStack(s, stack)) continue;
            ItemStack existing = inv.getInvStack(s);
            int maxAllowed = Math.min(inv.getInvMaxStackAmount(), stack.getMaxCount());
            if (existing.isEmpty()) {
                int amt = Math.min(stack.getCount(), maxAllowed);
                inv.setInvStack(s, stack.split(amt));
                moved += amt;
            } else if (com.ic2port.fabric.v114.util.Misc116.canCombine(existing, stack)) {
                int space = Math.min(inv.getInvMaxStackAmount(), existing.getMaxCount()) - existing.getCount();
                if (space > 0) {
                    int amt = Math.min(space, stack.getCount());
                    existing.increment(amt);
                    stack.decrement(amt);
                    moved += amt;
                }
            }
        }
        if (stack.isEmpty()) slots[slotIndex] = ItemStack.EMPTY;
        if (moved > 0) inv.markDirty();
        return moved;
    }

    public void dropInventory() {
        if (world == null || world.isClient) return;
        int dropLimit = "sorting_machine".equals(machineId) ? 9 : SIZE;
        for (int i = 0; i < dropLimit; i++) {
            if (!slots[i].isEmpty()) ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), slots[i]);
            slots[i] = ItemStack.EMPTY;
        }
    }

    @Override public BufferedEnergyNode energyNode() { return energyNode; }
    @Override public EnergyNetwork.Role energyRole() {
        return "energy_o_mat".equals(machineId) ? EnergyNetwork.Role.BUFFER : EnergyNetwork.Role.CONSUMER;
    }
    @Override public boolean isDirectional() { return "energy_o_mat".equals(machineId); }
    @Override public boolean canEmitTo(Direction side) {
        return "energy_o_mat".equals(machineId) && hasWorld() && side == facing(getCachedState());
    }
    @Override public boolean canAcceptFrom(Direction side) {
        if (!usesEu()) return false;
        return !"energy_o_mat".equals(machineId) || (hasWorld() && side != facing(getCachedState()));
    }

    private boolean matchesBatchTemplate(ItemStack candidate) {
        if (candidate.isEmpty()) return false;
        for (int t = 0; t < 9; t++) {
            if (slots[t].isEmpty()) continue;
            boolean matches = slots[t].isDamageable()
                    ? com.ic2port.fabric.v114.util.Misc116.isOf(candidate, slots[t].getItem())
                    : (ItemStack.areItemsEqual(candidate, slots[t]) && ItemStack.areTagsEqual(candidate, slots[t]));
            if (matches) return true;
        }
        return false;
    }

    @Override public int[] getInvAvailableSlots(Direction side) {
        if ("batch_crafter".equals(machineId)) {
            if (side == Direction.DOWN) return new int[]{18, 9, 10, 11, 12, 13, 14, 15, 16, 17};
            return new int[]{9, 10, 11, 12, 13, 14, 15, 16, 17};
        }
        if ("energy_o_mat".equals(machineId)
                || "fluid_regulator".equals(machineId)
                || "fluid_distributor".equals(machineId)
                || "weighted_fluid_distributor".equals(machineId)
                || "chunk_loader".equals(machineId)) {
            return new int[0];
        }
        if ("industrial_workbench".equals(machineId)) {
            int[] buf = new int[18];
            for (int i = 0; i < 18; i++) buf[i] = 9 + i;
            return buf;
        }
        if ("item_buffer".equals(machineId)) {
            int[] buf = new int[27];
            for (int i = 0; i < 27; i++) buf[i] = i;
            return buf;
        }
        if ("weighted_item_distributor".equals(machineId) || "sorting_machine".equals(machineId)) {
            int[] buf = new int[9];
            for (int i = 0; i < 9; i++) buf[i] = i;
            return buf;
        }
        int[] all = new int[SIZE];
        for (int i = 0; i < SIZE; i++) all[i] = i;
        return all;
    }
    @Override public boolean canInsertInvStack(int slot, ItemStack stack, Direction dir) {
        if ("batch_crafter".equals(machineId)) return slot >= 9 && slot < 18;
        if ("energy_o_mat".equals(machineId)
                || "fluid_regulator".equals(machineId)
                || "fluid_distributor".equals(machineId)
                || "weighted_fluid_distributor".equals(machineId)
                || "chunk_loader".equals(machineId)) return false;
        if ("industrial_workbench".equals(machineId)) return slot >= 9 && slot < 27;
        if ("item_buffer".equals(machineId)) return slot >= 0 && slot < 27;
        if ("sorting_machine".equals(machineId) || "weighted_item_distributor".equals(machineId)) return slot >= 0 && slot < 9;
        return slot >= 0 && slot < SIZE;
    }
    @Override public boolean canExtractInvStack(int slot, ItemStack stack, Direction dir) {
        if ("batch_crafter".equals(machineId)) {
            if (slot == 18) return true;
            return slot >= 9 && slot < 18 && !stack.isEmpty() && !matchesBatchTemplate(stack);
        }
        if ("energy_o_mat".equals(machineId)
                || "fluid_regulator".equals(machineId)
                || "fluid_distributor".equals(machineId)
                || "weighted_fluid_distributor".equals(machineId)
                || "chunk_loader".equals(machineId)) return false;
        if ("sorting_machine".equals(machineId)) return false;
        if ("industrial_workbench".equals(machineId)) return slot >= 9 && slot < 27;
        if ("item_buffer".equals(machineId)) return slot >= 0 && slot < 27;
        if ("weighted_item_distributor".equals(machineId)) return slot >= 0 && slot < 9;
        return slot >= 0 && slot < SIZE;
    }
    @Override public boolean isValidInvStack(int slot, ItemStack stack) {
        if (stack.isEmpty() || slot < 0 || slot >= SIZE) return false;
        if ("batch_crafter".equals(machineId)) return slot < 18;
        if ("energy_o_mat".equals(machineId)) return slot == 0 || slot == 1;
        if ("sorting_machine".equals(machineId) || "weighted_item_distributor".equals(machineId)) return slot < 9;
        if ("industrial_workbench".equals(machineId)) {
            if (slot == 27) return com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("forge_hammer"));
            if (slot == 28) return com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("cutter"));
        }
        return true;
    }
    @Override public int getInvSize() { return SIZE; }
    @Override public boolean isInvEmpty() {
        for (ItemStack s : slots) if (!s.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getInvStack(int slot) {
        if ("sorting_machine".equals(machineId) && slot >= 18 && slot < 25) {
            return sortFilters[selectedSortDir][slot - 18];
        }
        return slot >= 0 && slot < SIZE ? slots[slot] : ItemStack.EMPTY;
    }
    @Override public ItemStack takeInvStack(int slot, int amount) {
        if ("sorting_machine".equals(machineId) && slot >= 18 && slot < 25) return ItemStack.EMPTY;
        if (slot < 0 || slot >= SIZE || amount <= 0 || slots[slot].isEmpty()) return ItemStack.EMPTY;
        ItemStack r = slots[slot].split(amount);
        if (slots[slot].isEmpty()) slots[slot] = ItemStack.EMPTY;
        markDirty();
        return r;
    }
    @Override public ItemStack removeInvStack(int slot) {
        if ("sorting_machine".equals(machineId) && slot >= 18 && slot < 25) return ItemStack.EMPTY;
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack r = slots[slot];
        slots[slot] = ItemStack.EMPTY;
        markDirty();
        return r;
    }
    @Override public void setInvStack(int slot, ItemStack stack) {
        if ("sorting_machine".equals(machineId) && slot >= 18 && slot < 25) {
            setSortFilter(selectedSortDir, slot - 18, stack);
            return;
        }
        if (slot < 0 || slot >= SIZE) return;
        slots[slot] = stack;
        markDirty();
    }
    @Override public boolean canPlayerUseInv(PlayerEntity player) {
        if (world == null || world.getBlockEntity(pos) != this
                || player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > 64.0) {
            return false;
        }
        if ("energy_o_mat".equals(machineId) && !ownedBy(player)
                && !(player.isCreative() && player.allowsPermissionLevel(2))) {
            return false;
        }
        if ("chunk_loader".equals(machineId) && owner != null && !ownedBy(player)
                && !(player.isCreative() && player.allowsPermissionLevel(2))) {
            return false;
        }
        return true;
    }
    @Override public void clear() {
        for (int i = 0; i < SIZE; i++) slots[i] = ItemStack.EMPTY;
        markDirty();
    }

    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt);
        if (machineId != null) nbt.putString("machine", machineId);
        nbt.putLong("energy", energyNode.stored());
        nbt.putInt("sortSelDir", selectedSortDir);
        nbt.putInt("defaultDir", defaultDirection);
        nbt.putIntArray("priority", priorityOrder);
        nbt.putBoolean("concentrate", concentrateMode);
        nbt.putBoolean("ratePerSec", fluidRegulatorPerSecond);
        nbt.putInt("rateMb", regulatorRateMb);
        nbt.putLong("euPerTrade", euPerTrade);
        nbt.putLong("creditedEu", creditedEu);
        nbt.putInt("chunkRadius", chunkRadius);
        nbt.putBoolean("chunksForced", chunksForced || pendingForcedCleanup);
        nbt.putInt("forcedChunkX", forcedChunkX);
        nbt.putInt("forcedChunkZ", forcedChunkZ);
        nbt.putInt("forcedRadius", forcedRadius);
        if (owner != null) nbt.putUuid("owner", owner);
        CompoundTag tNbt = new CompoundTag();
        tank.toTag(tNbt);
        nbt.put("tank", tNbt);
        ListTag items = new ListTag();
        for (ItemStack s : slots) items.add(s.isEmpty() ? new CompoundTag() : s.toTag(new CompoundTag()));
        nbt.put("items", items);
        ListTag filters = new ListTag();
        for (ItemStack s : directionFilters) filters.add(s.isEmpty() ? new CompoundTag() : s.toTag(new CompoundTag()));
        nbt.put("filters", filters);
        ListTag sFilters = new ListTag();
        for (int d = 0; d < 6; d++) {
            for (int f = 0; f < 7; f++) {
                ItemStack s = sortFilters[d][f];
                sFilters.add(s.isEmpty() ? new CompoundTag() : s.toTag(new CompoundTag()));
            }
        }
        nbt.put("sortFilters", sFilters);
    

        return nbt;

    }

    @Override public void fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        if (hasWorld()) initFromState(getCachedState());
        else if (nbt.contains("machine")) {
            net.minecraft.block.Block b = ModBlocks1201.blockById(nbt.getString("machine"));
            if (b != null) initFromState(b.getDefaultState());
        }
        energyNode.restore(nbt.getLong("energy"));
        if (nbt.contains("sortSelDir")) selectedSortDir = Math.max(0, Math.min(5, nbt.getInt("sortSelDir")));
        if (nbt.contains("defaultDir")) defaultDirection = Math.max(0, Math.min(5, nbt.getInt("defaultDir")));
        int[] p = nbt.getIntArray("priority");
        boolean validPriority = p.length == 6;
        if (validPriority) {
            boolean[] seenDir = new boolean[6];
            for (int v : p) {
                if (v < 0 || v > 5 || seenDir[v]) { validPriority = false; break; }
                seenDir[v] = true;
            }
        }
        priorityOrder = validPriority ? p : new int[]{0, 1, 2, 3, 4, 5};
        concentrateMode = nbt.getBoolean("concentrate");
        fluidRegulatorPerSecond = nbt.getBoolean("ratePerSec");
        if (nbt.contains("rateMb")) regulatorRateMb = Math.max(1, Math.min(8000, nbt.getInt("rateMb")));
        if (nbt.contains("euPerTrade")) euPerTrade = Math.max(1_000L, Math.min(100_000L, nbt.getLong("euPerTrade")));
        creditedEu = Math.max(0, nbt.getLong("creditedEu"));
        chunkRadius = Math.max(0, Math.min(2, nbt.getInt("chunkRadius")));
        // Force chunks to re-register into FORCED_CHUNK_REFS on the first server tick after reload.
        pendingForcedCleanup = nbt.getBoolean("chunksForced");
        chunksForced = false;
        forcedChunkX = nbt.getInt("forcedChunkX");
        forcedChunkZ = nbt.getInt("forcedChunkZ");
        forcedRadius = Math.max(0, Math.min(2, nbt.getInt("forcedRadius")));
        owner = nbt.containsUuid("owner") ? nbt.getUuid("owner") : null;
        if (nbt.contains("tank")) {
            tank.readNbt(nbt.getCompound("tank"));
            tank.amount = Math.max(0L, Math.min(tank.getCapacity(), tank.amount));
            if (tank.amount == 0L || tank.variant.isBlank()) {
                tank.amount = 0L;
                tank.variant = FluidVariant.blank();
            }
        }
        ListTag items = nbt.getList("items", 10);
        for (int i = 0; i < SIZE; i++) {
            slots[i] = i < items.size() && !items.getCompound(i).isEmpty()
                    ? ItemStack.fromTag(items.getCompound(i)) : ItemStack.EMPTY;
        }
        ListTag filters = nbt.getList("filters", 10);
        for (int i = 0; i < 6; i++) {
            directionFilters[i] = i < filters.size() && !filters.getCompound(i).isEmpty()
                    ? ItemStack.fromTag(filters.getCompound(i)) : ItemStack.EMPTY;
        }
        ListTag sFilters = nbt.getList("sortFilters", 10);
        for (int d = 0; d < 6; d++) {
            for (int f = 0; f < 7; f++) {
                int idx = d * 7 + f;
                sortFilters[d][f] = idx < sFilters.size() && !sFilters.getCompound(idx).isEmpty()
                        ? ItemStack.fromTag(sFilters.getCompound(idx))
                        : (f == 0 ? directionFilters[d].copy() : ItemStack.EMPTY);
            }
        }
    }

    public final class BufferedEnergyNode implements EnergyNode {
        private final VoltageTier tier;
        private final EnergyBuffer buffer;

        public BufferedEnergyNode(VoltageTier tier, long capacity) {
            this.tier = tier;
            this.buffer = new EnergyBuffer(capacity);
        }

        public long stored() { return buffer.stored(); }
        public long storedEnergy() { return buffer.stored(); }
        public long capacity() { return buffer.capacity(); }
        public boolean tryConsume(long amount) {
            if (buffer.stored() < amount) return false;
            return buffer.extract(amount) >= amount;
        }
        public void restore(long amount) { buffer.setStored(Math.max(0, Math.min(buffer.capacity(), amount))); }
        @Override public VoltageTier tier() { return tier; }
        @Override public long packetLimit() { return tier.packetLimit(); }
        @Override public long offer(long requested) {
            if ("energy_o_mat".equals(machineId)) {
                long cap = Math.min(requested, Math.min(packetLimit(), creditedEu));
                long ext = buffer.extract(cap);
                creditedEu -= ext;
                return ext;
            }
            return buffer.extract(Math.min(requested, packetLimit()));
        }
        @Override public long accept(long offered) { return buffer.insert(Math.min(offered, packetLimit())); }
        @Override public void refund(long amount) {
            long added = buffer.insert(amount);
            if ("energy_o_mat".equals(machineId)) {
                creditedEu += added;
            }
        }
        @Override public long demand() { return Math.max(0L, buffer.capacity() - buffer.stored()); }
    }
}
