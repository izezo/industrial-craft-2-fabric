package com.ic2port.fabric.v1206.machine;

import com.ic2port.fabric.v1206.ModBlocks1201;
import com.ic2port.fabric.v1206.block.ModelBlockWithEntity1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import com.ic2port.fabric.v1206.item.UtilityToolItem1201;
import com.ic2port.fabric.v1206.item.WrenchItem1201;

/** Turning Table block backing {@code ic2port:lathe}. Keeps empty blockstate variant for resource parity. */
public final class TurningTableBlock1201 extends ModelBlockWithEntity1201 {
    public TurningTableBlock1201(Settings settings) {
        super(settings);
    }

    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new TurningTableBlockEntity1201(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? null : validateTicker(type, ModBlocks1201.LATHE_ENTITY, TurningTableBlockEntity1201::tick);
    }

    
    @Override
    protected net.minecraft.util.ItemActionResult onUseWithItem(
            net.minecraft.item.ItemStack held, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        return switch (onUse(state, world, pos, player, hand, hit)) {
            case PASS -> net.minecraft.util.ItemActionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            case SUCCESS, SUCCESS_NO_ITEM_USED -> net.minecraft.util.ItemActionResult.SUCCESS;
            case CONSUME -> net.minecraft.util.ItemActionResult.CONSUME;
            case CONSUME_PARTIAL -> net.minecraft.util.ItemActionResult.CONSUME_PARTIAL;
            case FAIL -> net.minecraft.util.ItemActionResult.FAIL;
        };
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, BlockHitResult hit) {
        return onUse(state, world, pos, player, Hand.MAIN_HAND, hit);
    }
    public ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        if (UtilityToolItem1201.isBlockBypassTool(held)) {
            return ActionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            if (world.isClient) return ActionResult.SUCCESS;
            return WrenchItem1201.wrench(world, pos, player, held, hit.getSide());
        }
        if (!world.isClient && !com.ic2port.fabric.v1206.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (!world.isClient && world.getBlockEntity(pos) instanceof NamedScreenHandlerFactory factory) {
            player.openHandledScreen(factory);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.isOf(newState.getBlock()) && !moved && world.getBlockEntity(pos) instanceof TurningTableBlockEntity1201 lathe) {
            ItemScatterer.spawn(world, pos, lathe);
            lathe.clear();
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
}
