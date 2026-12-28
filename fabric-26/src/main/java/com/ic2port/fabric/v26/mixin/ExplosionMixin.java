package com.ic2port.fabric.v26.mixin;

import com.ic2port.fabric.v26.config.Ic2Config1201;
import com.ic2port.fabric.v26.special.NukeBlock1201;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerExplosion.class)
public abstract class ExplosionMixin {
    @Shadow @Final private ServerLevel level;

    @Inject(method = "interactWithBlocks", at = @At("HEAD"))
    private void ic2port$captureChainNukes(List<BlockPos> positions, CallbackInfo ci) {
        if (level == null || !Ic2Config1201.get().enableNuke()) return;
        net.minecraft.world.level.Explosion.BlockInteraction bi = ((ServerExplosion) (Object) this).getBlockInteraction();
        if (bi != net.minecraft.world.level.Explosion.BlockInteraction.DESTROY
                && bi != net.minecraft.world.level.Explosion.BlockInteraction.DESTROY_WITH_DECAY) return;
        for (BlockPos pos : positions) {
            if (level.hasChunkAt(pos) && level.getBlockState(pos).getBlock() instanceof NukeBlock1201) {
                NukeBlock1201.prepareChainDetonation(level, pos);
            }
        }
    }
}
