package com.ic2port.fabric.v114.reactor;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v114.energy.EnergyNetworkHooks1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;
import com.ic2port.fabric.v114.screen.ReactorScreenHandler1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.container.SimpleNamedContainerFactory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.IWorld;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;

/** Reactor Chamber block: expands adjacent Nuclear Reactor by +1 active column and delegates IO/GUI. */
public final class ReactorChamberBlock1201 extends ModelBlockWithEntity1201 {
    public ReactorChamberBlock1201(Settings settings) {
        super(settings);
    }

    @Override public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new ReactorChamberBlockEntity1201();
    }

    @Override public BlockState getPlacementState(net.minecraft.item.ItemPlacementContext context) {
        BlockPos pos = context.getBlockPos();
        World world = context.getWorld();
        PlayerEntity player = context.getPlayer();
        if (player != null && world != null) {
            for (Direction dir : Direction.values()) {
                BlockPos p = pos.offset(dir);
                if (com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(p), ModBlocks1201.REACTOR)
                        && !com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                                world, player, p, world.getBlockState(p), world.isClient ? null : world.getBlockEntity(p))) {
                    return null;
                }
            }
        }
        return getDefaultState();
    }

    @Override public boolean canPlaceAt(BlockState state, net.minecraft.world.CollisionView world, BlockPos pos) {
        int adjacentReactors = 0;
        for (Direction dir : Direction.values()) {
            if (com.ic2port.fabric.v114.util.Misc116.isOf(world.getBlockState(pos.offset(dir)), ModBlocks1201.REACTOR)) {
                adjacentReactors++;
            }
        }
        return adjacentReactors == 1;
    }

    @Override public boolean hasComparatorOutput(BlockState state) { return true; }

    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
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
            if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, p)) continue;
            if (world.getBlockEntity(p) instanceof ReactorBlockEntity1201) { ReactorBlockEntity1201 reactor = (ReactorBlockEntity1201) (world.getBlockEntity(p)); return reactor; }
        }
        return null;
    }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos,
            BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && !com.ic2port.fabric.v114.util.Misc116.isOf(oldState, this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override public void onBlockRemoved(BlockState state, World world, BlockPos pos,
            BlockState newState, boolean moved) {
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock()) && !moved && world != null && !world.isClient) {
            for (Direction dir : Direction.values()) {
                BlockPos p = pos.offset(dir);
                if (!com.ic2port.fabric.v114.util.Misc116.isChunkLoaded(world, p)) continue;
                if (world.getBlockEntity(p) instanceof ReactorBlockEntity1201) { ReactorBlockEntity1201 reactor = (ReactorBlockEntity1201) (world.getBlockEntity(p)); 
                    int remaining = Math.max(0, ReactorBlockEntity1201.countChambers(world, p));
                    reactor.dropDeactivatedColumnComponents(remaining);
                }
            }
        }
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock())) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onBlockRemoved(state, world, pos, newState, moved);
    }

    @Override public void neighborUpdate(BlockState state, World world, BlockPos pos,
            Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
    }

    @Override public boolean activate(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {


        return onUse(state, world, pos, player, hand, hit) == ActionResult.SUCCESS;


    }


    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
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
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        ReactorBlockEntity1201 reactor = findAdjacentReactor(world, pos);
        if (reactor == null) return ActionResult.PASS;
        BlockPos rPos = reactor.getPos();
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, rPos, world.getBlockState(rPos), reactor)) return ActionResult.FAIL;
        player.openContainer(new SimpleNamedContainerFactory(
                (syncId, inventory, ignored) -> new ReactorScreenHandler1201(
                        syncId, inventory, reactor, reactor.properties()),
                com.ic2port.fabric.v114.util.Misc116.nameOf(ModBlocks1201.REACTOR)));
        return ActionResult.SUCCESS;
    }
}
