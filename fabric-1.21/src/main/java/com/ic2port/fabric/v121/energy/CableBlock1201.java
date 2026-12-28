package com.ic2port.fabric.v121.energy;

import com.ic2port.core.energy.CableSpec;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.special.CableAppearance1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.Waterloggable;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import com.ic2port.fabric.v121.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v121.special.SpecialMachineBlockEntity1201;

/**
 * EU cable supporting 6-way connections, detector redstone output, and splitter
 * redstone cutoff.
 */
public final class CableBlock1201 extends ModelBlockWithEntity1201 implements Waterloggable {
    public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;
    /** Indexed by {@link Direction#ordinal()}: DOWN, UP, NORTH, SOUTH, WEST, EAST. */
    public static final BooleanProperty[] CONNECTIONS = {
            Properties.DOWN, Properties.UP, Properties.NORTH,
            Properties.SOUTH, Properties.WEST, Properties.EAST
    };
    private static final VoxelShape CORE_SHAPE = Block.createCuboidShape(6.0, 6.0, 6.0, 10.0, 10.0, 10.0);
    private static final VoxelShape[] ARM_SHAPES = {
            Block.createCuboidShape(6.0, 0.0, 6.0, 10.0, 6.0, 10.0),   // DOWN
            Block.createCuboidShape(6.0, 10.0, 6.0, 10.0, 16.0, 10.0), // UP
            Block.createCuboidShape(6.0, 6.0, 0.0, 10.0, 10.0, 6.0),   // NORTH
            Block.createCuboidShape(6.0, 6.0, 10.0, 10.0, 10.0, 16.0), // SOUTH
            Block.createCuboidShape(0.0, 6.0, 6.0, 6.0, 10.0, 10.0),   // WEST
            Block.createCuboidShape(10.0, 6.0, 6.0, 16.0, 10.0, 10.0)  // EAST
    };
    private static final VoxelShape[] SHAPES = buildShapes();

    private static VoxelShape[] buildShapes() {
        VoxelShape[] table = new VoxelShape[64];
        for (int mask = 0; mask < 64; mask++) {
            VoxelShape shape = CORE_SHAPE;
            for (int bit = 0; bit < 6; bit++) {
                if ((mask & (1 << bit)) != 0) shape = VoxelShapes.union(shape, ARM_SHAPES[bit]);
            }
            table[mask] = shape;
        }
        return table;
    }

    private static final java.util.WeakHashMap<World, java.util.Map<BlockPos, Long>> SPLITTER_LAST_TOGGLE =
            new java.util.WeakHashMap<>();

    private final CableSpec spec;

    public CableBlock1201(CableSpec spec, Settings settings) {
        super(settings.requiresTool());
        this.spec = spec;
        BlockState def = getStateManager().getDefaultState().with(WATERLOGGED, false);
        for (BooleanProperty property : CONNECTIONS) def = def.with(property, false);
        setDefaultState(def);
    }

