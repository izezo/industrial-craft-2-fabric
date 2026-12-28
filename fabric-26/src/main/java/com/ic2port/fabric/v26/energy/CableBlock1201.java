package com.ic2port.fabric.v26.energy;

import com.ic2port.core.energy.CableSpec;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.special.CableAppearance1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.special.SpecialMachineBlockEntity1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * EU cable supporting 6-way connections, detector redstone output, and splitter
 * redstone cutoff.
 */
public final class CableBlock1201 extends ModelBlockWithEntity1201 implements SimpleWaterloggedBlock {
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** Indexed by {@link Direction#ordinal()}: DOWN, UP, NORTH, SOUTH, WEST, EAST. */
    public static final BooleanProperty[] CONNECTIONS = {
            BlockStateProperties.DOWN, BlockStateProperties.UP, BlockStateProperties.NORTH,
            BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.EAST
    };
    private static final VoxelShape CORE_SHAPE = Block.box(6.0, 6.0, 6.0, 10.0, 10.0, 10.0);
    private static final VoxelShape[] ARM_SHAPES = {
            Block.box(6.0, 0.0, 6.0, 10.0, 6.0, 10.0),   // DOWN
            Block.box(6.0, 10.0, 6.0, 10.0, 16.0, 10.0), // UP
            Block.box(6.0, 6.0, 0.0, 10.0, 10.0, 6.0),   // NORTH
            Block.box(6.0, 6.0, 10.0, 10.0, 10.0, 16.0), // SOUTH
            Block.box(0.0, 6.0, 6.0, 6.0, 10.0, 10.0),   // WEST
            Block.box(10.0, 6.0, 6.0, 16.0, 10.0, 10.0)  // EAST
    };
    private static final VoxelShape[] SHAPES = buildShapes();

    private static VoxelShape[] buildShapes() {
        VoxelShape[] table = new VoxelShape[64];
        for (int mask = 0; mask < 64; mask++) {
            VoxelShape shape = CORE_SHAPE;
            for (int bit = 0; bit < 6; bit++) {
                if ((mask & (1 << bit)) != 0) shape = Shapes.or(shape, ARM_SHAPES[bit]);
            }
            table[mask] = shape;
        }
        return table;
    }

    private static final java.util.WeakHashMap<Level, java.util.Map<BlockPos, Long>> SPLITTER_LAST_TOGGLE =
            new java.util.WeakHashMap<>();

    private final CableSpec spec;

    public CableBlock1201(CableSpec spec, Properties settings) {
        super(settings.requiresCorrectToolForDrops());
        this.spec = spec;
        BlockState def = getStateDefinition().any().setValue(WATERLOGGED, false);
        for (BooleanProperty property : CONNECTIONS) def = def.setValue(property, false);
        registerDefaultState(def);
    }

    public CableSpec spec() { return spec; }

    @Override public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        if (world != null && world.getBlockEntity(pos) instanceof CableAppearance1201 app && (app.cover != null || app.foamed)) {
            return Shapes.block();
        }
        int mask = 0;
        for (int i = 0; i < CONNECTIONS.length; i++) {
            if (state.getValue(CONNECTIONS[i])) mask |= 1 << i;
        }
        return SHAPES[mask];
    }

    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        if (world != null && world.getBlockEntity(pos) instanceof CableAppearance1201 app && (app.cover != null || app.foamed)) {
            return Shapes.block();
        }
        return getShape(state, world, pos, context);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CableAppearance1201(pos, state);
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        for (BooleanProperty property : CONNECTIONS) builder.add(property);
        builder.add(WATERLOGGED);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
        return withConnections(defaultBlockState(), context.getLevel(), context.getClickedPos()).setValue(WATERLOGGED, water);
    }

    @Override public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? com.ic2port.fabric.v26.util.World121.waterSource() : super.getFluidState(state);
    }

    //? if <26.4 {
    @Override public boolean canPlaceLiquid(@org.jetbrains.annotations.Nullable net.minecraft.world.entity.LivingEntity player, BlockGetter world, BlockPos pos, BlockState state, Fluid fluid) {
        if (world.getBlockEntity(pos) instanceof CableAppearance1201 app && (app.cover != null || app.foamed)) {
            return false;
        }
        return SimpleWaterloggedBlock.super.canPlaceLiquid(player, world, pos, state, fluid);
    }

    @Override public boolean placeLiquid(LevelAccessor world, BlockPos pos, BlockState state, FluidState fluidState) {
        if (!canPlaceLiquid(null, world, pos, state, fluidState.getType())) {
    //? } else {
    /*@Override public boolean canPlaceLiquid(@org.jetbrains.annotations.Nullable net.minecraft.world.entity.LivingEntity player, BlockGetter world, BlockPos pos, BlockState state, FluidState fluid) {
        if (world.getBlockEntity(pos) instanceof CableAppearance1201 app && (app.cover != null || app.foamed)) {
            return false;
        }
        return SimpleWaterloggedBlock.super.canPlaceLiquid(player, world, pos, state, fluid);
    }

    @Override public boolean placeLiquid(LevelAccessor world, BlockPos pos, BlockState state, FluidState fluidState) {
        if (!canPlaceLiquid(null, world, pos, state, fluidState)) {*///? }
            return false;
        }
        return SimpleWaterloggedBlock.super.placeLiquid(world, pos, state, fluidState);
    }

    @Override public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader world,
            net.minecraft.world.level.ScheduledTickAccess tickView, BlockPos pos, Direction direction, BlockPos neighborPos,
            BlockState neighborState, net.minecraft.util.RandomSource random) {
        if (state.getValue(WATERLOGGED)) tickView.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(world));
        return super.updateShape(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override public void onPlace(BlockState state, Level world, BlockPos pos,
            BlockState oldState, boolean notify) {
        super.onPlace(state, world, pos, oldState, notify);
        if (!world.isClientSide() && !oldState.is(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation wireOrientation, boolean notify) {
        super.neighborChanged(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }
    private void ic2port$neighborUpdate(BlockState state, Level world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        if (world.isClientSide()) return;
        BlockState updated = withConnections(state, world, pos);
        if (updated != state) world.setBlock(pos, updated, Block.UPDATE_CLIENTS);
        if (spec == CableTypes.SPLITTER) {
            int nowPowered = world.hasNeighborSignal(pos) ? 1 : 0;
            if (world.getBlockEntity(pos) instanceof CableAppearance1201 ca) {
                if (ca.lastSplitterPowered != nowPowered) {
                    long now = world.getGameTime();
                    java.util.Map<BlockPos, Long> map = SPLITTER_LAST_TOGGLE.computeIfAbsent(world, w -> new java.util.HashMap<>());
                    if (map.size() > 4096) map.clear();
                    Long prev = map.get(pos);
                    if (prev != null && now >= prev && now - prev < 4L) {
                        world.scheduleTick(pos, this, 4);
                        return;
                    }
                    map.put(pos.immutable(), now);
                    ca.lastSplitterPowered = nowPowered;
                    EnergyNetworkHooks1201.invalidate(world, pos);
                }
            } else {
                EnergyNetworkHooks1201.invalidate(world, pos);
            }
        }
    }

    @Override public void tick(BlockState state, net.minecraft.server.level.ServerLevel world,
            BlockPos pos, net.minecraft.util.RandomSource random) {
        if (spec != CableTypes.SPLITTER) return;
        int nowPowered = world.hasNeighborSignal(pos) ? 1 : 0;
        if (world.getBlockEntity(pos) instanceof CableAppearance1201 ca && ca.lastSplitterPowered != nowPowered) {
            java.util.Map<BlockPos, Long> map = SPLITTER_LAST_TOGGLE.computeIfAbsent(world, w -> new java.util.HashMap<>());
            map.put(pos.immutable(), world.getGameTime());
            ca.lastSplitterPowered = nowPowered;
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        if (spec == CableTypes.SPLITTER && !world.getBlockState(pos).is(state.getBlock())) {
            java.util.Map<BlockPos, Long> map = SPLITTER_LAST_TOGGLE.get(world);
            if (map != null) map.remove(pos);
        }
        if (spec == CableTypes.DETECTOR && !world.getBlockState(pos).is(state.getBlock())) {
            for (Direction d : Direction.values()) {
                BlockPos adj = pos.relative(d);
                if (world.hasChunkAt(adj)) com.ic2port.fabric.v26.util.World121.updateNeighborsAlways(world, adj, this);
            }
        }
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
        if (!world.getBlockState(pos).is(state.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public boolean isSignalSource(BlockState state) {
        return spec == CableTypes.DETECTOR;
    }

    @Override public int getSignal(BlockState state, BlockGetter world, BlockPos pos, Direction direction) {
        if (spec != CableTypes.DETECTOR) return 0;
        return world.getBlockEntity(pos) instanceof CableAppearance1201 cable && cable.poweredTicks > 0 ? 15 : 0;
    }

    @Override public int getDirectSignal(BlockState state, BlockGetter world, BlockPos pos, Direction direction) {
        return getSignal(state, world, pos, direction);
    }

    public static void refreshConnections(Level world, BlockPos pos) {
        if (world == null || world.isClientSide()) return;
        BlockState cur = world.getBlockState(pos);
        if (cur.getBlock() instanceof CableBlock1201) {
            BlockState updated = withConnections(cur, world, pos);
            if (updated != cur) world.setBlock(pos, updated, Block.UPDATE_ALL);
        }
        for (Direction d : Direction.values()) {
            BlockPos adj = pos.relative(d);
            if (!world.hasChunkAt(adj)) continue;
            BlockState adjState = world.getBlockState(adj);
            if (adjState.getBlock() instanceof CableBlock1201) {
                BlockState next = withConnections(adjState, world, adj);
                if (next != adjState) world.setBlock(adj, next, Block.UPDATE_ALL);
            }
        }
    }

    public static boolean colorsCompatible(Level world, BlockPos a, BlockPos b) {
        if (world == null || !world.hasChunkAt(a) || !world.hasChunkAt(b)) return true;
        if (world.getBlockEntity(a) instanceof CableAppearance1201 ca
                && world.getBlockEntity(b) instanceof CableAppearance1201 cb) {
            return ca.color == 0xffffff || cb.color == 0xffffff || ca.color == cb.color;
        }
        return true;
    }

    private static BlockState withConnections(BlockState state, Level world, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            state = state.setValue(CONNECTIONS[direction.ordinal()], connectsTo(world, pos, pos.relative(direction)));
        }
        return state;
    }

    private static boolean connectsTo(Level world, BlockPos from, BlockPos neighbor) {
        if (!world.hasChunkAt(neighbor)) return false;
        BlockEntity entity = world.getBlockEntity(neighbor);
        if (entity instanceof SpecialMachineBlockEntity1201 sp
                && (sp.isSafe() || sp.isTrade() || sp.isWirelessTrade())) {
            return false;
        }
        if (entity instanceof EnergyNodeProvider1201 provider) {
            for (Direction dir : Direction.values()) {
                if (neighbor.relative(dir).equals(from)) {
                    return provider.canEmitTo(dir) || provider.canAcceptFrom(dir);
                }
            }
            return true;
        }
        return ModBlocks1201.cableSpec(world.getBlockState(neighbor)) != null && colorsCompatible(world, from, neighbor);
    }
}
