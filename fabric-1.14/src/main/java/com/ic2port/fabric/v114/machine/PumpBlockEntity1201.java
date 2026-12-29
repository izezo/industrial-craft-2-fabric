package com.ic2port.fabric.v114.machine;

import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.recipe.ProcessingMachineNode;
import com.ic2port.core.machine.UpgradeCatalog;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v114.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v114.item.FluidCellItem1201;
import com.ic2port.fabric.v114.fluid.compat.FluidConstants;
import com.ic2port.fabric.v114.fluid.compat.FluidStorage;
import com.ic2port.fabric.v114.fluid.compat.FluidVariant;
import com.ic2port.fabric.v114.fluid.compat.SingleFluidStorage;
import com.ic2port.fabric.v114.fluid.compat.Transaction;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.item.ChargeableItem1201;
import com.ic2port.fabric.v114.item.UpgradeItem1201;
import com.ic2port.fabric.v114.fluid.compat.StorageUtil;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.FluidDrainable;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import java.util.ArrayDeque;
import java.util.HashSet;

/**
 * Fluid Pump block entity: extracts liquid source blocks below or along mining pipe columns
 * into an 8-bucket tank, auto-fills empty cells, and ejects fluids if upgraded.
 */
public final class PumpBlockEntity1201 extends BlockEntity implements SidedInventory, EnergyNodeProvider1201, net.minecraft.util.Tickable{
    @Override public void tick() {
        if (world == null || world.isClient) return;
        tick(world, pos, getCachedState(), this);
    }

    public static final int CELL_INPUT_SLOT = 0;
    public static final int CELL_OUTPUT_SLOT = 1;
    public static final int UPGRADE_START = 2;
    public static final int UPGRADE_SLOTS = 4;
    public static final int DISCHARGE_SLOT = 6;
    public static final int SIZE = 7;

    private static final int[] INPUT_OUTPUT_SLOTS = {CELL_INPUT_SLOT, CELL_OUTPUT_SLOT};
    private static final int[] OUTPUT_SLOTS = {CELL_OUTPUT_SLOT};

    private final MinerBlockEntity1201.BufferedEnergyNode energyNode =
            new MinerBlockEntity1201.BufferedEnergyNode(VoltageTier.LV, 800);
    private final SingleFluidStorage tank = SingleFluidStorage.withFixedCapacity(
            FluidConstants.BUCKET * 8, this::markDirty);
    private final ItemStack[] slots = new ItemStack[SIZE];
    private int cooldown;
    private int emptyScanCooldown;
    private int fluidEjectorRange;
    private Direction fluidEjectDir;
    private int overclockLevel;
    private boolean redstoneInverter;

    public PumpBlockEntity1201() {
        super(ModBlocks1201.PUMP_ENTITY);
        for (int i = 0; i < SIZE; i++) slots[i] = ItemStack.EMPTY;
    }

    public SingleFluidStorage tank() { return tank; }

