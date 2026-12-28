package com.ic2port.fabric.v121.mixin;

import com.ic2port.fabric.v121.config.Ic2Config1201;
import com.ic2port.fabric.v121.special.NukeBlock1201;
//? if <1.21.2 {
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
//? } else {
/*import java.util.List;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.explosion.ExplosionImpl;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ExplosionImpl.class)
public abstract class ExplosionMixin {
    @Shadow @Final private ServerWorld world;

    @Inject(method = "destroyBlocks", at = @At("HEAD"))
    private void ic2port$captureChainNukes(List<BlockPos> positions, CallbackInfo ci) {
        if (world == null || !Ic2Config1201.get().enableNuke()
                || !((ExplosionImpl) (Object) this).getDestructionType().destroysBlocks()) return;
        for (BlockPos pos : positions) {
            if (world.isChunkLoaded(pos) && world.getBlockState(pos).getBlock() instanceof NukeBlock1201) {
                NukeBlock1201.prepareChainDetonation(world, pos);
            }
        }
    }
}*/
//? }
