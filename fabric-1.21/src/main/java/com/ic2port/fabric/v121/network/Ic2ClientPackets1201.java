package com.ic2port.fabric.v121.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Client-side networking helpers and laser beam storage (1.20.5+ CustomPayload). */
public final class Ic2ClientPackets1201 {
    public static final class LaserBeam {
        public final Vec3d start;
        public final Vec3d end;
        public final int color;
        public long expiresAtMs;

        public LaserBeam(Vec3d start, Vec3d end, int color, long expiresAtMs) {
            this.start = start;
            this.end = end;
            this.color = color;
            this.expiresAtMs = expiresAtMs;
        }
    }

    private static final int MAX_ACTIVE_BEAMS = 128;
    private static final List<LaserBeam> ACTIVE_BEAMS = new ArrayList<>();

    private Ic2ClientPackets1201() { }

    public static void registerClientReceivers() {
        Ic2Packets1201.registerPayloadTypes();
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> clearBeams());
        ClientPlayNetworking.registerGlobalReceiver(Ic2Packets1201.LaserBeamPayload.ID, (payload, context) -> {
            double sx = payload.sx(), sy = payload.sy(), sz = payload.sz();
            double ex = payload.ex(), ey = payload.ey(), ez = payload.ez();
            if (!Double.isFinite(sx) || !Double.isFinite(sy) || !Double.isFinite(sz)
                    || !Double.isFinite(ex) || !Double.isFinite(ey) || !Double.isFinite(ez)) {
                return;
            }
            Vec3d start = new Vec3d(sx, sy, sz);
            Vec3d end = new Vec3d(ex, ey, ez);
            int color = payload.color();
            context.client().execute(() -> {
                if (context.client().world == null) return;
                long now = System.currentTimeMillis();
                synchronized (ACTIVE_BEAMS) {
                    ACTIVE_BEAMS.removeIf(b -> now >= b.expiresAtMs);
                    if (ACTIVE_BEAMS.size() >= MAX_ACTIVE_BEAMS) {
                        ACTIVE_BEAMS.remove(0);
                    }
                    ACTIVE_BEAMS.add(new LaserBeam(start, end, color, now + 250L));
                }
            });
        });
    }

    public static void addTestBeam(Vec3d start, Vec3d end, int color, long durationMs) {
        long now = System.currentTimeMillis();
        synchronized (ACTIVE_BEAMS) {
            ACTIVE_BEAMS.removeIf(b -> now >= b.expiresAtMs);
            if (ACTIVE_BEAMS.size() >= MAX_ACTIVE_BEAMS) {
                ACTIVE_BEAMS.remove(0);
            }
            ACTIVE_BEAMS.add(new LaserBeam(start, end, color, now + durationMs));
        }
    }

    public static void clearBeams() {
        synchronized (ACTIVE_BEAMS) {
            ACTIVE_BEAMS.clear();
        }
    }

    public static List<LaserBeam> activeBeams() {
        long now = System.currentTimeMillis();
        synchronized (ACTIVE_BEAMS) {
            Iterator<LaserBeam> it = ACTIVE_BEAMS.iterator();
            while (it.hasNext()) {
                if (it.next().expiresAtMs <= now) it.remove();
            }
            return new ArrayList<>(ACTIVE_BEAMS);
        }
    }

    public static void sendMachineAction(BlockPos pos, int actionId, int arg) {
        ClientPlayNetworking.send(new Ic2Packets1201.MachineActionPayload(pos, actionId, arg));
    }

    public static void sendKeyState(int mask) {
        ClientPlayNetworking.send(new Ic2Packets1201.KeyStatePayload(mask));
    }

    public static void sendItemMode(boolean offhand) {
        ClientPlayNetworking.send(new Ic2Packets1201.ItemModePayload(offhand));
    }
}
