package com.ic2port.fabric.v1201.item;

import com.ic2port.fabric.v1201.Ic2PortFabric1201;
import com.ic2port.fabric.v1201.crop.CropBlock1201;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.minecraft.util.math.Direction;

/**
 * Crop sticks: place on farmland to create a crop block.
 */
public final class CropSticksItem1201 extends Item {
    private final CropBlock1201 cropBlock;

    public CropSticksItem1201(Settings settings, CropBlock1201 cropBlock) {
        super(settings);
        this.cropBlock = cropBlock;
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        BlockState targetState = world.getBlockState(pos);
        PlayerEntity player = context.getPlayer();

        // Check if clicking on farmland
        if (targetState.isOf(Blocks.FARMLAND)) {
            BlockPos abovePos = pos.up();
            if (context.getSide() == Direction.UP
                    && world.isInBuildLimit(abovePos)
                    && world.getBlockState(abovePos).isReplaceable()) {
                if (!Ic2PortFabric1201.canModifyWorld(world, player, abovePos)) {
                    return ActionResult.FAIL;
                }
                if (world.isClient) return ActionResult.SUCCESS;
                // Place crop block
                world.setBlockState(abovePos, cropBlock.getDefaultState());
                world.playSound(null, abovePos, SoundEvents.BLOCK_WOOD_PLACE, SoundCategory.BLOCKS, 0.8f, 1.0f);
                world.emitGameEvent(player, GameEvent.BLOCK_PLACE, abovePos);
                if (player == null || !player.isCreative()) {
                    context.getStack().decrement(1);
                }
                return ActionResult.SUCCESS;
            }
        }

        return ActionResult.PASS;
    }
}
