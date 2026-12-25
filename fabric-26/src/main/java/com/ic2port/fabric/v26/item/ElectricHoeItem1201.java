package com.ic2port.fabric.v26.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * Electric Hoe: tills 3x3 area when shift+right-clicking.
 */
public final class ElectricHoeItem1201 extends net.minecraft.world.item.Item {
    private static final long CAPACITY = 10_000;
    private static final long ENERGY_PER_TILL = 50;

    public static long capacity() { return CAPACITY; }

    public ElectricHoeItem1201(ToolMaterial material, int attackDamage, float attackSpeed, Properties settings) {
        /*super(material, (float) attackDamage, attackSpeed, settings.maxCount(1));
        this.matRef = material;*/
        super(settings.stacksTo(1));
        this.matRef = material;
    }

    private final ToolMaterial matRef;

    public static long charge(ItemStack stack) {
        return com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) == null ? 0 : Math.max(0L, Math.min(CAPACITY, com.ic2port.fabric.v26.util.Nbt121.getLong(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        com.ic2port.fabric.v26.util.ItemNbt1206.putLong(stack, "charge", Math.max(0, Math.min(CAPACITY, amount)));
    }

    private boolean till(Level world, BlockPos pos, Player player,
            ItemStack stack) {
        if (!world.hasChunkAt(pos)) return false;
        BlockState soil = world.getBlockState(pos);
        if (charge(stack) < ENERGY_PER_TILL || !world.mayInteract(player, pos)
                || !world.getBlockState(pos.above()).isAir()) return false;
        BlockState result;
        boolean dropRoots = false;
        if (soil.is(Blocks.COARSE_DIRT)) result = Blocks.DIRT.defaultBlockState();
        else if (soil.is(Blocks.ROOTED_DIRT)) {
            result = Blocks.DIRT.defaultBlockState();
            dropRoots = true;
        } else if (soil.is(Blocks.DIRT) || soil.is(Blocks.GRASS_BLOCK)
                || soil.is(Blocks.DIRT_PATH) || soil.is(Blocks.MYCELIUM)) result = Blocks.FARMLAND.defaultBlockState();
        else return false;
        if (player != null && !com.ic2port.fabric.v26.Ic2PortFabric1201.checkBlockBreakPermission(
                world, player, pos, soil, world.getBlockEntity(pos))) {
            return false;
        }
        if (dropRoots) {
            Block.popResource(world, pos.above(), new ItemStack(Items.HANGING_ROOTS));
        }
        world.setBlock(pos, result, 3);
        setCharge(stack, charge(stack) - ENERGY_PER_TILL);
        //? if <26.3 {
        world.playSound(null, pos, SoundEvents.HOE_TILL, SoundSource.BLOCKS, 1.0f, 1.0f);
        //? } else {
        /*world.playSound(null, pos, SoundEvents.HOE_TILL.value(), SoundSource.BLOCKS, 1.0f, 1.0f);*///? }
        world.gameEvent(GameEvent.BLOCK_CHANGE, pos,
                GameEvent.Context.of(player, result));
        return true;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return charge(stack) >= ENERGY_PER_TILL && state.is(BlockTags.MINEABLE_WITH_HOE) ? 16.0f : 1.0f;
    }


    public boolean isSuitableFor(BlockState state) {
        return !state.is(matRef.incorrectBlocksForDrops())
                && state.is(BlockTags.MINEABLE_WITH_HOE);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return charge(stack) >= ENERGY_PER_TILL && isSuitableFor(state);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level world, BlockState state, BlockPos pos,
            LivingEntity miner) {
        if (!world.isClientSide() && state.getDestroySpeed(world, pos) != 0.0f) {
            long stored = charge(stack);
            if (stored >= ENERGY_PER_TILL) setCharge(stack, stored - ENERGY_PER_TILL);
        }
        return true;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) { }

    private static boolean isTillable(Level world, BlockPos pos) {
        if (!world.getBlockState(pos.above()).isAir()) return false;
        BlockState soil = world.getBlockState(pos);
        return soil.is(Blocks.COARSE_DIRT) || soil.is(Blocks.ROOTED_DIRT)
                || soil.is(Blocks.DIRT) || soil.is(Blocks.GRASS_BLOCK)
                || soil.is(Blocks.DIRT_PATH) || soil.is(Blocks.MYCELIUM);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();

        if (player == null) return InteractionResult.PASS;
        if (!player.mayBuild() || context.getClickedFace() == Direction.DOWN
                || !world.mayInteract(player, pos)) return InteractionResult.PASS;
        if (charge(stack) < ENERGY_PER_TILL) return InteractionResult.PASS;

        // Shift+right-click for 3x3 tilling
        if (player.isShiftKeyDown()) {
            if (world.isClientSide()) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (isTillable(world, pos.offset(dx, 0, dz))) return InteractionResult.SUCCESS;
                    }
                }
                return InteractionResult.PASS;
            }
            int tilled = 0;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos targetPos = pos.offset(dx, 0, dz);
                    if (till(world, targetPos, player, stack)) tilled++;
                }
            }
            return tilled > 0 ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }

        if (world.isClientSide()) return isTillable(world, pos) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        return till(world, pos, player, stack) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }

    @Override
    public boolean allowContinuingBlockBreaking(Player player,
            ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override
    public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand,
            ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x4AA3FF;
    }
}
