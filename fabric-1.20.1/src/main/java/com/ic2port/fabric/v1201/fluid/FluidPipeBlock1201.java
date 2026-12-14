package com.ic2port.fabric.v1201.fluid;

import com.ic2port.fabric.v1201.ModBlocks1201;
import com.ic2port.fabric.v1201.block.ModelBlockWithEntity1201;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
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

/** Fluid Pipe block with 6-way connections linking tanks, pumps, reactors, and fluid machines. */
public final class FluidPipeBlock1201 extends ModelBlockWithEntity1201 {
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
        BlockState def = getStateManager().getDefaultState();
        for (BooleanProperty prop : CONNECTIONS) def = def.with(prop, false);
        setDefaultState(def);
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        for (BooleanProperty prop : CONNECTIONS) builder.add(prop);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext context) {
        return withConnections(getDefaultState(), context.getWorld(), context.getBlockPos());
    }

    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos,
            Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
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
    public net.minecraft.util.ActionResult onUse(BlockState state, World world, BlockPos pos,
            net.minecraft.entity.player.PlayerEntity player, net.minecraft.util.Hand hand,
            net.minecraft.util.hit.BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof FluidPipeBlockEntity1201 pipe)) {
            return net.minecraft.util.ActionResult.PASS;
        }
        net.minecraft.item.ItemStack held = player.getStackInHand(hand);
        if (held.isEmpty()) return net.minecraft.util.ActionResult.PASS;
        String path = net.minecraft.registry.Registries.ITEM.getId(held.getItem()).getPath();
        if ("crowbar".equals(path)) {
            if (world.isClient) return net.minecraft.util.ActionResult.SUCCESS;
            String removed = pipe.removeCoverOrUpgrade(hit.getSide());
            if (removed == null) return net.minecraft.util.ActionResult.PASS;
            var remItem = net.minecraft.registry.Registries.ITEM.get(new net.minecraft.util.Identifier("ic2port", removed));
            if (remItem != net.minecraft.item.Items.AIR) {
                player.getInventory().offerOrDrop(new net.minecraft.item.ItemStack(remItem));
            }
            if (!player.isCreative()) held.damage(1, player, p -> p.sendToolBreakStatus(hand));
            return net.minecraft.util.ActionResult.CONSUME;
        }
        if (FluidPipeBlockEntity1201.rateForPipeItem(path) > 0) {
            if (world.isClient) return net.minecraft.util.ActionResult.SUCCESS;
            String prev = pipe.installPipeTier(path);
            if (!player.isCreative()) held.decrement(1);
            if (prev != null) {
                var prevItem = net.minecraft.registry.Registries.ITEM.get(new net.minecraft.util.Identifier("ic2port", prev));
                if (prevItem != net.minecraft.item.Items.AIR) {
                    player.getInventory().offerOrDrop(new net.minecraft.item.ItemStack(prevItem));
                }
            }
            return net.minecraft.util.ActionResult.CONSUME;
        }
        if (path.startsWith("cover_pump_") && FluidPipeBlockEntity1201.rateForPumpCover(path.substring("cover_pump_".length())) > 0) {
            if (world.isClient) return net.minecraft.util.ActionResult.SUCCESS;
            String prev = pipe.installPumpCover(hit.getSide(), path);
            if (!player.isCreative()) held.decrement(1);
            if (prev != null) {
                var prevItem = net.minecraft.registry.Registries.ITEM.get(new net.minecraft.util.Identifier("ic2port", prev));
                if (prevItem != net.minecraft.item.Items.AIR) {
                    player.getInventory().offerOrDrop(new net.minecraft.item.ItemStack(prevItem));
                }
            }
            return net.minecraft.util.ActionResult.CONSUME;
        }
        return net.minecraft.util.ActionResult.PASS;
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && world.getBlockEntity(pos) instanceof FluidPipeBlockEntity1201 pipe) {
            pipe.dropUpgrades(world, pos);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new FluidPipeBlockEntity1201(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? null : checkType(type, ModBlocks1201.FLUID_PIPE_ENTITY, FluidPipeBlockEntity1201::tick);
    }
}
