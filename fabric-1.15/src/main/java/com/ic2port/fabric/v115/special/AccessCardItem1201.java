package com.ic2port.fabric.v115.special;

import com.ic2port.fabric.v115.ModBlocks1201;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.CompoundTag;
import com.ic2port.fabric.v115.util.Reg119;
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
        if (!(be instanceof SpecialMachineBlockEntity1201)) return ActionResult.PASS; SpecialMachineBlockEntity1201 machine = (SpecialMachineBlockEntity1201) (be); 
        if (!com.ic2port.fabric.v115.Ic2PortFabric1201.canModifyWorld(world, player, pos, world.getBlockState(pos), machine)) return ActionResult.FAIL;

        String path = Reg119.ITEM.getId(this).getPath();
        ItemStack stack = context.getStack();

        if ("personal_safe_card".equals(path) && machine.isSafe()) {
            String currentDim = String.valueOf(net.minecraft.world.dimension.DimensionType.getId(world.getDimension().getType()));
            if (machine.ownedBy(player) && player.isSneaking()) {
                CompoundTag existing = stack.getTag();
                if (existing != null && existing.contains("safePos") && existing.getLong("safePos") == pos.asLong()
                        && existing.containsUuid("issuer") && player.getUuid().equals(existing.getUuid("issuer"))
                        && (!existing.contains("safeDim") || currentDim.equals(existing.getString("safeDim")))
                        && existing.contains("safeNonce") && existing.getLong("safeNonce") == machine.safeNonce()) {
                    machine.revokeAllAccess();
                }
                CompoundTag nbt = stack.getOrCreateTag();
                nbt.putLong("safePos", pos.asLong());
                nbt.putString("safeDim", currentDim);
                nbt.putUuid("issuer", player.getUuid());
                nbt.putLong("safeNonce", machine.safeNonce());
                player.addChatMessage(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.card_bound", com.ic2port.fabric.v115.util.Misc116.shortPos(pos)), true);
                return ActionResult.CONSUME;
            }
            CompoundTag nbt = stack.getTag();
            if (nbt != null && nbt.contains("safePos") && nbt.getLong("safePos") == pos.asLong() && nbt.containsUuid("issuer")
                    && (!nbt.contains("safeDim") || currentDim.equals(nbt.getString("safeDim")))
                    && nbt.contains("safeNonce") && nbt.getLong("safeNonce") == machine.safeNonce()) {
                UUID issuer = nbt.getUuid("issuer");
                if (issuer.equals(machine.ownerUuid())) {
                    if (machine.canAccessSafe(player)) return ActionResult.PASS;
                    machine.addAllowedPlayer(player.getUuid());
                    if (!player.abilities.creativeMode) stack.decrement(1);
                    player.addChatMessage(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.safe_access_granted"), true);
                    return ActionResult.CONSUME;
                }
            }
            return ActionResult.FAIL;
        }

        if ("trade_o_mat_card".equals(path)) {
            if (machine.isTrade()) {
                if (!machine.ownedBy(player)) return ActionResult.FAIL;
                CompoundTag nbt = stack.getOrCreateTag();
                nbt.putLong("tradePos", pos.asLong());
                nbt.putString("tradeDim", String.valueOf(net.minecraft.world.dimension.DimensionType.getId(world.getDimension().getType())));
                player.addChatMessage(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.card_bound", com.ic2port.fabric.v115.util.Misc116.shortPos(pos)), true);
                return ActionResult.CONSUME;
            }
            CompoundTag nbt = stack.getTag();
            if (machine.isWirelessTrade() && nbt != null && nbt.contains("tradePos")) {
                if (!machine.ownedBy(player)) return ActionResult.FAIL;
                String currentDim = String.valueOf(net.minecraft.world.dimension.DimensionType.getId(world.getDimension().getType()));
                if (nbt.contains("tradeDim") && !currentDim.equals(nbt.getString("tradeDim"))) {
                    player.addChatMessage(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.link_failed"), true);
                    return ActionResult.FAIL;
                }
                BlockPos targetPos = BlockPos.fromLong(nbt.getLong("tradePos"));
                machine.link(targetPos);
                player.addChatMessage(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.wireless_linked", com.ic2port.fabric.v115.util.Misc116.shortPos(targetPos)), true);
                return ActionResult.CONSUME;
            }
        }
        return ActionResult.PASS;
    }

    @Override
    public void appendTooltip(ItemStack stack, World world, List<Text> tooltip, TooltipContext context) {
        CompoundTag nbt = stack.getTag();
        String path = Reg119.ITEM.getId(this).getPath();
        if ("personal_safe_card".equals(path)) {
            if (nbt != null && nbt.contains("safePos")) {
                BlockPos bp = BlockPos.fromLong(nbt.getLong("safePos"));
                String dim = nbt.contains("safeDim") ? nbt.getString("safeDim") : "?";
                tooltip.add(com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.card_bound", com.ic2port.fabric.v115.util.Misc116.shortPos(bp), dim)
                        .formatted(Formatting.GRAY));
            } else {
                tooltip.add(com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.card_unbound").formatted(Formatting.DARK_GRAY));
            }
        } else if ("trade_o_mat_card".equals(path)) {
            if (nbt != null && nbt.contains("tradePos")) {
                BlockPos bp = BlockPos.fromLong(nbt.getLong("tradePos"));
                String dim = nbt.contains("tradeDim") ? nbt.getString("tradeDim") : "?";
                tooltip.add(com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.card_bound", com.ic2port.fabric.v115.util.Misc116.shortPos(bp), dim)
                        .formatted(Formatting.GRAY));
            } else {
                tooltip.add(com.ic2port.fabric.v115.util.Text119.translatable("tooltip.ic2port.card_unbound").formatted(Formatting.DARK_GRAY));
            }
        }
    }
}
