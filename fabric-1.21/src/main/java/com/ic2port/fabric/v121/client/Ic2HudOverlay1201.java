package com.ic2port.fabric.v121.client;

import com.ic2port.fabric.v121.item.ChargeableItem1201;
import com.ic2port.fabric.v121.item.ElectricArmorItem1201;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

/** Built-in IC2 armor & jetpack charge HUD overlay (top-left). */
public final class Ic2HudOverlay1201 {
    private Ic2HudOverlay1201() { }

    public static void register() {
        //? if <1.21.5 {
        HudRenderCallback.EVENT.register((context, tickCounter) -> render(context, tickCounter.getTickDelta(false)));
        //? } else {
        /*HudRenderCallback.EVENT.register((context, tickCounter) -> render(context, tickCounter.getDynamicDeltaTicks()));*/
        //? }
    }

    private static void render(DrawContext context, float tickDelta) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden || client.player.isSpectator() || client.getDebugHud().shouldShowDebugHud()) return;
        EquipmentSlot[] armorSlots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
        int y = 6;
        for (EquipmentSlot slot : armorSlots) {
            ItemStack stack = client.player.getEquippedStack(slot);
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
                context.drawTextWithShadow(client.textRenderer,
                        stack.getName().copy().append(": " + pct + "%"), 6, y, color);
                y += 10;
                if (slot == EquipmentSlot.CHEST
                        && ElectricArmorItem1201.isJetpackAttached(stack)
                        && !ElectricArmorItem1201.isAttachedElectricJetpack(stack)) {
                    int fuelPct = Math.max(0, Math.min(100, ElectricArmorItem1201.getFuel(stack) * 100 / 30_000));
                    int fuelColor = fuelPct > 25 ? 0xFF55FF55 : fuelPct > 10 ? 0xFFFFFF55 : 0xFFFF5555;
                    context.drawTextWithShadow(client.textRenderer,
                            Text.translatable("item.ic2port.jetpack").append(": " + fuelPct + "%"), 6, y, fuelColor);
                    y += 10;
                }
                continue;
            } else {
                String path = Registries.ITEM.getId(stack.getItem()).getPath();
                if ("jetpack".equals(path) || ElectricArmorItem1201.isJetpackAttached(stack)) {
                    pct = Math.max(0, Math.min(100, ElectricArmorItem1201.getFuel(stack) * 100 / 30_000));
                } else if ("cf_pack".equals(path)) {
                    pct = Math.max(0, Math.min(100, ElectricArmorItem1201.getCfFoam(stack) * 100 / 2560));
                } else {
                    continue;
                }
            }
            String path = Registries.ITEM.getId(stack.getItem()).getPath();
            boolean useJetpackLabel = !"jetpack".equals(path) && ElectricArmorItem1201.isJetpackAttached(stack);
            int color = pct > 25 ? 0xFF55FF55 : pct > 10 ? 0xFFFFFF55 : 0xFFFF5555;
            context.drawTextWithShadow(client.textRenderer,
                    (useJetpackLabel ? Text.translatable("item.ic2port.jetpack") : stack.getName().copy()).append(": " + pct + "%"), 6, y, color);
            y += 10;
        }
        ItemStack chest = client.player.getEquippedStack(EquipmentSlot.CHEST);
        String chestPath = chest.isEmpty() ? "" : Registries.ITEM.getId(chest.getItem()).getPath();
        if (ElectricArmorItem1201.canUseJetpack(chest)
                && (chestPath.contains("jetpack") || "quantum_chestplate".equals(chestPath) || ElectricArmorItem1201.isJetpackAttached(chest))) {
            boolean hover = ElectricArmorItem1201.isHoverMode(chest);
            context.drawTextWithShadow(client.textRenderer,
                    Text.translatable("hud.ic2port.hover",
                            Text.translatable(hover ? "message.ic2port.on" : "message.ic2port.off")),
                    6, y, hover ? 0xFF55FFFF : 0xFFAAAAAA);
            y += 10;
        }
        ItemStack head = client.player.getEquippedStack(EquipmentSlot.HEAD);
        String headPath = head.isEmpty() ? "" : Registries.ITEM.getId(head.getItem()).getPath();
        if ("nightvision_goggles".equals(headPath) || "nano_helmet".equals(headPath) || "quantum_helmet".equals(headPath)) {
            boolean nvActive = ElectricArmorItem1201.isModeActive(head) && ChargeableItem1201.charge(head) > 0;
            boolean blinded = nvActive && !"quantum_helmet".equals(headPath) && client.world != null
                    && ElectricArmorItem1201.shouldBlindNightVision(client.world, client.player.getBlockPos().up());
            int nvColor = blinded ? 0xFFFFAA00 : (nvActive ? 0xFF55FF55 : 0xFFAAAAAA);
            Text nvText = blinded
                    ? Text.translatable("hud.ic2port.nv_blind")
                    : Text.translatable("hud.ic2port.nv", Text.translatable(nvActive ? "message.ic2port.on" : "message.ic2port.off"));
            context.drawTextWithShadow(client.textRenderer, nvText, 6, y, nvColor);
        }
    }
}
