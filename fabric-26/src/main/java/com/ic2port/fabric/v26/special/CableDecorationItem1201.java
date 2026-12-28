package com.ic2port.fabric.v26.special;

import com.ic2port.fabric.v26.item.ChargeableItem1201;
import net.minecraft.world.level.block.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import java.util.List;
import com.ic2port.core.energy.CableSpec;
import com.ic2port.core.energy.CableTypes;
import com.ic2port.fabric.v26.ModBlocks1201;
import com.ic2port.fabric.v26.ModSounds1201;
import com.ic2port.fabric.v26.energy.CableBlock1201;
import com.ic2port.fabric.v26.energy.EnergyNetworkHooks1201;

public final class CableDecorationItem1201 extends Item {
    public static final long OBSCURATOR_CAPACITY = 100_000L;
    public static final long OBSCURATOR_COST = 500L;

    private final boolean obscurator;
    private final int color;

    public CableDecorationItem1201(boolean obscurator, int color) {
        this(obscurator, color, obscurator || color == 0xffffff
                ? new Properties().stacksTo(1)
                : new Properties().stacksTo(1).durability(32));
    }

    public CableDecorationItem1201(boolean obscurator, int color, Properties settings) {
        super(settings);
        this.obscurator = obscurator;
        this.color = color;
    }

    public boolean isElectric() { return obscurator; }

    @Override public boolean allowContinuingBlockBreaking(Player player, ItemStack oldStack, ItemStack newStack) {
        return true;
    }

    @Override public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    @Override public boolean isBarVisible(ItemStack stack) {
        return obscurator || super.isBarVisible(stack);
    }

    @Override public int getBarWidth(ItemStack stack) {
        if (!obscurator) return super.getBarWidth(stack);
        return Math.round(13.0f * (float) ChargeableItem1201.charge(stack) / (float) OBSCURATOR_CAPACITY);
    }

