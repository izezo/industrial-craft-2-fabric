package com.ic2port.fabric.v116.special;

import com.ic2port.fabric.v116.block.ModelBlockWithEntity1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import com.ic2port.fabric.v116.item.UtilityToolItem1201;
import com.ic2port.fabric.v116.item.WrenchItem1201;

/** Tiered IC2 storage box block (Wooden/Bronze/Iron/Steel/Iridium). */
public final class StorageBoxBlock1201 extends ModelBlockWithEntity1201 {
    public StorageBoxBlock1201(Settings settings) {
        super(settings);
    }

    @Override
    public BlockEntity createBlockEntity(net.minecraft.world.BlockView world) {
        return new StorageBoxBlockEntity1201(getDefaultState());
    }

    @Override public boolean hasComparatorOutput(BlockState state) { return true; }

    @Override public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        return ScreenHandler.calculateComparatorOutput(world.getBlockEntity(pos));
    }

    @Override
    public ActionResult onUse(BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        if (UtilityToolItem1201.isBlockBypassTool(held)) {
            return ActionResult.PASS;
        }
        if (!held.isEmpty() && held.getItem() instanceof WrenchItem1201) {
            if (world.isClient) return player.isSneaking() ? ActionResult.SUCCESS : ActionResult.PASS;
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
        if (!com.ic2port.fabric.v116.util.Misc116.isOf(state, newState.getBlock()) && world.getBlockEntity(pos) instanceof StorageBoxBlockEntity1201) { StorageBoxBlockEntity1201 box = (StorageBoxBlockEntity1201) (world.getBlockEntity(pos)); 
            ItemScatterer.spawn(world, pos, box);
        }
        super.onStateReplaced(state, world, pos, newState, moved);
    }
}
