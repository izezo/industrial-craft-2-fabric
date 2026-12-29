package com.ic2port.fabric.v26.client;

import com.ic2port.fabric.v26.item.ChargeableItem1201;
import com.ic2port.fabric.v26.item.ElectricArmorItem1201;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Built-in IC2 armor & jetpack charge HUD overlay (top-left). */
public final class Ic2HudOverlay1201 {
    private Ic2HudOverlay1201() { }

    public static void register() {
        //? if <26.4 {
        HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("ic2port", "armor_hud"),
                (context, tickCounter) -> render(context, tickCounter.getGameTimeDeltaTicks()));
        //? } else {
        /*HudElementRegistry.addLast(
                Identifier.fromNamespaceAndPath("ic2port", "armor_hud"),
                context -> render(context, 0.0f));*///? }
    }

    private static void render(GuiGraphicsExtractor context, float tickDelta) {
        Minecraft client = Minecraft.getInstance();
        //? if <26.2 {
        if (client.player == null || client.options.hideGui || client.player.isSpectator() || client.getDebugOverlay().showDebugScreen()) return;
        //? } else {
        /*if (client.player == null || client.gui.hud.isHidden() || client.getDebugOverlay().showDebugScreen()) return;*///? }
        EquipmentSlot[] armorSlots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int y = 6;
        for (EquipmentSlot slot : armorSlots) {
            ItemStack stack = client.player.getItemBySlot(slot);
            if (!(stack.getItem() instanceof ElectricArmorItem1201)
                    && !(slot == EquipmentSlot.CHEST && ElectricArmorItem1201.isJetpackAttached(stack))) {
                continue;
            }
            long cap = ChargeableItem1201.capacityOf(stack);
            int pct;
            if (cap > 0) {
                long stored = ChargeableItem1201.charge(stack);
                pct = (int) Math.max(0L, Math.min(100L, stored * 100L / cap));
                int color = pct > 25 ? 0xFF55FF55 : pct > 10 ? 0xFFFFFF55 : 0xFFFF5555;
                context.text(client.font,
                        stack.getHoverName().copy().append(": " + pct + "%"), 6, y, color);
                y += 10;
                if (slot == EquipmentSlot.CHEST
                        && ElectricArmorItem1201.isJetpackAttached(stack)
                        && !ElectricArmorItem1201.isAttachedElectricJetpack(stack)) {
                    int fuelPct = Math.max(0, Math.min(100, ElectricArmorItem1201.getFuel(stack) * 100 / 30_000));
                    int fuelColor = fuelPct > 25 ? 0xFF55FF55 : fuelPct > 10 ? 0xFFFFFF55 : 0xFFFF5555;
                    context.text(client.font,
                            Component.translatable("item.ic2port.jetpack").append(": " + fuelPct + "%"), 6, y, fuelColor);
                    y += 10;
                }
                continue;
            } else {
                String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                if ("jetpack".equals(path) || ElectricArmorItem1201.isJetpackAttached(stack)) {
                    pct = Math.max(0, Math.min(100, ElectricArmorItem1201.getFuel(stack) * 100 / 30_000));
                } else if ("cf_pack".equals(path)) {
                    pct = Math.max(0, Math.min(100, ElectricArmorItem1201.getCfFoam(stack) * 100 / 2560));
                } else {
                    continue;
                }
            }
            String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            boolean useJetpackLabel = !"jetpack".equals(path) && ElectricArmorItem1201.isJetpackAttached(stack);
            int color = pct > 25 ? 0xFF55FF55 : pct > 10 ? 0xFFFFFF55 : 0xFFFF5555;
            context.text(client.font,
                    (useJetpackLabel ? Component.translatable("item.ic2port.jetpack") : stack.getHoverName().copy()).append(": " + pct + "%"), 6, y, color);
            y += 10;
        }
        ItemStack chest = client.player.getItemBySlot(EquipmentSlot.CHEST);
        String chestPath = chest.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(chest.getItem()).getPath();
        if (ElectricArmorItem1201.canUseJetpack(chest)
                && (chestPath.contains("jetpack") || "quantum_chestplate".equals(chestPath) || ElectricArmorItem1201.isJetpackAttached(chest))) {
            boolean hover = ElectricArmorItem1201.isHoverMode(chest);
            context.text(client.font,
                    Component.translatable("hud.ic2port.hover",
                            Component.translatable(hover ? "message.ic2port.on" : "message.ic2port.off")),
                    6, y, hover ? 0xFF55FFFF : 0xFFAAAAAA);
            y += 10;
        }
        ItemStack head = client.player.getItemBySlot(EquipmentSlot.HEAD);
        String headPath = head.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(head.getItem()).getPath();
        if ("nightvision_goggles".equals(headPath) || "nano_helmet".equals(headPath) || "quantum_helmet".equals(headPath)) {
            boolean nvActive = ElectricArmorItem1201.isModeActive(head) && ChargeableItem1201.charge(head) > 0;
            boolean blinded = nvActive && !"quantum_helmet".equals(headPath) && client.level != null
                    && ElectricArmorItem1201.shouldBlindNightVision(client.level, client.player.blockPosition().above());
            int nvColor = blinded ? 0xFFFFAA00 : (nvActive ? 0xFF55FF55 : 0xFFAAAAAA);
            Component nvText = blinded
                    ? Component.translatable("hud.ic2port.nv_blind")
                    : Component.translatable("hud.ic2port.nv", Component.translatable(nvActive ? "message.ic2port.on" : "message.ic2port.off"));
            context.text(client.font, nvText, 6, y, nvColor);
        }
    }
}
