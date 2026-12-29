package com.ic2port.fabric.v1204.machine;

import com.ic2port.fabric.v1204.ModBlocks1201;
import com.ic2port.fabric.v1204.block.ModelBlockWithEntity1201;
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
import com.ic2port.fabric.v1204.item.UtilityToolItem1201;
import com.ic2port.fabric.v1204.item.WrenchItem1201;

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
        if (!world.isClient && !com.ic2port.fabric.v1204.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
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
