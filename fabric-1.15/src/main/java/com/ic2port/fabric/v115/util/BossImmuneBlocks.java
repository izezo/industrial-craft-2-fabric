package com.ic2port.fabric.v115.util;

import com.ic2port.fabric.v115.Ic2PortFabric1201;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.block.Block;
import net.minecraft.util.Identifier;

/** Matches 1.16+ wither_immune / dragon_immune block tags on MC 1.15.2. */
public final class BossImmuneBlocks {
    private static final Set<String> BOSS_IMMUNE_IDS = new HashSet<String>(Arrays.asList(
            "reinforced_stone",
            "reinforced_glass",
            "reinforced_glass_pane",
            "reinforced_door",
            "personal_safe",
            "personal_chest",
            "trade_o_mat",
            "wireless_trade_o_mat",
            "trading_terminal",
            "energy_o_mat",
            "reactor_vessel",
            "nuclear_reactor",
            "reactor_chamber",
            "reactor_access_hatch",
            "reactor_fluid_port",
            "reactor_redstone_port"
    ));

    private BossImmuneBlocks() { }

    public static boolean isBossImmune(Block block) {
        if (block == null) return false;
        Identifier id = Reg119.BLOCK.getId(block);
        return id != null && Ic2PortFabric1201.MOD_ID.equals(id.getNamespace())
                && BOSS_IMMUNE_IDS.contains(id.getPath());
    }
}
