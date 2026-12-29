package com.ic2port.fabric.v121.machine;

import com.ic2port.core.energy.EnergyBuffer;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.machine.MachineSpec;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModItems1201;
import com.ic2port.fabric.v121.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v121.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v121.network.Ic2Packets1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.List;
import com.ic2port.fabric.v121.item.ChargeableItem1201;
import com.ic2port.fabric.v121.item.ElectricToolItem1201;
import com.ic2port.fabric.v121.screen.MinerScreenHandler1201;
import net.minecraft.enchantment.Enchantments;

/**
 * Miner and Advanced Miner block entity.
 * Slots: 0 drill, 1 scanner, 2 mining pipes, 3 filler block, 4..12 output, 13..16 filter.
 */
public final class MinerBlockEntity1201 extends BlockEntity
        implements SidedInventory, EnergyNodeProvider1201, Ic2Packets1201.MachineActionHandler {
    public static final int DRILL_SLOT = 0;
    public static final int SCANNER_SLOT = 1;
    public static final int PIPE_SLOT = 2;
    public static final int FILLER_SLOT = 3;
    public static final int OUTPUT_START = 4;
    public static final int OUTPUT_COUNT = 9;
    public static final int FILTER_START = 13;
    public static final int FILTER_COUNT = 15;
    public static final int DISCHARGE_SLOT = 28;
    public static final int SIZE = 29;

    public static final int ACTION_TOGGLE_SILK = 1;
    public static final int ACTION_TOGGLE_BLACKLIST = 2;
    public static final int ACTION_RESET = 3;

    private static final int[] DOWN_SLOTS = {4, 5, 6, 7, 8, 9, 10, 11, 12, 28};
    private static final int[] ALL_SLOTS = {
            0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12,
            13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 26, 27,
            28
    };

    private final String machineId;
    private final MachineSpec spec;
    private final BufferedEnergyNode energyNode;
    private final ItemStack[] slots = new ItemStack[SIZE];
    private int currentY;
    private int advX;
    private int advZ;
    private int advRadius = 16;
    private int cooldown;
    private boolean silkTouch;
    private boolean blacklistFilter = true;

    public MinerBlockEntity1201(BlockPos pos, BlockState state) {
        super(ModBlocks1201.MINER_ENTITY, pos, state);
        this.machineId = ModBlocks1201.minerId(state);
        this.spec = MachineCatalog.find(machineId);
        VoltageTier tier = spec != null ? spec.tier() : VoltageTier.LV;
        long cap = spec != null ? spec.energyCapacity() : 800;
        this.energyNode = new BufferedEnergyNode(tier, cap);
        this.currentY = pos.getY() - 1;
        this.advX = -advRadius;
        this.advZ = -advRadius;
        for (int i = 0; i < SIZE; i++) slots[i] = ItemStack.EMPTY;
    }

    public String machineId() { return machineId; }
    public int currentY() { return currentY; }
    public boolean silkTouch() { return silkTouch; }
    public void setSilkTouch(boolean silk) { this.silkTouch = silk; markDirty(); }
    public boolean blacklistFilter() { return blacklistFilter; }
    public void setBlacklistFilter(boolean blacklist) { this.blacklistFilter = blacklist; markDirty(); }
    public int advRadius() { return advRadius; }
    public void setAdvRadius(int radius) { this.advRadius = Math.max(1, Math.min(32, radius)); resetCursor(); }

    private void resetCursor() {
        this.currentY = pos.getY() - 1;
        this.advX = -advRadius;
        this.advZ = -advRadius;
        markDirty();
    }

    @Override public void handleMachineAction(ServerPlayerEntity player, int actionId, int arg) {
        if (!"advanced_miner".equals(machineId)) return;
        if (actionId == ACTION_TOGGLE_SILK) {
            setSilkTouch(arg >= 0 ? arg > 0 : !silkTouch);
        } else if (actionId == ACTION_TOGGLE_BLACKLIST) {
            setBlacklistFilter(arg >= 0 ? arg > 0 : !blacklistFilter);
        } else if (actionId == ACTION_RESET) {
            resetCursor();
        }
    }

    public static void tick(World world, BlockPos pos, BlockState state, MinerBlockEntity1201 entity) {
        if (world.isClient || !(world instanceof ServerWorld serverWorld)) return;
        WorldEnergyNetworks1201.get(world).networkFor(pos);
        long prevEnergy = entity.energyNode.stored();
        int prevY = entity.currentY;
        int prevX = entity.advX;
        int prevZ = entity.advZ;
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
        boolean active = "advanced_miner".equals(entity.machineId)
                ? entity.tickAdvancedMiner(serverWorld)
                : entity.tickStandardMiner(serverWorld);
        boolean pushed = entity.pushOutputsToAdjacent(world);
        if (state.contains(MinerBlock1201.LIT) && state.get(MinerBlock1201.LIT) != active) {
            world.setBlockState(pos, state.with(MinerBlock1201.LIT, active), Block.NOTIFY_LISTENERS);
        }
        if (dirty || pushed || entity.energyNode.stored() != prevEnergy || entity.currentY != prevY
                || entity.advX != prevX || entity.advZ != prevZ || entity.cooldown != prevCooldown) {
            entity.markDirty();
        }
    }

    private boolean tickStandardMiner(ServerWorld world) {
        ItemStack drill = slots[DRILL_SLOT];
        if (!hasOutputSpace()) return false;
        if (drill.isEmpty()) {
            // Retract pipes when drill is removed
            if (cooldown > 0) { cooldown--; return true; }
            BlockPos checkPipe = new BlockPos(pos.getX(), currentY + 1, pos.getZ());
            if (!canMinePosition(world, checkPipe)) return false;
            Block pipeBlock = Registries.BLOCK.get(Identifier.of("ic2port:mining_pipe"));
            if (currentY < pos.getY() - 1) {
                if (world.getBlockState(checkPipe).isOf(pipeBlock)) {
                    Block fillerBlock = (!slots[FILLER_SLOT].isEmpty() && slots[FILLER_SLOT].getItem() instanceof BlockItem bi
                            && !(bi.getBlock() instanceof net.minecraft.block.BlockEntityProvider)
                            && !com.ic2port.fabric.v121.util.ItemNbt1206.hasNbt(slots[FILLER_SLOT])
                            && !bi.getBlock().equals(pipeBlock)
                            && bi.getBlock().getDefaultState().isFullCube(world, checkPipe)
                            && bi.getBlock().getHardness() >= 0.0f)
                            ? bi.getBlock() : null;
                    BlockState replaceState = Blocks.AIR.getDefaultState();
                    if (fillerBlock != null) {
                        replaceState = fillerBlock.getDefaultState();
                        slots[FILLER_SLOT].decrement(1);
                        if (slots[FILLER_SLOT].isEmpty()) slots[FILLER_SLOT] = ItemStack.EMPTY;
                    }
                    world.setBlockState(checkPipe, replaceState, Block.NOTIFY_ALL);
                    insertOutput(new ItemStack(pipeBlock));
                }
                currentY++;
                cooldown = 10;
                return true;
            }
            return false;
        }
        if (cooldown > 0) {
            cooldown--;
            return true;
        }
        int interval = drillInterval(drill);
        ItemStack scannerStack = slots[SCANNER_SLOT];
        int radius = scannerRadius(scannerStack);
        // Scan current Y slice for mineable ores
        String drillPath = Registries.ITEM.getId(drill.getItem()).getPath();
        boolean highTierDrill = drillPath.contains("diamond") || drillPath.contains("iridium");
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                BlockPos target = new BlockPos(pos.getX() + dx, currentY, pos.getZ() + dz);
                if (!canMinePosition(world, target)) continue;
                BlockState targetState = world.getBlockState(target);
                if (isMineableOre(targetState) /* LOW-MINER */
                        && targetState.getHardness(world, target) >= 0.0f
                        && world.getBlockEntity(target) == null
                        && (highTierDrill || !targetState.isIn(BlockTags.NEEDS_DIAMOND_TOOL))) {
                    if (!consumeOreEnergy(drill, drillCost(drill))) return false;
                    if ((dx != 0 || dz != 0) && !scannerStack.isEmpty()) {
                        ChargeableItem1201.extract(scannerStack, scannerCost(scannerStack));
                    }
                    mineBlock(world, target, targetState, false);
                    cooldown = interval;
                    return true;
                }
            }
        }
        // No ores left at currentY: extend mining pipe down if possible
        if (currentY > world.getBottomY()) {
            BlockPos pipeTarget = new BlockPos(pos.getX(), currentY, pos.getZ());
            if (!canMinePosition(world, pipeTarget)) return false;
            BlockState below = world.getBlockState(pipeTarget);
            Block pipeBlock = Registries.BLOCK.get(Identifier.of("ic2port:mining_pipe"));
            if (below.isOf(pipeBlock)) {
                currentY--;
                return true;
            }
            if (below.getHardness(world, pipeTarget) >= 0 && below.getBlock() != Blocks.SPAWNER
                    && world.getBlockEntity(pipeTarget) == null
                    && !slots[PIPE_SLOT].isEmpty()
                    && slots[PIPE_SLOT].isOf(pipeBlock.asItem())
                    && (highTierDrill || !below.isIn(BlockTags.NEEDS_DIAMOND_TOOL))) {
                if (!below.getFluidState().isEmpty() && !hasAdjacentPump(world, pos)) return false;
                if (!energyNode.tryConsume(20)) return false;
                if (!below.isAir() && !(below.getBlock() instanceof net.minecraft.block.FluidBlock)) {
                    mineBlock(world, pipeTarget, below, false);
                }
                world.setBlockState(pipeTarget, pipeBlock.getDefaultState(), Block.NOTIFY_ALL);
                slots[PIPE_SLOT].decrement(1);
                if (slots[PIPE_SLOT].isEmpty()) slots[PIPE_SLOT] = ItemStack.EMPTY;
                currentY--;
                cooldown = interval;
                return true;
            }
        }
        return false;
    }

    private static boolean hasAdjacentPump(World world, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            BlockPos adj = pos.offset(dir);
            if (world.isChunkLoaded(adj) && world.getBlockEntity(adj) instanceof PumpBlockEntity1201 pump
                    && pump.energyNode().stored() >= 200L && pump.tank().getAmount() < pump.tank().getCapacity()) {
                return true;
            }
        }
        return false;
    }

    private boolean tickAdvancedMiner(ServerWorld world) {
        if (world.isReceivingRedstonePower(pos) || !hasOutputSpace()) return false;
        if (energyNode.stored() < 512) return false;
        if (cooldown > 0) { cooldown--; return true; }
        if (currentY <= world.getBottomY()) return false;
        int effRadius = advancedScannerRadius(slots[SCANNER_SLOT]);
        if (effRadius != advRadius) {
            advRadius = effRadius;
            advX = Math.max(-advRadius, Math.min(advRadius, advX));
            advZ = Math.max(-advRadius, Math.min(advRadius, advZ));
        }
        for (int step = 0; step < 32; step++) {
            BlockPos target = new BlockPos(pos.getX() + advX, currentY, pos.getZ() + advZ);
            advanceCursor();
            if (!canMinePosition(world, target)) continue;
            BlockState targetState = world.getBlockState(target);
            if (!isAdvancedMineable(world, target, targetState)) continue;
            if (!matchesFilter(targetState)) continue;
            if (!energyNode.tryConsume(512)) return false;
            if (effRadius > 16 && !slots[SCANNER_SLOT].isEmpty()) {
                ChargeableItem1201.extract(slots[SCANNER_SLOT], 64L);
            }
            mineBlock(world, target, targetState, silkTouch);
            cooldown = 5;
            return true;
        }
        return energyNode.stored() >= 512;
    }

    public static boolean canMinePosition(ServerWorld world, BlockPos target) {
        return world.isInBuildLimit(target)
                && !com.ic2port.fabric.v121.special.ExplosiveBlock1201.hasClaimModLoaded()
                && world.isChunkLoaded(target)
                && world.getWorldBorder().contains(target)
                && world.canSetBlock(target)
                && !com.ic2port.fabric.v121.special.SpecialMachineBlockEntity1201
                        .isWithinSpawnProtection(world, target);
    }

    private boolean isAdvancedMineable(ServerWorld world, BlockPos target, BlockState state) {
        if (target.equals(pos) || !canMinePosition(world, target) || state.isAir() || !state.getFluidState().isEmpty()) return false;
        if (state.getBlock() == Blocks.SPAWNER || world.getBlockEntity(target) != null) return false;
        return state.getHardness(world, target) >= 0.0f;
    }

    private static int advancedScannerRadius(ItemStack scanner) {
        if (scanner.isEmpty() || ChargeableItem1201.charge(scanner) < 64L) {
            return 16;
        }
        String path = Registries.ITEM.getId(scanner.getItem()).getPath();
        if (path.equals("ov_scanner") || path.equals("advanced_scanner")) return 32;
        return 16;
    }

    private boolean hasOutputSpace() {
        for (int i = OUTPUT_START; i < OUTPUT_START + OUTPUT_COUNT; i++) {
            if (slots[i].isEmpty()) return true;
        }
        return false;
    }

    private void advanceCursor() {
        advX++;
        if (advX > advRadius) {
            advX = -advRadius;
            advZ++;
            if (advZ > advRadius) {
                advZ = -advRadius;
                currentY--;
            }
        }
    }

    private void mineBlock(ServerWorld world, BlockPos target, BlockState targetState, boolean silk) {
        ItemStack drill = slots[DRILL_SLOT];
        String drillPath = drill.isEmpty() ? "" : Registries.ITEM.getId(drill.getItem()).getPath();
        boolean useSilk = silk || (drillPath.contains("iridium")
                && ElectricToolItem1201.isSilkMode(drill));
        Item pickItem = drillPath.contains("iridium") ? Items.NETHERITE_PICKAXE
                : (drillPath.contains("diamond") || "advanced_miner".equals(machineId))
                ? Items.DIAMOND_PICKAXE : Items.IRON_PICKAXE;
        ItemStack virtualTool = new ItemStack(pickItem);
        if (useSilk) {
            world.getRegistryManager().getOptionalWrapper(net.minecraft.registry.RegistryKeys.ENCHANTMENT)
                    .flatMap(w -> w.getOptional(Enchantments.SILK_TOUCH))
                    .ifPresent(e -> virtualTool.addEnchantment(e, 1));
        } else if (drillPath.contains("iridium")) {
            world.getRegistryManager().getOptionalWrapper(net.minecraft.registry.RegistryKeys.ENCHANTMENT)
                    .flatMap(w -> w.getOptional(Enchantments.FORTUNE))
                    .ifPresent(e -> virtualTool.addEnchantment(e, 3));
        }
        List<ItemStack> drops = Block.getDroppedStacks(targetState, world, target,
                world.getBlockEntity(target), null, virtualTool);
        for (ItemStack drop : drops) {
            insertOutput(drop);
        }
        world.setBlockState(target, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL);
    }

    private boolean matchesFilter(BlockState state) {
        boolean hasFilter = false;
        Item blockItem = state.getBlock().asItem();
        for (int i = FILTER_START; i < FILTER_START + FILTER_COUNT; i++) {
            if (slots[i].isEmpty()) continue;
            hasFilter = true;
            if (slots[i].isOf(blockItem)) return !blacklistFilter;
        }
        if (!hasFilter) {
            return blacklistFilter && isMineableOre(state);
        }
        return blacklistFilter && isMineableOre(state);
    }

    public static boolean isMineableOre(BlockState state) {
        if (state.isAir() || state.getBlock() == Blocks.BEDROCK || state.getBlock() == Blocks.SPAWNER) return false;
        if (state.isIn(BlockTags.COAL_ORES) || state.isIn(BlockTags.IRON_ORES)
                || state.isIn(BlockTags.GOLD_ORES) || state.isIn(BlockTags.COPPER_ORES)
                || state.isIn(BlockTags.DIAMOND_ORES) || state.isIn(BlockTags.EMERALD_ORES)
                || state.isIn(BlockTags.LAPIS_ORES) || state.isIn(BlockTags.REDSTONE_ORES)) {
            return true;
        }
        String path = Registries.BLOCK.getId(state.getBlock()).getPath();
        return path.endsWith("_ore") || path.startsWith("ore_") || path.equals("ancient_debris");
    }

    private static int drillInterval(ItemStack drill) {
        String path = Registries.ITEM.getId(drill.getItem()).getPath();
        if (path.contains("iridium")) return 4;
        if (path.contains("diamond")) return 10;
        return 20;
    }

    private static long scannerCost(ItemStack scanner) {
        if (scanner.isEmpty()) return 0L;
        String path = Registries.ITEM.getId(scanner.getItem()).getPath();
        if (path.equals("ov_scanner") || path.equals("advanced_scanner")) return 250L;
        if (path.equals("od_scanner")) return 50L;
        return 0L;
    }

    private static int scannerRadius(ItemStack scanner) {
        long cost = scannerCost(scanner);
        if (cost <= 0L || ChargeableItem1201.charge(scanner) < cost) return 0;
        String path = Registries.ITEM.getId(scanner.getItem()).getPath();
        if (path.equals("ov_scanner") || path.equals("advanced_scanner")) return 4;
        if (path.equals("od_scanner")) return 2;
        return 0;
    }

    private static long drillCost(ItemStack drill) {
        if (drill.isEmpty()) return 60L;
        String path = Registries.ITEM.getId(drill.getItem()).getPath();
        if (path.contains("iridium")) return 200L;
        if (path.contains("diamond")) return 100L;
        return 60L;
    }

    private boolean consumeOreEnergy(ItemStack drill, long cost) {
        if (energyNode.tryConsume(cost)) return true;
        if (!drill.isEmpty() && ChargeableItem1201.charge(drill) >= cost) {
            return ChargeableItem1201.extract(drill, cost) == cost;
        }
        return false;
    }

    public void insertOutput(ItemStack stack) {
        if (stack.isEmpty()) return;
        ItemStack remaining = stack.copy();
        for (int i = OUTPUT_START; i < OUTPUT_START + OUTPUT_COUNT && !remaining.isEmpty(); i++) {
            if (!slots[i].isEmpty() && ItemStack.areItemsAndComponentsEqual(slots[i], remaining)) {
                int space = slots[i].getMaxCount() - slots[i].getCount();
                if (space > 0) {
                    int add = Math.min(space, remaining.getCount());
                    slots[i].increment(add);
                    remaining.decrement(add);
                }
            }
        }
        for (int i = OUTPUT_START; i < OUTPUT_START + OUTPUT_COUNT && !remaining.isEmpty(); i++) {
            if (slots[i].isEmpty()) {
                slots[i] = remaining.copy();
                remaining = ItemStack.EMPTY;
            }
        }
        if (!remaining.isEmpty() && world != null) {
            ItemScatterer.spawn(world, pos.getX(), pos.getY() + 1, pos.getZ(), remaining);
        }
    }

    private boolean pushOutputsToAdjacent(World world) {
        boolean movedAny = false;
        for (Direction dir : Direction.values()) {
            BlockPos adjPos = pos.offset(dir);
            if (!world.isChunkLoaded(adjPos)) continue;
            Inventory inv = net.minecraft.block.entity.HopperBlockEntity.getInventoryAt(world, adjPos);
            if (inv == null) continue;
            Direction targetSide = dir.getOpposite();
            int[] targetSlots;
            if (inv instanceof SidedInventory sided) {
                targetSlots = sided.getAvailableSlots(targetSide);
            } else {
                targetSlots = new int[inv.size()];
                for (int s = 0; s < targetSlots.length; s++) targetSlots[s] = s;
            }
            for (int i = OUTPUT_START; i < OUTPUT_START + OUTPUT_COUNT; i++) {
                if (slots[i].isEmpty()) continue;
                for (int s : targetSlots) {
                    if (s < 0 || s >= inv.size() || slots[i].isEmpty()) continue;
                    if (inv instanceof SidedInventory sided && !sided.canInsert(s, slots[i], targetSide)) continue;
                    if (!inv.isValid(s, slots[i])) continue;
                    ItemStack existing = inv.getStack(s);
                    if (existing.isEmpty()) {
                        int move = Math.min(slots[i].getCount(), inv.getMaxCountPerStack());
                        inv.setStack(s, slots[i].split(move));
                        if (slots[i].isEmpty()) slots[i] = ItemStack.EMPTY;
                        inv.markDirty();
                        movedAny = true;
                    } else if (ItemStack.areItemsAndComponentsEqual(existing, slots[i])
                            && existing.getCount() < Math.min(inv.getMaxCountPerStack(), existing.getMaxCount())) {
                        int limit = Math.min(inv.getMaxCountPerStack(), existing.getMaxCount());
                        int move = Math.min(slots[i].getCount(), limit - existing.getCount());
                        existing.increment(move);
                        slots[i].decrement(move);
                        if (slots[i].isEmpty()) slots[i] = ItemStack.EMPTY;
                        inv.markDirty();
                        movedAny = true;
                    }
                }
            }
        }
        return movedAny;
    }

    public int insertIntoSlot(int slot, ItemStack stack) {
        if (stack.isEmpty() || !isValid(slot, stack)) return 0;
        ItemStack current = slots[slot];
        int limit = slot == DRILL_SLOT || slot == SCANNER_SLOT ? 1 : 64;
        if (!current.isEmpty() && !ItemStack.areItemsAndComponentsEqual(current, stack)) return 0;
        int space = limit - (current.isEmpty() ? 0 : current.getCount());
        if (space <= 0) return 0;
        int moved = Math.min(space, stack.getCount());
        if (current.isEmpty()) slots[slot] = stack.copyWithCount(moved);
        else current.increment(moved);
        stack.decrement(moved);
        markDirty();
        return moved;
    }

    public void dropInventory() {
        if (world == null || world.isClient) return;
        for (int i = 0; i < SIZE; i++) {
            if (!slots[i].isEmpty()) ItemScatterer.spawn(world, pos.getX(), pos.getY(), pos.getZ(), slots[i]);
            slots[i] = ItemStack.EMPTY;
        }
    }

    @Override public BufferedEnergyNode energyNode() { return energyNode; }
    @Override public EnergyNetwork.Role energyRole() { return EnergyNetwork.Role.CONSUMER; }
    @Override public boolean canEmitTo(Direction side) { return false; }

    @Override public int[] getAvailableSlots(Direction side) {
        if (side == null) return new int[0];
        return side == Direction.DOWN ? DOWN_SLOTS : ALL_SLOTS;
    }
    @Override public boolean canInsert(int slot, ItemStack stack, Direction dir) {
        return dir != null && dir != Direction.DOWN && ((slot >= 0 && slot < OUTPUT_START) || slot == DISCHARGE_SLOT) && isValid(slot, stack);
    }
    @Override public boolean canExtract(int slot, ItemStack stack, Direction dir) {
        if (dir == null) return false;
        if (slot == DISCHARGE_SLOT) {
            return ChargeableItem1201.consumableEnergyOf(stack) == 0L && ChargeableItem1201.charge(stack) == 0L;
        }
        return slot >= OUTPUT_START && slot < OUTPUT_START + OUTPUT_COUNT;
    }
    @Override public int size() { return SIZE; }
    @Override public boolean isEmpty() {
        for (ItemStack s : slots) if (!s.isEmpty()) return false;
        return true;
    }
    @Override public ItemStack getStack(int slot) { return slot >= 0 && slot < SIZE ? slots[slot] : ItemStack.EMPTY; }
    @Override public ItemStack removeStack(int slot, int amount) {
        if (slot < 0 || slot >= SIZE || amount <= 0 || slots[slot].isEmpty()) return ItemStack.EMPTY;
        ItemStack removed = slots[slot].split(amount);
        if (slots[slot].isEmpty()) slots[slot] = ItemStack.EMPTY;
        markDirty();
        return removed;
    }
    @Override public ItemStack removeStack(int slot) {
        if (slot < 0 || slot >= SIZE) return ItemStack.EMPTY;
        ItemStack removed = slots[slot];
        slots[slot] = ItemStack.EMPTY;
        markDirty();
        return removed;
    }
    @Override public void setStack(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SIZE) return;
        slots[slot] = stack;
        markDirty();
    }
    @Override public boolean canPlayerUse(PlayerEntity player) {
        return world != null && com.ic2port.fabric.v121.util.World121.entityWorld(player) == world && world.getBlockEntity(pos) == this
                && player.squaredDistanceTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
    @Override public boolean isValid(int slot, ItemStack stack) {
        if (slot == DISCHARGE_SLOT) {
            return ChargeableItem1201.isDischargeable(stack)
                    && (ChargeableItem1201.capacityOf(stack) <= 0L
                    || ChargeableItem1201.tierOf(stack).level() <= energyNode.tier().level());
        }
        return MinerScreenHandler1201.isSlotValid(
                slot, stack, "advanced_miner".equals(machineId));
    }
    @Override public void clear() {
        for (int i = 0; i < SIZE; i++) slots[i] = ItemStack.EMPTY;
        markDirty();
    }

    //? if <1.21.6 {
    @Override protected void writeNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.writeNbt(nbt, registryLookup);
        writeIc2Nbt(nbt, registryLookup);
    }
    //? } else {
    /*@Override protected void writeData(net.minecraft.storage.WriteView view) {
        super.writeData(view);
        NbtCompound _ic2Nbt = new NbtCompound();
        writeIc2Nbt(_ic2Nbt, getWorld() != null ? getWorld().getRegistryManager() : com.ic2port.fabric.v121.util.ItemNbt1206.registries());
        com.ic2port.fabric.v121.util.View121.putAll(view, _ic2Nbt);
    }*/
    //? }
    private void writeIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {nbt.putLong("energy", energyNode.stored());
        nbt.putInt("currentY", currentY);
        nbt.putInt("advX", advX);
        nbt.putInt("advZ", advZ);
        nbt.putInt("advRadius", advRadius);
        nbt.putBoolean("silkTouch", silkTouch);
        nbt.putBoolean("blacklistFilter", blacklistFilter);
        NbtList list = new NbtList();
        for (ItemStack s : slots) list.add(s.isEmpty() ? new NbtCompound() : com.ic2port.fabric.v121.util.ItemNbt1206.toNbtAllowEmpty(s, registryLookup));
        nbt.put("items", list);
    }

    //? if <1.21.6 {
    @Override public void readNbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {
        super.readNbt(nbt, registryLookup);
        readIc2Nbt(nbt, registryLookup);
    }
    //? } else {
    /*@Override protected void readData(net.minecraft.storage.ReadView view) {
        super.readData(view);
        readIc2Nbt(com.ic2port.fabric.v121.util.View121.toNbt(view), view.getRegistries());
    }*/
    //? }
    private void readIc2Nbt(NbtCompound nbt, net.minecraft.registry.RegistryWrapper.WrapperLookup registryLookup) {energyNode.restore(com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "energy"));
        currentY = nbt.contains("currentY") ? com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "currentY") : pos.getY() - 1;
        advX = com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "advX");
        advZ = com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "advZ");
        if (nbt.contains("advRadius")) advRadius = Math.max(1, Math.min(32, com.ic2port.fabric.v121.util.Nbt121.getInt(nbt, "advRadius")));
        silkTouch = com.ic2port.fabric.v121.util.Nbt121.getBoolean(nbt, "silkTouch");
        if (nbt.contains("blacklistFilter")) blacklistFilter = com.ic2port.fabric.v121.util.Nbt121.getBoolean(nbt, "blacklistFilter");
        NbtList list = com.ic2port.fabric.v121.util.Nbt121.getList(nbt, "items", 10);
        for (int i = 0; i < SIZE; i++) {
            NbtCompound itemNbt = com.ic2port.fabric.v121.util.Nbt121.listCompound(list, i);
            slots[i] = i < list.size() && !itemNbt.isEmpty()
                    ? com.ic2port.fabric.v121.util.ItemNbt1206.fromNbtOrEmpty(registryLookup, itemNbt) : ItemStack.EMPTY;
        }
    }

    public static final class BufferedEnergyNode implements EnergyNode {
        private final VoltageTier tier;
        private final long baseCapacity;
        private final EnergyBuffer buffer;
        private int tierBonus;

        public BufferedEnergyNode(VoltageTier tier, long capacity) {
            this.tier = tier;
            this.baseCapacity = capacity;
            this.buffer = new EnergyBuffer(capacity);
        }

        public long stored() { return buffer.stored(); }
        public long storedEnergy() { return buffer.stored(); }
        public long capacity() { return buffer.capacity(); }
        public void setCapacityBonus(long bonus) { buffer.setCapacity(baseCapacity + Math.max(0L, bonus)); }
        public void setTierBonus(int bonus) { tierBonus = Math.max(0, Math.min(4, bonus)); }
        public boolean tryConsume(long amount) {
            if (buffer.stored() < amount) return false;
            return buffer.extract(amount) >= amount;
        }
        public void restore(long amount) { buffer.setStored(Math.max(0, Math.min(buffer.capacity(), amount))); }
        @Override public VoltageTier tier() {
            VoltageTier[] tiers = VoltageTier.values();
            return tiers[Math.min(tiers.length - 1, tier.ordinal() + tierBonus)];
        }
        @Override public long packetLimit() {
            VoltageTier[] tiers = VoltageTier.values();
            return tiers[Math.min(tiers.length - 1, tier.ordinal() + tierBonus)].packetLimit();
        }
        @Override public long offer(long requested) { return buffer.extract(Math.min(requested, packetLimit())); }
        @Override public long accept(long offered) { return buffer.insert(Math.min(offered, packetLimit())); }
        @Override public void refund(long amount) { buffer.insert(amount); }
        @Override public long demand() { return Math.max(0L, buffer.capacity() - buffer.stored()); }
    }

    //? if >=1.21.5 {
    /*@Override public void onBlockReplaced(net.minecraft.util.math.BlockPos pos, net.minecraft.block.BlockState oldState) {
        if (world != null && !world.isClient && !oldState.isOf(world.getBlockState(pos).getBlock())) {
            dropInventory();
        }
        super.onBlockReplaced(pos, oldState);
    }*/
    //? }
}
