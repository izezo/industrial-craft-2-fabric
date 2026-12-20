package com.ic2port.fabric.v1201.fluid;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.Item;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import net.minecraft.block.Blocks;
import net.minecraft.world.World;

/** Paired still/flowing fluid implementation with a registered source block. */
public final class Ic2FluidType1201 extends FlowableFluid {
    private final int color;
    private final int viscosity;
    private final boolean still;
    private FlowableFluid stillFluid;
    private FlowableFluid flowingFluid;

    public Ic2FluidType1201(int color, int viscosity, boolean still) {
        this.color = color;
        this.viscosity = viscosity;
        this.still = still;
    }

    public int getColor() { return color; }
    public boolean isStillFluid() { return still; }
    public void setPair(FlowableFluid stillFluid, FlowableFluid flowingFluid) {
        this.stillFluid = stillFluid;
        this.flowingFluid = flowingFluid;
    }

    @Override public Fluid getFlowing() { return flowingFluid; }
    @Override public Fluid getStill() { return stillFluid; }
    @Override protected boolean isInfinite(World world) { return false; }

    @Override protected void beforeBreakingBlock(WorldAccess world, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = state.hasBlockEntity() ? world.getBlockEntity(pos) : null;
        Block.dropStacks(state, world, pos, blockEntity);
    }

    @Override protected int getFlowSpeed(WorldView world) { return Math.max(1, Math.min(4, 4_000 / Math.max(1, viscosity))); }
    @Override protected int getLevelDecreasePerBlock(WorldView world) { return 1; }
    @Override public Item getBucketItem() { return ModFluids1201.bucketFor(this); }

    @Override protected boolean canBeReplacedWith(FluidState state, BlockView world, BlockPos pos,
            Fluid fluid, Direction direction) {
        return !matchesType(fluid) && direction == Direction.DOWN;
    }

    @Override public int getTickRate(WorldView world) { return Math.max(2, viscosity / 50); }
    @Override protected float getBlastResistance() { return 100.0f; }

    @Override protected BlockState toBlockState(FluidState state) {
        FluidBlock block = ModFluids1201.blockFor(this);
        if (block == null) return Blocks.AIR.getDefaultState();
        return block.getDefaultState().with(FluidBlock.LEVEL, FlowableFluid.getBlockStateLevel(state));
    }

    @Override public boolean isStill(FluidState state) { return still; }
    @Override public int getLevel(FluidState state) { return still ? 8 : state.get(LEVEL); }
    @Override protected void appendProperties(StateManager.Builder<Fluid, FluidState> builder) {
        super.appendProperties(builder);
        if (!still) builder.add(LEVEL);
    }
    @Override public boolean matchesType(Fluid fluid) { return fluid == stillFluid || fluid == flowingFluid; }
}
