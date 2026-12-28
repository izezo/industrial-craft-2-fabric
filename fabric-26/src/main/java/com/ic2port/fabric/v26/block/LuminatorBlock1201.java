package com.ic2port.fabric.v26.block;

import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;

/** Powered light block supporting LV 0.25 EU/t draw, click toggle, redstone off, and 6-way flat placement. */
public class LuminatorBlock1201 extends ModelBlockWithEntity1201 implements SimpleWaterloggedBlock {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    private static final VoxelShape SHAPE_UP = Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);
    private static final VoxelShape SHAPE_DOWN = Block.box(0.0, 14.0, 0.0, 16.0, 16.0, 16.0);
    private static final VoxelShape SHAPE_NORTH = Block.box(0.0, 0.0, 14.0, 16.0, 16.0, 16.0);
    private static final VoxelShape SHAPE_SOUTH = Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 2.0);
    private static final VoxelShape SHAPE_WEST = Block.box(14.0, 0.0, 0.0, 16.0, 16.0, 16.0);
    private static final VoxelShape SHAPE_EAST = Block.box(0.0, 0.0, 0.0, 2.0, 16.0, 16.0);

    public LuminatorBlock1201(boolean flat, Properties settings) {
        super(settings.lightLevel(state -> state.getValue(LIT) ? 15 : 0));
        BlockState def = getStateDefinition().any().setValue(LIT, false).setValue(POWERED, false).setValue(WATERLOGGED, false);
        if (isFlat()) def = def.setValue(FACING, Direction.UP);
        registerDefaultState(def);
    }

    public static LuminatorBlock1201 create(boolean flat, Properties settings) {
        return flat ? new Flat(settings) : new LuminatorBlock1201(false, settings);
    }

    protected boolean isFlat() { return false; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT, POWERED, WATERLOGGED);
        if (isFlat()) builder.add(FACING);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LuminatorBlockEntity1201(pos, state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level world, BlockState state, BlockEntityType<T> type) {
        return world.isClientSide() || type != ModBlocks1201.LUMINATOR_ENTITY ? null
                : (w, p, s, be) -> LuminatorBlockEntity1201.tick(w, p, s, (LuminatorBlockEntity1201) be);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        boolean powered = ctx.getLevel().hasNeighborSignal(ctx.getClickedPos());
        boolean water = ctx.getLevel().getFluidState(ctx.getClickedPos()).getType() == Fluids.WATER;
        BlockState st = defaultBlockState().setValue(LIT, false).setValue(POWERED, powered).setValue(WATERLOGGED, water);
        return isFlat() ? st.setValue(FACING, ctx.getClickedFace()) : st;
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? com.ic2port.fabric.v26.util.World121.waterSource() : super.getFluidState(state);
    }

    @Override public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader world,
            net.minecraft.world.level.ScheduledTickAccess tickView, BlockPos pos, Direction direction, BlockPos neighborPos,
            BlockState neighborState, net.minecraft.util.RandomSource random) {
        if (state.getValue(WATERLOGGED)) tickView.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(world));
        return super.updateShape(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        if (!isFlat()) return super.getShape(state, world, pos, context);
        return switch (state.getValue(FACING)) {
            case DOWN -> SHAPE_DOWN;
            case NORTH -> SHAPE_NORTH;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            case EAST -> SHAPE_EAST;
            default -> SHAPE_UP;
        };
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
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getItemInHand(hand))
                || player.getItemInHand(hand).getItem() instanceof WrenchItem1201) {
            return InteractionResult.PASS;
        }
        if (!world.isClientSide() && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!world.isClientSide()) {
            boolean newOff = false;
            boolean shouldLight = false;
            if (world.getBlockEntity(pos) instanceof LuminatorBlockEntity1201 lum) {
                newOff = !lum.manualOff();
                lum.setManualOff(newOff);
                shouldLight = !newOff && !world.hasNeighborSignal(pos) && lum.bufferNode().buffer().stored() > 0L;
            }
            if (state.getValue(LIT) != shouldLight) {
                world.setBlock(pos, state.setValue(LIT, shouldLight), Block.UPDATE_CLIENTS);
            }
            world.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.4f, newOff ? 0.85f : 1.15f);
        }
        return com.ic2port.fabric.v26.util.Use121.success(world.isClientSide());
    }

    @Override
    public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        EnergyNetworkHooks1201.invalidate(world, pos);
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }

    @Override
    public void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClientSide() && !oldState.is(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
            boolean nowPowered = world.hasNeighborSignal(pos);
            if (state.getValue(POWERED) != nowPowered) {
                world.setBlock(pos, state.setValue(POWERED, nowPowered).setValue(LIT, false), Block.UPDATE_CLIENTS);
            }
        }
        super.onPlace(state, world, pos, oldState, notify);
    }

    @Override public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation wireOrientation, boolean notify) {
        super.neighborChanged(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }
    private void ic2port$neighborUpdate(BlockState state, Level world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        if (!world.isClientSide()) {
            if (isFlat()) {
                BlockPos support = pos.relative(state.getValue(FACING).getOpposite());
                if (world.hasChunkAt(support) && world.isEmptyBlock(support)) {
                    world.destroyBlock(pos, true);
                    return;
                }
            }
            boolean nowPowered = world.hasNeighborSignal(pos);
            if (nowPowered != state.getValue(POWERED)) {
                BlockState next = state.setValue(POWERED, nowPowered);
                if (nowPowered) {
                    next = next.setValue(LIT, false);
                }
                world.setBlock(pos, next, Block.UPDATE_CLIENTS);
            }
        }
        }

    private static final class Flat extends LuminatorBlock1201 {
        Flat(Properties settings) { super(true, settings); }
        @Override protected boolean isFlat() { return true; }
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return state.hasProperty(FACING) ? state.setValue(FACING, rotation.rotate(state.getValue(FACING))) : state;
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.hasProperty(FACING) ? state.rotate(mirror.getRotation(state.getValue(FACING))) : state;
    }
}
