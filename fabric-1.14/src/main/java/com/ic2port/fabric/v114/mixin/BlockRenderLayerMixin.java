package com.ic2port.fabric.v114.mixin;

import com.ic2port.fabric.v114.util.BlockRenderLayers114;
import net.minecraft.block.Block;
import net.minecraft.client.render.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public abstract class BlockRenderLayerMixin {
    @Inject(method = "getRenderLayer", at = @At("HEAD"), cancellable = true)
    private void ic2port$customRenderLayer(CallbackInfoReturnable<RenderLayer> cir) {
        RenderLayer layer = BlockRenderLayers114.CUSTOM_RENDER_LAYERS.get((Object) this);
        if (layer != null) {
            cir.setReturnValue(layer);
        }
    }
}
