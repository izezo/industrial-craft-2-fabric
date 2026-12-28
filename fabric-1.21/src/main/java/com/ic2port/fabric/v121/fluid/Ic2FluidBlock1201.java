package com.ic2port.fabric.v121.fluid;

import com.ic2port.fabric.v121.Ic2DamageTypes1201;
import com.ic2port.fabric.v121.radiation.RadiationStatusEffect1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;

/** Custom IC2 fluid world block with distinct physical/status effects for all IC2 fluids. */
public final class Ic2FluidBlock1201 extends FluidBlock {
    private final String fluidId;

    public Ic2FluidBlock1201(String fluidId, FlowableFluid fluid, Settings settings) {
        super(fluid, settings);
        this.fluidId = fluidId;
    }

    @Override
    public boolean hasRandomTicks(BlockState state) {
        return "pahoehoe_lava".equals(fluidId) || super.hasRandomTicks(state);
    }

    @Override
    public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if ("pahoehoe_lava".equals(fluidId) && state.getFluidState().isStill() && random.nextInt(4) == 0) {
            boolean exposed = false;
            for (Direction dir : Direction.values()) {
                BlockPos adjPos = pos.offset(dir);
                if (!world.isChunkLoaded(adjPos)) continue;
                BlockState adj = world.getBlockState(adjPos);
                if (adj.isAir() || adj.isOf(Blocks.WATER) || adj.isOf(Blocks.BASALT)) {
                    exposed = true;
                    break;
                }
            }
            if (exposed) {
                world.setBlockState(pos, Blocks.BASALT.getDefaultState(), Block.NOTIFY_ALL);
                return;
            }
        }
        super.randomTick(state, world, pos, random);
    }

    //? if <1.21.5 {
    @Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        super.onEntityCollision(state, world, pos, entity);
        handleFluidCollision(state, world, pos, entity);
    }
    //? } else if <1.21.9 {
    /*@Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, net.minecraft.entity.EntityCollisionHandler handler) {
        super.onEntityCollision(state, world, pos, entity, handler);
        handleFluidCollision(state, world, pos, entity);
    }*/
    //? } else {
    /*@Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity, net.minecraft.entity.EntityCollisionHandler handler, boolean bl) {
        super.onEntityCollision(state, world, pos, entity, handler, bl);
        handleFluidCollision(state, world, pos, entity);
    }*/
    //? }

    private void handleFluidCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        switch (fluidId) {
            case "pahoehoe_lava" -> entity.slowMovement(state, new Vec3d(0.5, 0.5, 0.5));
            case "construction_foam" -> entity.slowMovement(state, new Vec3d(0.25, 0.25, 0.25));
            case "creosote", "biomass" -> entity.slowMovement(state, new Vec3d(0.6, 0.6, 0.6));
            case "heavy_water" -> entity.slowMovement(state, new Vec3d(0.75, 0.75, 0.75));
            default -> { }
        }
        if (world.isClient) return;
        switch (fluidId) {
            case "pahoehoe_lava" -> {
                entity.setOnFireFor(5);
                com.ic2port.fabric.v121.util.Damage121.damage(entity, world, world.getDamageSources().lava(), 4.0f);
            }
            case "hot_coolant" -> {
                entity.setOnFireFor(3);
                if (world.getTime() % 10 == 0) {
                    com.ic2port.fabric.v121.util.Damage121.damage(entity, world, Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.SCALDING,
                            world.getDamageSources().inFire()), 2.0f);
                }
            }
            case "superheated_steam" -> {
                if (world.getTime() % 10 == 0) {
                    com.ic2port.fabric.v121.util.Damage121.damage(entity, world, Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.SCALDING,
                            world.getDamageSources().inFire()), 3.0f);
                }
            }
            case "steam" -> {
                if (world.getTime() % 15 == 0) {
                    com.ic2port.fabric.v121.util.Damage121.damage(entity, world, Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.SCALDING,
                            world.getDamageSources().inFire()), 1.5f);
                }
            }
            case "hot_water" -> {
                entity.extinguish();
                if (entity instanceof LivingEntity living && world.getTime() % 20 == 0) {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 60, 0, true, false));
                }
            }
            case "coolant", "distilled_water" -> {
                entity.extinguish();
                if ("coolant".equals(fluidId) && entity instanceof LivingEntity living && world.getTime() % 20 == 0) {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 0, true, false));
                }
            }
            case "construction_foam" -> { }
            case "creosote", "biomass" -> {
                if ("creosote".equals(fluidId) && entity instanceof LivingEntity living && world.getTime() % 20 == 0) {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 0, true, false));
                }
            }
            case "biogas" -> {
                if (entity instanceof LivingEntity living && !RadiationStatusEffect1201.hasHazmatProtection(living)
                        && world.getTime() % 20 == 0) {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 80, 0, true, false));
                }
            }
            case "weed_ex" -> {
                if (entity instanceof LivingEntity living && !RadiationStatusEffect1201.hasHazmatProtection(living)
                        && world.getTime() % 20 == 0) {
                    com.ic2port.fabric.v121.util.Damage121.damage(living, world, world.getDamageSources().magic(), 2.0f);
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 60, 0, true, false));
                }
            }
            case "uu_matter" -> {
                if (entity instanceof LivingEntity living && world.getTime() % 20 == 0) {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 60, 0, true, false));
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 100, 0, true, false));
                }
            }
            case "milk" -> {
                entity.extinguish();
                if (entity instanceof LivingEntity living && world.getTime() % 20 == 0) {
                    var rad = living.getStatusEffect(RadiationStatusEffect1201.RADIATION);
                    var radCopy = rad != null ? new StatusEffectInstance(rad) : null;
                    living.clearStatusEffects();
                    if (radCopy != null) living.addStatusEffect(radCopy);
                }
            }
            case "heavy_water" -> {
                if (entity instanceof LivingEntity living && world.getTime() % 20 == 0) {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 60, 0, true, false));
                }
            }
            case "oxygen" -> {
                if (entity instanceof LivingEntity living) {
                    living.setAir(Math.min(living.getMaxAir(), living.getAir() + 4));
                }
            }
            case "hydrogen" -> {
                if (entity instanceof LivingEntity living && world.getTime() % 20 == 0) {
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 20, 0, true, false));
                }
            }
            default -> { }
        }
    }
}
