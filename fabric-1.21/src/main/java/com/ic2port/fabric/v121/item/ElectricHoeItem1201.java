package com.ic2port.fabric.v121.item;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.ToolMaterial;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.block.Block;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Direction;
import net.minecraft.world.event.GameEvent;

/**
 * Electric Hoe: tills 3x3 area when shift+right-clicking.
 */
public final class ElectricHoeItem1201 extends net.minecraft.item.Item {
    private static final long CAPACITY = 10_000;
    private static final long ENERGY_PER_TILL = 50;

    public static long capacity() { return CAPACITY; }

    public ElectricHoeItem1201(ToolMaterial material, int attackDamage, float attackSpeed, Settings settings) {
        super(settings.maxCount(1));
        this.matRef = material;
    }

    private final ToolMaterial matRef;

    public static long charge(ItemStack stack) {
        return com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) == null ? 0 : Math.max(0L, Math.min(CAPACITY, com.ic2port.fabric.v121.util.Nbt121.getLong(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        com.ic2port.fabric.v121.util.ItemNbt1206.putLong(stack, "charge", Math.max(0, Math.min(CAPACITY, amount)));
    }

    private boolean till(World world, BlockPos pos, PlayerEntity player,
            ItemStack stack) {
        if (!world.isChunkLoaded(pos)) return false;
        BlockState soil = world.getBlockState(pos);
        if (charge(stack) < ENERGY_PER_TILL || !world.canPlayerModifyAt(player, pos)
                || !world.getBlockState(pos.up()).isAir()) return false;
        BlockState result;
        boolean dropRoots = false;
        if (soil.isOf(Blocks.COARSE_DIRT)) result = Blocks.DIRT.getDefaultState();
        else if (soil.isOf(Blocks.ROOTED_DIRT)) {
            result = Blocks.DIRT.getDefaultState();
            dropRoots = true;
        } else if (soil.isOf(Blocks.DIRT) || soil.isOf(Blocks.GRASS_BLOCK)
                || soil.isOf(Blocks.DIRT_PATH) || soil.isOf(Blocks.MYCELIUM)) result = Blocks.FARMLAND.getDefaultState();
        else return false;
        if (player != null && !com.ic2port.fabric.v121.Ic2PortFabric1201.checkBlockBreakPermission(
                world, player, pos, soil, world.getBlockEntity(pos))) {
            return false;
        }
        if (dropRoots) {
            Block.dropStack(world, pos.up(), new ItemStack(Items.HANGING_ROOTS));
        }
        world.setBlockState(pos, result, 3);
        setCharge(stack, charge(stack) - ENERGY_PER_TILL);
        world.playSound(null, pos, SoundEvents.ITEM_HOE_TILL, SoundCategory.BLOCKS, 1.0f, 1.0f);
        world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos,
                GameEvent.Emitter.of(player, result));
        return true;
    }

    @Override
    public float getMiningSpeed(ItemStack stack, BlockState state) {
        return charge(stack) >= ENERGY_PER_TILL && state.isIn(BlockTags.HOE_MINEABLE) ? 16.0f : 1.0f;
    }

    //? if <1.21.2 {
    @Override
    public boolean canRepair(ItemStack stack, ItemStack ingredient) {
        return false;
    }
    //? }

    public boolean isSuitableFor(BlockState state) {
        //? if <1.21.2 {
        return !state.isIn(matRef.getInverseTag())
                && state.isIn(BlockTags.HOE_MINEABLE);
        //? } else {
        /*return !state.isIn(matRef.incorrectBlocksForDrops())
                && state.isIn(BlockTags.HOE_MINEABLE);*/
        //? }
    }

    @Override
    public boolean isCorrectForDrops(ItemStack stack, BlockState state) {
        return charge(stack) >= ENERGY_PER_TILL && isSuitableFor(state);
    }

    @Override
    public boolean postMine(ItemStack stack, World world, BlockState state, BlockPos pos,
            LivingEntity miner) {
        if (!world.isClient && state.getHardness(world, pos) != 0.0f) {
            long stored = charge(stack);
            if (stored >= ENERGY_PER_TILL) setCharge(stack, stored - ENERGY_PER_TILL);
        }
        return true;
    }

    @Override
    public void postDamageEntity(ItemStack stack, LivingEntity target, LivingEntity attacker) { }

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
        ItemStack stack = context.getStack();

        if (player == null) return ActionResult.PASS;
        if (!player.canModifyBlocks() || context.getSide() == Direction.DOWN
                || !world.canPlayerModifyAt(player, pos)) return ActionResult.PASS;
        if (charge(stack) < ENERGY_PER_TILL) return ActionResult.PASS;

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
            ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override
    public boolean allowComponentsUpdateAnimation(PlayerEntity player, Hand hand,
            ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    @Override
    public boolean isItemBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getItemBarStep(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / CAPACITY);
    }

    @Override
    public int getItemBarColor(ItemStack stack) {
        return 0x4AA3FF;
    }
}
