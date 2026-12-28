package com.ic2port.fabric.v114.mixin;

import com.ic2port.fabric.v114.client.MiningLaserRenderer1201;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VisibleRegion;
import net.minecraft.client.render.WorldRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Renders active Mining Laser & Tesla Coil beams at the end of WorldRenderer.renderEntities on MC 1.14.4. */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
    @Inject(method = "renderEntities", at = @At("TAIL"))
    private void ic2port$renderLaserBeams(Camera camera, VisibleRegion visibleRegion, float tickDelta, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client != null && client.world != null) {
            MiningLaserRenderer1201.renderBeams(camera);
        }
    }
}
