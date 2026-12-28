package com.ic2port.fabric.v114.fluid;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.fluid.BaseFluid;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.Item;
import net.minecraft.state.StateManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.IWorld;
import net.minecraft.world.IWorld;
import net.minecraft.block.Blocks;
import net.minecraft.world.World;

/** Paired still/flowing fluid implementation with a registered source block. */
public abstract class Ic2FluidType1201 extends BaseFluid {
    private final int color;
    private final int viscosity;
    private BaseFluid stillFluid;
    private BaseFluid flowingFluid;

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
    public boolean isStillFluid() { return isStill(getDefaultState()); }
    public void setPair(BaseFluid stillFluid, BaseFluid flowingFluid) {
        this.stillFluid = stillFluid;
        this.flowingFluid = flowingFluid;
    }

    @Override public Fluid getFlowing() { return flowingFluid; }
    @Override public Fluid getStill() { return stillFluid; }
    //? if >=1.19.3 {
    /*@Override protected boolean isInfinite(World world) { return false; }
    *///?} else {
    @Override protected boolean isInfinite() { return false; }
    //?}

    @Override protected void beforeBreakingBlock(IWorld world, BlockPos pos, BlockState state) {
        BlockEntity blockEntity = state.getBlock().hasBlockEntity() ? world.getBlockEntity(pos) : null;
        Block.dropStacks(state, world.getWorld(), pos, blockEntity);
    }

    @Override protected int method_15733(net.minecraft.world.CollisionView world) { return Math.max(1, Math.min(4, 4_000 / Math.max(1, viscosity))); }
    @Override protected int getLevelDecreasePerBlock(net.minecraft.world.CollisionView world) { return 1; }
    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    @Override protected net.minecraft.client.render.RenderLayer getRenderLayer() { return net.minecraft.client.render.RenderLayer.TRANSLUCENT; }
    @Override public Item getBucketItem() { return ModFluids1201.bucketFor(this); }

    @Override protected boolean canBeReplacedWith(FluidState state, BlockView world, BlockPos pos,
            Fluid fluid, Direction direction) {
        return !matchesType(fluid) && direction == Direction.DOWN;
    }

    @Override public int getTickRate(net.minecraft.world.CollisionView world) { return Math.max(2, viscosity / 50); }
    @Override protected float getBlastResistance() { return 100.0f; }

    @Override protected BlockState toBlockState(FluidState state) {
        FluidBlock block = ModFluids1201.blockFor(this);
        if (block == null) return Blocks.AIR.getDefaultState();
        return block.getDefaultState().with(FluidBlock.LEVEL, BaseFluid.method_15741(state));
    }

    @Override public boolean matchesType(Fluid fluid) { return fluid == stillFluid || fluid == flowingFluid; }

    public static final class Still extends Ic2FluidType1201 {
        public Still(int color, int viscosity) { super(color, viscosity); }
        @Override public boolean isStill(FluidState state) { return true; }
        @Override public int getLevel(FluidState state) { return 8; }
    }

    public static final class Flowing extends Ic2FluidType1201 {
        public Flowing(int color, int viscosity) { super(color, viscosity); }
        @Override protected void appendProperties(StateManager.Builder<Fluid, FluidState> builder) {
            super.appendProperties(builder);
            builder.add(LEVEL);
        }
        @Override public boolean isStill(FluidState state) { return false; }
        @Override public int getLevel(FluidState state) { return state.get(LEVEL); }
    }
}
