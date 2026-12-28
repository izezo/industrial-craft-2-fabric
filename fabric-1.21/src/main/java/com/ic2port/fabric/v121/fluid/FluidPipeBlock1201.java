package com.ic2port.fabric.v121.fluid;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.block.ModelBlockWithEntity1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.Waterloggable;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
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
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;

/** Fluid Pipe block with 6-way connections linking tanks, pumps, reactors, and fluid machines. */
public final class FluidPipeBlock1201 extends ModelBlockWithEntity1201 implements Waterloggable {
    public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;
    public static final BooleanProperty[] CONNECTIONS = {
            Properties.DOWN, Properties.UP, Properties.NORTH,
            Properties.SOUTH, Properties.WEST, Properties.EAST
    };
    private static final VoxelShape CORE_SHAPE = Block.createCuboidShape(5.0, 5.0, 5.0, 11.0, 11.0, 11.0);
    private static final VoxelShape[] ARM_SHAPES = {
            Block.createCuboidShape(5.0, 0.0, 5.0, 11.0, 5.0, 11.0),
            Block.createCuboidShape(5.0, 11.0, 5.0, 11.0, 16.0, 11.0),
            Block.createCuboidShape(5.0, 5.0, 0.0, 11.0, 11.0, 5.0),
            Block.createCuboidShape(5.0, 5.0, 11.0, 11.0, 11.0, 16.0),
            Block.createCuboidShape(0.0, 5.0, 5.0, 5.0, 11.0, 11.0),
            Block.createCuboidShape(11.0, 5.0, 5.0, 16.0, 11.0, 11.0)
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

    public FluidPipeBlock1201(Settings settings) {
        super(settings);
        BlockState def = getStateManager().getDefaultState().with(WATERLOGGED, false);
        for (BooleanProperty prop : CONNECTIONS) def = def.with(prop, false);
        setDefaultState(def);
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        for (BooleanProperty prop : CONNECTIONS) builder.add(prop);
        builder.add(WATERLOGGED);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        boolean water = context.getWorld().getFluidState(context.getBlockPos()).getFluid() == Fluids.WATER;
        return withConnections(getDefaultState(), context.getWorld(), context.getBlockPos()).with(WATERLOGGED, water);
    }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state, net.minecraft.entity.LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (!world.isClient && placer instanceof PlayerEntity p && world.getBlockEntity(pos) instanceof FluidPipeBlockEntity1201 pipe) {
            pipe.claim(p);
        }
    }

    @Override public FluidState getFluidState(BlockState state) {
        return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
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
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        int mask = 0;
        for (int i = 0; i < CONNECTIONS.length; i++) {
            if (state.get(CONNECTIONS[i])) mask |= 1 << i;
        }
        return SHAPES[mask];
    }

