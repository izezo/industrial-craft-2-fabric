package com.ic2port.fabric.v1201.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/**
 * IC2 Sheet blocks:
 * - {@code sheet_rubber}: bouncy trampoline cancelling fall damage;
 * - {@code sheet_resin}: sticky surface slowing movement;
 * - {@code sheet_wool}: cushioned landing reducing fall damage by 90%.
 */
public final class Ic2SheetBlock1201 extends Block {
    private static final VoxelShape SHAPE = Block.createCuboidShape(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);
    private static final ThreadLocal<Boolean> REDUCING_WOOL_FALL = ThreadLocal.withInitial(() -> false);
    private final String sheetId;

    public Ic2SheetBlock1201(String sheetId, Settings settings) {
        super(settings);
        this.sheetId = sheetId;
    }

    public String sheetId() { return sheetId; }

    public static boolean onAllowDamage(net.minecraft.entity.LivingEntity entity,
            net.minecraft.entity.damage.DamageSource source, float amount) {
        if (REDUCING_WOOL_FALL.get()) return true;
        if (amount <= 0 || !source.isIn(net.minecraft.registry.tag.DamageTypeTags.IS_FALL)) return true;
        World world = entity.getWorld();
        if (world.isClient) return true;
        BlockState state = world.getBlockState(entity.getBlockPos());
        if (!(state.getBlock() instanceof Ic2SheetBlock1201 sheet)) return true;
        if ("sheet_rubber".equals(sheet.sheetId) && !entity.bypassesLandingEffects()) {
            return false;
        }
        if ("sheet_wool".equals(sheet.sheetId)) {
            float reduced = amount * 0.1f;
            if (reduced >= 0.5f) {
                REDUCING_WOOL_FALL.set(true);
                try {
                    entity.damage(source, reduced);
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

    @Override
    public void onLandedUpon(World world, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        if ("sheet_rubber".equals(sheetId)) {
            entity.handleFallDamage(fallDistance, 0.0f, world.getDamageSources().fall());
            return;
        }
        if ("sheet_wool".equals(sheetId)) {
            entity.handleFallDamage(fallDistance, 0.1f, world.getDamageSources().fall());
            return;
        }
        super.onLandedUpon(world, state, pos, entity, fallDistance);
    }

    @Override
    public void onEntityLand(BlockView world, Entity entity) {
        if ("sheet_rubber".equals(sheetId) && !entity.bypassesLandingEffects()) {
            Vec3d v = entity.getVelocity();
            if (v.y < -0.15) {
                double bounceY = Math.min(1.5, Math.max(0.55, -v.y * 0.92));
                entity.setVelocity(v.x, bounceY, v.z);
                entity.velocityModified = true;
                return;
            }
        }
        super.onEntityLand(world, entity);
    }

    @Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if ("sheet_resin".equals(sheetId)) {
            entity.slowMovement(state, new Vec3d(0.35, 0.25, 0.35));
        } else if ("sheet_rubber".equals(sheetId) && !entity.bypassesLandingEffects()) {
            Vec3d v = entity.getVelocity();
            if (v.y < -0.15 || (!world.isClient && entity.fallDistance > 0.2f)) {
                double bounceY = Math.min(1.5, Math.max(0.55,
                        Math.max(-v.y * 0.92, Math.sqrt(Math.max(0.0, entity.fallDistance)) * 0.22)));
                entity.setVelocity(v.x, bounceY, v.z);
                entity.velocityModified = true;
                entity.fallDistance = 0.0f;
            }
        }
        super.onEntityCollision(state, world, pos, entity);
    }
}
