package com.ic2port.fabric.v121.reactor;

import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v121.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v121.item.WrenchItem1201;
import com.ic2port.fabric.v121.screen.ReactorScreenHandler1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import com.ic2port.fabric.v121.item.UtilityToolItem1201;

/** Reactor Chamber block: expands adjacent Nuclear Reactor by +1 active column and delegates IO/GUI. */
public final class ReactorChamberBlock1201 extends ModelBlockWithEntity1201 {
    public ReactorChamberBlock1201(Settings settings) {
        super(settings);
    }

    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new ReactorChamberBlockEntity1201(pos, state);
    }

    @Override public BlockState getPlacementState(net.minecraft.item.ItemPlacementContext context) {
        BlockPos pos = context.getBlockPos();
        World world = context.getWorld();
        PlayerEntity player = context.getPlayer();
        if (player != null && world != null) {
            for (Direction dir : Direction.values()) {
                BlockPos p = pos.offset(dir);
                if (world.getBlockState(p).isOf(ModBlocks1201.REACTOR)
                        && !com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(
                                world, player, p, world.getBlockState(p), world.isClient ? null : world.getBlockEntity(p))) {
                    return null;
                }
            }
        }
        return getDefaultState();
    }

    @Override public boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        int adjacentReactors = 0;
        for (Direction dir : Direction.values()) {
            if (world.getBlockState(pos.offset(dir)).isOf(ModBlocks1201.REACTOR)) {
                adjacentReactors++;
            }
        }
        return adjacentReactors == 1;
    }

    @Override public boolean hasComparatorOutput(BlockState state) { return true; }

    //? if <1.21.9 {
    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) { return comparatorOutput121(state, world, pos); }
    //? } else {
    /*@Override public int getComparatorOutput(BlockState state, World world, BlockPos pos, net.minecraft.util.math.Direction dir) { return comparatorOutput121(state, world, pos); }*/
    //? }
    private int comparatorOutput121(BlockState state, World world, BlockPos pos) {
        ReactorBlockEntity1201 reactor = findAdjacentReactor(world, pos);
        if (reactor == null) return 0;
        long heat = reactor.state().heat();
        long maxHeat = Math.max(1L, reactor.state().maxHeat());
        return heat > 0L ? (int) Math.min(15L, 1L + (heat * 14L) / maxHeat) : 0;
    }

    public static ReactorBlockEntity1201 findAdjacentReactor(World world, BlockPos pos) {
        if (world == null) return null;
        for (Direction dir : Direction.values()) {
            BlockPos p = pos.offset(dir);
            if (!world.isChunkLoaded(p)) continue;
            if (world.getBlockEntity(p) instanceof ReactorBlockEntity1201 reactor) return reactor;
        }
        return null;
    }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos,
            BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && !oldState.isOf(this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    //? if <1.21.5 {
    @Override public void onStateReplaced(BlockState state, World world, BlockPos pos,
            BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && !moved && world != null && !world.isClient) {
            for (Direction dir : Direction.values()) {
                BlockPos p = pos.offset(dir);
                if (!world.isChunkLoaded(p)) continue;
                if (world.getBlockEntity(p) instanceof ReactorBlockEntity1201 reactor) {
                    int remaining = Math.max(0, ReactorBlockEntity1201.countChambers(world, p));
                    reactor.dropDeactivatedColumnComponents(remaining);
                }
            }
        }
        if (!state.isOf(newState.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
    //? } else {
    /*@Override public void onStateReplaced(BlockState state, net.minecraft.server.world.ServerWorld world, BlockPos pos, boolean moved) {
        if (!moved && !world.getBlockState(pos).isOf(state.getBlock())) { for (Direction dir : Direction.values()) { BlockPos p = pos.offset(dir); if (!world.isChunkLoaded(p)) continue; if (world.getBlockEntity(p) instanceof ReactorBlockEntity1201 reactor) { reactor.dropDeactivatedColumnComponents(Math.max(0, ReactorBlockEntity1201.countChambers(world, p))); } } }
        EnergyNetworkHooks1201.invalidate(world, pos);
        super.onStateReplaced(state, world, pos, moved);
    }*/
    //? }

    //? if <1.21.2 {
    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
    }
    //? } else {
    /*@Override public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, net.minecraft.world.block.WireOrientation wireOrientation, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, wireOrientation, notify);
        ic2port$neighborUpdate(state, world, pos, sourceBlock, pos, notify);
    }*/
    //? }
    private void ic2port$neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        }

    
    @Override
    protected net.minecraft.util.ItemActionResult onUseWithItem(
            net.minecraft.item.ItemStack held, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        return com.ic2port.fabric.v121.util.Use121.toItemResult(onUse(state, world, pos, player, hand, hit));
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, BlockHitResult hit) {
        return onUse(state, world, pos, player, Hand.MAIN_HAND, hit);
    }
    public ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (UtilityToolItem1201.isBlockBypassTool(player.getStackInHand(hand))) {
            return ActionResult.PASS;
        }
        ItemStack held = player.getStackInHand(hand);
        if (world.isClient) {
            if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) return ActionResult.SUCCESS;
            return (!player.isSneaking() && findAdjacentReactor(world, pos) != null)
                    ? ActionResult.SUCCESS : ActionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            return WrenchItem1201.wrench(world, pos, player, held);
        }
        if (player.isSneaking()) return ActionResult.PASS;
        if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        ReactorBlockEntity1201 reactor = findAdjacentReactor(world, pos);
        if (reactor == null) return ActionResult.PASS;
        BlockPos rPos = reactor.getPos();
        if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, rPos, world.getBlockState(rPos), reactor)) return ActionResult.FAIL;
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, inventory, ignored) -> new ReactorScreenHandler1201(
                        syncId, inventory, reactor, reactor.properties()),
                ModBlocks1201.REACTOR.getName()));
        return ActionResult.CONSUME;
    }
}
