package com.ic2port.fabric.v116.machine;

import com.ic2port.fabric.v116.ModBlocks1201;
import com.ic2port.fabric.v116.block.ModelBlockWithEntity1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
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
import com.ic2port.fabric.v116.item.UtilityToolItem1201;
import com.ic2port.fabric.v116.item.WrenchItem1201;

/** Turning Table block backing {@code ic2port:lathe}. Keeps empty blockstate variant for resource parity. */
public final class TurningTableBlock1201 extends ModelBlockWithEntity1201 {
    public TurningTableBlock1201(Settings settings) {
        super(settings);
    }

    @Override
    public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new TurningTableBlockEntity1201();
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
        if (!world.isClient && !com.ic2port.fabric.v116.Ic2PortFabric1201.canModifyWorld(world, player, pos, state, world.getBlockEntity(pos))) return ActionResult.FAIL;
        if (!world.isClient && world.getBlockEntity(pos) instanceof NamedScreenHandlerFactory) { NamedScreenHandlerFactory factory = (NamedScreenHandlerFactory) (world.getBlockEntity(pos)); 
            player.openHandledScreen(factory);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (!com.ic2port.fabric.v116.util.Misc116.isOf(state, newState.getBlock()) && !moved && world.getBlockEntity(pos) instanceof TurningTableBlockEntity1201) { TurningTableBlockEntity1201 lathe = (TurningTableBlockEntity1201) (world.getBlockEntity(pos)); 
            ItemScatterer.spawn(world, pos, lathe);
            lathe.clear();
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
}
