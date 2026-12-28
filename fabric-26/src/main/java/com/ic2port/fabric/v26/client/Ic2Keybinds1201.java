package com.ic2port.fabric.v26.client;

import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import com.ic2port.fabric.v26.network.Ic2Packets1201;
import com.ic2port.fabric.v26.network.PlayerKeyState1201;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.FriendlyByteBufs;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import com.ic2port.core.armor.ArmorCatalog;

/** Client keybinds for IC2 Mode Switch (M), Boost (B), and Alt/Hover (Alt). */
public final class Ic2Keybinds1201 {
    private static KeyMapping modeKey;
    private static KeyMapping boostKey;
    private static KeyMapping altKey;
    private static int lastMask = -1;

    private Ic2Keybinds1201() { }

    public static void register() {
        KeyMapping.Category ic2Cat = KeyMapping.Category.register(net.minecraft.resources.Identifier.fromNamespaceAndPath("ic2port", "keys"));
        //? if <26.3 {
        modeKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.ic2port.mode", InputConstants.Type.KEYSYM, InputConstants.KEY_M, ic2Cat));
        boostKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.ic2port.boost", InputConstants.Type.KEYSYM, InputConstants.KEY_B, ic2Cat));
        altKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.ic2port.alt", InputConstants.Type.KEYSYM, InputConstants.KEY_LALT, ic2Cat));
        //? } else {
        /*modeKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.ic2port.mode", InputConstants.Type.KEYBOARD, InputConstants.KEY_M, ic2Cat));
        boostKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.ic2port.boost", InputConstants.Type.KEYBOARD, InputConstants.KEY_B, ic2Cat));
        altKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.ic2port.alt", InputConstants.Type.KEYBOARD, InputConstants.KEY_LALT, ic2Cat));*///? }

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> lastMask = -1);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.getConnection() == null) {
                lastMask = -1;
                return;
            }
            if (client.isPaused()) {
                while (modeKey.consumeClick()) { }
                if (lastMask != 0) {
                    lastMask = 0;
                    com.ic2port.fabric.v26.network.Ic2ClientPackets1201.sendKeyState(0);
                }
                return;
            }
            //? if <26.2 {
            if (client.screen != null || !client.isWindowActive()) {
            //? } else {
            /*if (client.gui.screen() != null || !client.isWindowActive()) {*///? }
                while (modeKey.consumeClick()) { }
                if (lastMask != 0) {
                    lastMask = 0;
                    com.ic2port.fabric.v26.network.Ic2ClientPackets1201.sendKeyState(0);
                }
                var player = client.player;
                if (player.isAlive() && !player.isCreative() && !player.isSpectator()
                        && !player.isPassenger() && !player.isFallFlying()) {
                    ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
                    if (ElectricArmorItem1201.canUseJetpack(chest)
                            && ElectricArmorItem1201.isHoverMode(chest)
                            && !player.onGround() && !player.isInWater()
                            && !player.isInLava() && !player.onClimbable()) {
                        Vec3 vel = player.getDeltaMovement();
                        if (vel.y < -0.05) {
                            player.setDeltaMovement(vel.x, -0.05, vel.z);
                        }
                        player.fallDistance = 0;
                    }
                }
                return;
            }
            // Send key mask FIRST so same-tick C2S_ITEM_MODE reads updated ALT/BOOST state on server
            int mask = 0;
            if (modeKey.isDown()) mask |= PlayerKeyState1201.MODE;
            if (boostKey.isDown()) mask |= PlayerKeyState1201.BOOST;
            if (altKey.isDown()) mask |= PlayerKeyState1201.ALT;
            if (client.options.keyJump.isDown()) mask |= PlayerKeyState1201.JUMP;
            if (mask != lastMask) {
                lastMask = mask;
                com.ic2port.fabric.v26.network.Ic2ClientPackets1201.sendKeyState(mask);
            }
            while (modeKey.consumeClick()) {
                com.ic2port.fabric.v26.network.Ic2ClientPackets1201.sendItemMode(false);
            }

            // Client-side jetpack flight & Quantum Leggings swim prediction mirroring server
            var player = client.player;
            if (!client.isPaused() && player.isAlive() && !player.isCreative() && !player.isSpectator()
                    && !player.isPassenger() && !player.isFallFlying()) {
                ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
                if (ElectricArmorItem1201.canUseJetpack(chest)) {
                    String chestId = ElectricArmorItem1201.effectiveJetpackId(chest);
                    boolean hover = ElectricArmorItem1201.isHoverMode(chest);
                    double ceiling = ElectricArmorItem1201.jetpackCeiling(client.level, chestId);
                    if (client.options.keyJump.isDown() && player.getY() < ceiling) {
                        Vec3 vel = player.getDeltaMovement();
                        boolean boosting = boostKey.isDown();
                        boolean isAdv = chestId.contains("quantum") || chestId.contains("advanced");
                        double thrustScale = isAdv ? 1.0 : 0.78;
                        double maxYVel = hover ? 0.22 : ((boosting ? 0.65 : 0.45) * thrustScale);
                        double accel = hover ? 0.08 : ((boosting ? 0.19 : 0.14) * thrustScale);
                        Vec3 nextVel = new Vec3(vel.x, Math.min(maxYVel, vel.y + accel), vel.z);
                    if (player.input != null && player.input.keyPresses.forward()) {
                            Vec3 look = player.getViewVector(1.0f);
                            double fwdPush = (boosting && !hover) ? 0.06 : 0.025;
                            nextVel = nextVel.add(look.x * fwdPush, 0.0, look.z * fwdPush);
                            double hSpeed = Math.hypot(nextVel.x, nextVel.z);
                            double maxH = boosting && !hover ? 1.15 : 0.75;
                            if (hSpeed > maxH) {
                                double scale = maxH / hSpeed;
                                nextVel = new Vec3(nextVel.x * scale, nextVel.y, nextVel.z * scale);
                            }
                        }
                        player.setDeltaMovement(nextVel);
                        player.fallDistance = 0;
                    } else if (hover && !player.onGround() && !player.isInWater()
                            && !player.isInLava() && !player.onClimbable()) {
                        Vec3 vel = player.getDeltaMovement();
                        if (player.isShiftKeyDown()) {
                            double descY = Math.max(-0.20, Math.min(-0.10, vel.y));
                            player.setDeltaMovement(vel.x, descY, vel.z);
                        } else if (vel.y < -0.05) {
                            player.setDeltaMovement(vel.x, -0.05, vel.z);
                        }
                    if (player.input != null && player.input.keyPresses.forward()) {
                            Vec3 look = player.getViewVector(1.0f);
                            player.push(look.x * 0.02, 0.0, look.z * 0.02);
                        }
                        player.fallDistance = 0;
                    }
                }
                ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
                if (legs.getItem() instanceof ElectricArmorItem1201 lArmor
                        && lArmor.spec().hasEffect(ArmorCatalog.Effect.SPEED)
                        && ElectricArmorItem1201.isModeActive(legs)
                        && ElectricArmorItem1201.charge(legs) >= 50L
                        && player.isInWater()) {
                    Vec3 look = player.getViewVector(1.0f);
                    double vx = player.getDeltaMovement().x;
                    double vy = player.getDeltaMovement().y;
                    double vz = player.getDeltaMovement().z;
                    if (player.input != null && player.input.keyPresses.forward()) {
                        vx += look.x * 0.1f;
                        vz += look.z * 0.1f;
                        double hSq = vx * vx + vz * vz;
                        if (hSq > 0.65 * 0.65) {
                            double scale = 0.65 / Math.sqrt(hSq);
                            vx *= scale;
                            vz *= scale;
                        }
                    }
                    if (client.options.keyJump.isDown()) {
                        vy = Math.max(vy, Math.min(0.4, vy + 0.1));
                    }
                    player.setDeltaMovement(vx, vy, vz);
                }
            }
        });
    }
}
