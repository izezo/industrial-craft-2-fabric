package com.ic2port.fabric.v26.special;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/** Two-click, reciprocal, same-dimension teleporter pairing. Sneak to clear the selection. */
public final class FrequencyTransmitterItem1201 extends Item {
    public FrequencyTransmitterItem1201() { this(new Properties().stacksTo(1)); }
    public FrequencyTransmitterItem1201(Properties settings) { super(settings); }
    @Override public net.minecraft.world.InteractionResult use(Level world,
            Player user, InteractionHand hand) {
        ItemStack stack = user.getItemInHand(hand);
        if (!user.isShiftKeyDown()) return com.ic2port.fabric.v26.util.Res121.pass(stack);
        if (!world.isClientSide() && (com.ic2port.fabric.v26.util.ItemNbt1206.contains(stack, "selected") || com.ic2port.fabric.v26.util.ItemNbt1206.contains(stack, "dimension"))) {
            com.ic2port.fabric.v26.util.ItemNbt1206.update(stack, n -> {
                n.remove("selected");
                n.remove("dimension");
            });
            user.sendOverlayMessage(Component.translatable("message.ic2port.link_clear"));
        }
        return com.ic2port.fabric.v26.util.Res121.success(stack, world.isClientSide());
    }

    @Override public InteractionResult useOn(UseOnContext context) {
        var world = context.getLevel(); var player = context.getPlayer();
        if (player == null || !(world.getBlockEntity(context.getClickedPos()) instanceof SpecialMachineBlockEntity1201 machine)
                || !machine.kind().equals("teleporter")) return InteractionResult.PASS;
        if (world.isClientSide()) return InteractionResult.SUCCESS;
        if (!player.mayBuild() || !world.mayInteract(player, context.getClickedPos())) return InteractionResult.FAIL;
        ItemStack stack = context.getItemInHand();
        CompoundTag nbt = com.ic2port.fabric.v26.util.ItemNbt1206.getOrEmpty(stack);
        if (player.isShiftKeyDown()) {
            nbt.remove("selected");
            nbt.remove("dimension");
            com.ic2port.fabric.v26.util.ItemNbt1206.set(stack, nbt);
            player.sendOverlayMessage(Component.translatable("message.ic2port.link_clear"));
            return InteractionResult.CONSUME;
        }
        if (!nbt.contains("selected")) {
            nbt.putLong("selected", context.getClickedPos().asLong());
            nbt.putString("dimension", world.dimension().identifier().toString());
            com.ic2port.fabric.v26.util.ItemNbt1206.set(stack, nbt);
            player.sendOverlayMessage(Component.translatable("message.ic2port.link_selected"));
            return InteractionResult.CONSUME;
        }
        BlockPos first = BlockPos.of(com.ic2port.fabric.v26.util.Nbt121.getLong(nbt, "selected"));
        if (!com.ic2port.fabric.v26.util.Nbt121.getString(nbt, "dimension").equals(world.dimension().identifier().toString()) || first.equals(context.getClickedPos())) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.link_failed")); return InteractionResult.CONSUME;
        }
        if (!world.mayInteract(player, first)) return InteractionResult.FAIL;
        if (world instanceof ServerLevel sw && !world.hasChunkAt(first)) {
            sw.getChunk(first);
        }
        if (!(world.getBlockEntity(first) instanceof SpecialMachineBlockEntity1201 other)
                || !other.kind().equals("teleporter")) {
            player.sendOverlayMessage(Component.translatable("message.ic2port.link_failed")); return InteractionResult.CONSUME;
        }
        // Release old reciprocal partners; stale incoming links cannot move entities.
        unlink(machine); unlink(other);
        machine.link(first); other.link(context.getClickedPos());
        nbt.remove("selected"); nbt.remove("dimension");
        com.ic2port.fabric.v26.util.ItemNbt1206.set(stack, nbt);
        player.sendOverlayMessage(Component.translatable("message.ic2port.link_ok"));
        return InteractionResult.CONSUME;
    }
    private static void unlink(SpecialMachineBlockEntity1201 machine) {
        if (machine.target() != null && machine.getLevel() != null && machine.getLevel().hasChunkAt(machine.target())
                && machine.getLevel().getBlockEntity(machine.target()) instanceof SpecialMachineBlockEntity1201 previous
                && machine.getBlockPos().equals(previous.target())) previous.link(null);
        machine.link(null);
    }
}
