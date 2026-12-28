package com.ic2port.fabric.v114.reactor;

import com.ic2port.fabric.v114.ModBlocks1201;
import com.ic2port.fabric.v114.block.ModelBlockWithEntity1201;
import com.ic2port.fabric.v114.energy.EnergyNetworkHooks1201;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.container.NameableContainerFactory;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.DirectionProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import com.ic2port.fabric.v114.item.UtilityToolItem1201;
import com.ic2port.fabric.v114.item.WrenchItem1201;

/** Reactor Condensator Injector block (rci_rsh / rci_lzh). */
public final class CondensatorInjectorBlock1201 extends ModelBlockWithEntity1201 {
    public static final DirectionProperty FACING = Properties.FACING;
    public static final BooleanProperty LIT = Properties.LIT;

    public CondensatorInjectorBlock1201(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(LIT, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getPlayerLookDirection().getOpposite()).with(LIT, false);
    }

    @Override
    public void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
        super.onBlockAdded(state, world, pos, oldState, notify);
        if (!world.isClient && !com.ic2port.fabric.v114.util.Misc116.isOf(oldState, this)) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
    }

    @Override
    public void neighborUpdate(BlockState state, World world, BlockPos pos, Block sourceBlock, BlockPos sourcePos, boolean notify) {
        super.neighborUpdate(state, world, pos, sourceBlock, sourcePos, notify);
    }

    @Override
    public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new CondensatorInjectorBlockEntity1201(getDefaultState());
    }


    @Override public boolean activate(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {



        return onUse(state, world, pos, player, hand, hit) == ActionResult.SUCCESS;



    }



    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        if (UtilityToolItem1201.isBlockBypassTool(held)) {
            return ActionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            if (world.isClient) return ActionResult.SUCCESS;
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (player.isSneaking()) return ActionResult.PASS;
        if (world.isClient) return ActionResult.SUCCESS;
        if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (world.getBlockEntity(pos) instanceof NameableContainerFactory) { NameableContainerFactory factory = (NameableContainerFactory) (world.getBlockEntity(pos)); 
            player.openContainer(factory);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void onBlockRemoved(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock()) && world.getBlockEntity(pos) instanceof CondensatorInjectorBlockEntity1201) { CondensatorInjectorBlockEntity1201 rci = (CondensatorInjectorBlockEntity1201) (world.getBlockEntity(pos)); 
            ItemScatterer.spawn(world, pos, rci);
        }
        if (!com.ic2port.fabric.v114.util.Misc116.isOf(state, newState.getBlock())
                || (state.contains(FACING) && newState.contains(FACING) && state.get(FACING) != newState.get(FACING))) {
            EnergyNetworkHooks1201.invalidate(world, pos);
        }
        super.onBlockRemoved(state, world, pos, newState, moved);
    }

    @Override public BlockState rotate(BlockState state, net.minecraft.util.BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }
    @Override public BlockState mirror(BlockState state, net.minecraft.util.BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
