package com.ic2port.fabric.v116.client;

import com.ic2port.fabric.v116.item.ElectricArmorItem1201;
import com.ic2port.fabric.v116.network.Ic2Packets1201;
import com.ic2port.fabric.v116.network.PlayerKeyState1201;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;
import com.ic2port.core.armor.ArmorCatalog;
import com.ic2port.fabric.v116.util.Reg119;

/** Client keybinds for IC2 Mode Switch (M), Boost (B), and Alt/Hover (Alt). */
public final class Ic2Keybinds1201 {
    private static KeyBinding modeKey;
    private static KeyBinding boostKey;
    private static KeyBinding altKey;
    private static int lastMask = -1;

    private Ic2Keybinds1201() { }

    public static void register() {
        modeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.ic2port.mode", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_M, "category.ic2port"));
        boostKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.ic2port.boost", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "category.ic2port"));
        altKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.ic2port.alt", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_ALT, "category.ic2port"));

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> lastMask = -1);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.getNetworkHandler() == null) {
                lastMask = -1;
                return;
            }
            if (client.isPaused()) {
                while (modeKey.wasPressed()) { }
                if (lastMask != 0) {
                    lastMask = 0;
                    PacketByteBuf buf = PacketByteBufs.create();
                    buf.writeInt(0);
                    ClientPlayNetworking.send(Ic2Packets1201.C2S_KEY_STATE, buf);
                }
                return;
            }
            if (client.currentScreen != null || !client.isWindowFocused()) {
                while (modeKey.wasPressed()) { }
                if (lastMask != 0) {
                    lastMask = 0;
                    PacketByteBuf buf = PacketByteBufs.create();
                    buf.writeInt(0);
                    ClientPlayNetworking.send(Ic2Packets1201.C2S_KEY_STATE, buf);
                }
                net.minecraft.client.network.ClientPlayerEntity player = client.player;
                if (player.isAlive() && !player.isCreative() && !player.isSpectator()
                        && !player.hasVehicle() && !player.isFallFlying()) {
                    ItemStack chest = player.getEquippedStack(EquipmentSlot.CHEST);
                    if (ElectricArmorItem1201.canUseJetpack(chest)
                            && ElectricArmorItem1201.isHoverMode(chest)
                            && !player.isOnGround() && !player.isTouchingWater()
                            && !player.isInLava() && !player.isClimbing()) {
                        Vec3d vel = player.getVelocity();
                        if (vel.y < -0.05) {
                            player.setVelocity(vel.x, -0.05, vel.z);
                        }
                        player.fallDistance = 0;
                    }
                }
                return;
            }
            // Send key mask FIRST so same-tick C2S_ITEM_MODE reads updated ALT/BOOST state on server
            int mask = 0;
            if (modeKey.isPressed()) mask |= PlayerKeyState1201.MODE;
            if (boostKey.isPressed()) mask |= PlayerKeyState1201.BOOST;
            if (altKey.isPressed()) mask |= PlayerKeyState1201.ALT;
            if (client.options.keyJump.isPressed()) mask |= PlayerKeyState1201.JUMP;
            if (mask != lastMask) {
                lastMask = mask;
                PacketByteBuf buf = PacketByteBufs.create();
                buf.writeInt(mask);
                ClientPlayNetworking.send(Ic2Packets1201.C2S_KEY_STATE, buf);
            }
            while (modeKey.wasPressed()) {
                PacketByteBuf buf = PacketByteBufs.create();
                buf.writeBoolean(false);
                ClientPlayNetworking.send(Ic2Packets1201.C2S_ITEM_MODE, buf);
            }

            // Client-side jetpack flight & Quantum Leggings swim prediction mirroring server
            net.minecraft.client.network.ClientPlayerEntity player = client.player;
            if (!client.isPaused() && player.isAlive() && !player.isCreative() && !player.isSpectator()
                    && !player.hasVehicle() && !player.isFallFlying()) {
                ItemStack chest = player.getEquippedStack(EquipmentSlot.CHEST);
                if (ElectricArmorItem1201.canUseJetpack(chest)) {
                    String chestId = ElectricArmorItem1201.effectiveJetpackId(chest);
                    boolean hover = ElectricArmorItem1201.isHoverMode(chest);
                    double ceiling = ElectricArmorItem1201.jetpackCeiling(client.world, chestId);
                    if (client.options.keyJump.isPressed() && player.getY() < ceiling) {
                        Vec3d vel = player.getVelocity();
                        boolean boosting = boostKey.isPressed();
                        boolean isAdv = chestId.contains("quantum") || chestId.contains("advanced");
                        double thrustScale = isAdv ? 1.0 : 0.78;
                        double maxYVel = hover ? 0.22 : ((boosting ? 0.65 : 0.45) * thrustScale);
                        double accel = hover ? 0.08 : ((boosting ? 0.19 : 0.14) * thrustScale);
                        Vec3d nextVel = new Vec3d(vel.x, Math.min(maxYVel, vel.y + accel), vel.z);
                        if (player.input != null && player.input.movementForward > 0.0f) {
                            Vec3d look = player.getRotationVec(1.0f);
                            double fwdPush = (boosting && !hover) ? 0.06 : 0.025;
                            nextVel = nextVel.add(look.x * fwdPush, 0.0, look.z * fwdPush);
                            double hSpeed = Math.hypot(nextVel.x, nextVel.z);
                            double maxH = boosting && !hover ? 1.15 : 0.75;
                            if (hSpeed > maxH) {
                                double scale = maxH / hSpeed;
                                nextVel = new Vec3d(nextVel.x * scale, nextVel.y, nextVel.z * scale);
                            }
                        }
                        player.setVelocity(nextVel);
                        player.fallDistance = 0;
                    } else if (hover && !player.isOnGround() && !player.isTouchingWater()
                            && !player.isInLava() && !player.isClimbing()) {
                        Vec3d vel = player.getVelocity();
                        if (player.isSneaking()) {
                            double descY = Math.max(-0.20, Math.min(-0.10, vel.y));
                            player.setVelocity(vel.x, descY, vel.z);
                        } else if (vel.y < -0.05) {
                            player.setVelocity(vel.x, -0.05, vel.z);
                        }
                        if (player.input != null && player.input.movementForward > 0.0f) {
                            Vec3d look = player.getRotationVec(1.0f);
                            player.addVelocity(look.x * 0.02, 0.0, look.z * 0.02);
                        }
                        player.fallDistance = 0;
                    }
                }
                ItemStack legs = player.getEquippedStack(EquipmentSlot.LEGS);
                if (legs.getItem() instanceof ElectricArmorItem1201
                        && ((ElectricArmorItem1201) (legs.getItem())).spec().hasEffect(ArmorCatalog.Effect.SPEED)
                        && ElectricArmorItem1201.isModeActive(legs)
                        && ElectricArmorItem1201.charge(legs) >= 50L
                        && player.isTouchingWater()) { ElectricArmorItem1201 lArmor = (ElectricArmorItem1201) (legs.getItem()); 
                    Vec3d look = player.getRotationVec(1.0f);
                    double vx = player.getVelocity().x;
                    double vy = player.getVelocity().y;
                    double vz = player.getVelocity().z;
                    if (player.input != null && player.input.movementForward > 0.0f) {
                        vx += look.x * 0.1f;
                        vz += look.z * 0.1f;
                        double hSq = vx * vx + vz * vz;
                        if (hSq > 0.65 * 0.65) {
                            double scale = 0.65 / Math.sqrt(hSq);
                            vx *= scale;
                            vz *= scale;
                        }
                    }
                    if (client.options.keyJump.isPressed()) {
                        vy = Math.max(vy, Math.min(0.4, vy + 0.1));
                    }
                    player.setVelocity(vx, vy, vz);
                }
            }
        });
    }
}
