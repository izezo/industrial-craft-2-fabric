package com.ic2port.fabric.v26.inventory;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Resolves a block inventory at {@code pos}, including full 54-slot double chests. */
public final class BlockInventoryHelper1201 {
    private BlockInventoryHelper1201() { }

    public static @Nullable Container getBlockInventory(Level world, BlockPos pos) {
        if (world == null || pos == null || !world.hasChunkAt(pos)) return null;
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock chestBlock) {
            return ChestBlock.getContainer(chestBlock, state, world, pos, true);
        }
        BlockEntity be = world.getBlockEntity(pos);
        return be instanceof Container inv ? inv : null;
    }
}
