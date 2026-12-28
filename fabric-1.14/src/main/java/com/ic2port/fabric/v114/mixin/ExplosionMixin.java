package com.ic2port.fabric.v114.mixin;

import com.ic2port.fabric.v114.config.Ic2Config1201;
import com.ic2port.fabric.v114.special.NukeBlock1201;
//? if >=1.19 {
/*import it.unimi.dsi.fastutil.objects.ObjectArrayList;
*///?} else {
import java.util.List;
//?}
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
    //? if >=1.19 {
    /*@Shadow @Final private ObjectArrayList<BlockPos> affectedBlocks;
    *///?} else {
    @Shadow @Final private List<BlockPos> affectedBlocks;
    //?}
    //? if <1.19.4 {
    @Shadow @Final private Explosion.DestructionType blockDestructionType;
    //?}

    @Inject(method = "affectWorld", at = @At("HEAD"))
    private void ic2port$captureChainNukes(boolean particles, CallbackInfo ci) {
        if (world == null || world.isClient || !Ic2Config1201.get().enableNuke()) return;
        //? if >=1.19.4 {
        /*if (!((Explosion) (Object) this).shouldDestroy()) return;
        *///?} else {
        if (this.blockDestructionType == Explosion.DestructionType.NONE) return;
        //?}
        for (BlockPos pos : affectedBlocks) {
            if (com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, pos) && world.getBlockState(pos).getBlock() instanceof NukeBlock1201) {
                NukeBlock1201.prepareChainDetonation(world, pos);
            }
        }
    }
}
