package com.ic2port.fabric.v116.client;

import com.ic2port.fabric.v116.item.ChargeableItem1201;
import com.ic2port.fabric.v116.item.ElectricArmorItem1201;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import com.ic2port.fabric.v116.util.Draw119;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import com.ic2port.fabric.v116.util.Reg119;
import net.minecraft.text.Text;

/** Built-in IC2 armor & jetpack charge HUD overlay (top-left). */
public final class Ic2HudOverlay1201 {
    private Ic2HudOverlay1201() { }

    public static void register() {
        HudRenderCallback.EVENT.register(Ic2HudOverlay1201::render);
    }

    private static void render(MatrixStack matrices, float tickDelta) {
        Draw119 context = Draw119.of(matrices);
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.options.hudHidden || client.options.debugEnabled || client.player.isSpectator()) return;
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
                        stack.getName().shallowCopy().append(": " + pct + "%"), 6, y, color);
                y += 10;
                if (slot == EquipmentSlot.CHEST
                        && ElectricArmorItem1201.isJetpackAttached(stack)
                        && !ElectricArmorItem1201.isAttachedElectricJetpack(stack)) {
                    int fuelPct = Math.max(0, Math.min(100, ElectricArmorItem1201.getFuel(stack) * 100 / 30_000));
                    int fuelColor = fuelPct > 25 ? 0xFF55FF55 : fuelPct > 10 ? 0xFFFFFF55 : 0xFFFF5555;
                    context.drawTextWithShadow(client.textRenderer,
                            com.ic2port.fabric.v116.util.Text119.translatable("item.ic2port.jetpack").append(": " + fuelPct + "%"), 6, y, fuelColor);
                    y += 10;
                }
                continue;
            } else {
                String path = Reg119.ITEM.getId(stack.getItem()).getPath();
                if ("jetpack".equals(path) || ElectricArmorItem1201.isJetpackAttached(stack)) {
                    pct = Math.max(0, Math.min(100, ElectricArmorItem1201.getFuel(stack) * 100 / 30_000));
                } else if ("cf_pack".equals(path)) {
                    pct = Math.max(0, Math.min(100, ElectricArmorItem1201.getCfFoam(stack) * 100 / 2560));
                } else {
                    continue;
                }
            }
            String path = Reg119.ITEM.getId(stack.getItem()).getPath();
            boolean useJetpackLabel = !"jetpack".equals(path) && ElectricArmorItem1201.isJetpackAttached(stack);
            int color = pct > 25 ? 0xFF55FF55 : pct > 10 ? 0xFFFFFF55 : 0xFFFF5555;
            context.drawTextWithShadow(client.textRenderer,
                    (useJetpackLabel ? com.ic2port.fabric.v116.util.Text119.translatable("item.ic2port.jetpack") : stack.getName().shallowCopy()).append(": " + pct + "%"), 6, y, color);
            y += 10;
        }
        ItemStack chest = client.player.getEquippedStack(EquipmentSlot.CHEST);
        String chestPath = chest.isEmpty() ? "" : Reg119.ITEM.getId(chest.getItem()).getPath();
        if (ElectricArmorItem1201.canUseJetpack(chest)
                && (chestPath.contains("jetpack") || "quantum_chestplate".equals(chestPath) || ElectricArmorItem1201.isJetpackAttached(chest))) {
            boolean hover = ElectricArmorItem1201.isHoverMode(chest);
            context.drawTextWithShadow(client.textRenderer,
                    com.ic2port.fabric.v116.util.Text119.translatable("hud.ic2port.hover",
                            com.ic2port.fabric.v116.util.Text119.translatable(hover ? "message.ic2port.on" : "message.ic2port.off")),
                    6, y, hover ? 0xFF55FFFF : 0xFFAAAAAA);
            y += 10;
        }
        ItemStack head = client.player.getEquippedStack(EquipmentSlot.HEAD);
        String headPath = head.isEmpty() ? "" : Reg119.ITEM.getId(head.getItem()).getPath();
        if ("nightvision_goggles".equals(headPath) || "nano_helmet".equals(headPath) || "quantum_helmet".equals(headPath)) {
            boolean nvActive = ElectricArmorItem1201.isModeActive(head) && ChargeableItem1201.charge(head) > 0;
            boolean blinded = nvActive && !"quantum_helmet".equals(headPath) && client.world != null
                    && ElectricArmorItem1201.shouldBlindNightVision(client.world, client.player.getBlockPos().up());
            int nvColor = blinded ? 0xFFFFAA00 : (nvActive ? 0xFF55FF55 : 0xFFAAAAAA);
            Text nvText = blinded
                    ? com.ic2port.fabric.v116.util.Text119.translatable("hud.ic2port.nv_blind")
                    : com.ic2port.fabric.v116.util.Text119.translatable("hud.ic2port.nv", com.ic2port.fabric.v116.util.Text119.translatable(nvActive ? "message.ic2port.on" : "message.ic2port.off"));
            context.drawTextWithShadow(client.textRenderer, nvText, 6, y, nvColor);
        }
    }
}
