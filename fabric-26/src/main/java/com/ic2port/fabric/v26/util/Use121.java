package com.ic2port.fabric.v26.util;

import net.minecraft.world.InteractionResult;

/** Cross-version Block.onUseWithItem / ActionResult helper (1.21.1 vs 1.21.2+). */
public final class Use121 {
    private Use121() { }

    public static InteractionResult toItemResult(InteractionResult r) {
        return r == InteractionResult.PASS ? InteractionResult.TRY_WITH_EMPTY_HAND : r;
    }

    public static InteractionResult success(boolean isClient) {
        return InteractionResult.SUCCESS;
    }
}
