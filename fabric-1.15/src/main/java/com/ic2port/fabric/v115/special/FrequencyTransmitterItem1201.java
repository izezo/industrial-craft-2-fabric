package com.ic2port.fabric.v115.special;

import net.minecraft.item.*;
import net.minecraft.nbt.CompoundTag;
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
        if (!world.isClient && stack.getTag() != null && (stack.getTag().contains("selected") || stack.getTag().contains("dimension"))) {
            stack.getTag().remove("selected");
            stack.getTag().remove("dimension");
            user.addChatMessage(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.link_clear"), true);
        }
        return TypedActionResult.success(stack);
    }

    @Override public ActionResult useOnBlock(ItemUsageContext context) {
        net.minecraft.world.World world = context.getWorld(); net.minecraft.entity.player.PlayerEntity player = context.getPlayer();
        if (player == null || !(world.getBlockEntity(context.getBlockPos()) instanceof SpecialMachineBlockEntity1201)
                || !((SpecialMachineBlockEntity1201) (world.getBlockEntity(context.getBlockPos()))).kind().equals("teleporter")) return ActionResult.PASS; SpecialMachineBlockEntity1201 machine = (SpecialMachineBlockEntity1201) (world.getBlockEntity(context.getBlockPos())); 
        if (world.isClient) return ActionResult.SUCCESS;
        if (!com.ic2port.fabric.v115.Ic2PortFabric1201.canModifyWorld(world, player, context.getBlockPos(), world.getBlockState(context.getBlockPos()), machine)) return ActionResult.FAIL;
        boolean adminBypass = player.isCreative() && player.allowsPermissionLevel(2);
        if (machine.ownerUuid() != null && !machine.ownedBy(player) && !adminBypass) {
            player.addChatMessage(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.locked"), true);
            return ActionResult.FAIL;
        }
        CompoundTag nbt = context.getStack().getOrCreateTag();
        if (player.isSneaking()) { nbt.remove("selected"); nbt.remove("dimension"); player.addChatMessage(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.link_clear"), true); return ActionResult.CONSUME; }
        if (!nbt.contains("selected")) {
            nbt.putLong("selected", context.getBlockPos().asLong()); nbt.putString("dimension", String.valueOf(net.minecraft.world.dimension.DimensionType.getId(world.getDimension().getType())));
            player.addChatMessage(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.link_selected"), true); return ActionResult.CONSUME;
        }
        BlockPos first = BlockPos.fromLong(nbt.getLong("selected"));
        if (!nbt.getString("dimension").equals(String.valueOf(net.minecraft.world.dimension.DimensionType.getId(world.getDimension().getType()))) || first.equals(context.getBlockPos())) {
            player.addChatMessage(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.link_failed"), true); return ActionResult.CONSUME;
        }
        if (!world.isChunkLoaded(first)) {
            player.addChatMessage(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.link_failed"), true); return ActionResult.CONSUME;
        }
        if (!com.ic2port.fabric.v115.Ic2PortFabric1201.canModifyWorld(world, player, first, world.getBlockState(first), world.getBlockEntity(first))) return ActionResult.FAIL;
        if (!(world.getBlockEntity(first) instanceof SpecialMachineBlockEntity1201)
                || !((SpecialMachineBlockEntity1201) (world.getBlockEntity(first))).kind().equals("teleporter")) {
            player.addChatMessage(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.link_failed"), true); return ActionResult.CONSUME;
        } SpecialMachineBlockEntity1201 other = (SpecialMachineBlockEntity1201) (world.getBlockEntity(first)); 
        if (other.ownerUuid() != null && !other.ownedBy(player) && !adminBypass) {
            player.addChatMessage(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.locked"), true);
            return ActionResult.FAIL;
        }
        // Release old reciprocal partners; stale incoming links cannot move entities.
        unlink(machine); unlink(other);
        machine.link(first); other.link(context.getBlockPos());
        nbt.remove("selected"); nbt.remove("dimension");
        player.addChatMessage(com.ic2port.fabric.v115.util.Text119.translatable("message.ic2port.link_ok"), true);
        return ActionResult.CONSUME;
    }
    private static void unlink(SpecialMachineBlockEntity1201 machine) {
        if (machine.target() != null && machine.getWorld() != null && machine.getWorld().isChunkLoaded(machine.target())
                && machine.getWorld().getBlockEntity(machine.target()) instanceof SpecialMachineBlockEntity1201
                && machine.getPos().equals(((SpecialMachineBlockEntity1201) (machine.getWorld().getBlockEntity(machine.target()))).target())) { SpecialMachineBlockEntity1201 previous = (SpecialMachineBlockEntity1201) (machine.getWorld().getBlockEntity(machine.target())); previous.link(null); }
        machine.link(null);
    }
}
