package com.ic2port.fabric.v115.item;

import net.fabricmc.fabric.api.tool.attribute.v1.DynamicAttributeTool;
import net.fabricmc.fabric.api.tool.attribute.v1.FabricToolTags;
import net.minecraft.item.Item;
import net.minecraft.tag.Tag;
import net.minecraft.util.Identifier;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.HoeItem;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.ToolMaterial;
import net.minecraft.tag.BlockTags;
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
/**
 * Electric Hoe: tills 3x3 area when shift+right-clicking.
 */
public final class ElectricHoeItem1201 extends HoeItem implements DynamicAttributeTool {
    private static final long CAPACITY = 10_000;
    private static final long ENERGY_PER_TILL = 50;

    public static long capacity() { return CAPACITY; }

    public ElectricHoeItem1201(ToolMaterial material, int attackDamage, float attackSpeed, Settings settings) {
        super(material, attackSpeed, settings.maxCount(1).maxDamage(-1));
    }

    public static long charge(ItemStack stack) {
        return stack.getTag() == null ? 0 : Math.max(0L, Math.min(CAPACITY, stack.getTag().getLong("charge")));
    }

    public static void setCharge(ItemStack stack, long amount) {
        stack.getOrCreateTag().putLong("charge", Math.max(0, Math.min(CAPACITY, amount)));
    }

    private boolean till(World world, BlockPos pos, PlayerEntity player,
            ItemStack stack) {
        if (!world.isChunkLoaded(pos)) return false;
        BlockState soil = world.getBlockState(pos);
        if (charge(stack) < ENERGY_PER_TILL || !world.getBlockState(pos.up()).isAir()) return false;
        BlockState result;
        if (com.ic2port.fabric.v115.util.Misc116.isOf(soil, Blocks.COARSE_DIRT)) result = Blocks.DIRT.getDefaultState();
        else if (com.ic2port.fabric.v115.util.Misc116.isOf(soil, Blocks.DIRT) || com.ic2port.fabric.v115.util.Misc116.isOf(soil, Blocks.GRASS_BLOCK)
                || com.ic2port.fabric.v115.util.Misc116.isOf(soil, Blocks.GRASS_PATH) || com.ic2port.fabric.v115.util.Misc116.isOf(soil, Blocks.MYCELIUM)) result = Blocks.FARMLAND.getDefaultState();
        else return false;
        if (!com.ic2port.fabric.v115.Ic2PortFabric1201.canModifyWorld(
                world, player, pos, soil, world.getBlockEntity(pos))) {
            return false;
        }
        world.setBlockState(pos, result, 3);
        setCharge(stack, charge(stack) - ENERGY_PER_TILL);
        world.playSound(null, pos, SoundEvents.ITEM_HOE_TILL, SoundCategory.BLOCKS, 1.0f, 1.0f);
        //? if >=1.19 {
        /*world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos,
                GameEvent.Emitter.of(player, result));
        *///?} else {
        //?}
        return true;
    }

    @Override public int getMiningLevel(Tag<Item> tag, BlockState state, ItemStack stack, LivingEntity user) {
        return charge(stack) >= ENERGY_PER_TILL && tag == FabricToolTags.HOES ? getMaterial().getMiningLevel() : -1;
    }

    @Override public float getMiningSpeedMultiplier(Tag<Item> tag, BlockState state, ItemStack stack, LivingEntity user) {
        return charge(stack) >= ENERGY_PER_TILL && tag == FabricToolTags.HOES ? 16.0f : 1.0f;
    }

    @Override
    public float getMiningSpeed(ItemStack stack, BlockState state) {
        return charge(stack) >= ENERGY_PER_TILL && com.ic2port.fabric.v115.util.Misc116.isHoeEffective116(state) ? 16.0f : 1.0f;
    }

    @Override
    public boolean canRepair(ItemStack stack, ItemStack ingredient) {
        return false;
    }

    @Override
    public boolean isEffectiveOn(BlockState state) {
        return false;
    }

    public boolean isSuitableFor(ItemStack stack, BlockState state) {
        return charge(stack) >= ENERGY_PER_TILL && com.ic2port.fabric.v115.util.Misc116.isHoeEffective116(state);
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

    private static boolean isTillable(World world, BlockPos pos) {
        if (!world.getBlockState(pos.up()).isAir()) return false;
        BlockState soil = world.getBlockState(pos);
        return com.ic2port.fabric.v115.util.Misc116.isOf(soil, Blocks.COARSE_DIRT)
                || com.ic2port.fabric.v115.util.Misc116.isOf(soil, Blocks.DIRT) || com.ic2port.fabric.v115.util.Misc116.isOf(soil, Blocks.GRASS_BLOCK)
                || com.ic2port.fabric.v115.util.Misc116.isOf(soil, Blocks.GRASS_PATH) || com.ic2port.fabric.v115.util.Misc116.isOf(soil, Blocks.MYCELIUM);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        PlayerEntity player = context.getPlayer();
        ItemStack stack = context.getStack();

        if (player == null) return ActionResult.PASS;
        if (!player.canModifyWorld() || context.getSide() == Direction.DOWN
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

    public boolean allowContinuingBlockBreaking(PlayerEntity player,
            ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    public boolean allowNbtUpdateAnimation(PlayerEntity player, Hand hand,
            ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    public boolean isItemBarVisible(ItemStack stack) {
        return true;
    }

    public int getItemBarStep(ItemStack stack) {
        return (int) Math.min(13, charge(stack) * 13 / CAPACITY);
    }

    public int getItemBarColor(ItemStack stack) {
        return 0x4AA3FF;
    }
}
