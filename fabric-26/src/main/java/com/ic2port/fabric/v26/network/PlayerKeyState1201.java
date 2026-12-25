package com.ic2port.fabric.v26.network;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;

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

    public static int mask(ServerPlayer player) {
        return player == null ? 0 : KEY_MASKS.getOrDefault(player.getUUID(), 0);
    }

    public static boolean isModeDown(ServerPlayer player) { return (mask(player) & MODE) != 0; }
    public static boolean isBoostDown(ServerPlayer player) { return (mask(player) & BOOST) != 0; }
    public static boolean isAltDown(ServerPlayer player) { return (mask(player) & ALT) != 0; }
    public static boolean isJumpDown(ServerPlayer player) { return (mask(player) & JUMP) != 0; }
}
