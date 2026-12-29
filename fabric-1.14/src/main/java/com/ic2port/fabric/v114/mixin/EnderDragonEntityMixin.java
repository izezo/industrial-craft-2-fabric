package com.ic2port.fabric.v114.mixin;

import com.ic2port.fabric.v114.util.BossImmuneBlocks;
import net.minecraft.entity.boss.dragon.EnderDragonEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Matches 1.16+ dragon_immune block tag on MC 1.14.4. */
@Mixin(EnderDragonEntity.class)
public abstract class EnderDragonEntityMixin {
    @Redirect(
            method = "method_6821(Lnet/minecraft/util/math/Box;)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;removeBlock(Lnet/minecraft/util/math/BlockPos;Z)Z")
    )
    private boolean ic2port$protectBlocks(World world, BlockPos pos, boolean move) {
        if (BossImmuneBlocks.isBossImmune(world.getBlockState(pos).getBlock())) {
            return false;
        }
        return world.removeBlock(pos, move);
    }
}
