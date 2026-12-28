package com.ic2port.fabric.v26.world;

import net.minecraft.world.level.block.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** Rubber wood log with resin spot facing; dry resin holes regenerate to wet spots over time. */
public final class RubberLogBlock1201 extends RotatedPillarBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    public RubberLogBlock1201(Properties settings) {
        super(settings);
        registerDefaultState(getStateDefinition().any()
                .setValue(AXIS, Direction.Axis.Y)
                .setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return super.getStateForPlacement(ctx).setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if (BuiltInRegistries.BLOCK.getKey(this).getPath().equals("rubber_log_dry") && random.nextInt(5) == 0) {
            Block wet = BuiltInRegistries.BLOCK.getValue(Identifier.parse("ic2port:rubber_log_wet"));
            world.setBlock(pos, wet.defaultBlockState()
                    .setValue(AXIS, state.getValue(AXIS))
                    .setValue(FACING, state.getValue(FACING)), Block.UPDATE_ALL);
        }
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.world.level.block.Rotation rotation) {
        return super.rotate(state, rotation).setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.world.level.block.Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
