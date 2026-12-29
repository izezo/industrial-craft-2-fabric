package com.ic2port.fabric.v114.machine;

import com.ic2port.core.energy.EnergyBuffer;
import com.ic2port.core.energy.EnergyNetwork;
import com.ic2port.core.energy.EnergyNode;
import com.ic2port.core.energy.VoltageTier;
import com.ic2port.core.machine.MachineCatalog;
import com.ic2port.core.machine.MachineSpec;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.ModItems1201;
import com.ic2port.fabric.v114.energy.EnergyNodeProvider1201;
import com.ic2port.fabric.v114.energy.WorldEnergyNetworks1201;
import com.ic2port.fabric.v114.network.Ic2Packets1201;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.tag.BlockTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

import java.util.List;
import com.ic2port.fabric.v114.item.ChargeableItem1201;
import com.ic2port.fabric.v114.item.ElectricToolItem1201;
import com.ic2port.fabric.v114.screen.MinerScreenHandler1201;
import net.minecraft.enchantment.Enchantments;

/**
 * Miner and Advanced Miner block entity.
 * Slots: 0 drill, 1 scanner, 2 mining pipes, 3 filler block, 4..12 output, 13..16 filter.
 */
public final class MinerBlockEntity1201 extends BlockEntity implements SidedInventory, EnergyNodeProvider1201, Ic2Packets1201.MachineActionHandler, net.minecraft.util.Tickable{
    @Override public void tick() {
        if (world == null || world.isClient) return;
        tick(world, pos, getCachedState(), this);
    }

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

    private String machineId;
    private MachineSpec spec;
    private BufferedEnergyNode energyNode;
    private final ItemStack[] slots = new ItemStack[SIZE];
    private int currentY;
    private boolean currentYInitialized;
    private int advX;
    private int advZ;
    private int advRadius = 16;
    private int cooldown;
    private boolean silkTouch;
    private boolean blacklistFilter = true;

    private void initFromState(BlockState state) {
        if (state == null) return;
        String nextId = ModBlocks1201.minerId(state);
        if (nextId == null || nextId.equals(this.machineId)) return;
        this.machineId = nextId;
        this.spec = MachineCatalog.find(nextId);
        VoltageTier tier = spec != null ? spec.tier() : VoltageTier.LV;
        long cap = spec != null ? spec.energyCapacity() : 800;
        this.energyNode = new BufferedEnergyNode(tier, cap);
    }

    public MinerBlockEntity1201() { this(ModBlocks1201.blockById("miner").getDefaultState()); }
    public MinerBlockEntity1201(BlockState state) {
        super(ModBlocks1201.MINER_ENTITY);
        initFromState(state);
        this.currentY = Integer.MIN_VALUE;
        this.currentYInitialized = false;
        this.advX = -advRadius;
        this.advZ = -advRadius;
        for (int i = 0; i < SIZE; i++) slots[i] = ItemStack.EMPTY;
    }

