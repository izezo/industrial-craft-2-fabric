package com.ic2port.fabric.v114.mixin;

import com.ic2port.fabric.v114.entity.Ic2BoatEntity1201;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.tag.FluidTags;
import net.minecraft.tag.Tag;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Allows the IC2 Electric Boat to float and sail on lava identically to water,
 * matching IC2 Experimental 2.8.222 {@code EntityBoatElectric#isWater}, while
 * lifting the lava waterline above the inner floor because lava renders in the
 * solid pass (where {@code water_patch} cannot mask it).
 */
@Mixin(BoatEntity.class)
public abstract class BoatEntityMixin {
    @Unique
    private static final float IC2PORT_LAVA_BUOYANCY_OFFSET = 0.28f;

    @WrapOperation(
            //? if >=1.19 {
            /*method = {"getWaterHeightBelow", "checkBoatInWater", "getUnderWaterLocation"},
            *///?} else {
            method = {"method_7544", "checkBoatInWater", "getUnderWaterLocation"},
            //?}
            at = @At(
                    value = "INVOKE",
                    //? if >=1.19.3 {
                    /*target = "Lnet/minecraft/fluid/FluidState;isIn(Lnet/minecraft/registry/tag/TagKey;)Z"
                    *///?} else {
                    target = "Lnet/minecraft/fluid/FluidState;matches(Lnet/minecraft/tag/Tag;)Z"
                    //?}
            )
    )
    private boolean ic2port$electricBoatLavaAsWater(FluidState fluidState, Tag<Fluid> tag, Operation<Boolean> original) {
        if (original.call(fluidState, tag)) {
            return true;
        }
        return tag == FluidTags.WATER
                && (Object) this instanceof Ic2BoatEntity1201
                && ((Ic2BoatEntity1201) (Object) this).canFloatOnLava()
                && fluidState.matches(FluidTags.LAVA);
    }

    @WrapOperation(
            method = "checkBoatInWater",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/fluid/FluidState;getHeight(Lnet/minecraft/world/BlockView;Lnet/minecraft/util/math/BlockPos;)F"
            )
    )
    private float ic2port$electricBoatLavaHeight(FluidState fluidState, BlockView world, BlockPos pos, Operation<Float> original) {
        float h = original.call(fluidState, world, pos);
        if ((Object) this instanceof Ic2BoatEntity1201
                && ((Ic2BoatEntity1201) ((Object) this)).canFloatOnLava()
                && fluidState.matches(FluidTags.LAVA)
                && !fluidState.matches(FluidTags.WATER)) { Ic2BoatEntity1201 boat = (Ic2BoatEntity1201) ((Object) this); 
            return h + IC2PORT_LAVA_BUOYANCY_OFFSET;
        }
        return h;
    }

    //? if >=1.19 {
    /*@Inject(method = "getWaterHeightBelow", at = @At("RETURN"), cancellable = true)
    *///?} else {
    @Inject(method = "method_7544", at = @At("RETURN"), cancellable = true)
    //?}
    private void ic2port$electricBoatLavaDropHeight(CallbackInfoReturnable<Float> cir) {
        if (!((Object) this instanceof Ic2BoatEntity1201) || !((Ic2BoatEntity1201) ((Object) this)).canFloatOnLava()) {
            return;
        } Ic2BoatEntity1201 boat = (Ic2BoatEntity1201) ((Object) this); 
        float baseY = cir.getReturnValueF();
        net.minecraft.util.math.Box box = boat.getBoundingBox();
        int minX = net.minecraft.util.math.MathHelper.floor(box.x1);
        int maxX = net.minecraft.util.math.MathHelper.floor(box.x2);
        int minZ = net.minecraft.util.math.MathHelper.floor(box.z1);
        int maxZ = net.minecraft.util.math.MathHelper.floor(box.z2);
        int y = net.minecraft.util.math.MathHelper.floor(baseY - 0.05);
        BlockPos.Mutable mpos = new BlockPos.Mutable();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                mpos.set(x, y, z);
                if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(boat.world, mpos)) continue;
                FluidState fs = boat.world.getFluidState(mpos);
                if (fs.matches(FluidTags.LAVA) && !fs.matches(FluidTags.WATER)) {
                    cir.setReturnValue(baseY + IC2PORT_LAVA_BUOYANCY_OFFSET);
                    return;
                }
            }
        }
    }
}
