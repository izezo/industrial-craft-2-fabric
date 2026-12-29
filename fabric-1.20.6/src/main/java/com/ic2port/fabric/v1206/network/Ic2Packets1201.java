package com.ic2port.fabric.v1206.network;

import com.ic2port.fabric.v1206.Ic2PortFabric1201;
import com.ic2port.fabric.v1206.item.ElectricArmorItem1201;
import com.ic2port.fabric.v1206.item.ElectricToolItem1201;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.UUID;

/** Common C2S/S2C CustomPayload definitions and server-side receivers (1.20.5+). */
public final class Ic2Packets1201 {
    public static final Identifier C2S_MACHINE_ACTION = new Identifier(Ic2PortFabric1201.MOD_ID, "machine_action");
    public static final Identifier C2S_KEY_STATE = new Identifier(Ic2PortFabric1201.MOD_ID, "key_state");
    public static final Identifier C2S_ITEM_MODE = new Identifier(Ic2PortFabric1201.MOD_ID, "item_mode");
    public static final Identifier S2C_LASER_BEAM = new Identifier(Ic2PortFabric1201.MOD_ID, "laser_beam");

    public record MachineActionPayload(BlockPos pos, int actionId, int arg) implements CustomPayload {
        public static final Id<MachineActionPayload> ID = new Id<>(C2S_MACHINE_ACTION);
        public static final PacketCodec<RegistryByteBuf, MachineActionPayload> CODEC = PacketCodec.tuple(
                BlockPos.PACKET_CODEC, MachineActionPayload::pos,
                PacketCodecs.INTEGER, MachineActionPayload::actionId,
                PacketCodecs.INTEGER, MachineActionPayload::arg,
                MachineActionPayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record KeyStatePayload(int mask) implements CustomPayload {
        public static final Id<KeyStatePayload> ID = new Id<>(C2S_KEY_STATE);
        public static final PacketCodec<RegistryByteBuf, KeyStatePayload> CODEC = PacketCodec.tuple(
                PacketCodecs.INTEGER, KeyStatePayload::mask,
                KeyStatePayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record ItemModePayload(boolean offhand) implements CustomPayload {
        public static final Id<ItemModePayload> ID = new Id<>(C2S_ITEM_MODE);
        public static final PacketCodec<RegistryByteBuf, ItemModePayload> CODEC = PacketCodec.tuple(
                PacketCodecs.BOOL, ItemModePayload::offhand,
                ItemModePayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record LaserBeamPayload(double sx, double sy, double sz, double ex, double ey, double ez, int color)
            implements CustomPayload {
        public static final Id<LaserBeamPayload> ID = new Id<>(S2C_LASER_BEAM);
        public static final PacketCodec<RegistryByteBuf, LaserBeamPayload> CODEC = PacketCodec.of(
                (v, buf) -> {
                    buf.writeDouble(v.sx);
                    buf.writeDouble(v.sy);
                    buf.writeDouble(v.sz);
                    buf.writeDouble(v.ex);
                    buf.writeDouble(v.ey);
                    buf.writeDouble(v.ez);
                    buf.writeInt(v.color);
                },
                buf -> new LaserBeamPayload(
                        buf.readDouble(), buf.readDouble(), buf.readDouble(),
                        buf.readDouble(), buf.readDouble(), buf.readDouble(),
                        buf.readInt()));
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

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

    private static boolean payloadsRegistered = false;

    private Ic2Packets1201() { }

    public static void registerPayloadTypes() {
        if (payloadsRegistered) return;
        payloadsRegistered = true;
        PayloadTypeRegistry.playC2S().register(MachineActionPayload.ID, MachineActionPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(KeyStatePayload.ID, KeyStatePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ItemModePayload.ID, ItemModePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(LaserBeamPayload.ID, LaserBeamPayload.CODEC);
    }

    public static void registerServerReceivers() {
        registerPayloadTypes();

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID uuid = handler.getPlayer().getUuid();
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

        ServerPlayNetworking.registerGlobalReceiver(MachineActionPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
                if (player.isDisconnected()) return;
                if (payload.pos().equals(BlockPos.ORIGIN) && player.isAlive() && !player.isSpectator()
                        && allowMachineAction(player.getUuid(), context.server().getTicks(), payload.actionId())
                        && player.currentScreenHandler instanceof ScreenActionTarget target) {
                    target.handleScreenAction(player, payload.actionId(), payload.arg());
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(KeyStatePayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            int mask = payload.mask() & (PlayerKeyState1201.MODE | PlayerKeyState1201.BOOST
                    | PlayerKeyState1201.ALT | PlayerKeyState1201.JUMP);
            context.server().execute(() -> {
                if (player.isDisconnected()) return;
                PlayerKeyState1201.set(player.getUuid(), mask);
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(ItemModePayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            boolean offhand = payload.offhand();
            context.server().execute(() -> {
                if (player.isDisconnected() || !player.isAlive() || player.isSpectator()) return; /* LOW-ALIVE */
                if (!allowItemMode(player.getUuid(), context.server().getTicks())) return;
                boolean altDown = PlayerKeyState1201.isAltDown(player);
                boolean boostDown = PlayerKeyState1201.isBoostDown(player);
                boolean sneaking = player.isSneaking();
                EquipmentSlot[] order = (boostDown && sneaking)
                        ? new EquipmentSlot[]{EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HEAD, EquipmentSlot.CHEST}
                        : boostDown
                        ? new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.HEAD, EquipmentSlot.CHEST}
                        : sneaking
                        ? new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.CHEST}
                        : new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.HEAD, EquipmentSlot.FEET};
                if (altDown) {
                    for (var slot : order) {
                        ItemStack armorStack = player.getEquippedStack(slot);
                        if (armorStack.getItem() instanceof ElectricArmorItem1201 ea
                                && ea.hasToggleableMode(armorStack)) {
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
                if (stack.getItem() instanceof ModeSwitchableItem switchable
                        && (!(stack.getItem() instanceof ElectricArmorItem1201 ea) || ea.hasToggleableMode(stack))
                        && (!(stack.getItem() instanceof ElectricToolItem1201 et) || et.hasToggleableMode())) {
                    switchable.toggleItemMode(player, stack);
                    return;
                }
                ItemStack other = player.getStackInHand(secondary);
                if (other.getItem() instanceof ModeSwitchableItem switchable
                        && (!(other.getItem() instanceof ElectricArmorItem1201 ea) || ea.hasToggleableMode(other))
                        && (!(other.getItem() instanceof ElectricToolItem1201 et) || et.hasToggleableMode())) {
                    switchable.toggleItemMode(player, other);
                    return;
                }
                for (var slot : order) {
                    ItemStack armorStack = player.getEquippedStack(slot);
                    if (armorStack.getItem() instanceof ElectricArmorItem1201 ea
                            && ea.hasToggleableMode(armorStack)) {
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
        LaserBeamPayload payload = new LaserBeamPayload(start.x, start.y, start.z, end.x, end.y, end.z, color);
        for (ServerPlayerEntity player : world.getPlayers()) {
            if (player.squaredDistanceTo(start) > 128.0 * 128.0) continue;
            ServerPlayNetworking.send(player, payload);
        }
    }
}