    private static BlockState withConnections(BlockState state, World world, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            state = state.with(CONNECTIONS[dir.ordinal()], connectsTo(world, pos.offset(dir), dir.getOpposite()));
        }
        return state;
    }

    private static boolean connectsTo(World world, BlockPos neighbor, Direction face) {
        if (!world.isChunkLoaded(neighbor)) return false;
        if (world.getBlockEntity(neighbor) instanceof FluidPipeBlockEntity1201) return true;
        return FluidStorage.SIDED.find(world, neighbor, face) != null;
    }

    
    @Override
    protected net.minecraft.util.ItemActionResult onUseWithItem(
            net.minecraft.item.ItemStack held, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        return com.ic2port.fabric.v121.util.Use121.toItemResult(onUse(state, world, pos, player, hand, hit));
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, BlockHitResult hit) {
        return onUse(state, world, pos, player, Hand.MAIN_HAND, hit);
    }
    public ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand,
            BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof FluidPipeBlockEntity1201 pipe)) {
            return ActionResult.PASS;
        }
        ItemStack held = player.getStackInHand(hand);
        if (held.isEmpty()) return ActionResult.PASS;
        if (!world.isClient && !com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        Direction targetSide = resolveArmDirection(state, pos, hit);
        String path = Registries.ITEM.getId(held.getItem()).getPath();
        if ("crowbar".equals(path)) {
            if (!pipe.hasAnyPumpCover() && pipe.installedPipeId().isEmpty()) return ActionResult.PASS;
            if (world.isClient) return ActionResult.SUCCESS;
            String removed = pipe.removeCoverOrUpgrade(targetSide);
            if (removed == null) return ActionResult.PASS;
            var remItem = Registries.ITEM.get(Identifier.of("ic2port", removed));
            if (remItem != Items.AIR) {
                player.getInventory().offerOrDrop(new ItemStack(remItem));
            }
            if (!player.isCreative()) held.damage(1, player, com.ic2port.fabric.v121.util.World121.slotForHand(hand));
            return ActionResult.CONSUME;
        }
        if (FluidPipeBlockEntity1201.rateForPipeItem(path) > 0) {
            if (path.equals(pipe.installedPipeId())) return ActionResult.PASS;
            if (world.isClient) return ActionResult.SUCCESS;
            String prev = pipe.installPipeTier(path);
            if (!player.isCreative()) held.decrement(1);
            if (prev != null) {
                var prevItem = Registries.ITEM.get(Identifier.of("ic2port", prev));
                if (prevItem != Items.AIR) {
                    player.getInventory().offerOrDrop(new ItemStack(prevItem));
                }
            }
            return ActionResult.CONSUME;
        }
        if (path.startsWith("cover_pump_") && FluidPipeBlockEntity1201.rateForPumpCover(path.substring("cover_pump_".length())) > 0) {
            String tier = path.substring("cover_pump_".length());
            if (tier.equals(pipe.pumpCover(targetSide))) return ActionResult.PASS;
            if (world.isClient) return ActionResult.SUCCESS;
            String prev = pipe.installPumpCover(targetSide, path);
            if (!player.isCreative()) held.decrement(1);
            if (prev != null) {
                var prevItem = Registries.ITEM.get(Identifier.of("ic2port", prev));
                if (prevItem != Items.AIR) {
                    player.getInventory().offerOrDrop(new ItemStack(prevItem));
                }
            }
            return ActionResult.CONSUME;
        }
        return ActionResult.PASS;
    }

    private static Direction resolveArmDirection(BlockState state, BlockPos pos, BlockHitResult hit) {
        double lx = hit.getPos().x - pos.getX();
        double ly = hit.getPos().y - pos.getY();
        double lz = hit.getPos().z - pos.getZ();
        if (lx < 0.25 && state.get(CONNECTIONS[Direction.WEST.ordinal()])) return Direction.WEST;
        if (lx > 0.75 && state.get(CONNECTIONS[Direction.EAST.ordinal()])) return Direction.EAST;
        if (ly < 0.25 && state.get(CONNECTIONS[Direction.DOWN.ordinal()])) return Direction.DOWN;
        if (ly > 0.75 && state.get(CONNECTIONS[Direction.UP.ordinal()])) return Direction.UP;
        if (lz < 0.25 && state.get(CONNECTIONS[Direction.NORTH.ordinal()])) return Direction.NORTH;
        if (lz > 0.75 && state.get(CONNECTIONS[Direction.SOUTH.ordinal()])) return Direction.SOUTH;
        return hit.getSide();
    }

    //? if <1.21.5 {
    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof FluidPipeBlockEntity1201 pipe) {
            pipe.dropUpgrades(world, pos);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
    //? } else {
    /*@Override public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        super.onStateReplaced(state, world, pos, moved);
    }*/
    //? }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new FluidPipeBlockEntity1201(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? null : validateTicker(type, ModBlocks1201.FLUID_PIPE_ENTITY, FluidPipeBlockEntity1201::tick);
    }
}
