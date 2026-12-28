package com.ic2port.fabric.v26.reactor;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.screen.ReactorScreenHandler1201;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;

/** Multiblock shell ports for the 5x5 Fluid Reactor (Fluid Port, Redstone Port, Access Hatch). */
public final class ReactorPortBlock1201 extends ModelBlockWithEntity1201 {
    private final String portId;

    public ReactorPortBlock1201(String portId, Properties settings) {
        super(settings);
        this.portId = portId;
    }

    public String portId() { return portId; }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReactorPortBlockEntity1201(pos, state);
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, net.minecraft.core.Direction dir) { return comparatorOutput121(state, world, pos); }
    private int comparatorOutput121(BlockState state, Level world, BlockPos pos) {
        ReactorBlockEntity1201 reactor = findCoreReactor(world, pos);
        if (reactor == null || !reactor.isFluidReactor()) return 0;
        long heat = reactor.state().heat();
        long maxHeat = Math.max(1L, reactor.state().maxHeat());
        return heat > 0L ? (int) Math.min(15L, 1L + (heat * 14L) / maxHeat) : 0;
    }

    public static ReactorBlockEntity1201 findCoreReactor(Level world, BlockPos portPos) {
        if (world == null) return null;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz))) != 2) continue;
                    BlockPos p = portPos.offset(dx, dy, dz);
                    if (!world.hasChunkAt(p)) continue;
                    if (world.getBlockEntity(p) instanceof ReactorBlockEntity1201 reactor
                            && (reactor.isFluidReactor()
                                    || ReactorBlockEntity1201.isFluidReactorComplete(world, p))) {
                        return reactor;
                    }
                }
            }
        }
        return null;
    }

    
    @Override
    protected net.minecraft.world.InteractionResult useItemOn(
            net.minecraft.world.item.ItemStack held, BlockState state, Level world, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        return com.ic2port.fabric.v26.util.Use121.toItemResult(onUse(state, world, pos, player, hand, hit));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos,
            Player player, BlockHitResult hit) {
        return onUse(state, world, pos, player, InteractionHand.MAIN_HAND, hit);
    }
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getItemInHand(hand))) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && !held.isEmpty() && !(held.getItem() instanceof WrenchItem1201)) {
            return InteractionResult.PASS;
        }
        if (world.isClientSide()) {
            if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) return InteractionResult.SUCCESS;
            ReactorBlockEntity1201 clientReactor = findCoreReactor(world, pos);
            return (clientReactor != null && clientReactor.isFluidReactor()) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held, hit.getDirection());
        }
        ReactorBlockEntity1201 reactor = findCoreReactor(world, pos);
        if (reactor == null || !reactor.isFluidReactor()) return InteractionResult.PASS;
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        BlockPos rPos = reactor.getBlockPos();
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, rPos, world.getBlockState(rPos), reactor)) return InteractionResult.FAIL;
        if ("reactor_fluid_port".equals(portId)
                && held.getItem() instanceof com.ic2port.fabric.v26.item.FluidCellItem1201) {
            return InteractionResult.PASS;
        }
        if ("reactor_access_hatch".equals(portId)) {
            player.openMenu(new SimpleMenuProvider(
                    (syncId, inventory, ignored) -> new ReactorScreenHandler1201(
                            syncId, inventory, reactor, reactor.properties()),
                    ModBlocks1201.REACTOR.getName()));
            return InteractionResult.CONSUME;
        }
        player.sendOverlayMessage(Component.translatable("message.ic2port.reactor_port_heat",
                reactor.state().heat(), reactor.state().maxHeat(),
                Component.translatable(reactor.isFluidReactor()
                        ? "screen.ic2port.reactor_fluid_mode" : "screen.ic2port.reactor_eu_mode")));
        return InteractionResult.CONSUME;
    }
}
