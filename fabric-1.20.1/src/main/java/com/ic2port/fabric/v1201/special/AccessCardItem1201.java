package com.ic2port.fabric.v1201.special;

import com.ic2port.fabric.v1201.ModBlocks1201;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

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
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)) return ActionResult.FAIL;

        String path = Registries.ITEM.getId(this).getPath();
        ItemStack stack = context.getStack();
        NbtCompound nbt = stack.getOrCreateNbt();

        if ("personal_safe_card".equals(path) && machine.isSafe()) {
            String currentDim = world.getRegistryKey().getValue().toString();
            if (machine.ownedBy(player) && player.isSneaking()) {
                nbt.putLong("safePos", pos.asLong());
                nbt.putString("safeDim", currentDim);
                nbt.putUuid("issuer", player.getUuid());
                player.sendMessage(Text.translatable("message.ic2port.card_bound", pos.toShortString()), true);
                return ActionResult.CONSUME;
            }
            if (nbt.contains("safePos") && nbt.getLong("safePos") == pos.asLong() && nbt.containsUuid("issuer")
                    && (!nbt.contains("safeDim") || currentDim.equals(nbt.getString("safeDim")))) {
                UUID issuer = nbt.getUuid("issuer");
                if (issuer.equals(machine.ownerUuid())) {
                    machine.addAllowedPlayer(player.getUuid());
                    player.sendMessage(Text.translatable("message.ic2port.safe_access_granted"), true);
                    return ActionResult.CONSUME;
                }
            }
            return ActionResult.FAIL;
        }

        if ("trade_o_mat_card".equals(path)) {
            if (machine.isTrade()) {
                if (!machine.ownedBy(player)) return ActionResult.FAIL;
                nbt.putLong("tradePos", pos.asLong());
                nbt.putString("tradeDim", world.getRegistryKey().getValue().toString());
                player.sendMessage(Text.translatable("message.ic2port.card_bound", pos.toShortString()), true);
                return ActionResult.CONSUME;
            }
            if (machine.isWirelessTrade() && nbt.contains("tradePos")) {
                if (!machine.ownedBy(player)) return ActionResult.FAIL;
                String currentDim = world.getRegistryKey().getValue().toString();
                if (nbt.contains("tradeDim") && !currentDim.equals(nbt.getString("tradeDim"))) {
                    player.sendMessage(Text.translatable("message.ic2port.link_failed"), true);
                    return ActionResult.FAIL;
                }
                BlockPos targetPos = BlockPos.fromLong(nbt.getLong("tradePos"));
                machine.link(targetPos);
                player.sendMessage(Text.translatable("message.ic2port.wireless_linked", targetPos.toShortString()), true);
                return ActionResult.CONSUME;
            }
        }
        return ActionResult.PASS;
    }
}
