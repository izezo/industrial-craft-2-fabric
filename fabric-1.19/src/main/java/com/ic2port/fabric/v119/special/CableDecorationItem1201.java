package com.ic2port.fabric.v119.special;

import com.ic2port.fabric.v119.item.ChargeableItem1201;
import net.minecraft.block.*;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.world.World;

import java.util.List;
import com.ic2port.core.energy.CableSpec;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.fabric.v119.ModBlocks1201;
import com.ic2port.fabric.v119.ModSounds1201;
import net.minecraft.sound.SoundCategory;
import com.ic2port.fabric.v119.energy.CableBlock1201;
import com.ic2port.fabric.v119.energy.EnergyNetworkHooks1201;

public final class CableDecorationItem1201 extends Item {
    public static final long OBSCURATOR_CAPACITY = 100_000L;
    public static final long OBSCURATOR_COST = 500L;

    private final boolean obscurator;
    private final int color;

    public CableDecorationItem1201(boolean obscurator, int color) {
        super(obscurator || color == 0xffffff
                ? new Settings().maxCount(1)
                : new Settings().maxCount(1).maxDamage(32));
        this.obscurator = obscurator;
        this.color = color;
    }

    public boolean isElectric() { return obscurator; }

    @Override public boolean allowContinuingBlockBreaking(PlayerEntity player, ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override public boolean allowNbtUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    @Override public boolean isItemBarVisible(ItemStack stack) {
        return obscurator || super.isItemBarVisible(stack);
    }

    @Override public int getItemBarStep(ItemStack stack) {
        if (!obscurator) return super.getItemBarStep(stack);
        return Math.round(13.0f * (float) ChargeableItem1201.charge(stack) / (float) OBSCURATOR_CAPACITY);
    }

    @Override public int getItemBarColor(ItemStack stack) {
        return obscurator ? 0x3BA6FF : super.getItemBarColor(stack);
    }

    @Override public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        if (obscurator) {
            tooltip.add(Text.translatable("tooltip.ic2port.charge",
                    ChargeableItem1201.charge(stack), OBSCURATOR_CAPACITY));
            tooltip.add(Text.translatable("tooltip.ic2port.tier", "MV"));
            if (stack.getNbt() != null && stack.getNbt().contains("cover")) {
                //? if >=1.19.3 {
                BlockState sampled = NbtHelper.toBlockState(
                        Registries.BLOCK.getReadOnlyWrapper(), stack.getNbt().getCompound("cover"));
                //?} else {
                /*BlockState sampled = NbtHelper.toBlockState(stack.getNbt().getCompound("cover"));*/
                //?}
                if (!sampled.isAir()) {
                    tooltip.add(Text.translatable("tooltip.ic2port.obscurator_sampled", sampled.getBlock().getName()));
                }
            }
        }
    }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        var world = context.getWorld(); var player = context.getPlayer(); var pos = context.getBlockPos();
        if (player == null) return ActionResult.PASS;
        BlockState targetState = world.getBlockState(pos);
        String targetPath = Registries.BLOCK.getId(targetState.getBlock()).getPath();
        boolean isCable = world.getBlockEntity(pos) instanceof CableAppearance1201;
        boolean cableFoamed = isCable && world.getBlockEntity(pos) instanceof CableAppearance1201 ca && ca.foamed;
        CableSpec cableSpec = isCable
                ? ModBlocks1201.cableSpec(targetState) : null;
        boolean canPaintCable = cableFoamed || (cableSpec != null
                && cableSpec != CableTypes.DETECTOR
                && cableSpec != CableTypes.SPLITTER
                && (cableSpec.insulated()
                || cableSpec == CableTypes.INSULATED_GOLD
                || cableSpec == CableTypes.INSULATED_HV
                || cableSpec == CableTypes.DOUBLE_INSULATED_IRON));
        boolean isCfWall = world.getBlockEntity(pos) instanceof CfWallBlockEntity1201 || targetPath.startsWith("construction_foam_wall");
        boolean canSample = obscurator && !isCable && !isCfWall && targetState.isOpaqueFullCube(world, pos) && !targetState.hasBlockEntity();
        if (world.isClient) {
            boolean hasEu = !obscurator || ChargeableItem1201.charge(context.getStack()) >= OBSCURATOR_COST;
            return ((obscurator && (isCable || isCfWall) && (player.isSneaking() || hasEu))
                    || (!obscurator && (canPaintCable || isCfWall))
                    || (canSample && hasEu))
                    ? ActionResult.SUCCESS : ActionResult.PASS;
        }
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)) return ActionResult.FAIL;
        if (obscurator && world.getBlockEntity(pos) instanceof CfWallBlockEntity1201 wallBe) {
            if (!com.ic2port.fabric.v119.Ic2PortFabric1201.canModifyWorld(world, player, pos, targetState, wallBe)) {
                return ActionResult.FAIL;
            }
            if (player.isSneaking()) {
                if (wallBe.cover == null) return ActionResult.PASS;
                wallBe.cover = null;
            } else if (context.getStack().getNbt() != null && context.getStack().getNbt().contains("cover")) {
                //? if >=1.19.3 {
                BlockState sampled = NbtHelper.toBlockState(Registries.BLOCK.getReadOnlyWrapper(), context.getStack().getNbt().getCompound("cover"));
                //?} else {
                /*BlockState sampled = NbtHelper.toBlockState(context.getStack().getNbt().getCompound("cover"));*/
                //?}
                if (!sampled.isOpaqueFullCube(world, pos) || sampled.hasBlockEntity()) return ActionResult.FAIL;
                if (sampled.equals(wallBe.cover)) return ActionResult.PASS;
                if (ChargeableItem1201.charge(context.getStack()) < OBSCURATOR_COST) {
                    player.sendMessage(Text.translatable("message.ic2port.obscurator_needs_eu", OBSCURATOR_COST), true);
                    return ActionResult.FAIL;
                }
                ChargeableItem1201.extract(context.getStack(), OBSCURATOR_COST);
                wallBe.cover = sampled;
            } else return ActionResult.FAIL;
            wallBe.update();
            return ActionResult.CONSUME;
        }
        if (isCable && world.getBlockEntity(pos) instanceof CableAppearance1201 cable) {
            if (!com.ic2port.fabric.v119.Ic2PortFabric1201.canModifyWorld(world, player, pos, targetState, cable)) {
                return ActionResult.FAIL;
            }
            if (!obscurator) {
                if (!canPaintCable) return ActionResult.PASS;
                if (cable.foamed) {
                    if (cable.foamColor == color) return ActionResult.PASS;
                    cable.foamColor = color;
                } else {
                    if (cable.color == color) return ActionResult.PASS;
                    cable.color = color;
                }
                consumePainterUse(context, player);
                world.playSound(null, pos, ModSounds1201.PAINTER, SoundCategory.BLOCKS, 0.8f, 1.0f);
            } else if (player.isSneaking()) {
                if (cable.cover == null) return ActionResult.PASS;
                cable.cover = null;
            } else if (context.getStack().getNbt() != null && context.getStack().getNbt().contains("cover")) {
                //? if >=1.19.3 {
                BlockState sampled = NbtHelper.toBlockState(Registries.BLOCK.getReadOnlyWrapper(), context.getStack().getNbt().getCompound("cover"));
                //?} else {
                /*BlockState sampled = NbtHelper.toBlockState(context.getStack().getNbt().getCompound("cover"));*/
                //?}
                if (!sampled.isOpaqueFullCube(world, pos) || sampled.hasBlockEntity()) return ActionResult.FAIL;
                if (sampled.equals(cable.cover)) return ActionResult.PASS;
                if (!cable.foamed) return ActionResult.FAIL;
                if (ChargeableItem1201.charge(context.getStack()) < OBSCURATOR_COST) {
                    player.sendMessage(Text.translatable("message.ic2port.obscurator_needs_eu", OBSCURATOR_COST), true);
                    return ActionResult.FAIL;
                }
                ChargeableItem1201.extract(context.getStack(), OBSCURATOR_COST);
                cable.cover = sampled;
                if (targetState.contains(net.minecraft.state.property.Properties.WATERLOGGED)
                        && targetState.get(net.minecraft.state.property.Properties.WATERLOGGED)) {
                    world.setBlockState(pos, targetState.with(net.minecraft.state.property.Properties.WATERLOGGED, false), Block.NOTIFY_ALL);
                }
            } else return ActionResult.FAIL;
            cable.update();
            if (!obscurator && !cable.foamed) {
                CableBlock1201.refreshConnections(world, pos);
                EnergyNetworkHooks1201.invalidate(world, pos);
            }
            return ActionResult.CONSUME;
        }
        if (!obscurator && isCfWall) {
            if (!com.ic2port.fabric.v119.Ic2PortFabric1201.canModifyWorld(
                    world, player, pos, targetState, world.getBlockEntity(pos))) {
                return ActionResult.FAIL;
            }
            String itemPath = Registries.ITEM.getId(context.getStack().getItem()).getPath();
            String nextWallId = itemPath.startsWith("painter_")
                    ? "ic2port:construction_foam_wall_" + itemPath.substring("painter_".length())
                    : "ic2port:construction_foam_wall";
            Block nextBlock = Registries.BLOCK.get(new Identifier(nextWallId));
            if (nextBlock != Blocks.AIR && nextBlock != targetState.getBlock()) {
                BlockState prevCover = world.getBlockEntity(pos) instanceof CfWallBlockEntity1201 oldWall ? oldWall.cover : null;
                world.setBlockState(pos, nextBlock.getDefaultState(), Block.NOTIFY_ALL);
                if (prevCover != null && world.getBlockEntity(pos) instanceof CfWallBlockEntity1201 newWall) {
                    newWall.cover = prevCover;
                    newWall.update();
                }
                consumePainterUse(context, player);
                world.playSound(null, pos, ModSounds1201.PAINTER, SoundCategory.BLOCKS, 0.8f, 1.0f);
                return ActionResult.CONSUME;
            }
            return ActionResult.PASS;
        }
        if (canSample) {
            if (ChargeableItem1201.charge(context.getStack()) < OBSCURATOR_COST) {
                player.sendMessage(Text.translatable("message.ic2port.obscurator_needs_eu", OBSCURATOR_COST), true);
                return ActionResult.FAIL;
            }
            ChargeableItem1201.extract(context.getStack(), OBSCURATOR_COST);
            context.getStack().getOrCreateNbt().put("cover", NbtHelper.fromBlockState(targetState));
            player.sendMessage(Text.translatable("message.ic2port.cover_sampled"), true); return ActionResult.CONSUME;
        }
        return ActionResult.PASS;
    }

    private void consumePainterUse(ItemUsageContext context, PlayerEntity player) {
        if (color == 0xffffff || player.isCreative()) return;
        ItemStack stack = context.getStack();
        if (stack.getMaxDamage() <= 0) return;
        int nextDamage = stack.getDamage() + 1;
        if (nextDamage >= stack.getMaxDamage()) {
            Item plain = Registries.ITEM.get(new Identifier("ic2port:painter"));
            player.setStackInHand(context.getHand(), plain != Items.AIR ? new ItemStack(plain) : ItemStack.EMPTY);
        } else {
            stack.setDamage(nextDamage);
        }
    }
}
