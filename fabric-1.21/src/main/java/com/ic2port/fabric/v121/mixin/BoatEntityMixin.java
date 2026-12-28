package com.ic2port.fabric.v121.mixin;

import com.ic2port.fabric.v121.entity.Ic2BoatEntity1201;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.vehicle.BoatEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.registry.tag.TagKey;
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
//? if <1.21.2 {
@Mixin(BoatEntity.class)
//? } else {
/*@Mixin(net.minecraft.entity.vehicle.AbstractBoatEntity.class)*/
//? }
public abstract class BoatEntityMixin {
    @Unique
    private static final float IC2PORT_LAVA_BUOYANCY_OFFSET = 0.28f;

    @WrapOperation(
            method = {"getWaterHeightBelow", "checkBoatInWater", "getUnderWaterLocation"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/fluid/FluidState;isIn(Lnet/minecraft/registry/tag/TagKey;)Z"
            )
    )
    private boolean ic2port$electricBoatLavaAsWater(FluidState fluidState, TagKey<Fluid> tag, Operation<Boolean> original) {
        if (original.call(fluidState, tag)) {
            return true;
        }
        return tag == FluidTags.WATER
                && (Object) this instanceof Ic2BoatEntity1201 boat
                && boat.canFloatOnLava()
                && fluidState.isIn(FluidTags.LAVA);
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
        if ((Object) this instanceof Ic2BoatEntity1201 boat
                && boat.canFloatOnLava()
                && fluidState.isIn(FluidTags.LAVA)
                && !fluidState.isIn(FluidTags.WATER)) {
            return h + IC2PORT_LAVA_BUOYANCY_OFFSET;
        }
        return h;
    }

    @Inject(method = "getWaterHeightBelow", at = @At("RETURN"), cancellable = true)
    private void ic2port$electricBoatLavaDropHeight(CallbackInfoReturnable<Float> cir) {
        if (!((Object) this instanceof Ic2BoatEntity1201 boat) || !boat.canFloatOnLava()) {
            return;
        }
        float baseY = cir.getReturnValueF();
        var box = boat.getBoundingBox();
        int minX = net.minecraft.util.math.MathHelper.floor(box.minX);
        int maxX = net.minecraft.util.math.MathHelper.floor(box.maxX);
        int minZ = net.minecraft.util.math.MathHelper.floor(box.minZ);
        int maxZ = net.minecraft.util.math.MathHelper.floor(box.maxZ);
        int y = net.minecraft.util.math.MathHelper.floor(baseY - 0.05);
        BlockPos.Mutable mpos = new BlockPos.Mutable();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                mpos.set(x, y, z);
                if (!com.ic2port.fabric.v121.util.World121.entityWorld(boat).isChunkLoaded(mpos)) continue;
                FluidState fs = com.ic2port.fabric.v121.util.World121.entityWorld(boat).getFluidState(mpos);
                if (fs.isIn(FluidTags.LAVA) && !fs.isIn(FluidTags.WATER)) {
                    cir.setReturnValue(baseY + IC2PORT_LAVA_BUOYANCY_OFFSET);
                    return;
                }
            }
        }
    }

    //? if >=1.21.2 {
    /*@Inject(method = "asItem", at = @At("HEAD"), cancellable = true)
    private void ic2port$boatDropItem(CallbackInfoReturnable<net.minecraft.item.Item> cir) {
        if ((Object) this instanceof Ic2BoatEntity1201 boat) {
            net.minecraft.item.Item item = com.ic2port.fabric.v121.ModItems1201.byId(boat.boatKind() + "_boat");
            if (item != null) cir.setReturnValue(item);
        }
    }

    @Inject(method = "getPickBlockStack", at = @At("HEAD"), cancellable = true)
    private void ic2port$boatPickBlock(CallbackInfoReturnable<net.minecraft.item.ItemStack> cir) {
        if ((Object) this instanceof Ic2BoatEntity1201 boat) {
            net.minecraft.item.Item item = com.ic2port.fabric.v121.ModItems1201.byId(boat.boatKind() + "_boat");
            if (item != null) cir.setReturnValue(new net.minecraft.item.ItemStack(item));
        }
    }*/
    //? }
}
