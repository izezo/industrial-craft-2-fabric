package com.ic2port.fabric.v1202.world;

import net.minecraft.block.*;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

/** Rubber wood log with resin spot facing; dry resin holes regenerate to wet spots over time. */
public final class RubberLogBlock1201 extends PillarBlock {
    public static final DirectionProperty FACING = Properties.HORIZONTAL_FACING;

    public RubberLogBlock1201(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState()
                .with(AXIS, Direction.Axis.Y)
                .with(FACING, Direction.NORTH));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(FACING);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return super.getPlacementState(ctx).with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (Registries.BLOCK.getId(this).getPath().equals("rubber_log_dry") && random.nextInt(5) == 0) {
            Block wet = Registries.BLOCK.get(new Identifier("ic2port:rubber_log_wet"));
            world.setBlockState(pos, wet.getDefaultState()
                    .with(AXIS, state.get(AXIS))
                    .with(FACING, state.get(FACING)), Block.NOTIFY_ALL);
        }
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return super.rotate(state, rotation).with(FACING, rotation.rotate(state.get(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
