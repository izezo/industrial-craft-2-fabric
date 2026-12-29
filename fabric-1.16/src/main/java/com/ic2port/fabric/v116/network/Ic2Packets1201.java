package com.ic2port.fabric.v116.network;

import com.ic2port.fabric.v116.Ic2PortFabric1201;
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
import com.ic2port.fabric.v116.item.ElectricArmorItem1201;
import com.ic2port.fabric.v116.item.ElectricToolItem1201;
import net.minecraft.entity.EquipmentSlot;
import java.util.UUID;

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

    private static final java.util.Map<UUID, long[]> ACTION_RATE = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<UUID, Long> MODE_RATE = new java.util.concurrent.ConcurrentHashMap<>();
    private static boolean allowItemMode(UUID uuid, long nowTick) {
        Long last = MODE_RATE.get(uuid);
        if (last != null && nowTick >= last && nowTick - last < 4L) return false;
        MODE_RATE.put(uuid, nowTick);
        return true;
    }

    private static boolean allowMachineAction(UUID uuid, long nowTick, int actionId) {
        long[] state = ACTION_RATE.computeIfAbsent(uuid, k -> new long[]{Long.MIN_VALUE, 0L, Long.MIN_VALUE});
        if (nowTick == state[0]) {
            if (state[1] >= 8L) return false;
            state[1]++;
        } else {
            state[0] = nowTick;
            state[1] = 1L;
        }
        if (actionId == 7) {
            if (state[2] != Long.MIN_VALUE && nowTick - state[2] >= 0L && nowTick - state[2] < 4L) return false;
            state[2] = nowTick;
        }
        return true;
    }

    private Ic2Packets1201() { }

    public static void registerServerReceivers() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID uuid = handler.player.getUuid();
            PlayerKeyState1201.clear(uuid);
            ElectricArmorItem1201.clearPlayerState(uuid);
            ACTION_RATE.remove(uuid);
            MODE_RATE.remove(uuid);
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            UUID uuid = newPlayer.getUuid();
            PlayerKeyState1201.clear(uuid);
            ElectricArmorItem1201.clearPlayerState(uuid);
            ACTION_RATE.remove(uuid);
            MODE_RATE.remove(uuid);
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> {
            UUID uuid = player.getUuid();
            PlayerKeyState1201.clear(uuid);
            ElectricArmorItem1201.clearPlayerState(uuid);
            ACTION_RATE.remove(uuid);
            MODE_RATE.remove(uuid);
        });

        ServerPlayNetworking.registerGlobalReceiver(C2S_MACHINE_ACTION, (server, player, handler, buf, responseSender) -> {
            if (buf.readableBytes() < 16) return;
            BlockPos pos = buf.readBlockPos();
            int actionId = buf.readInt();
            int arg = buf.readInt();
            server.execute(() -> {
                if (player.isDisconnected()) return;
                if (pos.equals(BlockPos.ORIGIN) && player.isAlive() && !player.isSpectator()
                        && allowMachineAction(player.getUuid(), server.getTicks(), actionId)
                        && player.currentScreenHandler instanceof ScreenActionTarget) { ScreenActionTarget target = (ScreenActionTarget) (player.currentScreenHandler); 
                    target.handleScreenAction(player, actionId, arg);
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(C2S_KEY_STATE, (server, player, handler, buf, responseSender) -> {
            if (buf.readableBytes() < 4) return;
            int mask = buf.readInt() & (PlayerKeyState1201.MODE | PlayerKeyState1201.BOOST
                    | PlayerKeyState1201.ALT | PlayerKeyState1201.JUMP);
            server.execute(() -> {
                if (player.isDisconnected()) return;
                PlayerKeyState1201.set(player.getUuid(), mask);
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(C2S_ITEM_MODE, (server, player, handler, buf, responseSender) -> {
            if (buf.readableBytes() < 1) return;
            boolean offhand = buf.readBoolean();
            server.execute(() -> {
                if (player.isDisconnected() || !player.isAlive() || player.isSpectator()) return; /* LOW-ALIVE */
                if (!allowItemMode(player.getUuid(), server.getTicks())) return;
                boolean altDown = PlayerKeyState1201.isAltDown(player);
                boolean boostDown = PlayerKeyState1201.isBoostDown(player);
                boolean sneaking = player.isSneaking();
                // Alt+M targets armor directly (Boost+Sneak targets legs; Boost targets boots first; Sneak targets head; default chest)
                if (altDown) {
                    EquipmentSlot[] order = (boostDown && sneaking)
                            ? new EquipmentSlot[]{EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HEAD, EquipmentSlot.CHEST}
                            : boostDown
                            ? new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.HEAD, EquipmentSlot.CHEST}
                            : sneaking
                            ? new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.CHEST}
                            : new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.HEAD, EquipmentSlot.FEET};
                    for (net.minecraft.entity.EquipmentSlot slot : order) {
                        ItemStack armorStack = player.getEquippedStack(slot);
                        if (armorStack.getItem() instanceof ElectricArmorItem1201
                                && ((ElectricArmorItem1201) (armorStack.getItem())).hasToggleableMode(armorStack)) { ElectricArmorItem1201 ea = (ElectricArmorItem1201) (armorStack.getItem()); 
                            ea.toggleItemMode(player, armorStack);
                            return;
                        }
                        if (slot == EquipmentSlot.CHEST
                                && ElectricArmorItem1201.isJetpackAttached(armorStack)) {
                            ElectricArmorItem1201.toggleHoverModeMessage(player, armorStack);
                            return;
                        }
                    }
                }
                Hand primary = offhand ? Hand.OFF_HAND : Hand.MAIN_HAND;
                Hand secondary = offhand ? Hand.MAIN_HAND : Hand.OFF_HAND;
                ItemStack stack = player.getStackInHand(primary);
                if (stack.getItem() instanceof ModeSwitchableItem
                        && (!(stack.getItem() instanceof ElectricArmorItem1201) || ((ElectricArmorItem1201) stack.getItem()).hasToggleableMode(stack))
                        && (!(stack.getItem() instanceof ElectricToolItem1201) || ((ElectricToolItem1201) stack.getItem()).hasToggleableMode())) {
                    ((ModeSwitchableItem) stack.getItem()).toggleItemMode(player, stack);
                    return;
                }
                ItemStack other = player.getStackInHand(secondary);
                if (other.getItem() instanceof ModeSwitchableItem
                        && (!(other.getItem() instanceof ElectricArmorItem1201) || ((ElectricArmorItem1201) other.getItem()).hasToggleableMode(other))
                        && (!(other.getItem() instanceof ElectricToolItem1201) || ((ElectricToolItem1201) other.getItem()).hasToggleableMode())) {
                    ((ModeSwitchableItem) other.getItem()).toggleItemMode(player, other);
                    return;
                }
                EquipmentSlot[] fallback = (boostDown && sneaking)
                        ? new EquipmentSlot[]{EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HEAD, EquipmentSlot.CHEST}
                        : boostDown
                        ? new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.HEAD, EquipmentSlot.CHEST}
                        : sneaking
                        ? new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.CHEST}
                        : new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.HEAD, EquipmentSlot.FEET};
                for (net.minecraft.entity.EquipmentSlot slot : fallback) {
                    ItemStack armorStack = player.getEquippedStack(slot);
                    if (armorStack.getItem() instanceof ElectricArmorItem1201
                            && ((ElectricArmorItem1201) (armorStack.getItem())).hasToggleableMode(armorStack)) { ElectricArmorItem1201 ea = (ElectricArmorItem1201) (armorStack.getItem()); 
                        ea.toggleItemMode(player, armorStack);
                        return;
                    }
                    if (slot == EquipmentSlot.CHEST
                            && ElectricArmorItem1201.isJetpackAttached(armorStack)) {
                        ElectricArmorItem1201.toggleHoverModeMessage(player, armorStack);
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
