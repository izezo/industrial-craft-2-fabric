package com.ic2port.fabric.v26.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Temporary spray foam that hardens into construction foam wall or reinforced stone after 30s or sand. */
public final class ConstructionFoamBlock1201 extends Block {
    public static final int HARDEN_TICKS = 600;

    public ConstructionFoamBlock1201(BlockBehaviour.Properties settings) { super(settings.randomTicks()); }

    @Override public void onPlace(BlockState state, Level world, BlockPos pos,
            BlockState oldState, boolean notify) {
        if (!world.isClientSide()) world.scheduleTick(pos, this, HARDEN_TICKS);
    }

    
    @Override
    protected net.minecraft.world.InteractionResult useItemOn(
            net.minecraft.world.item.ItemStack held, BlockState state, Level world, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        return com.ic2port.fabric.v26.util.Use121.toItemResult(onUse(state, world, pos, player, hand, hit));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos,
            Player player, BlockHitResult hit) {
        return onUse(state, world, pos, player, InteractionHand.MAIN_HAND, hit);
    }
    public InteractionResult onUse(BlockState state, Level world, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.isEmpty() && held.is(Items.SAND)) {
            if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                    world, player, pos, state, world.isClientSide() ? null : world.getBlockEntity(pos))) {
                return InteractionResult.FAIL;
            }
            if (!world.isClientSide()) {
                harden(world, pos, isReinforcedFoamOrIronScaffold(state, world, pos));
                if (!player.getAbilities().instabuild) held.shrink(1);
            }
            return com.ic2port.fabric.v26.util.Use121.success(world.isClientSide());
        }
        return InteractionResult.PASS;
    }

    @Override public void tick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        harden(world, pos, isReinforcedFoamOrIronScaffold(state, world, pos));
    }

    @Override public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        int light = Math.max(world.getMaxLocalRawBrightness(pos), world.getMaxLocalRawBrightness(pos.above()));
        if (random.nextInt(16) < 1 + light) {
            harden(world, pos, isReinforcedFoamOrIronScaffold(state, world, pos));
        }
    }

    private static boolean isReinforcedFoamOrIronScaffold(BlockState state, Level world, BlockPos pos) {
        return "reinforced_construction_foam".equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
    }

    public static void harden(Level world, BlockPos pos, boolean reinforced) {
        Block target = BuiltInRegistries.BLOCK.getValue(
                Identifier.parse(reinforced
                        ? "ic2port:reinforced_stone" : "ic2port:construction_foam_wall"));
        if (target != Blocks.AIR) {
            world.setBlockAndUpdate(pos, target.defaultBlockState());
        }
    }
}
