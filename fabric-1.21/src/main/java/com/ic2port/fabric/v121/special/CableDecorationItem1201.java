package com.ic2port.fabric.v121.special;

import com.ic2port.fabric.v121.item.ChargeableItem1201;
import net.minecraft.block.*;
import net.minecraft.item.Item.TooltipContext;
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
import com.ic2port.fabric.v121.ModBlocks1201;
import com.ic2port.fabric.v121.ModSounds1201;
import net.minecraft.sound.SoundCategory;
import com.ic2port.fabric.v121.energy.CableBlock1201;
import com.ic2port.fabric.v121.energy.EnergyNetworkHooks1201;

public final class CableDecorationItem1201 extends Item {
    public static final long OBSCURATOR_CAPACITY = 100_000L;
    public static final long OBSCURATOR_COST = 500L;

    private final boolean obscurator;
    private final int color;

    public CableDecorationItem1201(boolean obscurator, int color) {
        this(obscurator, color, obscurator || color == 0xffffff
                ? new Settings().maxCount(1)
                : new Settings().maxCount(1).maxDamage(32));
    }

    public CableDecorationItem1201(boolean obscurator, int color, Settings settings) {
        super(settings);
        this.obscurator = obscurator;
        this.color = color;
    }

    public boolean isElectric() { return obscurator; }

    @Override public boolean allowContinuingBlockBreaking(PlayerEntity player, ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override public boolean allowComponentsUpdateAnimation(PlayerEntity player, Hand hand, ItemStack oldStack, ItemStack newStack) {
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

    //? if <1.21.5 {
    @Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, java.util.List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
        addTooltip121_stack(stack, context, tooltip, type);
    }
    //? } else {
    /*@Override public void appendTooltip(ItemStack stack, net.minecraft.item.Item.TooltipContext context, net.minecraft.component.type.TooltipDisplayComponent _td, java.util.function.Consumer<Text> _out, net.minecraft.item.tooltip.TooltipType type) {
        java.util.List<Text> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }*/
    //? }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.item.Item.TooltipContext context, List<Text> tooltip, net.minecraft.item.tooltip.TooltipType type) {
        if (obscurator) {
            tooltip.add(Text.translatable("tooltip.ic2port.charge",
                    ChargeableItem1201.charge(stack), OBSCURATOR_CAPACITY));
            tooltip.add(Text.translatable("tooltip.ic2port.tier", "MV"));
            if (com.ic2port.fabric.v121.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v121.util.ItemNbt1206.get(stack).contains("cover")) {
                BlockState sampled = NbtHelper.toBlockState(
                        Registries.BLOCK.getReadOnlyWrapper(), com.ic2port.fabric.v121.util.Nbt121.getCompound(com.ic2port.fabric.v121.util.ItemNbt1206.get(stack), "cover"));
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
            if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, targetState, wallBe)) {
                return ActionResult.FAIL;
            }
            if (player.isSneaking()) {
                if (wallBe.cover == null) return ActionResult.PASS;
                wallBe.cover = null;
            } else if (com.ic2port.fabric.v121.util.ItemNbt1206.contains(context.getStack(), "cover")) {
                BlockState sampled = NbtHelper.toBlockState(Registries.BLOCK.getReadOnlyWrapper(), com.ic2port.fabric.v121.util.Nbt121.getCompound(com.ic2port.fabric.v121.util.ItemNbt1206.get(context.getStack()), "cover"));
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
            if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, targetState, cable)) {
                return ActionResult.FAIL;
            }
            if (!obscurator) {
                if (!canPaintCable) return ActionResult.PASS;
                int paintColor = effectiveColor(context.getStack());
                if (cable.foamed) {
                    if (cable.foamColor == paintColor) return ActionResult.PASS;
                    cable.foamColor = paintColor;
                } else {
                    if (cable.color == paintColor) return ActionResult.PASS;
                    cable.color = paintColor;
                }
                consumePainterUse(context, player);
                world.playSound(null, pos, ModSounds1201.PAINTER, SoundCategory.BLOCKS, 0.8f, 1.0f);
            } else if (player.isSneaking()) {
                if (cable.cover == null) return ActionResult.PASS;
                cable.cover = null;
            } else if (com.ic2port.fabric.v121.util.ItemNbt1206.contains(context.getStack(), "cover")) {
                BlockState sampled = NbtHelper.toBlockState(Registries.BLOCK.getReadOnlyWrapper(), com.ic2port.fabric.v121.util.Nbt121.getCompound(com.ic2port.fabric.v121.util.ItemNbt1206.get(context.getStack()), "cover"));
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
            if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(
                    world, player, pos, targetState, world.getBlockEntity(pos))) {
                return ActionResult.FAIL;
            }
            String itemPath = Registries.ITEM.getId(context.getStack().getItem()).getPath();
            String nextWallId = itemPath.startsWith("painter_")
                    ? "ic2port:construction_foam_wall_" + itemPath.substring("painter_".length())
                    : "ic2port:construction_foam_wall";
            Block nextBlock = Registries.BLOCK.get(Identifier.of(nextWallId));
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
            com.ic2port.fabric.v121.util.ItemNbt1206.put(context.getStack(), "cover", NbtHelper.fromBlockState(targetState));
            player.sendMessage(Text.translatable("message.ic2port.cover_sampled"), true); return ActionResult.CONSUME;
        }
        return ActionResult.PASS;
    }

    private static final int WHITE_PAINT_RGB = 0xF0F0F0;

    private int effectiveColor(ItemStack stack) {
        if (!obscurator && color == 0xffffff && stack.getMaxDamage() > 0) {
            return WHITE_PAINT_RGB;
        }
        return color;
    }

    private void consumePainterUse(ItemUsageContext context, PlayerEntity player) {
        if (player.isCreative()) return;
        ItemStack stack = context.getStack();
        if (stack.getMaxDamage() <= 0) return;
        int nextDamage = stack.getDamage() + 1;
        if (nextDamage >= stack.getMaxDamage()) {
            Item plain = Registries.ITEM.get(Identifier.of("ic2port:painter"));
            player.setStackInHand(context.getHand(), plain != Items.AIR ? new ItemStack(plain) : ItemStack.EMPTY);
        } else {
            stack.setDamage(nextDamage);
        }
    }
}
