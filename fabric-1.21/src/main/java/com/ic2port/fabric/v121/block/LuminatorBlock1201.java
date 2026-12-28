package com.ic2port.fabric.v121.block;

import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;

/** Powered light block supporting LV 0.25 EU/t draw, click toggle, redstone off, and 6-way flat placement. */
public class LuminatorBlock1201 extends ModelBlockWithEntity1201 implements Waterloggable {
    public static final BooleanProperty LIT = Properties.LIT;
    public static final BooleanProperty POWERED = Properties.POWERED;
    public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;
    public static final DirectionProperty FACING = Properties.FACING;
    private static final VoxelShape SHAPE_UP = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);
    private static final VoxelShape SHAPE_DOWN = Block.createCuboidShape(0.0, 14.0, 0.0, 16.0, 16.0, 16.0);
    private static final VoxelShape SHAPE_NORTH = Block.createCuboidShape(0.0, 0.0, 14.0, 16.0, 16.0, 16.0);
    private static final VoxelShape SHAPE_SOUTH = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 16.0, 2.0);
    private static final VoxelShape SHAPE_WEST = Block.createCuboidShape(14.0, 0.0, 0.0, 16.0, 16.0, 16.0);
    private static final VoxelShape SHAPE_EAST = Block.createCuboidShape(0.0, 0.0, 0.0, 2.0, 16.0, 16.0);

    public LuminatorBlock1201(boolean flat, Settings settings) {
        super(settings.luminance(state -> state.get(LIT) ? 15 : 0));
        BlockState def = getStateManager().getDefaultState().with(LIT, false).with(POWERED, false).with(WATERLOGGED, false);
        if (isFlat()) def = def.with(FACING, Direction.UP);
        setDefaultState(def);
    }

    public static LuminatorBlock1201 create(boolean flat, Settings settings) {
        return flat ? new Flat(settings) : new LuminatorBlock1201(false, settings);
    }

    protected boolean isFlat() { return false; }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(LIT, POWERED, WATERLOGGED);
        if (isFlat()) builder.add(FACING);
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new LuminatorBlockEntity1201(pos, state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient || type != ModBlocks1201.LUMINATOR_ENTITY ? null
                : (w, p, s, be) -> LuminatorBlockEntity1201.tick(w, p, s, (LuminatorBlockEntity1201) be);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        boolean powered = ctx.getWorld().isReceivingRedstonePower(ctx.getBlockPos());
        boolean water = ctx.getWorld().getFluidState(ctx.getBlockPos()).getFluid() == Fluids.WATER;
        BlockState st = getDefaultState().with(LIT, false).with(POWERED, powered).with(WATERLOGGED, water);
        return isFlat() ? st.with(FACING, ctx.getSide()) : st;
    }

    @Override
    public FluidState getFluidState(BlockState state) {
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

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (!isFlat()) return super.getOutlineShape(state, world, pos, context);
        return switch (state.get(FACING)) {
            case DOWN -> SHAPE_DOWN;
            case NORTH -> SHAPE_NORTH;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            case EAST -> SHAPE_EAST;
            default -> SHAPE_UP;
        };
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
    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))
                || player.getStackInHand(hand).getItem() instanceof WrenchItem1201) {
            return ActionResult.PASS;
        }
        if (!world.isClient && !com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (player.isSneaking()) return ActionResult.PASS;
        if (!world.isClient) {
            boolean newOff = false;
            boolean shouldLight = false;
            if (world.getBlockEntity(pos) instanceof LuminatorBlockEntity1201 lum) {
                newOff = !lum.manualOff();
                lum.setManualOff(newOff);
                shouldLight = !newOff && !world.isReceivingRedstonePower(pos) && lum.bufferNode().buffer().stored() > 0L;
            }
            if (state.get(LIT) != shouldLight) {
                world.setBlockState(pos, state.with(LIT, shouldLight), Block.NOTIFY_LISTENERS);
            }
            world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.4f, newOff ? 0.85f : 1.15f);
        }
        return com.ic2port.fabric.v121.util.Use121.success(world.isClient);
    }

    //? if <1.21.5 {
    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
    //? } else {
    /*@Override
    public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        EnergyNetworkHooks1201.invalidate(world, pos);
        super.onStateReplaced(state, world, pos, moved);
    }*/
    //? }

    @Override
    public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClient && !oldState.isOf(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
            boolean nowPowered = world.isReceivingRedstonePower(pos);
            if (state.get(POWERED) != nowPowered) {
                world.setBlockState(pos, state.with(POWERED, nowPowered).with(LIT, false), Block.NOTIFY_LISTENERS);
            }
        }
        super.onBlockAdded(state, world, pos, oldState, notify);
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
        if (!world.isClient) {
            if (isFlat()) {
                BlockPos support = pos.offset(state.get(FACING).getOpposite());
                if (world.isChunkLoaded(support) && world.isAir(support)) {
                    world.breakBlock(pos, true);
                    return;
                }
            }
            boolean nowPowered = world.isReceivingRedstonePower(pos);
            if (nowPowered != state.get(POWERED)) {
                BlockState next = state.with(POWERED, nowPowered);
                if (nowPowered) {
                    next = next.with(LIT, false);
                }
                world.setBlockState(pos, next, Block.NOTIFY_LISTENERS);
            }
        }
        }

    private static final class Flat extends LuminatorBlock1201 {
        Flat(Settings settings) { super(true, settings); }
        @Override protected boolean isFlat() { return true; }
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.contains(FACING) ? state.with(FACING, rotation.rotate(state.get(FACING))) : state;
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.contains(FACING) ? state.rotate(mirror.getRotation(state.get(FACING))) : state;
    }
}
