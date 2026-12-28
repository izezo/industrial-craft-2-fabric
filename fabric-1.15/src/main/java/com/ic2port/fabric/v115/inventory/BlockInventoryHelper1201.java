package com.ic2port.fabric.v115.inventory;

import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

/** Resolves a block inventory at {@code pos}, including full 54-slot double chests. */
public final class BlockInventoryHelper1201 {
    private BlockInventoryHelper1201() { }

    public static @Nullable Inventory getBlockInventory(World world, BlockPos pos) {
        if (world == null || pos == null || !world.isChunkLoaded(pos)) return null;
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock) { ChestBlock chestBlock = (ChestBlock) (state.getBlock()); 
            return ChestBlock.getInventory(chestBlock, state, world, pos, true);
        }
        BlockEntity be = world.getBlockEntity(pos);
        return be instanceof Inventory ? (Inventory) be : null;
    }
}
