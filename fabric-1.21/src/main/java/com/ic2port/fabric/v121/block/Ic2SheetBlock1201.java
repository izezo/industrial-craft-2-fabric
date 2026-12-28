package com.ic2port.fabric.v121.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.Waterloggable;
import net.minecraft.entity.Entity;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.registry.tag.DamageTypeTags;

/**
 * IC2 Sheet blocks:
 * - {@code sheet_rubber}: bouncy trampoline cancelling fall damage;
 * - {@code sheet_resin}: sticky surface slowing movement;
 * - {@code sheet_wool}: cushioned landing reducing fall damage by 90%.
 */
public final class Ic2SheetBlock1201 extends Block implements Waterloggable {
    public static final BooleanProperty WATERLOGGED = Properties.WATERLOGGED;
    private static final VoxelShape SHAPE = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);
    private static final ThreadLocal<Boolean> REDUCING_WOOL_FALL = ThreadLocal.withInitial(() -> false);
    private final String sheetId;

    public Ic2SheetBlock1201(String sheetId, Settings settings) {
        super(settings.pistonBehavior(net.minecraft.block.piston.PistonBehavior.DESTROY));
        this.sheetId = sheetId;
        setDefaultState(getStateManager().getDefaultState().with(WATERLOGGED, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        boolean water = context.getWorld().getFluidState(context.getBlockPos()).getFluid() == Fluids.WATER;
        return getDefaultState().with(WATERLOGGED, water);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.get(WATERLOGGED) ? Fluids.WATER.getStill(false) : super.getFluidState(state);
    }

    @Override
    public boolean canPlaceAt(BlockState state, net.minecraft.world.WorldView world, BlockPos pos) {
        return !world.isAir(pos.down());
    }

    //? if <1.21.2 {
    @Override public BlockState getStateForNeighborUpdate(BlockState state, Direction direction, BlockState neighborState,
            WorldAccess world, BlockPos pos, BlockPos neighborPos) {
        if (!state.canPlaceAt(world, pos)) return net.minecraft.block.Blocks.AIR.getDefaultState();
        if (state.get(WATERLOGGED)) world.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        return super.getStateForNeighborUpdate(state, direction, neighborState, world, pos, neighborPos);
    }
    //? } else {
    /*@Override public BlockState getStateForNeighborUpdate(BlockState state, net.minecraft.world.WorldView world,
            net.minecraft.world.tick.ScheduledTickView tickView, BlockPos pos, Direction direction, BlockPos neighborPos,
            BlockState neighborState, net.minecraft.util.math.random.Random random) {
        if (!state.canPlaceAt(world, pos)) return net.minecraft.block.Blocks.AIR.getDefaultState();
        if (state.get(WATERLOGGED)) tickView.scheduleFluidTick(pos, Fluids.WATER, Fluids.WATER.getTickRate(world));
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }*/
    //? }

    public String sheetId() { return sheetId; }

    public static boolean onAllowDamage(LivingEntity entity,
            DamageSource source, float amount) {
        if (REDUCING_WOOL_FALL.get()) return true;
        if (amount <= 0 || !source.isIn(DamageTypeTags.IS_FALL)) return true;
        //? if <1.21.9 {
        World world = entity.getWorld();
        //? } else {
        /*World world = entity.getEntityWorld();*/
        //? }
        if (world.isClient) return true;
        Box box = entity.getBoundingBox();
        int y = MathHelper.floor(entity.getY() - 0.05);
        int minX = MathHelper.floor(box.minX);
        int maxX = MathHelper.floor(box.maxX);
        int minZ = MathHelper.floor(box.minZ);
        int maxZ = MathHelper.floor(box.maxZ);
        Ic2SheetBlock1201 sheet = null;
        for (int x = minX; x <= maxX && sheet == null; x++) {
            for (int z = minZ; z <= maxZ && sheet == null; z++) {
                BlockState state = world.getBlockState(new BlockPos(x, y, z));
                if (state.getBlock() instanceof Ic2SheetBlock1201 candidate) {
                    sheet = candidate;
                } else {
                    BlockState above = world.getBlockState(new BlockPos(x, y + 1, z));
                    if (above.getBlock() instanceof Ic2SheetBlock1201 candidateAbove) {
                        sheet = candidateAbove;
                    }
                }
            }
        }
        if (sheet == null) return true;
        if ("sheet_rubber".equals(sheet.sheetId) && !entity.bypassesLandingEffects()) {
            return false;
        }
        if ("sheet_wool".equals(sheet.sheetId)) {
            float reduced = amount * 0.1f;
            if (reduced >= 0.5f) {
                REDUCING_WOOL_FALL.set(true);
                try {
                    com.ic2port.fabric.v121.util.Damage121.damage(entity, world, source, reduced);
                } finally {
                    REDUCING_WOOL_FALL.remove();
                }
            }
            return false;
        }
        return true;
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    //? if <1.21.5 {
    @Override
    public void onLandedUpon(World world, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        if ("sheet_rubber".equals(sheetId) && !entity.bypassesLandingEffects()) {
            entity.handleFallDamage(fallDistance, 0.0f, world.getDamageSources().fall());
            return;
        }
        super.onLandedUpon(world, state, pos, entity, fallDistance);
    }
    //? } else {
    /*@Override
    public void onLandedUpon(World world, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        if ("sheet_rubber".equals(sheetId) && !entity.bypassesLandingEffects()) {
            entity.handleFallDamage(fallDistance, 0.0f, world.getDamageSources().fall());
            return;
        }
        super.onLandedUpon(world, state, pos, entity, fallDistance);
    }*/
    //? }

    @Override
    public void onEntityLand(BlockView world, Entity entity) {
        if ("sheet_rubber".equals(sheetId) && !entity.bypassesLandingEffects()) {
            Vec3d v = entity.getVelocity();
            if (v.y < -0.15) {
                double bounceY = Math.min(1.5, Math.max(0.55, -v.y * 0.92));
                entity.setVelocity(v.x, bounceY, v.z);
                com.ic2port.fabric.v121.util.World121.markVelocityDirty(entity);
                return;
            }
        }
        super.onEntityLand(world, entity);
    }

    //? if <1.21.5 {
    @Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        handleSheetCollision(state, world, pos, entity);
        super.onEntityCollision(state, world, pos, entity);
    }
    //? } else if <1.21.9 {
    /*@Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, net.minecraft.entity.EntityCollisionHandler handler) {
        handleSheetCollision(state, world, pos, entity);
        super.onEntityCollision(state, world, pos, entity, handler);
    }*/
    //? } else {
    /*@Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, net.minecraft.entity.EntityCollisionHandler handler, boolean bl) {
        handleSheetCollision(state, world, pos, entity);
        super.onEntityCollision(state, world, pos, entity, handler, bl);
    }*/
    //? }

    private void handleSheetCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if ("sheet_resin".equals(sheetId)) {
            entity.slowMovement(state, new Vec3d(0.35, 0.25, 0.35));
        } else if ("sheet_rubber".equals(sheetId) && !entity.bypassesLandingEffects()) {
            Vec3d v = entity.getVelocity();
            if (v.y < -0.15 || (!world.isClient && entity.fallDistance > 0.2f)) {
                double bounceY = Math.min(1.5, Math.max(0.55,
                        Math.max(-v.y * 0.92, Math.sqrt(Math.max(0.0, entity.fallDistance)) * 0.22)));
                entity.setVelocity(v.x, bounceY, v.z);
                com.ic2port.fabric.v121.util.World121.markVelocityDirty(entity);
                entity.fallDistance = 0.0f;
            }
        }
    }
}