    public CableSpec spec() { return spec; }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (world != null && world.getBlockEntity(pos) instanceof CableAppearance1201 app && (app.cover != null || app.foamed)) {
            return VoxelShapes.fullCube();
        }
        int mask = 0;
        for (int i = 0; i < CONNECTIONS.length; i++) {
            if (state.get(CONNECTIONS[i])) mask |= 1 << i;
        }
        return SHAPES[mask];
    }

    @Override public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (world != null && world.getBlockEntity(pos) instanceof CableAppearance1201 app && (app.cover != null || app.foamed)) {
            return VoxelShapes.fullCube();
        }
        return getOutlineShape(state, world, pos, context);
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new CableAppearance1201(pos, state);
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        for (BooleanProperty property : CONNECTIONS) builder.add(property);
        builder.add(WATERLOGGED);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        boolean water = context.getWorld().getFluidState(context.getBlockPos()).getFluid() == Fluids.WATER;
        return withConnections(getDefaultState(), context.getWorld(), context.getBlockPos()).with(WATERLOGGED, water);
    }

    @Override public FluidState getFluidState(BlockState state) {
        return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
    }

    //? if <1.21.5 {
    @Override public boolean canFillWithFluid(@org.jetbrains.annotations.Nullable net.minecraft.entity.player.PlayerEntity player, BlockView world, BlockPos pos, BlockState state, Fluid fluid) {
        if (world.getBlockEntity(pos) instanceof CableAppearance1201 app && (app.cover != null || app.foamed)) {
            return false;
        }
        return Waterloggable.super.canFillWithFluid(player, world, pos, state, fluid);
    }
    //? } else {
    /*@Override public boolean canFillWithFluid(@org.jetbrains.annotations.Nullable net.minecraft.entity.LivingEntity player, BlockView world, BlockPos pos, BlockState state, Fluid fluid) {
        if (world.getBlockEntity(pos) instanceof CableAppearance1201 app && (app.cover != null || app.foamed)) {
            return false;
        }
        return Waterloggable.super.canFillWithFluid(player, world, pos, state, fluid);
    }*/
    //? }

    @Override public boolean tryFillWithFluid(WorldAccess world, BlockPos pos, BlockState state, FluidState fluidState) {
        if (!canFillWithFluid(null, world, pos, state, fluidState.getFluid())) {
            return false;
        }
        return Waterloggable.super.tryFillWithFluid(world, pos, state, fluidState);
    }

    //? if <1.21.2 {
    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (state.get(WATERLOGGED)) world.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }
    //? } else {
    /*@Override public BlockState getStateForNeighborUpdate(BlockState state, net.minecraft.world.WorldView world,
            net.minecraft.world.tick.ScheduledTickView tickView, BlockPos pos, Direction direction, BlockPos neighborPos,
            BlockState neighborState, net.minecraft.util.math.random.Random random) {
        if (state.get(WATERLOGGED)) tickView.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }*/
    //? }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos,
            BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && !oldState.isOf(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    //? if <1.21.2 {
    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
    }
    //? } else {
    /*@Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, net.minecraft.world.block.WireOrientation wireOrientation, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }*/
    //? }
    private void ic2port$neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        if (world.isClient) return;
        BlockState updated = withConnections(state, world, pos);
        if (updated != state) world.setBlockState(pos, updated, Block.NOTIFY_LISTENERS);
        if (spec == CableTypes.SPLITTER) {
            int nowPowered = world.isReceivingRedstonePower(pos) ? 1 : 0;
            if (world.getBlockEntity(pos) instanceof CableAppearance1201 ca) {
                if (ca.lastSplitterPowered != nowPowered) {
                    long now = world.getTime();
                    java.util.Map<BlockPos, Long> map = SPLITTER_LAST_TOGGLE.computeIfAbsent(world, w -> new java.util.HashMap<>());
                    if (map.size() > 4096) map.clear();
                    Long prev = map.get(pos);
                    if (prev != null && now >= prev && now - prev < 4L) {
                        world.scheduleBlockTick(pos, this, 4);
                        return;
                    }
                    map.put(pos.toImmutable(), now);
                    ca.lastSplitterPowered = nowPowered;
                    EnergyNetworkHooks1201.invalidate(world, pos);
                }
            } else {
                EnergyNetworkHooks1201.invalidate(world, pos);
            }
        }
    }

    @Override public void scheduledTick(BlockState state, net.minecraft.server.world.ServerWorld world,
            BlockPos pos, net.minecraft.util.math.random.Random random) {
        if (spec != CableTypes.SPLITTER) return;
        int nowPowered = world.isReceivingRedstonePower(pos) ? 1 : 0;
        if (world.getBlockEntity(pos) instanceof CableAppearance1201 ca && ca.lastSplitterPowered != nowPowered) {
            java.util.Map<BlockPos, Long> map = SPLITTER_LAST_TOGGLE.computeIfAbsent(world, w -> new java.util.HashMap<>());
            map.put(pos.toImmutable(), world.getTime());
            ca.lastSplitterPowered = nowPowered;
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    //? if <1.21.5 {
    @Override public void onStateReplaced(BlockState state, World world, BlockPos pos,
            BlockState newState, boolean moved) {
        if (spec == CableTypes.SPLITTER && !state.isOf(newState.getBlock()) && !world.isClient) {
            java.util.Map<BlockPos, Long> map = SPLITTER_LAST_TOGGLE.get(world);
            if (map != null) map.remove(pos);
        }
        if (spec == CableTypes.DETECTOR && !state.isOf(newState.getBlock()) && !world.isClient) {
            for (Direction d : Direction.values()) {
                BlockPos adj = pos.offset(d);
                if (world.isChunkLoaded(adj)) world.updateNeighborsAlways(adj, this);
            }
        }
        super.onStateReplaced(state, world, pos, newState, moved);
        if (!state.isOf(newState.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }
    //? } else {
    /*@Override public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        if (spec == CableTypes.SPLITTER && !world.getBlockState(pos).isOf(state.getBlock())) {
            java.util.Map<BlockPos, Long> map = SPLITTER_LAST_TOGGLE.get(world);
            if (map != null) map.remove(pos);
        }
        if (spec == CableTypes.DETECTOR && !world.getBlockState(pos).isOf(state.getBlock())) {
            for (Direction d : Direction.values()) {
                BlockPos adj = pos.offset(d);
                if (world.isChunkLoaded(adj)) com.ic2port.fabric.v121.util.World121.updateNeighborsAlways(world, adj, this);
            }
        }
        super.onStateReplaced(state, world, pos, moved);
        if (!world.getBlockState(pos).isOf(state.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }*/
    //? }

    @Override public boolean emitsRedstonePower(BlockState state) {
        return spec == CableTypes.DETECTOR;
    }

    @Override public int getWeakRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
        if (spec != CableTypes.DETECTOR) return 0;
        return world.getBlockEntity(pos) instanceof CableAppearance1201 cable && cable.poweredTicks > 0 ? 15 : 0;
    }

    @Override public int getStrongRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
        return getWeakRedstonePower(state, world, pos, direction);
    }

    public static void refreshConnections(World world, BlockPos pos) {
        if (world == null || world.isClient) return;
        BlockState cur = world.getBlockState(pos);
        if (cur.getBlock() instanceof CableBlock1201) {
            BlockState updated = withConnections(cur, world, pos);
            if (updated != cur) world.setBlockState(pos, updated, Block.NOTIFY_ALL);
        }
        for (Direction d : Direction.values()) {
            BlockPos adj = pos.offset(d);
            if (!world.isChunkLoaded(adj)) continue;
            BlockState adjState = world.getBlockState(adj);
            if (adjState.getBlock() instanceof CableBlock1201) {
                BlockState next = withConnections(adjState, world, adj);
                if (next != adjState) world.setBlockState(adj, next, Block.NOTIFY_ALL);
            }
        }
    }

    public static boolean colorsCompatible(World world, BlockPos a, BlockPos b) {
        if (world == null || !world.isChunkLoaded(a) || !world.isChunkLoaded(b)) return true;
        if (world.getBlockEntity(a) instanceof CableAppearance1201 ca
                && world.getBlockEntity(b) instanceof CableAppearance1201 cb) {
            return ca.color == 0xffffff || cb.color == 0xffffff || ca.color == cb.color;
        }
        return true;
    }

    private static BlockState withConnections(BlockState state, World world, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            state = state.with(CONNECTIONS[direction.ordinal()], connectsTo(world, pos, pos.offset(direction)));
        }
        return state;
    }

    private static boolean connectsTo(World world, BlockPos from, BlockPos neighbor) {
        if (!world.isChunkLoaded(neighbor)) return false;
        BlockEntity entity = world.getBlockEntity(neighbor);
        if (entity instanceof SpecialMachineBlockEntity1201 sp
                && (sp.isSafe() || sp.isTrade() || sp.isWirelessTrade())) {
            return false;
        }
        if (entity instanceof EnergyNodeProvider1201 provider) {
            for (Direction dir : Direction.values()) {
                if (neighbor.offset(dir).equals(from)) {
                    return provider.canEmitTo(dir) || provider.canAcceptFrom(dir);
                }
            }
            return true;
        }
        return ModBlocks1201.cableSpec(world.getBlockState(neighbor)) != null && colorsCompatible(world, from, neighbor);
    }
}
