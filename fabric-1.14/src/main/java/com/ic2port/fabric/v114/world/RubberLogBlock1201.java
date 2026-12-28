package com.ic2port.fabric.v114.world;

import net.minecraft.block.*;
import net.minecraft.item.ItemPlacementContext;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
/*mc-rng*/import java.util.Random;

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
        return super.getPlacementState(ctx).with(FACING, ctx.getPlayerFacing().getOpposite());
    }

    @Override
    public void onRandomTick(BlockState state, net.minecraft.world.World world, BlockPos pos, Random random) {
        if (Reg119.BLOCK.getId(this).getPath().equals("rubber_log_dry") && random.nextInt(5) == 0) {
            Block wet = Reg119.BLOCK.get(new Identifier("ic2port:rubber_log_wet"));
            world.setBlockState(pos, wet.getDefaultState()
                    .with(AXIS, state.get(AXIS))
                    .with(FACING, state.get(FACING)), 3);
        }
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return super.rotate(state, rotation).with(FACING, rotation.rotate(state.get(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
