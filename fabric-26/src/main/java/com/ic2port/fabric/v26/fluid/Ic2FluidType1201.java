package com.ic2port.fabric.v26.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;

/** Paired still/flowing fluid implementation (<26.4) or unified FlowingFluid (>=26.4). */
//? if <26.4 {
public abstract class Ic2FluidType1201 extends FlowingFluid {
    private final int color;
    private final int viscosity;
    private FlowingFluid stillFluid;
    private FlowingFluid flowingFluid;

    protected Ic2FluidType1201(int color, int viscosity) {
        this.color = color;
        this.viscosity = viscosity;
    }

    public static Ic2FluidType1201 createStill(int color, int viscosity) {
        return new Still(color, viscosity);
    }

    public static Ic2FluidType1201 createFlowing(int color, int viscosity) {
        return new Flowing(color, viscosity);
    }

    public int getColor() { return color; }
    public boolean isStillFluid() { return isSource(defaultFluidState()); }
    public void setPair(FlowingFluid stillFluid, FlowingFluid flowingFluid) {
        this.stillFluid = stillFluid;
        this.flowingFluid = flowingFluid;
    }

    @Override public Fluid getFlowing() { return flowingFluid; }
    @Override public Fluid getSource() { return stillFluid; }
    @Override protected boolean canConvertToSource(net.minecraft.server.level.ServerLevel world) { return false; }

    @Override protected void beforeDestroyingBlock(LevelAccessor world, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = state.hasBlockEntity() ? world.getBlockEntity(pos) : null;
        Block.dropResources(state, world, pos, blockEntity);
    }

    @Override protected int getSlopeFindDistance(LevelReader world) { return Math.max(1, Math.min(4, 4_000 / Math.max(1, viscosity))); }
    @Override protected int getDropOff(LevelReader world) { return 1; }
    @Override public Item getBucket() { return ModFluids1201.bucketFor(this); }

    @Override protected boolean canBeReplacedWith(FluidState state, BlockGetter world, BlockPos pos,
            Fluid fluid, Direction direction) {
        return !isSame(fluid) && direction == Direction.DOWN;
    }

    @Override public int getTickDelay(LevelReader world) { return Math.max(2, viscosity / 50); }
    @Override protected float getExplosionResistance() { return 100.0f; }

    @Override protected BlockState createLegacyBlock(FluidState state) {
        LiquidBlock block = ModFluids1201.blockFor(this);
        if (block == null) return Blocks.AIR.defaultBlockState();
        return block.defaultBlockState().setValue(LiquidBlock.LEVEL, FlowingFluid.getLegacyLevel(state));
    }

    @Override public boolean isSame(Fluid fluid) { return fluid == stillFluid || fluid == flowingFluid; }

    public static final class Still extends Ic2FluidType1201 {
        public Still(int color, int viscosity) { super(color, viscosity); }
        @Override public boolean isSource(FluidState state) { return true; }
        @Override public int getAmount(FluidState state) { return 8; }
    }

    public static final class Flowing extends Ic2FluidType1201 {
        public Flowing(int color, int viscosity) { super(color, viscosity); }
        @Override protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }
        @Override public boolean isSource(FluidState state) { return false; }
        @Override public int getAmount(FluidState state) { return state.getValue(LEVEL); }
    }
}
//? } else {
/*public final class Ic2FluidType1201 extends FlowingFluid {
    private final int color;
    private final int viscosity;

    private Ic2FluidType1201(String path, int color, int viscosity) {
        super(Fluid.Properties.of()
                .explosionResistance(100.0f)
                .bucketItem(ModFluids1201.bucketKeyFor(path)));
        this.color = color;
        this.viscosity = viscosity;
    }

    public static Ic2FluidType1201 createUnified(String path, int color, int viscosity) {
        return new Ic2FluidType1201(path, color, viscosity);
    }

    public int getColor() { return color; }
    public boolean isStillFluid() { return true; }
    public Ic2FluidType1201 getSourceFluid() { return this; }
    public Ic2FluidType1201 getFlowingFluid() { return this; }

    @Override protected boolean canConvertToSource(net.minecraft.server.level.ServerLevel world) { return false; }

    @Override protected void beforeDestroyingBlock(LevelAccessor world, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = state.hasBlockEntity() ? world.getBlockEntity(pos) : null;
        Block.dropResources(state, world, pos, blockEntity);
    }

    @Override protected int getSlopeFindDistance(LevelReader world) { return Math.max(1, Math.min(4, 4_000 / Math.max(1, viscosity))); }
    @Override protected int getDropOff(LevelReader world) { return 1; }

    @Override protected boolean canBeReplacedWith(FluidState state, BlockGetter world, BlockPos pos,
            FluidState other, Direction direction) {
        return !isSame(other.getType()) && direction == Direction.DOWN;
    }

    @Override public int getTickDelay(LevelReader world) { return Math.max(2, viscosity / 50); }

    @Override protected BlockState createLegacyBlock(FluidState state) {
        LiquidBlock block = ModFluids1201.blockFor(this);
        if (block == null) return Blocks.AIR.defaultBlockState();
        return block.defaultBlockState().setValue(LiquidBlock.LEVEL, FlowingFluid.getLegacyLevel(state));
    }

    public boolean isSame(Fluid fluid) { return fluid == this; }
}*///? }
