package com.ic2port.fabric.v1201.mixin;

import net.minecraft.server.network.ServerPlayNetworkHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes ServerPlayNetworkHandler.floatingTicks so active jetpack flight avoids survival fly-kicks. */
@Mixin(ServerPlayNetworkHandler.class)
public interface ServerPlayNetworkHandlerAccessor {
    @Accessor("floatingTicks")
    void ic2port$setFloatingTicks(int ticks);
}
