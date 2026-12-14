package com.ic2port.fabric.v1201.network;

import com.ic2port.fabric.v1201.Ic2PortFabric1201;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Common C2S/S2C packet identifiers and server-side receivers. */
public final class Ic2Packets1201 {
    public static final Identifier C2S_MACHINE_ACTION = new Identifier(Ic2PortFabric1201.MOD_ID, "machine_action");
    public static final Identifier C2S_KEY_STATE = new Identifier(Ic2PortFabric1201.MOD_ID, "key_state");
    public static final Identifier C2S_ITEM_MODE = new Identifier(Ic2PortFabric1201.MOD_ID, "item_mode");
    public static final Identifier S2C_LASER_BEAM = new Identifier(Ic2PortFabric1201.MOD_ID, "laser_beam");

    public interface MachineActionHandler {
        void handleMachineAction(ServerPlayerEntity player, int actionId, int arg);
    }

    public interface ScreenActionTarget {
        void handleScreenAction(ServerPlayerEntity player, int actionId, int arg);
    }

    public interface ModeSwitchableItem {
        void toggleItemMode(ServerPlayerEntity player, ItemStack stack);
    }

    private Ic2Packets1201() { }

    public static void registerServerReceivers() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            java.util.UUID uuid = handler.getPlayer().getUuid();
            PlayerKeyState1201.clear(uuid);
            com.ic2port.fabric.v1201.item.ElectricArmorItem1201.clearPlayerState(uuid);
        });

        ServerPlayNetworking.registerGlobalReceiver(C2S_MACHINE_ACTION, (server, player, handler, buf, responseSender) -> {
            BlockPos pos = buf.readBlockPos();
            int actionId = buf.readInt();
            int arg = buf.readInt();
            server.execute(() -> {
                if (pos.equals(BlockPos.ORIGIN) && !player.isSpectator()
                        && player.currentScreenHandler instanceof ScreenActionTarget target) {
                    target.handleScreenAction(player, actionId, arg);
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(C2S_KEY_STATE, (server, player, handler, buf, responseSender) -> {
            int mask = buf.readInt() & (PlayerKeyState1201.MODE | PlayerKeyState1201.BOOST
                    | PlayerKeyState1201.ALT | PlayerKeyState1201.JUMP);
            server.execute(() -> PlayerKeyState1201.set(player.getUuid(), mask));
        });

        ServerPlayNetworking.registerGlobalReceiver(C2S_ITEM_MODE, (server, player, handler, buf, responseSender) -> {
            boolean offhand = buf.readBoolean();
            server.execute(() -> {
                if (player.isSpectator()) return;
                boolean altDown = PlayerKeyState1201.isAltDown(player);
                boolean boostDown = PlayerKeyState1201.isBoostDown(player);
                boolean sneaking = player.isSneaking();
                // Alt+M targets armor directly (Boost targets boots first; Sneak targets head; default chest)
                if (altDown) {
                    net.minecraft.entity.EquipmentSlot[] order = boostDown
                            ? new net.minecraft.entity.EquipmentSlot[]{net.minecraft.entity.EquipmentSlot.FEET, net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.CHEST}
                            : sneaking
                            ? new net.minecraft.entity.EquipmentSlot[]{net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.FEET, net.minecraft.entity.EquipmentSlot.CHEST}
                            : new net.minecraft.entity.EquipmentSlot[]{net.minecraft.entity.EquipmentSlot.CHEST, net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.FEET};
                    for (var slot : order) {
                        ItemStack armorStack = player.getEquippedStack(slot);
                        if (armorStack.getItem() instanceof com.ic2port.fabric.v1201.item.ElectricArmorItem1201 ea
                                && ea.hasToggleableMode(armorStack)) {
                            ea.toggleItemMode(player, armorStack);
                            return;
                        }
                        if (slot == net.minecraft.entity.EquipmentSlot.CHEST
                                && com.ic2port.fabric.v1201.item.ElectricArmorItem1201.isJetpackAttached(armorStack)) {
                            com.ic2port.fabric.v1201.item.ElectricArmorItem1201.toggleHoverModeMessage(player, armorStack);
                            return;
                        }
                    }
                }
                Hand primary = offhand ? Hand.OFF_HAND : Hand.MAIN_HAND;
                Hand secondary = offhand ? Hand.MAIN_HAND : Hand.OFF_HAND;
                ItemStack stack = player.getStackInHand(primary);
                if (stack.getItem() instanceof ModeSwitchableItem switchable
                        && (!(stack.getItem() instanceof com.ic2port.fabric.v1201.item.ElectricArmorItem1201 ea) || ea.hasToggleableMode(stack))
                        && (!(stack.getItem() instanceof com.ic2port.fabric.v1201.item.ElectricToolItem1201 et) || et.hasToggleableMode())) {
                    switchable.toggleItemMode(player, stack);
                    return;
                }
                ItemStack other = player.getStackInHand(secondary);
                if (other.getItem() instanceof ModeSwitchableItem switchable
                        && (!(other.getItem() instanceof com.ic2port.fabric.v1201.item.ElectricArmorItem1201 ea) || ea.hasToggleableMode(other))
                        && (!(other.getItem() instanceof com.ic2port.fabric.v1201.item.ElectricToolItem1201 et) || et.hasToggleableMode())) {
                    switchable.toggleItemMode(player, other);
                    return;
                }
                net.minecraft.entity.EquipmentSlot[] fallback = boostDown
                        ? new net.minecraft.entity.EquipmentSlot[]{net.minecraft.entity.EquipmentSlot.FEET, net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.CHEST}
                        : sneaking
                        ? new net.minecraft.entity.EquipmentSlot[]{net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.FEET, net.minecraft.entity.EquipmentSlot.CHEST}
                        : new net.minecraft.entity.EquipmentSlot[]{net.minecraft.entity.EquipmentSlot.CHEST, net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.FEET};
                for (var slot : fallback) {
                    ItemStack armorStack = player.getEquippedStack(slot);
                    if (armorStack.getItem() instanceof com.ic2port.fabric.v1201.item.ElectricArmorItem1201 ea
                            && ea.hasToggleableMode(armorStack)) {
                        ea.toggleItemMode(player, armorStack);
                        return;
                    }
                    if (slot == net.minecraft.entity.EquipmentSlot.CHEST
                            && com.ic2port.fabric.v1201.item.ElectricArmorItem1201.isJetpackAttached(armorStack)) {
                        com.ic2port.fabric.v1201.item.ElectricArmorItem1201.toggleHoverModeMessage(player, armorStack);
                        return;
                    }
                }
            });
        });
    }

    public static void sendLaserBeam(ServerWorld world, Vec3d start, Vec3d end, int color) {
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.squaredDistanceTo(start) > 128.0 * 128.0) continue;
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeDouble(start.x);
            buf.writeDouble(start.y);
            buf.writeDouble(start.z);
            buf.writeDouble(end.x);
            buf.writeDouble(end.y);
            buf.writeDouble(end.z);
            buf.writeInt(color);
            ServerPlayNetworking.send(player, S2C_LASER_BEAM, buf);
        }
    }
}
