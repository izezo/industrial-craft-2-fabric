package com.ic2port.fabric.v1201.network;

import net.minecraft.server.network.ServerPlayerEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Server-authoritative tracking of per-player IC2 keybinds (Mode, Boost, Alt, Jump). */
public final class PlayerKeyState1201 {
    public static final int MODE = 1;
    public static final int BOOST = 2;
    public static final int ALT = 4;
    public static final int JUMP = 8;

    private static final Map<UUID, Integer> KEY_MASKS = new ConcurrentHashMap<>();

    private PlayerKeyState1201() { }

    public static void set(UUID playerId, int mask) {
        if (playerId == null) return;
        if (mask == 0) KEY_MASKS.remove(playerId);
        else KEY_MASKS.put(playerId, mask);
    }

    public static void clear(UUID playerId) {
        if (playerId != null) KEY_MASKS.remove(playerId);
    }

    public static void clearAll() {
        KEY_MASKS.clear();
    }

    public static int mask(ServerPlayerEntity player) {
        return player == null ? 0 : KEY_MASKS.getOrDefault(player.getUuid(), 0);
    }

    public static boolean isModeDown(ServerPlayerEntity player) { return (mask(player) & MODE) != 0; }
    public static boolean isBoostDown(ServerPlayerEntity player) { return (mask(player) & BOOST) != 0; }
    public static boolean isAltDown(ServerPlayerEntity player) { return (mask(player) & ALT) != 0; }
    public static boolean isJumpDown(ServerPlayerEntity player) { return (mask(player) & JUMP) != 0; }
}
