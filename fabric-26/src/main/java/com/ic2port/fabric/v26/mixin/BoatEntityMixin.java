package com.ic2port.fabric.v26.mixin;

import com.ic2port.fabric.v26.entity.Ic2BoatEntity1201;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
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
@Mixin(net.minecraft.world.entity.vehicle.boat.AbstractBoat.class)
public abstract class BoatEntityMixin {
    @Unique
    private static final float IC2PORT_LAVA_BUOYANCY_OFFSET = 0.28f;

    @WrapOperation(
            method = {"getWaterLevelAbove", "checkInWater", "isUnderwater"},
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/material/FluidState;is(Lnet/minecraft/tags/TagKey;)Z"
            )
    )
    private boolean ic2port$electricBoatLavaAsWater(FluidState fluidState, TagKey<Fluid> tag, Operation<Boolean> original) {
        if (original.call(fluidState, tag)) {
            return true;
        }
        return tag == FluidTags.WATER
                && (Object) this instanceof Ic2BoatEntity1201 boat
                && boat.canFloatOnLava()
                && fluidState.is(FluidTags.LAVA);
    }

    @WrapOperation(
            method = "checkInWater",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/material/FluidState;getHeight(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)F"
            )
    )
    private float ic2port$electricBoatLavaHeight(FluidState fluidState, BlockGetter world, BlockPos pos, Operation<Float> original) {
        float h = original.call(fluidState, world, pos);
        if ((Object) this instanceof Ic2BoatEntity1201 boat
                && boat.canFloatOnLava()
                && fluidState.is(FluidTags.LAVA)
                && !fluidState.is(FluidTags.WATER)) {
            return h + IC2PORT_LAVA_BUOYANCY_OFFSET;
        }
        return h;
    }

    @Inject(method = "getWaterLevelAbove", at = @At("RETURN"), cancellable = true)
    private void ic2port$electricBoatLavaDropHeight(CallbackInfoReturnable<Float> cir) {
        if (!((Object) this instanceof Ic2BoatEntity1201 boat) || !boat.canFloatOnLava()) {
            return;
        }
        float baseY = cir.getReturnValueF();
        var box = boat.getBoundingBox();
        int minX = net.minecraft.util.Mth.floor(box.minX);
        int maxX = net.minecraft.util.Mth.floor(box.maxX);
        int minZ = net.minecraft.util.Mth.floor(box.minZ);
        int maxZ = net.minecraft.util.Mth.floor(box.maxZ);
        int y = net.minecraft.util.Mth.floor(baseY - 0.05);
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                mpos.set(x, y, z);
                if (!com.ic2port.fabric.v26.util.World121.entityWorld(boat).hasChunkAt(mpos)) continue;
                FluidState fs = com.ic2port.fabric.v26.util.World121.entityWorld(boat).getFluidState(mpos);
                if (fs.is(FluidTags.LAVA) && !fs.is(FluidTags.WATER)) {
                    cir.setReturnValue(baseY + IC2PORT_LAVA_BUOYANCY_OFFSET);
                    return;
                }
            }
        }
    }

    @Inject(method = "getDropItem", at = @At("HEAD"), cancellable = true)
    private void ic2port$boatDropItem(CallbackInfoReturnable<net.minecraft.world.item.Item> cir) {
        if ((Object) this instanceof Ic2BoatEntity1201 boat) {
            net.minecraft.world.item.Item item = com.ic2port.fabric.v26.ModItems1201.byId(boat.boatKind() + "_boat");
            if (item != null) cir.setReturnValue(item);
        }
    }

    @Inject(method = "getPickResult", at = @At("HEAD"), cancellable = true)
    private void ic2port$boatPickResult(CallbackInfoReturnable<net.minecraft.world.item.ItemStack> cir) {
        if ((Object) this instanceof Ic2BoatEntity1201 boat) {
            net.minecraft.world.item.Item item = com.ic2port.fabric.v26.ModItems1201.byId(boat.boatKind() + "_boat");
            if (item != null) cir.setReturnValue(new net.minecraft.world.item.ItemStack(item));
        }
    }
}
