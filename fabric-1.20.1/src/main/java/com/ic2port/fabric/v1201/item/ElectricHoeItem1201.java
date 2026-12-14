package com.ic2port.fabric.v1201.item;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.HoeItem;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.ToolMaterial;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/**
 * Electric Hoe: tills 3x3 area when shift+right-clicking.
 */
public final class ElectricHoeItem1201 extends HoeItem {
    private static final long CAPACITY = 10_000;
    private static final long ENERGY_PER_TILL = 50;

    public static long capacity() { return CAPACITY; }

    public ElectricHoeItem1201(ToolMaterial material, int attackDamage, float attackSpeed, Settings settings) {
        super(material, attackDamage, attackSpeed, settings.maxCount(1).maxDamage(-1));
    }

    public static long charge(net.minecraft.item.ItemStack stack) {
        return stack.getNbt() == null ? 0 : stack.getNbt().getLong("charge");
    }

    public static void setCharge(net.minecraft.item.ItemStack stack, long amount) {
        stack.getOrCreateNbt().putLong("charge", Math.max(0, Math.min(CAPACITY, amount)));
    }

    private boolean till(World world, BlockPos pos, PlayerEntity player,
            net.minecraft.item.ItemStack stack) {
        BlockState soil = world.getBlockState(pos);
        boolean creative = player != null && player.getAbilities().creativeMode;
        if ((!creative && charge(stack) < ENERGY_PER_TILL) || !world.canPlayerModifyAt(player, pos)
                || !world.getBlockState(pos.up()).isAir()) return false;
        BlockState result;
        if (soil.isOf(Blocks.COARSE_DIRT)) result = Blocks.DIRT.getDefaultState();
        else if (soil.isOf(Blocks.ROOTED_DIRT)) {
            result = Blocks.DIRT.getDefaultState();
            net.minecraft.block.Block.dropStack(world, pos.up(), new net.minecraft.item.ItemStack(net.minecraft.item.Items.HANGING_ROOTS));
        } else if (soil.isOf(Blocks.DIRT) || soil.isOf(Blocks.GRASS_BLOCK)
                || soil.isOf(Blocks.DIRT_PATH) || soil.isOf(Blocks.MYCELIUM)) result = Blocks.FARMLAND.getDefaultState();
        else return false;
        world.setBlockState(pos, result, 3);
        if (!creative) setCharge(stack, charge(stack) - ENERGY_PER_TILL);
        world.playSound(null, pos, SoundEvents.ITEM_HOE_TILL, SoundCategory.BLOCKS, 1.0f, 1.0f);
        world.emitGameEvent(net.minecraft.world.event.GameEvent.BLOCK_CHANGE, pos,
                net.minecraft.world.event.GameEvent.Emitter.of(player, result));
        return true;
    }

    @Override
    public float getMiningSpeedMultiplier(net.minecraft.item.ItemStack stack, BlockState state) {
        return charge(stack) >= ENERGY_PER_TILL ? 16.0f : 1.0f;
    }

    @Override
    public boolean isSuitableFor(BlockState state) {
        return false;
    }

    @Override
    public boolean isSuitableFor(net.minecraft.item.ItemStack stack, BlockState state) {
        return charge(stack) >= ENERGY_PER_TILL && super.isSuitableFor(state);
    }

    @Override
    public boolean postMine(net.minecraft.item.ItemStack stack, World world, BlockState state, BlockPos pos,
            net.minecraft.entity.LivingEntity miner) {
        if (!world.isClient && state.getHardness(world, pos) != 0.0f
                && !(miner instanceof PlayerEntity p && p.getAbilities().creativeMode)) {
            long stored = charge(stack);
            if (stored >= ENERGY_PER_TILL) setCharge(stack, stored - ENERGY_PER_TILL);
        }
        return true;
    }

    private static boolean isTillable(World world, BlockPos pos) {
        if (!world.getBlockState(pos.up()).isAir()) return false;
        BlockState soil = world.getBlockState(pos);
        return soil.isOf(Blocks.COARSE_DIRT) || soil.isOf(Blocks.ROOTED_DIRT)
                || soil.isOf(Blocks.DIRT) || soil.isOf(Blocks.GRASS_BLOCK)
                || soil.isOf(Blocks.DIRT_PATH) || soil.isOf(Blocks.MYCELIUM);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        PlayerEntity player = context.getPlayer();
        net.minecraft.item.ItemStack stack = context.getStack();

        if (player == null) return ActionResult.PASS;
        if (!player.canModifyBlocks() || context.getSide() == net.minecraft.util.math.Direction.DOWN
                || !world.canPlayerModifyAt(player, pos)) return ActionResult.PASS;
        if (!player.getAbilities().creativeMode && charge(stack) < ENERGY_PER_TILL) return ActionResult.PASS;

        // Shift+right-click for 3x3 tilling
        if (player.isSneaking()) {
            if (world.isClient) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (isTillable(world, pos.add(dx, 0, dz))) return ActionResult.SUCCESS;
                    }
                }
                return ActionResult.PASS;
            }
            int tilled = 0;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos targetPos = pos.add(dx, 0, dz);
                    if (till(world, targetPos, player, stack)) tilled++;
                }
            }
            return tilled > 0 ? ActionResult.SUCCESS : ActionResult.PASS;
        }

        if (world.isClient) return isTillable(world, pos) ? ActionResult.SUCCESS : ActionResult.PASS;
        return till(world, pos, player, stack) ? ActionResult.CONSUME : ActionResult.PASS;
    }

    @Override
    public boolean allowContinuingBlockBreaking(PlayerEntity player,
            net.minecraft.item.ItemStack oldStack, net.minecraft.item.ItemStack newStack) {
        return true;
    }

    @Override
    public boolean allowNbtUpdateAnimation(PlayerEntity player, net.minecraft.util.Hand hand,
            net.minecraft.item.ItemStack oldStack, net.minecraft.item.ItemStack newStack) {
        return false;
    }

    @Override
    public boolean isItemBarVisible(net.minecraft.item.ItemStack stack) {
        return true;
    }

    @Override
    public int getItemBarStep(net.minecraft.item.ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / CAPACITY);
    }

    @Override
    public int getItemBarColor(net.minecraft.item.ItemStack stack) {
        return 0x00FF00;  // Green bar
    }
}
