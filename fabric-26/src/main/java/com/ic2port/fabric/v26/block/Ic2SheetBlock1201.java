package com.ic2port.fabric.v26.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * IC2 Sheet blocks:
 * - {@code sheet_rubber}: bouncy trampoline cancelling fall damage;
 * - {@code sheet_resin}: sticky surface slowing movement;
 * - {@code sheet_wool}: cushioned landing reducing fall damage by 90%.
 */
public final class Ic2SheetBlock1201 extends Block implements SimpleWaterloggedBlock {
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);
    private static final ThreadLocal<Boolean> REDUCING_WOOL_FALL = ThreadLocal.withInitial(() -> false);
    private final String sheetId;

    public Ic2SheetBlock1201(String sheetId, Properties settings) {
        super(settings.pushReaction(
                //? if <26.3 {
                net.minecraft.world.level.material.PushReaction.DESTROY
                //? } else {
                /*net.minecraft.world.level.material.PushReaction.POPPED*///? }
        ));
        this.sheetId = sheetId;
        registerDefaultState(getStateDefinition().any().setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
        return defaultBlockState().setValue(WATERLOGGED, water);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? com.ic2port.fabric.v26.util.World121.waterSource() : super.getFluidState(state);
    }

    @Override
    public boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader world, BlockPos pos) {
        return !world.isEmptyBlock(pos.below());
    }

    @Override public BlockState updateShape(BlockState state, net.minecraft.world.level.LevelReader world,
            net.minecraft.world.level.ScheduledTickAccess tickView, BlockPos pos, Direction direction, BlockPos neighborPos,
            BlockState neighborState, net.minecraft.util.RandomSource random) {
        if (!state.canSurvive(world, pos)) return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        if (state.getValue(WATERLOGGED)) tickView.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(world));
        return super.updateShape(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    public String sheetId() { return sheetId; }

    public static boolean onAllowDamage(LivingEntity entity,
            DamageSource source, float amount) {
        if (REDUCING_WOOL_FALL.get()) return true;
        if (amount <= 0 || !source.is(DamageTypeTags.IS_FALL)) return true;
        Level world = entity.level();
        if (world.isClientSide()) return true;
        AABB box = entity.getBoundingBox();
        int y = Mth.floor(entity.getY() - 0.05);
        int minX = Mth.floor(box.minX);
        int maxX = Mth.floor(box.maxX);
        int minZ = Mth.floor(box.minZ);
        int maxZ = Mth.floor(box.maxZ);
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
        if ("sheet_rubber".equals(sheet.sheetId) && !entity.isSuppressingBounce()) {
            return false;
        }
        if ("sheet_wool".equals(sheet.sheetId)) {
            float reduced = amount * 0.1f;
            if (reduced >= 0.5f) {
                REDUCING_WOOL_FALL.set(true);
                try {
                    com.ic2port.fabric.v26.util.Damage121.damage(entity, world, source, reduced);
                } finally {
                    REDUCING_WOOL_FALL.remove();
                }
            }
            return false;
        }
        return true;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void fallOn(Level world, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        if ("sheet_rubber".equals(sheetId) && !entity.isSuppressingBounce()) {
            entity.causeFallDamage(fallDistance, 0.0f, world.damageSources().fall());
            return;
        }
        super.fallOn(world, state, pos, entity, fallDistance);
    }

    //? if <26.2 {
    @Override
    public void updateEntityMovementAfterFallOn(BlockGetter world, Entity entity) {
        if ("sheet_rubber".equals(sheetId) && !entity.isSuppressingBounce()) {
            Vec3 v = entity.getDeltaMovement();
            if (v.y < -0.15) {
                double bounceY = Math.min(1.5, Math.max(0.55, -v.y * 0.92));
                entity.setDeltaMovement(v.x, bounceY, v.z);
                com.ic2port.fabric.v26.util.World121.markVelocityDirty(entity);
                return;
            }
        }
        super.updateEntityMovementAfterFallOn(world, entity);
    }
    //? } else {
    /*@Override
    public float getBounceRestitution() {
        return "sheet_rubber".equals(sheetId) ? 0.92f : 0.0f;
    }*///? }

    /*@Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, net.minecraft.entity.EntityCollisionHandler handler) {
        handleSheetCollision(state, world, pos, entity);
        super.onEntityCollision(state, world, pos, entity, handler);
    }*/
    @Override
    public void entityInside(BlockState state, Level world, BlockPos pos, Entity entity, net.minecraft.world.entity.InsideBlockEffectApplier handler, boolean bl) {
        handleSheetCollision(state, world, pos, entity);
        super.entityInside(state, world, pos, entity, handler, bl);
    }

    private void handleSheetCollision(BlockState state, Level world, BlockPos pos, Entity entity) {
        if ("sheet_resin".equals(sheetId)) {
            entity.makeStuckInBlock(state, new Vec3(0.35, 0.25, 0.35));
        } else if ("sheet_rubber".equals(sheetId) && !entity.isSuppressingBounce()) {
            Vec3 v = entity.getDeltaMovement();
            if (v.y < -0.15 || (!world.isClientSide() && entity.fallDistance > 0.2f)) {
                double bounceY = Math.min(1.5, Math.max(0.55,
                        Math.max(-v.y * 0.92, Math.sqrt(Math.max(0.0, entity.fallDistance)) * 0.22)));
                entity.setDeltaMovement(v.x, bounceY, v.z);
                com.ic2port.fabric.v26.util.World121.markVelocityDirty(entity);
                entity.fallDistance = 0.0f;
            }
        }
    }
}
