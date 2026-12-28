package com.ic2port.fabric.v114.block;

import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.entity.EntityContext;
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
import net.minecraft.world.IWorld;
import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;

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
        super(settings);
        BlockState def = getStateManager().getDefaultState().with(LIT, false).with(POWERED, false).with(WATERLOGGED, false);
        if (isFlat()) def = def.with(FACING, Direction.UP);
        setDefaultState(def);
    }

    @Override
    public int getLuminance(BlockState state) {
        return state.get(LIT) ? 15 : 0;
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

    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new LuminatorBlockEntity1201();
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

    @Override
    public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
            IWorld world, BlockPos pos, BlockPos neighborPos) {
        if (state.get(WATERLOGGED)) {
            world.getFluidTickScheduler().schedule(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        }
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, EntityContext context) {
        if (!isFlat()) return super.getOutlineShape(state, world, pos, context);
        switch (state.get(FACING)) {
    case DOWN:
return SHAPE_DOWN;
    case NORTH:
return SHAPE_NORTH;
    case SOUTH:
return SHAPE_SOUTH;
    case WEST:
return SHAPE_WEST;
    case EAST:
return SHAPE_EAST;
    default:
return SHAPE_UP;
}
    }

    @Override public boolean activate(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {


        return onUse(state, world, pos, player, hand, hit) == ActionResult.SUCCESS;


    }


    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))
                || player.getStackInHand(hand).getItem() instanceof WrenchItem1201) {
            return ActionResult.PASS;
        }
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (player.isSneaking()) return ActionResult.PASS;
        if (!world.isClient) {
            boolean newOff = false;
            boolean shouldLight = false;
            if (world.getBlockEntity(pos) instanceof LuminatorBlockEntity1201) { LuminatorBlockEntity1201 lum = (LuminatorBlockEntity1201) (world.getBlockEntity(pos)); 
                newOff = !lum.manualOff();
                lum.setManualOff(newOff);
                shouldLight = !newOff && !world.isReceivingRedstonePower(pos) && lum.bufferNode().buffer().stored() > 0L;
            }
            if (state.get(LIT) != shouldLight) {
                world.setBlockState(pos, state.with(LIT, shouldLight), 2);
            }
            world.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.4f, newOff ? 0.85f : 1.15f);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void onBlockRemoved(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onBlockRemoved(state, world, pos, newState, moved);
    }

    @Override
    public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        if (!world.isClient && !com.ic2port.fabric.v114.util.Misc116.isOf(oldState, this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
            boolean nowPowered = world.isReceivingRedstonePower(pos);
            if (state.get(POWERED) != nowPowered) {
                world.setBlockState(pos, state.with(POWERED, nowPowered).with(LIT, false), 2);
            }
        }
        super.onBlockAdded(state, world, pos, oldState, notify);
    }

    @Override
    public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        if (!world.isClient) {
            if (isFlat()) {
                BlockPos support = pos.offset(state.get(FACING).getOpposite());
                if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, support) && world.isAir(support)) {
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
                world.setBlockState(pos, next, 2);
            }
        }
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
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
