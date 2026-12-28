package com.ic2port.fabric.v114.energy;

import com.ic2port.core.energy.CableSpec;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.special.CableAppearance1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityContext;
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
import net.minecraft.world.IWorld;
import com.ic2port.fabric.v114.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v114.special.SpecialMachineBlockEntity1201;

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
        super(settings);
        this.spec = spec;
        BlockState def = getStateManager().getDefaultState().with(WATERLOGGED, false);
        for (BooleanProperty property : CONNECTIONS) def = def.with(property, false);
        setDefaultState(def);
    }

    public CableSpec spec() { return spec; }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, EntityContext context) {
        if (world != null && world.getBlockEntity(pos) instanceof CableAppearance1201 && (((CableAppearance1201) world.getBlockEntity(pos)).cover != null || ((CableAppearance1201) world.getBlockEntity(pos)).foamed)) {
            return VoxelShapes.fullCube();
        }
        int mask = 0;
        for (int i = 0; i < CONNECTIONS.length; i++) {
            if (state.get(CONNECTIONS[i])) mask |= 1 << i;
        }
        return SHAPES[mask];
    }

    @Override public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, EntityContext context) {
        if (world != null && world.getBlockEntity(pos) instanceof CableAppearance1201 && (((CableAppearance1201) world.getBlockEntity(pos)).cover != null || ((CableAppearance1201) world.getBlockEntity(pos)).foamed)) {
            return VoxelShapes.fullCube();
        }
        return getOutlineShape(state, world, pos, context);
    }

    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new CableAppearance1201();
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

    @Override public boolean canFillWithFluid(BlockView world, BlockPos pos, BlockState state, Fluid fluid) {
        if (world.getBlockEntity(pos) instanceof CableAppearance1201 && (((CableAppearance1201) world.getBlockEntity(pos)).cover != null || ((CableAppearance1201) world.getBlockEntity(pos)).foamed)) {
            return false;
        }
        return Waterloggable.super.canFillWithFluid(world, pos, state, fluid);
    }

    @Override public boolean tryFillWithFluid(IWorld world, BlockPos pos, BlockState state, FluidState fluidState) {
        if (!canFillWithFluid(world, pos, state, fluidState.getFluid())) {
            return false;
        }
        return Waterloggable.super.tryFillWithFluid(world, pos, state, fluidState);
    }

    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
            IWorld world, BlockPos pos, BlockPos neighborPos) {
        if (state.get(WATERLOGGED)) {
            world.getFluidTickScheduler().schedule(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        }
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos,
            BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && !com.ic2port.fabric.v114.util.Misc116.isOf(oldState, this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos,
            Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
        if (world.isClient) return;
        BlockState updated = withConnections(state, world, pos);
        if (updated != state) world.setBlockState(pos, updated, 2);
        if (spec == CableTypes.SPLITTER) {
            int nowPowered = world.isReceivingRedstonePower(pos) ? 1 : 0;
            if (world.getBlockEntity(pos) instanceof CableAppearance1201) { CableAppearance1201 ca = (CableAppearance1201) (world.getBlockEntity(pos)); 
                if (ca.lastSplitterPowered != nowPowered) {
                    long now = world.getTime();
                    java.util.Map<BlockPos, Long> map = SPLITTER_LAST_TOGGLE.computeIfAbsent(world, w -> new java.util.HashMap<>());
                    if (map.size() > 4096) map.clear();
                    Long prev = map.get(pos);
                    if (prev != null && now >= prev && now - prev < 4L) {
                        world.getBlockTickScheduler().schedule(pos, this, 4);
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

    @Override public void onScheduledTick(BlockState state, World world, BlockPos pos, java.util.Random random) {
        if (spec != CableTypes.SPLITTER || world.isClient) return;
        int nowPowered = world.isReceivingRedstonePower(pos) ? 1 : 0;
        if (world.getBlockEntity(pos) instanceof CableAppearance1201) {
            CableAppearance1201 ca = (CableAppearance1201) world.getBlockEntity(pos);
            if (ca.lastSplitterPowered != nowPowered) {
                java.util.Map<BlockPos, Long> map = SPLITTER_LAST_TOGGLE.computeIfAbsent(world, w -> new java.util.HashMap<>());
                map.put(pos.toImmutable(), world.getTime());
                ca.lastSplitterPowered = nowPowered;
                EnergyNetworkHooks1201.invalidate(world, pos);
            }
        }
    }

    @Override public void onBlockRemoved(BlockState state, World world, BlockPos pos,
            BlockState newState, boolean moved) {
        if (spec == CableTypes.SPLITTER && !com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock()) && !world.isClient) {
            java.util.Map<BlockPos, Long> map = SPLITTER_LAST_TOGGLE.get(world);
            if (map != null) map.remove(pos);
        }
        if (spec == CableTypes.DETECTOR && !com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock()) && !world.isClient) {
            for (Direction d : Direction.values()) {
                BlockPos adj = pos.offset(d);
                if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adj)) world.updateNeighborsAlways(adj, this);
            }
        }
        super.onBlockRemoved(state, world, pos, newState, moved);
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public boolean emitsRedstonePower(BlockState state) {
        return spec == CableTypes.DETECTOR;
    }

    @Override public int getWeakRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
        if (spec != CableTypes.DETECTOR) return 0;
        return world.getBlockEntity(pos) instanceof CableAppearance1201 && ((CableAppearance1201) world.getBlockEntity(pos)).poweredTicks > 0 ? 15 : 0;
    }

    @Override public int getStrongRedstonePower(BlockState state, BlockView world, BlockPos pos, Direction direction) {
        return getWeakRedstonePower(state, world, pos, direction);
    }

    public static void refreshConnections(World world, BlockPos pos) {
        if (world == null || world.isClient) return;
        BlockState cur = world.getBlockState(pos);
        if (cur.getBlock() instanceof CableBlock1201) {
            BlockState updated = withConnections(cur, world, pos);
            if (updated != cur) world.setBlockState(pos, updated, 3);
        }
        for (Direction d : Direction.values()) {
            BlockPos adj = pos.offset(d);
            if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adj)) continue;
            BlockState adjState = world.getBlockState(adj);
            if (adjState.getBlock() instanceof CableBlock1201) {
                BlockState next = withConnections(adjState, world, adj);
                if (next != adjState) world.setBlockState(adj, next, 3);
            }
        }
    }

    public static boolean colorsCompatible(World world, BlockPos a, BlockPos b) {
        if (world == null || !com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, a) || !com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, b)) return true;
        if (world.getBlockEntity(a) instanceof CableAppearance1201
                && world.getBlockEntity(b) instanceof CableAppearance1201) { CableAppearance1201 ca = (CableAppearance1201) (world.getBlockEntity(a)); CableAppearance1201 cb = (CableAppearance1201) (world.getBlockEntity(b)); 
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
        if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, neighbor)) return false;
        BlockEntity entity = world.getBlockEntity(neighbor);
        if (entity instanceof SpecialMachineBlockEntity1201) {
            SpecialMachineBlockEntity1201 sp = (SpecialMachineBlockEntity1201) entity;
            if (sp.isSafe() || sp.isTrade() || sp.isWirelessTrade()) {
                return false;
            }
        }
        if (entity instanceof EnergyNodeProvider1201) { EnergyNodeProvider1201 provider = (EnergyNodeProvider1201) (entity); 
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
