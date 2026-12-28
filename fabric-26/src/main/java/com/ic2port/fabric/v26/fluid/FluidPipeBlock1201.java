package com.ic2port.fabric.v26.fluid;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Fluid Pipe block with 6-way connections linking tanks, pumps, reactors, and fluid machines. */
public final class FluidPipeBlock1201 extends ModelBlockWithEntity1201 implements SimpleWaterloggedBlock {
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final BooleanProperty[] CONNECTIONS = {
            BlockStateProperties.DOWN, BlockStateProperties.UP, BlockStateProperties.NORTH,
            BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.EAST
    };
    private static final VoxelShape CORE_SHAPE = Block.box(5.0, 5.0, 5.0, 11.0, 11.0, 11.0);
    private static final VoxelShape[] ARM_SHAPES = {
            Block.box(5.0, 0.0, 5.0, 11.0, 5.0, 11.0),
            Block.box(5.0, 11.0, 5.0, 11.0, 16.0, 11.0),
            Block.box(5.0, 5.0, 0.0, 11.0, 11.0, 5.0),
            Block.box(5.0, 5.0, 11.0, 11.0, 11.0, 16.0),
            Block.box(0.0, 5.0, 5.0, 5.0, 11.0, 11.0),
            Block.box(11.0, 5.0, 5.0, 16.0, 11.0, 11.0)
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

    public FluidPipeBlock1201(Properties settings) {
        super(settings);
        BlockState def = getStateDefinition().any().setValue(WATERLOGGED, false);
        for (BooleanProperty prop : CONNECTIONS) def = def.setValue(prop, false);
        registerDefaultState(def);
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        for (BooleanProperty prop : CONNECTIONS) builder.add(prop);
        builder.add(WATERLOGGED);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
        return withConnections(defaultBlockState(), context.getLevel(), context.getClickedPos()).setValue(WATERLOGGED, water);
    }

    @Override public void setPlacedBy(Level world, BlockPos pos, BlockState state, net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(world, pos, state, placer, stack);
        if (!world.isClientSide() && placer instanceof Player p && world.getBlockEntity(pos) instanceof FluidPipeBlockEntity1201 pipe) {
            pipe.claim(p);
        }
    }

    @Override public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? com.ic2port.fabric.v26.util.World121.waterSource() : super.getFluidState(state);
    }

