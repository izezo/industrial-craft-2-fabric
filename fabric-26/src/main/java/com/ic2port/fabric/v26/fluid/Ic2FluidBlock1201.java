package com.ic2port.fabric.v26.fluid;

import com.ic2port.fabric.v26.Ic2DamageTypes1201;
import com.ic2port.fabric.v26.radiation.RadiationStatusEffect1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.phys.Vec3;

/** Custom IC2 fluid world block with distinct physical/status effects for all IC2 fluids. */
public final class Ic2FluidBlock1201 extends LiquidBlock {
    private final String fluidId;

    public Ic2FluidBlock1201(String fluidId, FlowingFluid fluid, Properties settings) {
        super(fluid, settings);
        this.fluidId = fluidId;
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return "pahoehoe_lava".equals(fluidId) || super.isRandomlyTicking(state);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        if ("pahoehoe_lava".equals(fluidId) && state.getFluidState().isSource() && random.nextInt(4) == 0) {
            boolean exposed = false;
            for (Direction dir : Direction.values()) {
                BlockPos adjPos = pos.relative(dir);
                if (!world.isLoaded(adjPos)) continue;
                BlockState adj = world.getBlockState(adjPos);
                if (adj.isAir() || adj.is(Blocks.WATER) || adj.is(Blocks.BASALT)) {
                    exposed = true;
                    break;
                }
            }
            if (exposed) {
                world.setBlock(pos, Blocks.BASALT.defaultBlockState(), Block.UPDATE_ALL);
                return;
            }
        }
        super.randomTick(state, world, pos, random);
    }

    /*@Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, net.minecraft.entity.EntityCollisionHandler handler) {
        super.onEntityCollision(state, world, pos, entity, handler);
        handleFluidCollision(state, world, pos, entity);
    }*/
    @Override
    public void entityInside(BlockState state, Level world, BlockPos pos, Entity entity, net.minecraft.world.entity.InsideBlockEffectApplier handler, boolean bl) {
        super.entityInside(state, world, pos, entity, handler, bl);
        handleFluidCollision(state, world, pos, entity);
    }

    private void handleFluidCollision(BlockState state, Level world, BlockPos pos, Entity entity) {
        switch (fluidId) {
            case "pahoehoe_lava" -> entity.makeStuckInBlock(state, new Vec3(0.5, 0.5, 0.5));
            case "construction_foam" -> entity.makeStuckInBlock(state, new Vec3(0.25, 0.25, 0.25));
            case "creosote", "biomass" -> entity.makeStuckInBlock(state, new Vec3(0.6, 0.6, 0.6));
            case "heavy_water" -> entity.makeStuckInBlock(state, new Vec3(0.75, 0.75, 0.75));
            default -> { }
        }
        if (world.isClientSide()) return;
        switch (fluidId) {
            case "pahoehoe_lava" -> {
                entity.igniteForSeconds(5);
                com.ic2port.fabric.v26.util.Damage121.damage(entity, world, world.damageSources().lava(), 4.0f);
            }
            case "hot_coolant" -> {
                entity.igniteForSeconds(3);
                if (world.getGameTime() % 10 == 0) {
                    com.ic2port.fabric.v26.util.Damage121.damage(entity, world, Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.SCALDING,
                            world.damageSources().inFire()), 2.0f);
                }
            }
            case "superheated_steam" -> {
                if (world.getGameTime() % 10 == 0) {
                    com.ic2port.fabric.v26.util.Damage121.damage(entity, world, Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.SCALDING,
                            world.damageSources().inFire()), 3.0f);
                }
            }
            case "steam" -> {
                if (world.getGameTime() % 15 == 0) {
                    com.ic2port.fabric.v26.util.Damage121.damage(entity, world, Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.SCALDING,
                            world.damageSources().inFire()), 1.5f);
                }
            }
            case "hot_water" -> {
                entity.clearFire();
                if (entity instanceof LivingEntity living && world.getGameTime() % 20 == 0) {
                    living.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
                }
            }
            case "coolant", "distilled_water" -> {
                entity.clearFire();
                if ("coolant".equals(fluidId) && entity instanceof LivingEntity living && world.getGameTime() % 20 == 0) {
                    living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0, true, false));
                }
            }
            case "construction_foam" -> { }
            case "creosote", "biomass" -> {
                if ("creosote".equals(fluidId) && entity instanceof LivingEntity living && world.getGameTime() % 20 == 0) {
                    living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0, true, false));
                }
            }
            case "biogas" -> {
                if (entity instanceof LivingEntity living && !RadiationStatusEffect1201.hasHazmatProtection(living)
                        && world.getGameTime() % 20 == 0) {
                    living.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 80, 0, true, false));
                }
            }
            case "weed_ex" -> {
                if (entity instanceof LivingEntity living && !RadiationStatusEffect1201.hasHazmatProtection(living)
                        && world.getGameTime() % 20 == 0) {
                    com.ic2port.fabric.v26.util.Damage121.damage(living, world, world.damageSources().magic(), 2.0f);
                    living.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0, true, false));
                }
            }
            case "uu_matter" -> {
                if (entity instanceof LivingEntity living && world.getGameTime() % 20 == 0) {
                    living.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
                    living.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 100, 0, true, false));
                }
            }
            case "milk" -> {
                entity.clearFire();
                if (entity instanceof LivingEntity living && world.getGameTime() % 20 == 0) {
                    var rad = living.getEffect(RadiationStatusEffect1201.RADIATION);
                    var radCopy = rad != null ? new MobEffectInstance(rad) : null;
                    living.removeAllEffects();
                    if (radCopy != null) living.addEffect(radCopy);
                }
            }
            case "heavy_water" -> {
                if (entity instanceof LivingEntity living && world.getGameTime() % 20 == 0) {
                    living.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 60, 0, true, false));
                }
            }
            case "oxygen" -> {
                if (entity instanceof LivingEntity living) {
                    living.setAirSupply(Math.min(living.getMaxAirSupply(), living.getAirSupply() + 4));
                }
            }
            case "hydrogen" -> {
                if (entity instanceof LivingEntity living && world.getGameTime() % 20 == 0) {
                    living.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 20, 0, true, false));
                }
            }
            default -> { }
        }
    }
}
