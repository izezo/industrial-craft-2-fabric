package com.ic2port.fabric.v114.mixin;

import com.ic2port.fabric.v114.Ic2PortFabric1201;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.boss.WitherEntity;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Matches 1.16+ wither_immune / dragon_immune block tags on MC 1.14.4. */
@Mixin(WitherEntity.class)
public abstract class WitherEntityMixin {
    @Unique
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

    @Unique
    static boolean isBossImmune(Block block) {
        if (block == null) return false;
        Identifier id = Reg119.BLOCK.getId(block);
        return id != null && Ic2PortFabric1201.MOD_ID.equals(id.getNamespace())
                && BOSS_IMMUNE_IDS.contains(id.getPath());
    }

    @Inject(method = "canDestroy", at = @At("HEAD"), cancellable = true)
    private static void ic2port$protectBlocks(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (state != null && isBossImmune(state.getBlock())) {
            cir.setReturnValue(false);
        }
    }
}
