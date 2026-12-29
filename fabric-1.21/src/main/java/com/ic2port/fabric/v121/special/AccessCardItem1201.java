package com.ic2port.fabric.v121.special;

import com.ic2port.fabric.v121.ModBlocks1201;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;
import java.util.UUID;

/** Access/link card items: {@code personal_safe_card} and {@code trade_o_mat_card}. */
public final class AccessCardItem1201 extends Item {
    public AccessCardItem1201(Settings settings) {
        super(settings.maxCount(1));
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos pos = context.getBlockPos();
        PlayerEntity player = context.getPlayer();
        if (player == null) return ActionResult.PASS;
        if (world.isClient) return world.getBlockEntity(pos) instanceof SpecialMachineBlockEntity1201 ? ActionResult.SUCCESS : ActionResult.PASS;

        BlockEntity be = world.getBlockEntity(pos);
        if (!(be instanceof SpecialMachineBlockEntity1201 machine)) return ActionResult.PASS;
        if (!com.ic2port.fabric.v121.Ic2PortFabric1201.canModifyWorld(world, player, pos, world.getBlockState(pos), machine)) return ActionResult.FAIL;

        String path = Registries.ITEM.getId(this).getPath();
        ItemStack stack = context.getStack();

        if ("personal_safe_card".equals(path) && machine.isSafe()) {
            String currentDim = world.getRegistryKey().getValue().toString();
            if (machine.ownedBy(player) && player.isSneaking()) {
                NbtCompound existing = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack);
                if (existing != null && existing.contains("safePos") && com.ic2port.fabric.v121.util.Nbt121.getLong(existing, "safePos") == pos.asLong()
                        && com.ic2port.fabric.v121.util.Nbt121.containsUuid(existing, "issuer") && player.getUuid().equals(com.ic2port.fabric.v121.util.Nbt121.getUuid(existing, "issuer"))
                        && (!existing.contains("safeDim") || currentDim.equals(com.ic2port.fabric.v121.util.Nbt121.getString(existing, "safeDim")))
                        && existing.contains("safeNonce") && com.ic2port.fabric.v121.util.Nbt121.getLong(existing, "safeNonce") == machine.safeNonce()) {
                    machine.revokeAllAccess();
                }
                long nonce = machine.safeNonce();
                com.ic2port.fabric.v121.util.ItemNbt1206.update(stack, nbt -> {
                    nbt.putLong("safePos", pos.asLong());
                    nbt.putString("safeDim", currentDim);
                    com.ic2port.fabric.v121.util.Nbt121.putUuid(nbt, "issuer", player.getUuid());
                    nbt.putLong("safeNonce", nonce);
                });
                player.sendMessage(Text.translatable("message.ic2port.card_bound", pos.toShortString()), true);
                return ActionResult.CONSUME;
            }
            NbtCompound nbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack);
            if (nbt != null && nbt.contains("safePos") && com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "safePos") == pos.asLong() && com.ic2port.fabric.v121.util.Nbt121.containsUuid(nbt, "issuer")
                    && (!nbt.contains("safeDim") || currentDim.equals(com.ic2port.fabric.v121.util.Nbt121.getString(nbt, "safeDim")))
                    && nbt.contains("safeNonce") && com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "safeNonce") == machine.safeNonce()) {
                UUID issuer = com.ic2port.fabric.v121.util.Nbt121.getUuid(nbt, "issuer");
                if (issuer.equals(machine.ownerUuid())) {
                    if (machine.canAccessSafe(player)) return ActionResult.PASS;
                    machine.addAllowedPlayer(player.getUuid());
                    if (!player.isCreative()) stack.decrement(1);
                    player.sendMessage(Text.translatable("message.ic2port.safe_access_granted"), true);
                    return ActionResult.CONSUME;
                }
            }
            return ActionResult.FAIL;
        }

        if ("trade_o_mat_card".equals(path)) {
            if (machine.isTrade()) {
                if (!machine.ownedBy(player)) return ActionResult.FAIL;
                com.ic2port.fabric.v121.util.ItemNbt1206.update(stack, nbt -> {
                    nbt.putLong("tradePos", pos.asLong());
                    nbt.putString("tradeDim", world.getRegistryKey().getValue().toString());
                });
                player.sendMessage(Text.translatable("message.ic2port.card_bound", pos.toShortString()), true);
                return ActionResult.CONSUME;
            }
            NbtCompound nbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack);
            if (machine.isWirelessTrade() && nbt != null && nbt.contains("tradePos")) {
                if (!machine.ownedBy(player)) return ActionResult.FAIL;
                String currentDim = world.getRegistryKey().getValue().toString();
                if (nbt.contains("tradeDim") && !currentDim.equals(com.ic2port.fabric.v121.util.Nbt121.getString(nbt, "tradeDim"))) {
                    player.sendMessage(Text.translatable("message.ic2port.link_failed"), true);
                    return ActionResult.FAIL;
                }
                BlockPos targetPos = BlockPos.fromLong(com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "tradePos"));
                machine.link(targetPos);
                player.sendMessage(Text.translatable("message.ic2port.wireless_linked", targetPos.toShortString()), true);
                return ActionResult.CONSUME;
            }
        }
        return ActionResult.PASS;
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
        NbtCompound nbt = com.ic2port.fabric.v121.util.ItemNbt1206.get(stack);
        String path = Registries.ITEM.getId(this).getPath();
        if ("personal_safe_card".equals(path)) {
            if (nbt != null && nbt.contains("safePos")) {
                BlockPos bp = BlockPos.fromLong(com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "safePos"));
                String dim = nbt.contains("safeDim") ? com.ic2port.fabric.v121.util.Nbt121.getString(nbt, "safeDim") : "?";
                tooltip.add(Text.translatable("tooltip.ic2port.card_bound", bp.toShortString(), dim)
                        .formatted(Formatting.GRAY));
            } else {
                tooltip.add(Text.translatable("tooltip.ic2port.card_unbound").formatted(Formatting.DARK_GRAY));
            }
        } else if ("trade_o_mat_card".equals(path)) {
            if (nbt != null && nbt.contains("tradePos")) {
                BlockPos bp = BlockPos.fromLong(com.ic2port.fabric.v121.util.Nbt121.getLong(nbt, "tradePos"));
                String dim = nbt.contains("tradeDim") ? com.ic2port.fabric.v121.util.Nbt121.getString(nbt, "tradeDim") : "?";
                tooltip.add(Text.translatable("tooltip.ic2port.card_bound", bp.toShortString(), dim)
                        .formatted(Formatting.GRAY));
            } else {
                tooltip.add(Text.translatable("tooltip.ic2port.card_unbound").formatted(Formatting.DARK_GRAY));
            }
        }
    }
}