    @Override public void setPos(BlockPos pos) {
        super.setPos(pos);
        if (!currentYInitialized && pos != null) {
            this.currentY = pos.getY() - 1;
            this.currentYInitialized = true;
        }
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
        this.currentYInitialized = true;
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
        if (world.isClient || !(world instanceof ServerWorld)) return; ServerWorld serverWorld = (ServerWorld) (world); 
        if (!entity.currentYInitialized) {
            entity.currentY = pos.getY() - 1;
            entity.currentYInitialized = true;
        }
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
            world.setBlockState(pos, state.with(MinerBlock1201.LIT, active), 2);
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
            Block pipeBlock = Reg119.BLOCK.get(new Identifier("ic2port:mining_pipe"));
            if (currentY < pos.getY() - 1) {
                if (com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(checkPipe), pipeBlock)) {
                    Block fillerBlock = null;
                    if (!slots[FILLER_SLOT].isEmpty() && slots[FILLER_SLOT].getItem() instanceof BlockItem) {
                        BlockItem bi = (BlockItem) slots[FILLER_SLOT].getItem();
                        if (!(bi.getBlock() instanceof net.minecraft.block.BlockEntityProvider)
                                && !slots[FILLER_SLOT].hasTag()
                                && !bi.getBlock().equals(pipeBlock)
                                && bi.getBlock().getDefaultState().isSimpleFullBlock(world, checkPipe)
                                && bi.getBlock().getDefaultState().getHardness(world, checkPipe) >= 0.0f) {
                            fillerBlock = bi.getBlock();
                        }
                    }
                    BlockState replaceState = Blocks.AIR.getDefaultState();
                    if (fillerBlock != null) {
                        replaceState = fillerBlock.getDefaultState();
                        slots[FILLER_SLOT].decrement(1);
                        if (slots[FILLER_SLOT].isEmpty()) slots[FILLER_SLOT] = ItemStack.EMPTY;
                    }
                    world.setBlockState(checkPipe, replaceState, 3);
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
        String drillPath = Reg119.ITEM.getId(drill.getItem()).getPath();
        boolean highTierDrill = drillPath.contains("diamond") || drillPath.contains("iridium");
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                BlockPos target = new BlockPos(pos.getX() + dx, currentY, pos.getZ() + dz);
                if (!canMinePosition(world, target)) continue;
                BlockState targetState = world.getBlockState(target);
                if (isMineableOre(targetState) /* LOW-MINER */
                        && targetState.getHardness(world, target) >= 0.0f
                        && world.getBlockEntity(target) == null
                        && (highTierDrill || !com.ic2port.fabric.v114.util.Misc116.needsDiamondTool(targetState))) {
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
        if (currentY > 0) {
            BlockPos pipeTarget = new BlockPos(pos.getX(), currentY, pos.getZ());
            if (!canMinePosition(world, pipeTarget)) return false;
            BlockState below = world.getBlockState(pipeTarget);
            Block pipeBlock = Reg119.BLOCK.get(new Identifier("ic2port:mining_pipe"));
            if (com.ic2port.fabric.v114.util.Misc116.isOf(below, pipeBlock)) {
                currentY--;
                return true;
            }
            if (below.getHardness(world, pipeTarget) >= 0 && below.getBlock() != Blocks.SPAWNER
                    && world.getBlockEntity(pipeTarget) == null
                    && !slots[PIPE_SLOT].isEmpty()
                    && com.ic2port.fabric.v114.util.Misc116.isOf(slots[PIPE_SLOT], pipeBlock.asItem())
                    && (highTierDrill || !com.ic2port.fabric.v114.util.Misc116.needsDiamondTool(below))) {
                if (!below.getFluidState().isEmpty() && !hasAdjacentPump(world, pos)) return false;
                if (!energyNode.tryConsume(20)) return false;
                if (!below.isAir() && !(below.getBlock() instanceof net.minecraft.block.FluidBlock)) {
                    mineBlock(world, pipeTarget, below, false);
                }
                world.setBlockState(pipeTarget, pipeBlock.getDefaultState(), 3);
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
            if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adj) && world.getBlockEntity(adj) instanceof PumpBlockEntity1201) {
                PumpBlockEntity1201 pump = (PumpBlockEntity1201) world.getBlockEntity(adj);
                if (pump.energyNode().stored() >= 200L && pump.tank().getAmount() < pump.tank().getCapacity()) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean tickAdvancedMiner(ServerWorld world) {
        if (world.isReceivingRedstonePower(pos) || !hasOutputSpace()) return false;
        if (energyNode.stored() < 512) return false;
        if (cooldown > 0) { cooldown--; return true; }
        if (currentY <= 0) return false;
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
        return !net.minecraft.world.World.isHeightInvalid(target)
                && !com.ic2port.fabric.v114.special.ExplosiveBlock1201.hasClaimModLoaded()
                && com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, target)
                && world.getWorldBorder().contains(target)
                && world.canSetBlock(target)
                && !com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201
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
        String path = Reg119.ITEM.getId(scanner.getItem()).getPath();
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
        String drillPath = drill.isEmpty() ? "" : Reg119.ITEM.getId(drill.getItem()).getPath();
        boolean useSilk = silk || (drillPath.contains("iridium")
                && ElectricToolItem1201.isSilkMode(drill));
        Item pickItem = drillPath.contains("iridium") ? Items.DIAMOND_PICKAXE
                : (drillPath.contains("diamond") || "advanced_miner".equals(machineId))
                ? Items.DIAMOND_PICKAXE : Items.IRON_PICKAXE;
        ItemStack virtualTool = new ItemStack(pickItem);
        if (useSilk) {
            virtualTool.addEnchantment(Enchantments.SILK_TOUCH, 1);
        } else if (drillPath.contains("iridium")) {
            virtualTool.addEnchantment(Enchantments.FORTUNE, 3);
        }
        List<ItemStack> drops = com.ic2port.fabric.v114.util.Misc116.getDroppedStacks(targetState, world, target,
                world.getBlockEntity(target), null, virtualTool);
        for (ItemStack drop : drops) {
            insertOutput(drop);
        }
        world.setBlockState(target, Blocks.AIR.getDefaultState(), 3);
    }

    private boolean matchesFilter(BlockState state) {
        boolean hasFilter = false;
        Item blockItem = state.getBlock().asItem();
        for (int i = FILTER_START; i < FILTER_START + FILTER_COUNT; i++) {
            if (slots[i].isEmpty()) continue;
            hasFilter = true;
            if (com.ic2port.fabric.v114.util.Misc116.isOf(slots[i], blockItem)) return !blacklistFilter;
        }
        if (!hasFilter) {
            return blacklistFilter && isMineableOre(state);
        }
        return blacklistFilter && isMineableOre(state);
    }

    public static boolean isMineableOre(BlockState state) {
        if (state.isAir() || state.getBlock() == Blocks.BEDROCK || state.getBlock() == Blocks.SPAWNER) return false;
        if (state.matches(com.ic2port.fabric.v114.recipe.TagRecipeResolver1201.blockTag("c", "ores/coal")) || state.matches(com.ic2port.fabric.v114.recipe.TagRecipeResolver1201.blockTag("c", "ores/iron"))
                || state.matches(com.ic2port.fabric.v114.recipe.TagRecipeResolver1201.blockTag("c", "ores/gold")) || state.matches(com.ic2port.fabric.v114.recipe.TagRecipeResolver1201.blockTag("c", "ores/copper"))
                || state.matches(com.ic2port.fabric.v114.recipe.TagRecipeResolver1201.blockTag("c", "ores/diamond")) || state.matches(com.ic2port.fabric.v114.recipe.TagRecipeResolver1201.blockTag("c", "ores/emerald"))
                || state.matches(com.ic2port.fabric.v114.recipe.TagRecipeResolver1201.blockTag("c", "ores/lapis")) || state.matches(com.ic2port.fabric.v114.recipe.TagRecipeResolver1201.blockTag("c", "ores/redstone"))) {
            return true;
        }
        String path = Reg119.BLOCK.getId(state.getBlock()).getPath();
        return path.endsWith("_ore") || path.startsWith("ore_") || path.equals("ancient_debris");
    }

    private static int drillInterval(ItemStack drill) {
        String path = Reg119.ITEM.getId(drill.getItem()).getPath();
        if (path.contains("iridium")) return 4;
        if (path.contains("diamond")) return 10;
        return 20;
    }

    private static long scannerCost(ItemStack scanner) {
        if (scanner.isEmpty()) return 0L;
        String path = Reg119.ITEM.getId(scanner.getItem()).getPath();
        if (path.equals("ov_scanner") || path.equals("advanced_scanner")) return 250L;
        if (path.equals("od_scanner")) return 50L;
        return 0L;
    }

    private static int scannerRadius(ItemStack scanner) {
        long cost = scannerCost(scanner);
        if (cost <= 0L || ChargeableItem1201.charge(scanner) < cost) return 0;
        String path = Reg119.ITEM.getId(scanner.getItem()).getPath();
        if (path.equals("ov_scanner") || path.equals("advanced_scanner")) return 4;
        if (path.equals("od_scanner")) return 2;
        return 0;
    }

    private static long drillCost(ItemStack drill) {
        if (drill.isEmpty()) return 60L;
        String path = Reg119.ITEM.getId(drill.getItem()).getPath();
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
            if (!slots[i].isEmpty() && com.ic2port.fabric.v114.util.Misc116.canCombine(slots[i], remaining)) {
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
            if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adjPos)) continue;
            Inventory inv = net.minecraft.block.entity.HopperBlockEntity.getInventoryAt(world, adjPos);
            if (inv == null) continue;
            Direction targetSide = dir.getOpposite();
            int[] targetSlots;
            if (inv instanceof SidedInventory) { SidedInventory sided = (SidedInventory) (inv); 
                targetSlots = sided.getInvAvailableSlots(targetSide);
            } else {
                targetSlots = new int[inv.getInvSize()];
                for (int s = 0; s < targetSlots.length; s++) targetSlots[s] = s;
            }
            for (int i = OUTPUT_START; i < OUTPUT_START + OUTPUT_COUNT; i++) {
                if (slots[i].isEmpty()) continue;
                for (int s : targetSlots) {
                    if (s < 0 || s >= inv.getInvSize() || slots[i].isEmpty()) continue;
                    if (inv instanceof SidedInventory && !((SidedInventory) (inv)).canInsertInvStack(s, slots[i], targetSide)) { SidedInventory sided = (SidedInventory) (inv); continue; }
                    if (!inv.isValidInvStack(s, slots[i])) continue;
                    ItemStack existing = inv.getInvStack(s);
                    if (existing.isEmpty()) {
                        int move = Math.min(slots[i].getCount(), inv.getInvMaxStackAmount());
                        inv.setInvStack(s, slots[i].split(move));
                        if (slots[i].isEmpty()) slots[i] = ItemStack.EMPTY;
                        inv.markDirty();
                        movedAny = true;
                    } else if (com.ic2port.fabric.v114.util.Misc116.canCombine(existing, slots[i])
                            && existing.getCount() < Math.min(inv.getInvMaxStackAmount(), existing.getMaxCount())) {
                        int limit = Math.min(inv.getInvMaxStackAmount(), existing.getMaxCount());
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
        if (stack.isEmpty() || !isValidInvStack(slot, stack)) return 0;
        ItemStack current = slots[slot];
        int limit = slot == DRILL_SLOT || slot == SCANNER_SLOT ? 1 : 64;
        if (!current.isEmpty() && !com.ic2port.fabric.v114.util.Misc116.canCombine(current, stack)) return 0;
        int space = limit - (current.isEmpty() ? 0 : current.getCount());
        if (space <= 0) return 0;
        int moved = Math.min(space, stack.getCount());
        if (current.isEmpty()) slots[slot] = com.ic2port.fabric.v114.util.Misc119.copyWithCount(stack, moved);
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

    @Override public int[] getInvAvailableSlots(Direction side) {
        if (side == null) return new int[0];
        return side == Direction.DOWN ? DOWN_SLOTS : ALL_SLOTS;
    }
    @Override public boolean canInsertInvStack(int slot, ItemStack stack, Direction dir) {
        return dir != null && dir != Direction.DOWN && ((slot >= 0 && slot < OUTPUT_START) || slot == DISCHARGE_SLOT) && isValidInvStack(slot, stack);
    }
    @Override public boolean canExtractInvStack(int slot, ItemStack stack, Direction dir) {
        if (dir == null) return false;
        if (slot == DISCHARGE_SLOT) {
            return ChargeableItem1201.consumableEnergyOf(stack) == 0L && ChargeableItem1201.charge(stack) == 0L;
        }
        return slot >= OUTPUT_START && slot < OUTPUT_START + OUTPUT_COUNT;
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
        return MinerScreenHandler1201.isSlotValid(
                slot, stack, "advanced_miner".equals(machineId));
    }
    @Override public void clear() {
        for (int i = 0; i < SIZE; i++) slots[i] = ItemStack.EMPTY;
        markDirty();
    }

    @Override public CompoundTag toTag(CompoundTag nbt) {
        super.toTag(nbt);
        if (machineId != null) nbt.putString("machine", machineId);
        nbt.putLong("energy", energyNode.stored());
        nbt.putInt("currentY", currentY);
        nbt.putInt("advX", advX);
        nbt.putInt("advZ", advZ);
        nbt.putInt("advRadius", advRadius);
        nbt.putBoolean("silkTouch", silkTouch);
        nbt.putBoolean("blacklistFilter", blacklistFilter);
        ListTag list = new ListTag();
        for (ItemStack s : slots) list.add(s.isEmpty() ? new CompoundTag() : s.toTag(new CompoundTag()));
        nbt.put("items", list);
    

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
        if (nbt.contains("currentY")) {
            currentY = nbt.getInt("currentY");
            currentYInitialized = true;
        } else if (pos != null && !BlockPos.ORIGIN.equals(pos)) {
            currentY = pos.getY() - 1;
            currentYInitialized = true;
        }
        advX = nbt.getInt("advX");
        advZ = nbt.getInt("advZ");
        if (nbt.contains("advRadius")) advRadius = Math.max(1, Math.min(32, nbt.getInt("advRadius")));
        silkTouch = nbt.getBoolean("silkTouch");
        if (nbt.contains("blacklistFilter")) blacklistFilter = nbt.getBoolean("blacklistFilter");
        ListTag list = nbt.getList("items", 10);
        for (int i = 0; i < SIZE; i++) {
            slots[i] = i < list.size() && !list.getCompound(i).isEmpty()
                    ? ItemStack.fromTag(list.getCompound(i)) : ItemStack.EMPTY;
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
}
