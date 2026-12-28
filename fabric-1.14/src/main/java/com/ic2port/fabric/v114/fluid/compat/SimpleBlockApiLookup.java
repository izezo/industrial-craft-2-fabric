package com.ic2port.fabric.v114.fluid.compat;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Pure-Java BlockApiLookup replacement for MC 1.14/1.15 (fabric-api-lookup-api-v1 absent in FAPI 0.28.5). */
public final class SimpleBlockApiLookup<A, C> {
    @FunctionalInterface
    public interface BlockApiProvider<A, C> {
        A find(World world, BlockPos pos, BlockState state, BlockEntity blockEntity, C context);
    }

    @FunctionalInterface
    public interface BlockEntityApiProvider<A, C, T extends BlockEntity> {
        A find(T blockEntity, C context);
    }

    private final Map<BlockEntityType<?>, BlockEntityApiProvider<A, C, ?>> beProviders =
            new IdentityHashMap<BlockEntityType<?>, BlockEntityApiProvider<A, C, ?>>();
    private final Map<Block, BlockApiProvider<A, C>> blockProviders =
            new IdentityHashMap<Block, BlockApiProvider<A, C>>();
    private final List<BlockApiProvider<A, C>> fallbacks = new ArrayList<BlockApiProvider<A, C>>();

    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> void registerForBlockEntity(
            BlockEntityApiProvider<A, C, T> provider, BlockEntityType<T>... types) {
        if (provider == null || types == null) return;
        for (BlockEntityType<T> t : types) {
            if (t != null) beProviders.put(t, provider);
        }
    }

    public void registerForBlocks(BlockApiProvider<A, C> provider, Block... blocks) {
        if (provider == null || blocks == null) return;
        for (Block b : blocks) {
            if (b != null) blockProviders.put(b, provider);
        }
    }

    public void registerFallback(BlockApiProvider<A, C> provider) {
        if (provider != null) fallbacks.add(provider);
    }

    public A find(World world, BlockPos pos, C context) {
        if (world == null || pos == null) return null;
        BlockState state = world.getBlockState(pos);
        BlockEntity be = world.getBlockEntity(pos);
        return find(world, pos, state, be, context);
    }

    @SuppressWarnings("unchecked")
    public A find(World world, BlockPos pos, BlockState state, BlockEntity be, C context) {
        if (be != null) {
            BlockEntityApiProvider<A, C, BlockEntity> p =
                    (BlockEntityApiProvider<A, C, BlockEntity>) beProviders.get(be.getType());
            if (p != null) {
                A res = p.find(be, context);
                if (res != null) return res;
            }
        }
        if (state != null) {
            BlockApiProvider<A, C> bp = blockProviders.get(state.getBlock());
            if (bp != null) {
                A res = bp.find(world, pos, state, be, context);
                if (res != null) return res;
            }
        }
        for (BlockApiProvider<A, C> fb : fallbacks) {
            A res = fb.find(world, pos, state, be, context);
            if (res != null) return res;
        }
        return null;
    }
}
