package com.ic2port.fabric.v1206.block;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.block.Blocks;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

/** Temporary spray foam that hardens into construction foam wall or reinforced stone after 30s or sand. */
public final class ConstructionFoamBlock1201 extends Block {
    public static final int HARDEN_TICKS = 600;

    public ConstructionFoamBlock1201(AbstractBlock.Settings settings) { super(settings.ticksRandomly()); }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos,
            BlockState oldState, boolean notify) {
        if (!world.isClient) world.scheduleBlockTick(pos, this, HARDEN_TICKS);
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
        if (!held.isEmpty() && held.isOf(Items.SAND)) {
            if (!com.ic2port.fabric.v1206.Ic2PortFabric1201.canModifyWorld(
                    world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) {
                return ActionResult.FAIL;
            }
            if (!world.isClient) {
                harden(world, pos, isReinforcedFoamOrIronScaffold(state, world, pos));
                if (!player.getAbilities().creativeMode) held.decrement(1);
            }
            return ActionResult.success(world.isClient);
        }
        return ActionResult.PASS;
    }

    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        harden(world, pos, isReinforcedFoamOrIronScaffold(state, world, pos));
    }

    @Override public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int light = Math.max(world.getLightLevel(pos), world.getLightLevel(pos.up()));
        if (random.nextInt(16) < 1 + light) {
            harden(world, pos, isReinforcedFoamOrIronScaffold(state, world, pos));
        }
    }

    private static boolean isReinforcedFoamOrIronScaffold(BlockState state, World world, BlockPos pos) {
        return "reinforced_construction_foam".equals(Registries.BLOCK.getId(state.getBlock()).getPath());
    }

    public static void harden(World world, BlockPos pos, boolean reinforced) {
        Block target = Registries.BLOCK.get(
                new Identifier(reinforced
                        ? "ic2port:reinforced_stone" : "ic2port:construction_foam_wall"));
        if (target != Blocks.AIR) {
            world.setBlockState(pos, target.getDefaultState());
        }
    }
}