    @Override public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader world,
            net.minecraft.world.level.ScheduledTickAccess tickView, BlockPos pos, Direction direction, BlockPos neighborPos,
            BlockState neighborState, net.minecraft.util.RandomSource random) {
        if (state.getValue(WATERLOGGED)) tickView.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(world));
        return super.updateShape(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation wireOrientation, boolean notify) {
        super.neighborChanged(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }
    private void ic2port$neighborUpdate(BlockState state, Level world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        if (world.isClientSide()) return;
        BlockState updated = withConnections(state, world, pos);
        if (updated != state) world.setBlock(pos, updated, Block.UPDATE_CLIENTS);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        int mask = 0;
        for (int i = 0; i < CONNECTIONS.length; i++) {
            if (state.getValue(CONNECTIONS[i])) mask |= 1 << i;
        }
        return SHAPES[mask];
    }

    private static BlockState withConnections(BlockState state, Level world, BlockPos pos) {
        for (Direction dir : Direction.values()) {
            state = state.setValue(CONNECTIONS[dir.ordinal()], connectsTo(world, pos.relative(dir), dir.getOpposite()));
        }
        return state;
    }

    private static boolean connectsTo(Level world, BlockPos neighbor, Direction face) {
        if (!world.hasChunkAt(neighbor)) return false;
        if (world.getBlockEntity(neighbor) instanceof FluidPipeBlockEntity1201) return true;
        return FluidStorage.SIDED.find(world, neighbor, face) != null;
    }

    
    @Override
    protected net.minecraft.world.InteractionResult useItemOn(
            net.minecraft.world.item.ItemStack held, BlockState state, Level world, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        return com.ic2port.fabric.v26.util.Use121.toItemResult(onUse(state, world, pos, player, hand, hit));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos,
            Player player, BlockHitResult hit) {
        return onUse(state, world, pos, player, InteractionHand.MAIN_HAND, hit);
    }
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos,
            Player player, InteractionHand hand,
            BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof FluidPipeBlockEntity1201 pipe)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (held.isEmpty()) return InteractionResult.PASS;
        if (!world.isClientSide() && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        Direction targetSide = resolveArmDirection(state, pos, hit);
        String path = BuiltInRegistries.ITEM.getKey(held.getItem()).getPath();
        if ("crowbar".equals(path)) {
            if (!pipe.hasAnyPumpCover() && pipe.installedPipeId().isEmpty()) return InteractionResult.PASS;
            if (world.isClientSide()) return InteractionResult.SUCCESS;
            String removed = pipe.removeCoverOrUpgrade(targetSide);
            if (removed == null) return InteractionResult.PASS;
            var remItem = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("ic2port", removed));
            if (remItem != Items.AIR) {
                com.ic2port.fabric.v26.util.World121.giveBack(player, new ItemStack(remItem));
            }
            if (!player.isCreative()) held.hurtAndBreak(1, player, com.ic2port.fabric.v26.util.World121.slotForHand(hand));
            return InteractionResult.CONSUME;
        }
        if (FluidPipeBlockEntity1201.rateForPipeItem(path) > 0) {
            if (path.equals(pipe.installedPipeId())) return InteractionResult.PASS;
            if (world.isClientSide()) return InteractionResult.SUCCESS;
            String prev = pipe.installPipeTier(path);
            if (!player.isCreative()) held.shrink(1);
            if (prev != null) {
                var prevItem = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("ic2port", prev));
                if (prevItem != Items.AIR) {
                    com.ic2port.fabric.v26.util.World121.giveBack(player, new ItemStack(prevItem));
                }
            }
            return InteractionResult.CONSUME;
        }
        if (path.startsWith("cover_pump_") && FluidPipeBlockEntity1201.rateForPumpCover(path.substring("cover_pump_".length())) > 0) {
            String tier = path.substring("cover_pump_".length());
            if (tier.equals(pipe.pumpCover(targetSide))) return InteractionResult.PASS;
            if (world.isClientSide()) return InteractionResult.SUCCESS;
            String prev = pipe.installPumpCover(targetSide, path);
            if (!player.isCreative()) held.shrink(1);
            if (prev != null) {
                var prevItem = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("ic2port", prev));
                if (prevItem != Items.AIR) {
                    com.ic2port.fabric.v26.util.World121.giveBack(player, new ItemStack(prevItem));
                }
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    private static Direction resolveArmDirection(BlockState state, BlockPos pos, BlockHitResult hit) {
        double lx = hit.getLocation().x - pos.getX();
        double ly = hit.getLocation().y - pos.getY();
        double lz = hit.getLocation().z - pos.getZ();
        if (lx < 0.25 && state.getValue(CONNECTIONS[Direction.WEST.ordinal()])) return Direction.WEST;
        if (lx > 0.75 && state.getValue(CONNECTIONS[Direction.EAST.ordinal()])) return Direction.EAST;
        if (ly < 0.25 && state.getValue(CONNECTIONS[Direction.DOWN.ordinal()])) return Direction.DOWN;
        if (ly > 0.75 && state.getValue(CONNECTIONS[Direction.UP.ordinal()])) return Direction.UP;
        if (lz < 0.25 && state.getValue(CONNECTIONS[Direction.NORTH.ordinal()])) return Direction.NORTH;
        if (lz > 0.75 && state.getValue(CONNECTIONS[Direction.SOUTH.ordinal()])) return Direction.SOUTH;
        return hit.getDirection();
    }

    @Override public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidPipeBlockEntity1201(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() ? null : createTickerHelper(type, ModBlocks1201.FLUID_PIPE_ENTITY, FluidPipeBlockEntity1201::tick);
    }
}
