package com.ic2port.fabric.v121.util;

import net.minecraft.util.ActionResult;
//? if <1.21.2 {
import net.minecraft.util.ItemActionResult;
//? }

/** Cross-version Block.onUseWithItem / ActionResult helper (1.21.1 vs 1.21.2+). */
public final class Use121 {
    private Use121() { }

    //? if <1.21.2 {
    public static ItemActionResult toItemResult(ActionResult r) {
        return switch (r) {
            case PASS -> ItemActionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            case SUCCESS, SUCCESS_NO_ITEM_USED -> ItemActionResult.SUCCESS;
            case CONSUME -> ItemActionResult.CONSUME;
            case CONSUME_PARTIAL -> ItemActionResult.CONSUME_PARTIAL;
            case FAIL -> ItemActionResult.FAIL;
        };
    }

    public static ActionResult success(boolean isClient) {
        return ActionResult.success(isClient);
    }
    //? } else {
    /*public static ActionResult toItemResult(ActionResult r) {
        return r == ActionResult.PASS ? ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION : r;
    }

    public static ActionResult success(boolean isClient) {
        return ActionResult.SUCCESS;
    }*/
    //? }
}
