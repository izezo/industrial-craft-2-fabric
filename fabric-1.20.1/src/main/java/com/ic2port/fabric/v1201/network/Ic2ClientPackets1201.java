package com.ic2port.fabric.v1201.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

/** Client-side networking helpers and laser beam storage. */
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
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                clearBeams());
        ClientPlayNetworking.registerGlobalReceiver(Ic2Packets1201.S2C_LASER_BEAM, (client, handler, buf, responseSender) -> {
            if (buf.readableBytes() < 52) return;
            double sx = buf.readDouble(), sy = buf.readDouble(), sz = buf.readDouble();
            double ex = buf.readDouble(), ey = buf.readDouble(), ez = buf.readDouble();
            int color = buf.readInt();
            if (!Double.isFinite(sx) || !Double.isFinite(sy) || !Double.isFinite(sz)
                    || !Double.isFinite(ex) || !Double.isFinite(ey) || !Double.isFinite(ez)) {
                return;
            }
            Vec3d start = new Vec3d(sx, sy, sz);
            Vec3d end = new Vec3d(ex, ey, ez);
            client.execute(() -> {
                if (client.world == null) return;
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
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBlockPos(pos);
        buf.writeInt(actionId);
        buf.writeInt(arg);
        ClientPlayNetworking.send(Ic2Packets1201.C2S_MACHINE_ACTION, buf);
    }

    public static void sendKeyState(int mask) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeInt(mask);
        ClientPlayNetworking.send(Ic2Packets1201.C2S_KEY_STATE, buf);
    }

    public static void sendItemMode(boolean offhand) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(offhand);
        ClientPlayNetworking.send(Ic2Packets1201.C2S_ITEM_MODE, buf);
    }
}
