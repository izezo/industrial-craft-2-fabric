package com.ic2port.fabric.v1204.special;

import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

/** Two-click, reciprocal, same-dimension teleporter pairing. Sneak to clear the selection. */
public final class FrequencyTransmitterItem1201 extends Item {
    public FrequencyTransmitterItem1201() { super(new Settings().maxCount(1)); }
    @Override public TypedActionResult<ItemStack> use(World world,
            PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (!user.isSneaking()) return TypedActionResult.pass(stack);
        if (!world.isClient && stack.getNbt() != null && (stack.getNbt().contains("selected") || stack.getNbt().contains("dimension"))) {
            stack.getNbt().remove("selected");
            stack.getNbt().remove("dimension");
            user.sendMessage(Text.translatable("message.ic2port.link_clear"), true);
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        var world = context.getWorld(); var player = context.getPlayer();
        if (player == null || !(world.getBlockEntity(context.getBlockPos()) instanceof SpecialMachineBlockEntity1201 machine)
                || !machine.kind().equals("teleporter")) return ActionResult.PASS;
        if (world.isClient) return ActionResult.SUCCESS;
        if (!com.ic2port.fabric.v1204.Ic2PortFabric1201.canModifyWorld(world, player, context.getBlockPos(), world.getBlockState(context.getBlockPos()), machine)) return ActionResult.FAIL;
        boolean adminBypass = player.isCreative() && player.hasPermissionLevel(2);
        if (machine.ownerUuid() != null && !machine.ownedBy(player) && !adminBypass) {
            player.sendMessage(Text.translatable("message.ic2port.locked"), true);
            return ActionResult.FAIL;
        }
        NbtCompound nbt = context.getStack().getOrCreateNbt();
        if (player.isSneaking()) { nbt.remove("selected"); nbt.remove("dimension"); player.sendMessage(Text.translatable("message.ic2port.link_clear"), true); return ActionResult.CONSUME; }
        if (!nbt.contains("selected")) {
            nbt.putLong("selected", context.getBlockPos().asLong()); nbt.putString("dimension", world.getRegistryKey().getValue().toString());
            player.sendMessage(Text.translatable("message.ic2port.link_selected"), true); return ActionResult.CONSUME;
        }
        BlockPos first = BlockPos.fromLong(nbt.getLong("selected"));
        if (!nbt.getString("dimension").equals(world.getRegistryKey().getValue().toString()) || first.equals(context.getBlockPos())) {
            player.sendMessage(Text.translatable("message.ic2port.link_failed"), true); return ActionResult.CONSUME;
        }
        if (!world.isChunkLoaded(first)) {
            player.sendMessage(Text.translatable("message.ic2port.link_failed"), true); return ActionResult.CONSUME;
        }
        if (!com.ic2port.fabric.v1204.Ic2PortFabric1201.canModifyWorld(world, player, first, world.getBlockState(first), world.getBlockEntity(first))) return ActionResult.FAIL;
        if (!(world.getBlockEntity(first) instanceof SpecialMachineBlockEntity1201 other)
                || !other.kind().equals("teleporter")) {
            player.sendMessage(Text.translatable("message.ic2port.link_failed"), true); return ActionResult.CONSUME;
        }
        if (other.ownerUuid() != null && !other.ownedBy(player) && !adminBypass) {
            player.sendMessage(Text.translatable("message.ic2port.locked"), true);
            return ActionResult.FAIL;
        }
        // Release old reciprocal partners; stale incoming links cannot move entities.
        unlink(machine); unlink(other);
        machine.link(first); other.link(context.getBlockPos());
        nbt.remove("selected"); nbt.remove("dimension");
        player.sendMessage(Text.translatable("message.ic2port.link_ok"), true);
        return ActionResult.CONSUME;
    }
    private static void unlink(SpecialMachineBlockEntity1201 machine) {
        if (machine.target() != null && machine.getWorld() != null && machine.getWorld().isChunkLoaded(machine.target())
                && machine.getWorld().getBlockEntity(machine.target()) instanceof SpecialMachineBlockEntity1201 previous
                && machine.getPos().equals(previous.target())) previous.link(null);
        machine.link(null);
    }
}
