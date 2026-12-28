package com.ic2port.fabric.v26.item;

import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.crop.CropBlock1201;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Crop sticks: place on farmland to create a crop block.
 */
public final class CropSticksItem1201 extends Item {
    private final CropBlock1201 cropBlock;

    public CropSticksItem1201(Properties settings, CropBlock1201 cropBlock) {
        super(settings);
        this.cropBlock = cropBlock;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState targetState = world.getBlockState(pos);
        Player player = context.getPlayer();

        // Check if clicking on farmland
        if (targetState.is(Blocks.FARMLAND)) {
            BlockPos abovePos = pos.above();
            if (context.getClickedFace() == Direction.UP
                    && world.isInWorldBounds(abovePos)
                    && world.getBlockState(abovePos).canBeReplaced()) {
                if (!Ic2PortFabric1201.canModifyWorld(world, player, abovePos)) {
                    return InteractionResult.FAIL;
                }
                if (world.isClientSide()) return InteractionResult.SUCCESS;
                // Place crop block
                world.setBlockAndUpdate(abovePos, cropBlock.defaultBlockState());
                //? if <26.4 {
        world.playSound(null, abovePos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.8f, 1.0f);
        //? } else {
        /*world.playSound(null, abovePos, net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.withDefaultNamespace("block.wood.place")), SoundSource.BLOCKS, 0.8f, 1.0f);*///? }
                world.gameEvent(player, GameEvent.BLOCK_PLACE, abovePos);
                if (player == null || !player.isCreative()) {
                    context.getItemInHand().shrink(1);
                }
                return InteractionResult.SUCCESS;
            }
        }

        return InteractionResult.PASS;
    }
}