    @Override public int getBarColor(ItemStack stack) {
        return obscurator ? 0x3BA6FF : super.getBarColor(stack);
    }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        if (obscurator) {
            tooltip.add(Component.translatable("tooltip.ic2port.charge",
                    ChargeableItem1201.charge(stack), OBSCURATOR_CAPACITY));
            tooltip.add(Component.translatable("tooltip.ic2port.tier", "MV"));
            if (com.ic2port.fabric.v26.util.ItemNbt1206.get(stack) != null && com.ic2port.fabric.v26.util.ItemNbt1206.get(stack).contains("cover")) {
                BlockState sampled = NbtUtils.readBlockState(
                        BuiltInRegistries.BLOCK, com.ic2port.fabric.v26.util.Nbt121.getCompound(com.ic2port.fabric.v26.util.ItemNbt1206.get(stack), "cover"));
                if (!sampled.isAir()) {
                    tooltip.add(Component.translatable("tooltip.ic2port.obscurator_sampled", sampled.getBlock().getName()));
                }
            }
        }
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        var world = context.getLevel(); var player = context.getPlayer(); var pos = context.getClickedPos();
        if (player == null) return InteractionResult.PASS;
        BlockState targetState = world.getBlockState(pos);
        String targetPath = BuiltInRegistries.BLOCK.getKey(targetState.getBlock()).getPath();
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
        boolean canSample = obscurator && !isCable && !isCfWall && targetState.isSolidRender() && !targetState.hasBlockEntity();
        if (world.isClientSide()) {
            boolean hasEu = !obscurator || ChargeableItem1201.charge(context.getItemInHand()) >= OBSCURATOR_COST;
            return ((obscurator && (isCable || isCfWall) && (player.isShiftKeyDown() || hasEu))
                    || (!obscurator && (canPaintCable || isCfWall))
                    || (canSample && hasEu))
                    ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (!player.mayBuild() || !world.mayInteract(player, pos)) return InteractionResult.FAIL;
        if (obscurator && world.getBlockEntity(pos) instanceof CfWallBlockEntity1201 wallBe) {
            if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, targetState, wallBe)) {
                return InteractionResult.FAIL;
            }
            if (player.isShiftKeyDown()) {
                if (wallBe.cover == null) return InteractionResult.PASS;
                wallBe.cover = null;
            } else if (com.ic2port.fabric.v26.util.ItemNbt1206.contains(context.getItemInHand(), "cover")) {
                BlockState sampled = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, com.ic2port.fabric.v26.util.Nbt121.getCompound(com.ic2port.fabric.v26.util.ItemNbt1206.get(context.getItemInHand()), "cover"));
                if (!sampled.isSolidRender() || sampled.hasBlockEntity()) return InteractionResult.FAIL;
                if (sampled.equals(wallBe.cover)) return InteractionResult.PASS;
                if (ChargeableItem1201.charge(context.getItemInHand()) < OBSCURATOR_COST) {
                    player.sendOverlayMessage(Component.translatable("message.ic2port.obscurator_needs_eu", OBSCURATOR_COST));
                    return InteractionResult.FAIL;
                }
                ChargeableItem1201.extract(context.getItemInHand(), OBSCURATOR_COST);
                wallBe.cover = sampled;
            } else return InteractionResult.FAIL;
            wallBe.update();
            return InteractionResult.CONSUME;
        }
        if (isCable && world.getBlockEntity(pos) instanceof CableAppearance1201 cable) {
            if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, targetState, cable)) {
                return InteractionResult.FAIL;
            }
            if (!obscurator) {
                if (!canPaintCable) return InteractionResult.PASS;
                int paintColor = effectiveColor(context.getItemInHand());
                if (cable.foamed) {
                    if (cable.foamColor == paintColor) return InteractionResult.PASS;
                    cable.foamColor = paintColor;
                } else {
                    if (cable.color == paintColor) return InteractionResult.PASS;
                    cable.color = paintColor;
                }
                consumePainterUse(context, player);
                world.playSound(null, pos, ModSounds1201.PAINTER, SoundSource.BLOCKS, 0.8f, 1.0f);
            } else if (player.isShiftKeyDown()) {
                if (cable.cover == null) return InteractionResult.PASS;
                cable.cover = null;
            } else if (com.ic2port.fabric.v26.util.ItemNbt1206.contains(context.getItemInHand(), "cover")) {
                BlockState sampled = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, com.ic2port.fabric.v26.util.Nbt121.getCompound(com.ic2port.fabric.v26.util.ItemNbt1206.get(context.getItemInHand()), "cover"));
                if (!sampled.isSolidRender() || sampled.hasBlockEntity()) return InteractionResult.FAIL;
                if (sampled.equals(cable.cover)) return InteractionResult.PASS;
                if (!cable.foamed) return InteractionResult.FAIL;
                if (ChargeableItem1201.charge(context.getItemInHand()) < OBSCURATOR_COST) {
                    player.sendOverlayMessage(Component.translatable("message.ic2port.obscurator_needs_eu", OBSCURATOR_COST));
                    return InteractionResult.FAIL;
                }
                ChargeableItem1201.extract(context.getItemInHand(), OBSCURATOR_COST);
                cable.cover = sampled;
                if (targetState.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)
                        && targetState.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)) {
                    world.setBlock(pos, targetState.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, false), Block.UPDATE_ALL);
                }
            } else return InteractionResult.FAIL;
            cable.update();
            if (!obscurator && !cable.foamed) {
                CableBlock1201.refreshConnections(world, pos);
                EnergyNetworkHooks1201.invalidate(world, pos);
            }
            return InteractionResult.CONSUME;
        }
        if (!obscurator && isCfWall) {
            if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(
                    world, player, pos, targetState, world.getBlockEntity(pos))) {
                return InteractionResult.FAIL;
            }
            String itemPath = BuiltInRegistries.ITEM.getKey(context.getItemInHand().getItem()).getPath();
            String nextWallId = itemPath.startsWith("painter_")
                    ? "ic2port:construction_foam_wall_" + itemPath.substring("painter_".length())
                    : "ic2port:construction_foam_wall";
            Block nextBlock = BuiltInRegistries.BLOCK.getValue(Identifier.parse(nextWallId));
            if (nextBlock != Blocks.AIR && nextBlock != targetState.getBlock()) {
                BlockState prevCover = world.getBlockEntity(pos) instanceof CfWallBlockEntity1201 oldWall ? oldWall.cover : null;
                world.setBlock(pos, nextBlock.defaultBlockState(), Block.UPDATE_ALL);
                if (prevCover != null && world.getBlockEntity(pos) instanceof CfWallBlockEntity1201 newWall) {
                    newWall.cover = prevCover;
                    newWall.update();
                }
                consumePainterUse(context, player);
                world.playSound(null, pos, ModSounds1201.PAINTER, SoundSource.BLOCKS, 0.8f, 1.0f);
                return InteractionResult.CONSUME;
            }
            return InteractionResult.PASS;
        }
        if (canSample) {
            if (ChargeableItem1201.charge(context.getItemInHand()) < OBSCURATOR_COST) {
                player.sendOverlayMessage(Component.translatable("message.ic2port.obscurator_needs_eu", OBSCURATOR_COST));
                return InteractionResult.FAIL;
            }
            ChargeableItem1201.extract(context.getItemInHand(), OBSCURATOR_COST);
            com.ic2port.fabric.v26.util.ItemNbt1206.put(context.getItemInHand(), "cover", NbtUtils.writeBlockState(targetState));
            player.sendOverlayMessage(Component.translatable("message.ic2port.cover_sampled")); return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    private static final int WHITE_PAINT_RGB = 0xF0F0F0;

    private int effectiveColor(ItemStack stack) {
        if (!obscurator && color == 0xffffff && stack.getMaxDamage() > 0) {
            return WHITE_PAINT_RGB;
        }
        return color;
    }

    private void consumePainterUse(UseOnContext context, Player player) {
        if (player.isCreative()) return;
        ItemStack stack = context.getItemInHand();
        if (stack.getMaxDamage() <= 0) return;
        int nextDamage = stack.getDamageValue() + 1;
        if (nextDamage >= stack.getMaxDamage()) {
            Item plain = BuiltInRegistries.ITEM.getValue(Identifier.parse("ic2port:painter"));
            player.setItemInHand(context.getHand(), plain != Items.AIR ? new ItemStack(plain) : ItemStack.EMPTY);
        } else {
            stack.setDamageValue(nextDamage);
        }
    }
}
