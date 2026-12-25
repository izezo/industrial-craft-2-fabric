package com.ic2port.fabric.v26.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Exposes ServerPlayNetworkHandler.floatingTicks so active jetpack flight avoids survival fly-kicks. */
@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerPlayNetworkHandlerAccessor {
    @Accessor("aboveGroundTickCount")
    void ic2port$setFloatingTicks(int ticks);
}
