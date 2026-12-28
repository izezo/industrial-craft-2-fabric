package com.ic2port.fabric.v114.fluid;

import com.ic2port.fabric.v114.Ic2DamageTypes1201;
import com.ic2port.fabric.v114.radiation.RadiationStatusEffect1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.fluid.BaseFluid;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
/*mc-rng*/import java.util.Random;
import net.minecraft.world.World;

/** Custom IC2 fluid world block with distinct physical/status effects for all IC2 fluids. */
public final class Ic2FluidBlock1201 extends FluidBlock {
    private final String fluidId;

    public Ic2FluidBlock1201(String fluidId, BaseFluid fluid, Settings settings) {
        super(fluid, settings);
        this.fluidId = fluidId;
    }

    @Override
    public boolean hasRandomTicks(BlockState state) {
        return "pahoehoe_lava".equals(fluidId) || super.hasRandomTicks(state);
    }

    @Override
    public void onRandomTick(BlockState state, World world, BlockPos pos, Random random) {
        if ("pahoehoe_lava".equals(fluidId) && state.getFluidState().isStill() && random.nextInt(4) == 0) {
            boolean exposed = false;
            for (Direction dir : Direction.values()) {
                BlockPos adjPos = pos.offset(dir);
                if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, adjPos)) continue;
                BlockState adj = world.getBlockState(adjPos);
                if (adj.isAir() || com.ic2port.fabric.v114.util.Misc116.isOf(adj, Blocks.WATER) || com.ic2port.fabric.v114.util.Misc116.isOf(adj, com.ic2port.fabric.v114.ModBlocks1201.blockById("basalt"))) {
                    exposed = true;
                    break;
                }
            }
            if (exposed) {
                world.setBlockState(pos, com.ic2port.fabric.v114.ModBlocks1201.blockById("basalt").getDefaultState(), 3);
                return;
            }
        }
        super.onRandomTick(state, world, pos, random);
    }

    @Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        super.onEntityCollision(state, world, pos, entity);
        switch (fluidId) {
    case "pahoehoe_lava":
        entity.slowMovement(state, new Vec3d(0.5, 0.5, 0.5));
        break;
    case "construction_foam":
        entity.slowMovement(state, new Vec3d(0.25, 0.25, 0.25));
        break;
    case "creosote":
    case "biomass":
        entity.slowMovement(state, new Vec3d(0.6, 0.6, 0.6));
        break;
    case "heavy_water":
        entity.slowMovement(state, new Vec3d(0.75, 0.75, 0.75));
        break;
    default:
        {
            
        }
        break;
}
        if (world.isClient) return;
        switch (fluidId) {
    case "pahoehoe_lava":
        {
            entity.setOnFireFor(5);
                entity.damage(com.ic2port.fabric.v114.util.Damage119.lava(world), 4.0f);
        }
        break;
    case "hot_coolant":
        {
            entity.setOnFireFor(3);
                if (world.getTime() % 10 == 0) {
                    entity.damage(Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.SCALDING,
                            com.ic2port.fabric.v114.util.Damage119.inFire(world)), 2.0f);
                }
        }
        break;
    case "superheated_steam":
        {
            if (world.getTime() % 10 == 0) {
                    entity.damage(Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.SCALDING,
                            com.ic2port.fabric.v114.util.Damage119.inFire(world)), 3.0f);
                }
        }
        break;
    case "steam":
        {
            if (world.getTime() % 15 == 0) {
                    entity.damage(Ic2DamageTypes1201.source(world, Ic2DamageTypes1201.SCALDING,
                            com.ic2port.fabric.v114.util.Damage119.inFire(world)), 1.5f);
                }
        }
        break;
    case "hot_water":
        {
            entity.extinguish();
                if (entity instanceof LivingEntity && world.getTime() % 20 == 0) { LivingEntity living = (LivingEntity) (entity); 
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 60, 0, true, false));
                }
        }
        break;
    case "coolant":
    case "distilled_water":
        {
            entity.extinguish();
                if ("coolant".equals(fluidId) && entity instanceof LivingEntity && world.getTime() % 20 == 0) { LivingEntity living = (LivingEntity) (entity); 
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 0, true, false));
                }
        }
        break;
    case "construction_foam":
        {
            
        }
        break;
    case "creosote":
    case "biomass":
        {
            if ("creosote".equals(fluidId) && entity instanceof LivingEntity && world.getTime() % 20 == 0) { LivingEntity living = (LivingEntity) (entity); 
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, 40, 0, true, false));
                }
        }
        break;
    case "biogas":
        {
            if (entity instanceof LivingEntity && !RadiationStatusEffect1201.hasHazmatProtection(((LivingEntity) (entity)))
                        && world.getTime() % 20 == 0) { LivingEntity living = (LivingEntity) (entity); 
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.NAUSEA, 80, 0, true, false));
                }
        }
        break;
    case "weed_ex":
        {
            if (entity instanceof LivingEntity && !RadiationStatusEffect1201.hasHazmatProtection(((LivingEntity) (entity)))
                        && world.getTime() % 20 == 0) { LivingEntity living = (LivingEntity) (entity); 
                    living.damage(com.ic2port.fabric.v114.util.Damage119.magic(world), 2.0f);
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 60, 0, true, false));
                }
        }
        break;
    case "uu_matter":
        {
            if (entity instanceof LivingEntity && world.getTime() % 20 == 0) { LivingEntity living = (LivingEntity) (entity); 
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 60, 0, true, false));
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 100, 0, true, false));
                }
        }
        break;
    case "milk":
        {
            entity.extinguish();
                if (entity instanceof LivingEntity && world.getTime() % 20 == 0) { LivingEntity living = (LivingEntity) (entity); 
                    net.minecraft.entity.effect.StatusEffectInstance rad = living.getStatusEffect(RadiationStatusEffect1201.RADIATION);
                    net.minecraft.entity.effect.StatusEffectInstance radCopy = rad != null ? new StatusEffectInstance(rad) : null;
                    living.clearStatusEffects();
                    if (radCopy != null) living.addStatusEffect(radCopy);
                }
        }
        break;
    case "heavy_water":
        {
            if (entity instanceof LivingEntity && world.getTime() % 20 == 0) { LivingEntity living = (LivingEntity) (entity); 
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.MINING_FATIGUE, 60, 0, true, false));
                }
        }
        break;
    case "oxygen":
        {
            if (entity instanceof LivingEntity) { LivingEntity living = (LivingEntity) (entity); 
                    living.setAir(Math.min(living.getMaxAir(), living.getAir() + 4));
                }
        }
        break;
    case "hydrogen":
        {
            if (entity instanceof LivingEntity && world.getTime() % 20 == 0) { LivingEntity living = (LivingEntity) (entity); 
                    living.addStatusEffect(new StatusEffectInstance(StatusEffects.LEVITATION, 20, 0, true, false));
                }
        }
        break;
    default:
        {
            
        }
        break;
}
    }
}