    public static void tick(World world, BlockPos pos, BlockState state, PumpBlockEntity1201 entity) {
        if (world.isClient) return;
        WorldEnergyNetworks1201.get(world).networkFor(pos);
        entity.applyUpgrades();
        long prevEnergy = entity.energyNode.stored();
        long prevFluid = entity.tank.getAmount();
        int prevCooldown = entity.cooldown;
        boolean dirty = false;
        if (!entity.slots[DISCHARGE_SLOT].isEmpty()
                && (ChargeableItem1201.capacityOf(entity.slots[DISCHARGE_SLOT]) <= 0L
                || ChargeableItem1201.tierOf(entity.slots[DISCHARGE_SLOT]).level() <= entity.energyNode.tier().level())) {
            long free = Math.max(0L, entity.energyNode.capacity() - entity.energyNode.stored());
            if (free > 0L) {
                long pull = ChargeableItem1201.discharge(
                        entity.slots[DISCHARGE_SLOT], entity.energyNode.packetLimit(), free, entity.energyNode.capacity());
                if (pull > 0L) {
                    entity.energyNode.restore(entity.energyNode.stored() + pull);
                    if (entity.slots[DISCHARGE_SLOT].isEmpty()) entity.slots[DISCHARGE_SLOT] = ItemStack.EMPTY;
                    dirty = true;
                }
            }
        }
        entity.fillCellIfReady();
        entity.ejectFluid(world);
        if (entity.emptyScanCooldown > 0) entity.emptyScanCooldown--;
        boolean rsPaused = entity.redstoneInverter && world.isReceivingRedstonePower(pos);
        boolean active = false;
        if (entity.cooldown > 0) {
            entity.cooldown--;
            active = true;
        } else if (!rsPaused && entity.tank.getCapacity() - entity.tank.getAmount() >= FluidConstants.BUCKET) {
            long cost = ProcessingMachineNode.scaledCost(200L, entity.overclockLevel);
            if (entity.energyNode.stored() >= cost && entity.emptyScanCooldown == 0) {
                BlockPos sourcePos = entity.findLiquidSource(world);
                if (sourcePos != null && !canDrainPosition(world, sourcePos)) {
                    sourcePos = null;
                }
                if (sourcePos != null && !isDrainableSourceBlock(world, sourcePos)) {
                    sourcePos = null;
                }
                if (sourcePos != null) {
                    Fluid fluid = world.getFluidState(sourcePos).getFluid();
                    FluidVariant variant = FluidVariant.of(fluid);
                    if (!variant.isBlank()
                            && (entity.tank.isResourceBlank() || entity.tank.getResource().equals(variant))) {
                        try (Transaction tx = Transaction.openOuter()) {
                            if (entity.tank.insert(variant, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                                BlockState srcState = world.getBlockState(sourcePos);
                                boolean drainedOk;
                                if (srcState.getBlock() instanceof FluidDrainable
                                        && !(srcState.getBlock() instanceof FluidBlock)) { FluidDrainable drainable = (FluidDrainable) (srcState.getBlock()); 
                                    drainedOk = drainable.tryDrainFluid(world, sourcePos, srcState) != net.minecraft.fluid.Fluids.EMPTY;
                                } else {
                                    if (!srcState.isAir() && !(srcState.getBlock() instanceof FluidBlock)) {
                                        Block.dropStacks(srcState, world, sourcePos);
                                    }
                                    drainedOk = world.setBlockState(sourcePos, Blocks.AIR.getDefaultState(), 3);
                                }
                                if (drainedOk && entity.energyNode.tryConsume(cost)) {
                                    tx.commit();
                                    entity.cooldown = Math.max(2, (int) Math.round(20.0 * Math.pow(0.7, entity.overclockLevel)));
                                    active = true;
                                }
                            }
                        }
                    }
                } else {
                    entity.emptyScanCooldown = 20;
                }
            }
        }
        boolean litChanged = state.contains(PumpBlock1201.LIT) && state.get(PumpBlock1201.LIT) != active;
        if (litChanged) {
            world.setBlockState(pos, state.with(PumpBlock1201.LIT, active), 2);
        }
        if (dirty || litChanged || entity.energyNode.stored() != prevEnergy
                || entity.tank.getAmount() != prevFluid || entity.cooldown != prevCooldown) {
            entity.markDirty();
        }
    }

    private BlockPos findLiquidSource(World world) {
        BlockPos below = pos.down();
        Block pipeBlock = Reg119.BLOCK.get(new Identifier("ic2port:mining_pipe"));
        if (com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(below), pipeBlock)) {
            BlockPos cursor = below;
            while (cursor.getY() > 0 && com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(cursor), pipeBlock)) {
                cursor = cursor.down();
            }
            for (int dy = 0; dy <= 3 && cursor.getY() - dy >= 0; dy++) {
                BlockPos found = scanAround(world, cursor.down(dy));
                if (found != null) return found;
            }
        }
        // Adjacent Miner support: follow the mining pipe column directly below a neighboring Miner
        for (Direction dir : Direction.values()) {
            BlockPos adj = pos.offset(dir);
            if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adj) || !(world.getBlockEntity(adj) instanceof MinerBlockEntity1201)) continue;
            BlockPos adjBelow = adj.down();
            if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adjBelow) && com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(adjBelow), pipeBlock)) {
                BlockPos cursor = adjBelow;
                while (cursor.getY() > 0 && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, cursor) && com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(cursor), pipeBlock)) {
                    cursor = cursor.down();
                }
                for (int dy = 0; dy <= 3 && cursor.getY() - dy >= 0; dy++) {
                    BlockPos found = scanAround(world, cursor.down(dy));
                    if (found != null) return found;
                }
            }
        }
        for (int dy = 0; dy <= 3 && below.getY() - dy >= 0; dy++) {
            BlockPos found = scanAround(world, below.down(dy));
            if (found != null) return found;
        }
        return null;
    }

    private static boolean isDrainableSourceBlock(World world, BlockPos p) {
        BlockState s = world.getBlockState(p);
        return s.getBlock() instanceof FluidBlock
                || (!s.getBlock().hasBlockEntity() && s.getHardness(world, p) >= 0.0f);
    }

    public static boolean canDrainPosition(World world, BlockPos p) {
        if (world instanceof net.minecraft.server.world.ServerWorld) { net.minecraft.server.world.ServerWorld serverWorld = (net.minecraft.server.world.ServerWorld) (world); 
            return MinerBlockEntity1201.canMinePosition(serverWorld, p);
        }
        return !net.minecraft.world.World.isHeightInvalid(p) && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, p)
                && world.getWorldBorder().contains(p) && world.canSetBlock(p);
    }

    private BlockPos scanAround(World world, BlockPos center) {
        BlockPos seed = null;
        BlockPos flowingFallback = null;
        for (int radius = 0; radius <= 3 && seed == null; radius++) {
            for (int dx = -radius; dx <= radius && seed == null; dx++) {
                for (int dz = -radius; dz <= radius && seed == null; dz++) {
                    BlockPos p = center.add(dx, 0, dz);
                    if (!canDrainPosition(world, p)) continue;
                    FluidState fs = world.getFluidState(p);
                    if (!fs.isEmpty() && (tank.isResourceBlank() || tank.getResource().getFluid().matchesType(fs.getFluid()))) {
                        if (fs.isStill()) {
                            seed = p;
                        } else if (flowingFallback == null) {
                            flowingFallback = p;
                        }
                    }
                }
            }
        }
        if (seed == null) seed = flowingFallback;
        if (seed == null) return null;
        Fluid targetFluid = world.getFluidState(seed).getFluid();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        HashSet<Long> visited = new HashSet<>();
        queue.add(seed);
        visited.add(seed.asLong());
        BlockPos best = null;
        int bestY = Integer.MIN_VALUE;
        double bestDistSq = -1.0;
        int scanned = 0;
        while (!queue.isEmpty() && scanned < 2048) {
            BlockPos cur = queue.poll();
            scanned++;
            FluidState cfs = world.getFluidState(cur);
            if (cfs.isStill() && cfs.getFluid().matchesType(targetFluid)
                    && canDrainPosition(world, cur) && isDrainableSourceBlock(world, cur)) {
                double d = cur.getSquaredDistance(center.getX(), center.getY(), center.getZ(), false);
                if (cur.getY() > bestY || (cur.getY() == bestY && d > bestDistSq)) {
                    best = cur;
                    bestY = cur.getY();
                    bestDistSq = d;
                }
            }
            for (Direction dir : Direction.values()) {
                BlockPos next = cur.offset(dir);
                if (!canDrainPosition(world, next)) continue;
                if (!visited.add(next.asLong())) continue;
                FluidState nfs = world.getFluidState(next);
                if (!nfs.isEmpty() && nfs.getFluid().matchesType(targetFluid)) {
                    queue.add(next);
                }
            }
        }
        return best;
    }

    private void fillCellIfReady() {
        ItemStack in = slots[CELL_INPUT_SLOT];
        if (in.isEmpty() || tank.isResourceBlank() || tank.getAmount() <= 0) return;
        FluidVariant variant = tank.getResource();
        ItemStack out = slots[CELL_OUTPUT_SLOT];
        if (FluidCellItem1201.isUniversalCell(in)) {
            FluidVariant cellFluid = FluidCellItem1201.fluid(in);
            if (!cellFluid.isBlank() && !variant.equals(cellFluid)) return;
            long dropletPerMb = FluidConstants.BUCKET / 1000L;
            long availMb = tank.getAmount() / dropletPerMb;
            if (availMb <= 0) return;
            int curMb = cellFluid.isBlank() ? 0 : FluidCellItem1201.amountMb(in);
            int roomMb = 1000 - curMb;
            if (roomMb <= 0) {
                if (out.isEmpty() || (com.ic2port.fabric.v114.util.Misc116.canCombine(out, in) && out.getCount() < out.getMaxCount())) {
                    ItemStack moved = com.ic2port.fabric.v114.util.Misc119.copyWithCount(in, 1);
                    in.decrement(1);
                    if (in.isEmpty()) slots[CELL_INPUT_SLOT] = ItemStack.EMPTY;
                    if (out.isEmpty()) slots[CELL_OUTPUT_SLOT] = moved;
                    else out.increment(1);
                    markDirty();
                }
                return;
            }
            int takeMb = (int) Math.min(roomMb, availMb);
            long takeDroplets = takeMb * dropletPerMb;
            ItemStack filled = new ItemStack(in.getItem());
            FluidCellItem1201.setFluid(filled, variant, curMb + takeMb);
            boolean outCanAccept = (curMb + takeMb >= 1000) && (out.isEmpty()
                    || (com.ic2port.fabric.v114.util.Misc116.canCombine(out, filled) && out.getCount() < out.getMaxCount()));
            if (outCanAccept) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (tank.extract(variant, takeDroplets, tx) == takeDroplets) {
                        tx.commit();
                        in.decrement(1);
                        if (in.isEmpty()) slots[CELL_INPUT_SLOT] = ItemStack.EMPTY;
                        if (out.isEmpty()) slots[CELL_OUTPUT_SLOT] = filled;
                        else out.increment(1);
                        markDirty();
                    }
                }
            } else if (in.getCount() == 1) {
                try (Transaction tx = Transaction.openOuter()) {
                    if (tank.extract(variant, takeDroplets, tx) == takeDroplets) {
                        tx.commit();
                        FluidCellItem1201.setFluid(in, variant, curMb + takeMb);
                        markDirty();
                    }
                }
            }
            return;
        }
        if (tank.getAmount() < FluidConstants.BUCKET) return;
        ItemStack filled;
        if (com.ic2port.fabric.v114.util.Misc116.isOf(in, Items.BUCKET)) {
            Item bucketItem = Reg119.FLUID.getId(variant.getFluid()).toString().equals("ic2port:milk")
                    ? Items.MILK_BUCKET
                    : variant.getFluid().getBucketItem();
            if (bucketItem == Items.AIR) return;
            filled = new ItemStack(bucketItem);
        } else {
            boolean isEmptyCell = com.ic2port.fabric.v114.util.Misc116.isOf(in, ModItems1201.byId("empty_cell"));
            if (!isEmptyCell) return;
            filled = FluidCellItem1201.filledCell(variant);
            if (filled.isEmpty()) return;
        }
        if (!out.isEmpty() && (!com.ic2port.fabric.v114.util.Misc116.canCombine(out, filled) || out.getCount() >= out.getMaxCount())) return;
        try (Transaction tx = Transaction.openOuter()) {
            if (tank.extract(variant, FluidConstants.BUCKET, tx) == FluidConstants.BUCKET) {
                tx.commit();
                in.decrement(1);
                if (in.isEmpty()) slots[CELL_INPUT_SLOT] = ItemStack.EMPTY;
                if (out.isEmpty()) slots[CELL_OUTPUT_SLOT] = filled;
                else out.increment(1);
            }
        }
    }

    private void applyUpgrades() {
        int oc = 0;
        int transformers = 0;
        int storage = 0;
        int eject = 0;
        int advEject = 0;
        boolean inverter = false;
        Direction fEjectDir = null;
        for (int i = UPGRADE_START; i < UPGRADE_START + UPGRADE_SLOTS; i++) {
            ItemStack s = slots[i];
            if (s.isEmpty()) continue;
            UpgradeCatalog.UpgradeSpec spec = UpgradeCatalog.find(Reg119.ITEM.getId(s.getItem()).getPath());
            if (spec == null) continue;
            if (spec.type() == UpgradeCatalog.Type.OVERCLOCKER) oc += s.getCount();
            if (spec.type() == UpgradeCatalog.Type.TRANSFORMER) transformers += s.getCount();
            if (spec.type() == UpgradeCatalog.Type.ENERGY_STORAGE) storage += s.getCount();
            if (spec.type() == UpgradeCatalog.Type.FLUID_EJECTOR) {
                eject += s.getCount();
                fEjectDir = UpgradeItem1201.configuredDirection(s, fEjectDir);
            }
            if (spec.type() == UpgradeCatalog.Type.ADVANCED_FLUID_EJECTOR) {
                advEject += s.getCount();
                fEjectDir = UpgradeItem1201.configuredDirection(s, fEjectDir);
            }
            if (spec.type() == UpgradeCatalog.Type.REDSTONE_INVERTER) inverter = true;
        }
        this.overclockLevel = Math.min(4, oc);
        this.energyNode.setTierBonus(Math.min(4, transformers));
        long minCap = Math.max(800L, ProcessingMachineNode.scaledCost(200L, this.overclockLevel));
        this.energyNode.setCapacityBonus((minCap - 800L) + 10_000L * storage);
        this.fluidEjectorRange = advEject > 0 ? 2 : (eject > 0 ? 1 : 0);
        this.fluidEjectDir = fEjectDir;
        this.redstoneInverter = inverter;
    }

    private void ejectFluid(World world) {
        if (fluidEjectorRange == 0 || tank.isResourceBlank() || tank.getAmount() <= 0) return;
        FluidVariant variant = tank.getResource();
        Direction[] dirs = fluidEjectDir != null ? new Direction[]{fluidEjectDir} : Direction.values();
        for (Direction dir : dirs) {
            for (int d = 1; d <= fluidEjectorRange && tank.getAmount() > 0; d++) {
                BlockPos targetPos = pos.offset(dir, d);
                if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, targetPos)) continue;
                com.ic2port.fabric.v114.fluid.compat.Storage<com.ic2port.fabric.v114.fluid.compat.FluidVariant> target = FluidStorage.SIDED.find(world, targetPos, dir.getOpposite());
                if (target == null) continue;
                StorageUtil.move(
                        tank, target, fv -> fv.equals(variant), tank.getAmount(), null);
            }
        }
    }

    public void dropInventory() {
        if (world == null || world.isClient) return;
        for (int i = 0; i < SIZE; i++) {
            if (!slots[i].isEmpty()) ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), slots[i]);
            slots[i] = ItemStack.EMPTY;
        }
    }

    @Override public MinerBlockEntity1201.BufferedEnergyNode energyNode() { return energyNode; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean canEmitTo(Direction side) { return false; }

    @Override public int[] getInvAvailableSlots(Direction side) {
        if (side == null) return new int[0];
        return side == Direction.DOWN ? OUTPUT_SLOTS : INPUT_OUTPUT_SLOTS;
    }
    @Override public boolean canInsertInvStack(int slot, ItemStack stack, Direction dir) {
        return dir != null && dir != Direction.DOWN && slot == CELL_INPUT_SLOT && isValidInvStack(slot, stack);
    }
    @Override public boolean canExtractInvStack(int slot, ItemStack stack, Direction dir) {
        return dir != null && slot == CELL_OUTPUT_SLOT;
    }
    @Override public int getInvSize() { return SIZE; }
    @Override public boolean isInvEmpty() {
        for (ItemStack s : slots) if (!s.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getInvStack(int slot) { return slot >= 0 && slot < SIZE ? slots[slot] : ItemStack.EMPTY; }
    @Override public ItemStack takeInvStack(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0 || slots[slot].isEmpty()) return ItemStack.EMPTY;
        ItemStack removed = slots[slot].split(amount);
        if (slots[slot].isEmpty()) slots[slot] = ItemStack.EMPTY;
        markDirty();
        return removed;
    }
    @Override public ItemStack removeInvStack(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack removed = slots[slot];
        slots[slot] = ItemStack.EMPTY;
        markDirty();
        return removed;
    }
    @Override public void setInvStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        slots[slot] = stack;
        markDirty();
    }
    @Override public boolean canPlayerUseInv(PlayerEntity player) {
        return world != null && player.world == world && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
    @Override public boolean isValidInvStack(int slot, ItemStack stack) {
        if (slot == DISCHARGE_SLOT) {
            return ChargeableItem1201.isDischargeable(stack)
                    && (ChargeableItem1201.capacityOf(stack) <= 0L
                    || ChargeableItem1201.tierOf(stack).level() <= energyNode.tier().level());
        }
        return isSlotValid(slot, stack);
    }

    public static boolean isSlotValid(int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (slot == CELL_INPUT_SLOT) {
            if (com.ic2port.fabric.v114.util.Misc116.isOf(stack, ModItems1201.byId("empty_cell")) || com.ic2port.fabric.v114.util.Misc116.isOf(stack, Items.BUCKET)) return true;
            if (FluidCellItem1201.isUniversalCell(stack)) {
                return FluidCellItem1201.fluid(stack).isBlank() || FluidCellItem1201.amountMb(stack) < 1000;
            }
            return false;
        }
        if (slot == DISCHARGE_SLOT) {
            return ChargeableItem1201.isDischargeable(stack)
                    && (ChargeableItem1201.capacityOf(stack) <= 0L
                    || ChargeableItem1201.tierOf(stack).level() <= VoltageTier.LV.level());
        }
        if (slot >= UPGRADE_START && slot < DISCHARGE_SLOT) {
            return UpgradeCatalog.find(Reg119.ITEM.getId(stack.getItem()).getPath()) != null;
        }
        return false;
    }
    @Override public void clear() {
        for (int i = 0; i < SIZE; i++) slots[i] = ItemStack.EMPTY;
        markDirty();
    }

    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt);
        nbt.putLong("energy", energyNode.stored());
        CompoundTag fluidNbt = new CompoundTag();
        tank.toTag(fluidNbt);
        nbt.put("tank", fluidNbt);
        ListTag list = new ListTag();
        for (ItemStack s : slots) list.add(s.isEmpty() ? new CompoundTag() : s.toTag(new CompoundTag()));
        nbt.put("items", list);
    

        return nbt;

    }

    @Override public void fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        if (nbt.contains("tank")) {
            tank.readNbt(nbt.getCompound("tank"));
            tank.amount = Math.max(0L, Math.min(tank.getCapacity(), tank.amount));
            if (tank.amount == 0L || tank.variant.isBlank()) {
                tank.amount = 0L;
                tank.variant = FluidVariant.blank();
            }
        }
        ListTag list = nbt.getList("items", 10);
        for (int i = 0; i < SIZE; i++) {
            slots[i] = i < list.size() && !list.getCompound(i).isEmpty()
                    ? ItemStack.fromTag(list.getCompound(i)) : ItemStack.EMPTY;
        }
        applyUpgrades();
        energyNode.restore(nbt.getLong("energy"));
    }
}
