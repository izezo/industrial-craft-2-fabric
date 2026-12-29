package com.ic2port.fabric.v26.network;

import com.ic2port.fabric.v26.Ic2PortFabric1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.item.ElectricToolItem1201;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;

/** Common C2S/S2C CustomPayload definitions and server-side receivers (1.20.5+). */
public final class Ic2Packets1201 {
    public static final Identifier C2S_MACHINE_ACTION = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "machine_action");
    public static final Identifier C2S_KEY_STATE = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "key_state");
    public static final Identifier C2S_ITEM_MODE = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "item_mode");
    public static final Identifier S2C_LASER_BEAM = Identifier.fromNamespaceAndPath(Ic2PortFabric1201.MOD_ID, "laser_beam");

    public record MachineActionPayload(BlockPos pos, int actionId, int arg) implements CustomPacketPayload {
        public static final Type<MachineActionPayload> ID = new Type<>(C2S_MACHINE_ACTION);
        public static final StreamCodec<RegistryFriendlyByteBuf, MachineActionPayload> CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, MachineActionPayload::pos,
                ByteBufCodecs.INT, MachineActionPayload::actionId,
                ByteBufCodecs.INT, MachineActionPayload::arg,
                MachineActionPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record KeyStatePayload(int mask) implements CustomPacketPayload {
        public static final Type<KeyStatePayload> ID = new Type<>(C2S_KEY_STATE);
        public static final StreamCodec<RegistryFriendlyByteBuf, KeyStatePayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.INT, KeyStatePayload::mask,
                KeyStatePayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record ItemModePayload(boolean offhand) implements CustomPacketPayload {
        public static final Type<ItemModePayload> ID = new Type<>(C2S_ITEM_MODE);
        public static final StreamCodec<RegistryFriendlyByteBuf, ItemModePayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, ItemModePayload::offhand,
                ItemModePayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public record LaserBeamPayload(double sx, double sy, double sz, double ex, double ey, double ez, int color)
            implements CustomPacketPayload {
        public static final Type<LaserBeamPayload> ID = new Type<>(S2C_LASER_BEAM);
        public static final StreamCodec<RegistryFriendlyByteBuf, LaserBeamPayload> CODEC = StreamCodec.ofMember(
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
        @Override public Type<? extends CustomPacketPayload> type() { return ID; }
    }

    public interface MachineActionHandler {
        void handleMachineAction(ServerPlayer player, int actionId, int arg);
    }

    public interface ScreenActionTarget {
        void handleScreenAction(ServerPlayer player, int actionId, int arg);
    }

    public interface ModeSwitchableItem {
        void toggleItemMode(ServerPlayer player, ItemStack stack);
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
        PayloadTypeRegistry.serverboundPlay().register(MachineActionPayload.ID, MachineActionPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(KeyStatePayload.ID, KeyStatePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ItemModePayload.ID, ItemModePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(LaserBeamPayload.ID, LaserBeamPayload.CODEC);
    }

    public static void registerServerReceivers() {
        registerPayloadTypes();

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            UUID uuid = handler.getPlayer().getUUID();
            PlayerKeyState1201.clear(uuid);
            ElectricArmorItem1201.clearPlayerState(uuid);
            ACTION_RATE.remove(uuid);
            MODE_RATE.remove(uuid);
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            UUID uuid = newPlayer.getUUID();
            PlayerKeyState1201.clear(uuid);
            ElectricArmorItem1201.clearPlayerState(uuid);
            ACTION_RATE.remove(uuid);
            MODE_RATE.remove(uuid);
        });
        net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> {
            UUID uuid = player.getUUID();
            PlayerKeyState1201.clear(uuid);
            ElectricArmorItem1201.clearPlayerState(uuid);
            ACTION_RATE.remove(uuid);
            MODE_RATE.remove(uuid);
        });

        ServerPlayNetworking.registerGlobalReceiver(MachineActionPayload.ID, (payload, context) -> {
            ServerPlayer player = context.player();
            context.server().execute(() -> {
                if (player.hasDisconnected()) return;
                if (payload.pos().equals(BlockPos.ZERO) && player.isAlive() && !player.isSpectator()
                        && allowMachineAction(player.getUUID(), context.server().getTickCount(), payload.actionId())
                        && player.containerMenu instanceof ScreenActionTarget target) {
                    target.handleScreenAction(player, payload.actionId(), payload.arg());
                }
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(KeyStatePayload.ID, (payload, context) -> {
            ServerPlayer player = context.player();
            int mask = payload.mask() & (PlayerKeyState1201.MODE | PlayerKeyState1201.BOOST
                    | PlayerKeyState1201.ALT | PlayerKeyState1201.JUMP);
            context.server().execute(() -> {
                if (player.hasDisconnected()) return;
                PlayerKeyState1201.set(player.getUUID(), mask);
            });
        });

        ServerPlayNetworking.registerGlobalReceiver(ItemModePayload.ID, (payload, context) -> {
            ServerPlayer player = context.player();
            boolean offhand = payload.offhand();
            context.server().execute(() -> {
                if (player.hasDisconnected() || !player.isAlive() || player.isSpectator()) return; /* LOW-ALIVE */
                if (!allowItemMode(player.getUUID(), context.server().getTickCount())) return;
                boolean altDown = PlayerKeyState1201.isAltDown(player);
                boolean boostDown = PlayerKeyState1201.isBoostDown(player);
                boolean sneaking = player.isShiftKeyDown();
                EquipmentSlot[] order = (boostDown && sneaking)
                        ? new EquipmentSlot[]{EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.HEAD, EquipmentSlot.CHEST}
                        : boostDown
                        ? new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.HEAD, EquipmentSlot.CHEST}
                        : sneaking
                        ? new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.CHEST}
                        : new EquipmentSlot[]{EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.HEAD, EquipmentSlot.FEET};
                if (altDown) {
                    for (var slot : order) {
                        ItemStack armorStack = player.getItemBySlot(slot);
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
                InteractionHand primary = offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
                InteractionHand secondary = offhand ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
                ItemStack stack = player.getItemInHand(primary);
                if (stack.getItem() instanceof ModeSwitchableItem switchable
                        && (!(stack.getItem() instanceof ElectricArmorItem1201 ea) || ea.hasToggleableMode(stack))
                        && (!(stack.getItem() instanceof ElectricToolItem1201 et) || et.hasToggleableMode())) {
                    switchable.toggleItemMode(player, stack);
                    return;
                }
                ItemStack other = player.getItemInHand(secondary);
                if (other.getItem() instanceof ModeSwitchableItem switchable
                        && (!(other.getItem() instanceof ElectricArmorItem1201 ea) || ea.hasToggleableMode(other))
                        && (!(other.getItem() instanceof ElectricToolItem1201 et) || et.hasToggleableMode())) {
                    switchable.toggleItemMode(player, other);
                    return;
                }
                for (var slot : order) {
                    ItemStack armorStack = player.getItemBySlot(slot);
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

    public static void sendLaserBeam(ServerLevel world, Vec3 start, Vec3 end, int color) {
        LaserBeamPayload payload = new LaserBeamPayload(start.x, start.y, start.z, end.x, end.y, end.z, color);
        for (ServerPlayer player : world.players()) {
            if (player.distanceToSqr(start) > 128.0 * 128.0) continue;
            ServerPlayNetworking.send(player, payload);
        }
    }
}
