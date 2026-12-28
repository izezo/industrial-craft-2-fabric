package com.ic2port.fabric.v1201.mixin;

import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.item.ArmorItem;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fixes InvalidIdentifierException when vanilla ArmorFeatureRenderer builds IC2 armor layer paths. */
@Mixin(ArmorFeatureRenderer.class)
public abstract class ArmorFeatureRendererMixin {
    @Inject(method = "getArmorTexture", at = @At("HEAD"), cancellable = true)
    private void ic2port$getArmorTexture(ArmorItem item, boolean legs, @Nullable String overlay,
            CallbackInfoReturnable<Identifier> cir) {
        String name = item.getMaterial().getName();
        if (name != null && name.startsWith("ic2port:")) {
            String path = name.substring("ic2port:".length());
            String suffix = (overlay == null || overlay.isEmpty()) ? "" : "_" + overlay;
            cir.setReturnValue(new Identifier("ic2port",
                    "textures/models/armor/" + path + "_layer_" + (legs ? 2 : 1) + suffix + ".png"));
        }
    }
}
