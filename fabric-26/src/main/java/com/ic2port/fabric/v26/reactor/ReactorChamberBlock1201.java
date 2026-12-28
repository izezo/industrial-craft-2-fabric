package com.ic2port.fabric.v26.reactor;

import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v26.item.WrenchItem1201;
import com.ic2port.fabric.v26.screen.ReactorScreenHandler1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import com.ic2port.fabric.v26.item.UtilityToolItem1201;

/** Reactor Chamber block: expands adjacent Nuclear Reactor by +1 active column and delegates IO/GUI. */
public final class ReactorChamberBlock1201 extends ModelBlockWithEntity1201 {
    public ReactorChamberBlock1201(Properties settings) {
        super(settings);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReactorChamberBlockEntity1201(pos, state);
    }

    @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        BlockPos pos = context.getClickedPos();
        Level world = context.getLevel();
        Player player = context.getPlayer();
        if (player != null && world != null) {
            for (Direction dir : Direction.values()) {
                BlockPos p = pos.relative(dir);
                if (world.getBlockState(p).is(ModBlocks1201.REACTOR)
                        && !com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                                world, player, p, world.getBlockState(p), world.isClientSide() ? null : world.getBlockEntity(p))) {
                    return null;
                }
            }
        }
        return defaultBlockState();
    }

    @Override public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        int adjacentReactors = 0;
        for (Direction dir : Direction.values()) {
            if (world.getBlockState(pos.relative(dir)).is(ModBlocks1201.REACTOR)) {
                adjacentReactors++;
            }
        }
        return adjacentReactors == 1;
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos, net.minecraft.core.Direction dir) { return comparatorOutput121(state, world, pos); }
    private int comparatorOutput121(BlockState state, Level world, BlockPos pos) {
        ReactorBlockEntity1201 reactor = findAdjacentReactor(world, pos);
        if (reactor == null) return 0;
        long heat = reactor.state().heat();
        long maxHeat = Math.max(1L, reactor.state().maxHeat());
        return heat > 0L ? (int) Math.min(15L, 1L + (heat * 14L) / maxHeat) : 0;
    }

    public static ReactorBlockEntity1201 findAdjacentReactor(Level world, BlockPos pos) {
        if (world == null) return null;
        for (Direction dir : Direction.values()) {
            BlockPos p = pos.relative(dir);
            if (!world.hasChunkAt(p)) continue;
            if (world.getBlockEntity(p) instanceof ReactorBlockEntity1201 reactor) return reactor;
        }
        return null;
    }

    @Override public void onPlace(BlockState state, Level world, BlockPos pos,
            BlockState oldState, boolean notify) {
        super.onPlace(state, world, pos, oldState, notify);
        if (!world.isClientSide() && !oldState.is(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean moved) {
        if (!moved && !world.getBlockState(pos).is(state.getBlock())) { for (Direction dir : Direction.values()) { BlockPos p = pos.relative(dir); if (!world.hasChunkAt(p)) continue; if (world.getBlockEntity(p) instanceof ReactorBlockEntity1201 reactor) { reactor.dropDeactivatedColumnComponents(Math.max(0, ReactorBlockEntity1201.countChambers(world, p))); } } }
        EnergyNetworkHooks1201.invalidate(world, pos);
        super.affectNeighborsAfterRemoval(state, world, pos, moved);
    }

    @Override public void neighborChanged(BlockState state, Level world, BlockPos pos, Block sourceBlock, net.minecraft.world.level.redstone.Orientation wireOrientation, boolean notify) {
        super.neighborChanged(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }
    private void ic2port$neighborUpdate(BlockState state, Level world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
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
        if (world.isClientSide()) {
            if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) return InteractionResult.SUCCESS;
            return (!player.isShiftKeyDown() && findAdjacentReactor(world, pos) != null)
                    ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held);
        }
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return InteractionResult.FAIL;
        ReactorBlockEntity1201 reactor = findAdjacentReactor(world, pos);
        if (reactor == null) return InteractionResult.PASS;
        BlockPos rPos = reactor.getBlockPos();
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, rPos, world.getBlockState(rPos), reactor)) return InteractionResult.FAIL;
        player.openMenu(new SimpleMenuProvider(
                (syncId, inventory, ignored) -> new ReactorScreenHandler1201(
                        syncId, inventory, reactor, reactor.properties()),
                ModBlocks1201.REACTOR.getName()));
        return InteractionResult.CONSUME;
    }
}
