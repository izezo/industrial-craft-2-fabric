package com.ic2port.fabric.v114.block;

import net.minecraft.block.Block;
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
/*mc-rng*/import java.util.Random;
import net.minecraft.world.World;
import net.minecraft.block.Blocks;
import com.ic2port.fabric.v114.util.Reg119;
import net.minecraft.util.Identifier;

/** Temporary spray foam that hardens into construction foam wall or reinforced stone after 30s or sand. */
public final class ConstructionFoamBlock1201 extends Block {
    public static final int HARDEN_TICKS = 600;

    public ConstructionFoamBlock1201(Block.Settings settings) { super(net.fabricmc.fabric.api.object.builder.v1.block.FabricBlockSettings.copyOf(settings).ticksRandomly()); }

    @Override public void onBlockAdded(BlockState state, World world, BlockPos pos,
            BlockState oldState, boolean notify) {
        if (!world.isClient) world.getBlockTickScheduler().schedule(pos, this, HARDEN_TICKS);
    }

    @Override public boolean activate(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {


        return onUse(state, world, pos, player, hand, hit) == ActionResult.SUCCESS;


    }


    public ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack held = player.getStackInHand(hand);
        if (!held.isEmpty() && com.ic2port.fabric.v114.util.Misc116.isOf(held, Items.SAND)) {
            if (!com.ic2port.fabric.v114.Ic2PortFabric1201.canModifyWorld(
                    world, player, pos, state, world.isClient ? null : world.getBlockEntity(pos))) {
                return ActionResult.FAIL;
            }
            if (!world.isClient) {
                harden(world, pos, isReinforcedFoamOrIronScaffold(state, world, pos));
                if (!player.abilities.creativeMode) held.decrement(1);
            }
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }

    @Override public void onScheduledTick(BlockState state, World world, BlockPos pos, Random random) {
        harden(world, pos, isReinforcedFoamOrIronScaffold(state, world, pos));
    }

    @Override public void onRandomTick(BlockState state, World world, BlockPos pos, Random random) {
        int light = Math.max(world.getLightLevel(pos), world.getLightLevel(pos.up()));
        if (random.nextInt(16) < 1 + light) {
            harden(world, pos, isReinforcedFoamOrIronScaffold(state, world, pos));
        }
    }

    private static boolean isReinforcedFoamOrIronScaffold(BlockState state, World world, BlockPos pos) {
        return "reinforced_construction_foam".equals(Reg119.BLOCK.getId(state.getBlock()).getPath());
    }

    public static void harden(World world, BlockPos pos, boolean reinforced) {
        Block target = Reg119.BLOCK.get(
                new Identifier(reinforced
                        ? "ic2port:reinforced_stone" : "ic2port:construction_foam_wall"));
        if (target != Blocks.AIR) {
            world.setBlockState(pos, target.getDefaultState());
        }
    }
}
