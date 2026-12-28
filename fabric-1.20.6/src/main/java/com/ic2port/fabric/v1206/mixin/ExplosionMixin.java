package com.ic2port.fabric.v1206.mixin;

import com.ic2port.fabric.v1206.config.Ic2Config1201;
import com.ic2port.fabric.v1206.special.NukeBlock1201;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Captures Nuke blast power and clears payload before Explosion.affectWorld sets blocks to AIR. */
@Mixin(Explosion.class)
public abstract class ExplosionMixin {
    @Shadow @Final private World world;
    @Shadow @Final private ObjectArrayList<BlockPos> affectedBlocks;
    @Shadow @Final private Explosion.DestructionType destructionType;

    @Inject(method = "affectWorld", at = @At("HEAD"))
    private void ic2port$captureChainNukes(boolean particles, CallbackInfo ci) {
        if (world == null || world.isClient || !Ic2Config1201.get().enableNuke()
                || (destructionType != Explosion.DestructionType.DESTROY
                    && destructionType != Explosion.DestructionType.DESTROY_WITH_DECAY)) return;
        for (BlockPos pos : affectedBlocks) {
            if (world.isChunkLoaded(pos) && world.getBlockState(pos).getBlock() instanceof NukeBlock1201) {
                NukeBlock1201.prepareChainDetonation(world, pos);
            }
        }
    }
}
