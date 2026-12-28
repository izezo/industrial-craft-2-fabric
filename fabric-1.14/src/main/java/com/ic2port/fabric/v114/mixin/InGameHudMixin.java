package com.ic2port.fabric.v114.mixin;

import com.ic2port.fabric.v114.client.Ic2HudOverlay1201;
import net.minecraft.client.gui.hud.InGameHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public final class InGameHudMixin {
    @Inject(method = "render(F)V", at = @At("TAIL"))
    private void ic2port$renderHudOverlay(float tickDelta, CallbackInfo ci) {
        Ic2HudOverlay1201.render(tickDelta);
    }
}
