package com.ic2port.fabric.v26.special;

import com.ic2port.fabric.v26.ModBlocks1201;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Access/link card items: {@code personal_safe_card} and {@code trade_o_mat_card}. */
public final class AccessCardItem1201 extends Item {
    public AccessCardItem1201(Properties settings) {
        super(settings.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level world = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        if (world.isClientSide()) return world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201 ? InteractionResult.SUCCESS : InteractionResult.PASS;

        BlockEntity be = world.getBlockEntity(pos);
        if (!(be instanceof SpecialMachineBlockEntity1201 machine)) return InteractionResult.PASS;
        if (!com.ic2port.fabric.v26.Ic2PortFabric1201.canModifyWorld(world, player, pos, world.getBlockState(pos), machine)) return InteractionResult.FAIL;

        String path = BuiltInRegistries.ITEM.getKey(this).getPath();
        ItemStack stack = context.getItemInHand();

        if ("personal_safe_card".equals(path) && machine.isSafe()) {
            String currentDim = world.dimension().identifier().toString();
            if (machine.ownedBy(player) && player.isShiftKeyDown()) {
                CompoundTag existing = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack);
                if (existing != null && existing.contains("safePos") && com.ic2port.fabric.v26.util.Nbt121.getLong(existing, "safePos") == pos.asLong()
                        && com.ic2port.fabric.v26.util.Nbt121.containsUuid(existing, "issuer") && player.getUUID().equals(com.ic2port.fabric.v26.util.Nbt121.getUuid(existing, "issuer"))
                        && (!existing.contains("safeDim") || currentDim.equals(com.ic2port.fabric.v26.util.Nbt121.getString(existing, "safeDim")))
                        && existing.contains("safeNonce") && com.ic2port.fabric.v26.util.Nbt121.getLong(existing, "safeNonce") == machine.safeNonce()) {
                    machine.revokeAllAccess();
                }
                long nonce = machine.safeNonce();
                com.ic2port.fabric.v26.util.ItemNbt1206.update(stack, nbt -> {
                    nbt.putLong("safePos", pos.asLong());
                    nbt.putString("safeDim", currentDim);
                    com.ic2port.fabric.v26.util.Nbt121.putUuid(nbt, "issuer", player.getUUID());
                    nbt.putLong("safeNonce", nonce);
                });
                player.sendOverlayMessage(Component.translatable("message.ic2port.card_bound", pos.toShortString()));
                return InteractionResult.CONSUME;
            }
            CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack);
            if (nbt != null && nbt.contains("safePos") && com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "safePos") == pos.asLong() && com.ic2port.fabric.v26.util.Nbt121.containsUuid(nbt, "issuer")
                    && (!nbt.contains("safeDim") || currentDim.equals(com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "safeDim")))
                    && nbt.contains("safeNonce") && com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "safeNonce") == machine.safeNonce()) {
                UUID issuer = com.ic2port.fabric.v26.util.Nbt121.getUuid(nbt, "issuer");
                if (issuer.equals(machine.ownerUuid())) {
                    if (machine.canAccessSafe(player)) return InteractionResult.PASS;
                    machine.addAllowedPlayer(player.getUUID());
                    if (!player.isCreative()) stack.shrink(1);
                    player.sendOverlayMessage(Component.translatable("message.ic2port.safe_access_granted"));
                    return InteractionResult.CONSUME;
                }
            }
            return InteractionResult.FAIL;
        }

        if ("trade_o_mat_card".equals(path)) {
            if (machine.isTrade()) {
                if (!machine.ownedBy(player)) return InteractionResult.FAIL;
                com.ic2port.fabric.v26.util.ItemNbt1206.update(stack, nbt -> {
                    nbt.putLong("tradePos", pos.asLong());
                    nbt.putString("tradeDim", world.dimension().identifier().toString());
                });
                player.sendOverlayMessage(Component.translatable("message.ic2port.card_bound", pos.toShortString()));
                return InteractionResult.CONSUME;
            }
            CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack);
            if (machine.isWirelessTrade() && nbt != null && nbt.contains("tradePos")) {
                if (!machine.ownedBy(player)) return InteractionResult.FAIL;
                String currentDim = world.dimension().identifier().toString();
                if (nbt.contains("tradeDim") && !currentDim.equals(com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "tradeDim"))) {
                    player.sendOverlayMessage(Component.translatable("message.ic2port.link_failed"));
                    return InteractionResult.FAIL;
                }
                BlockPos targetPos = BlockPos.of(com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "tradePos"));
                machine.link(targetPos);
                player.sendOverlayMessage(Component.translatable("message.ic2port.wireless_linked", targetPos.toShortString()));
                return InteractionResult.CONSUME;
            }
        }
        return InteractionResult.PASS;
    }

    @Override public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay _td, java.util.function.Consumer<Component> _out, net.minecraft.world.item.TooltipFlag type) {
        java.util.List<Component> _tmp = new java.util.ArrayList<>();
        addTooltip121_stack(stack, context, _tmp, type);
        _tmp.forEach(_out);
    }
    private void addTooltip121_stack(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, net.minecraft.world.item.TooltipFlag type) {
        CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.get(stack);
        String path = BuiltInRegistries.ITEM.getKey(this).getPath();
        if ("personal_safe_card".equals(path)) {
            if (nbt != null && nbt.contains("safePos")) {
                BlockPos bp = BlockPos.of(com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "safePos"));
                String dim = nbt.contains("safeDim") ? com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "safeDim") : "?";
                tooltip.add(Component.translatable("tooltip.ic2port.card_bound", bp.toShortString(), dim)
                        .withStyle(ChatFormatting.GRAY));
            } else {
                tooltip.add(Component.translatable("tooltip.ic2port.card_unbound").withStyle(ChatFormatting.DARK_GRAY));
            }
        } else if ("trade_o_mat_card".equals(path)) {
            if (nbt != null && nbt.contains("tradePos")) {
                BlockPos bp = BlockPos.of(com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "tradePos"));
                String dim = nbt.contains("tradeDim") ? com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "tradeDim") : "?";
                tooltip.add(Component.translatable("tooltip.ic2port.card_bound", bp.toShortString(), dim)
                        .withStyle(ChatFormatting.GRAY));
            } else {
                tooltip.add(Component.translatable("tooltip.ic2port.card_unbound").withStyle(ChatFormatting.DARK_GRAY));
            }
        }
    }
}
