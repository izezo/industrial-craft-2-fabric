package com.ic2port.fabric.v121.screen;

import com.ic2port.fabric.v121.machine.ReplicatorBlockEntity1201;
import com.ic2port.fabric.v121.machine.ScannerBlockEntity1201;
import com.ic2port.fabric.v121.network.Ic2ClientPackets1201;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import com.ic2port.core.recipe.ReplicationRecipes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Client GUI for Mass Fabricator (guimatter.png), Scanner (guiscanner.png), and Replicator (guireplicator.png). */
public final class MatterScreen1201 extends HandledScreen<MatterScreenHandler1201> {
    private static final Identifier SCANNER_TEX = OriginalGui1201.texture("guiscanner.png");
    private static final Identifier REPLICATOR_TEX = OriginalGui1201.texture("guireplicator.png");

    public MatterScreen1201(MatterScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = isReplicator() ? 184 : 166;
    }

    public boolean isReplicator() {
        return handler.machineKind() == 2
                || (title.getContent() instanceof TranslatableTextContent tr && tr.getKey().endsWith(".replicator"));
    }

    public boolean isScanner() {
        return handler.machineKind() == 1
                || (title.getContent() instanceof TranslatableTextContent tr && tr.getKey().endsWith(".scanner"));
    }

    @Override protected void init() {
        super.init();
        if (isReplicator()) {
            int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
            // Note: button dimensions are 18x16 at y+81 so active borders stay inside y+81..y+97
            addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.pattern_prev"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_PREV_PATTERN, 0))
                    .dimensions(x + 73, y + 17, 14, 16).build());
            addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.pattern_next"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_NEXT_PATTERN, 0))
                    .dimensions(x + 111, y + 17, 14, 16).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("X"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_SET_MODE, ReplicatorBlockEntity1201.MODE_STOP))
                    .tooltip(net.minecraft.client.gui.tooltip.Tooltip.of(Text.translatable("screen.ic2port.stop")))
                    .dimensions(x + 72, y + 81, 18, 16).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("1x"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_SET_MODE, ReplicatorBlockEntity1201.MODE_SINGLE))
                    .dimensions(x + 90, y + 81, 18, 16).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("\u21BB"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_SET_MODE, ReplicatorBlockEntity1201.MODE_REPEAT))
                    .tooltip(net.minecraft.client.gui.tooltip.Tooltip.of(Text.translatable("screen.ic2port.repeat")))
                    .dimensions(x + 108, y + 81, 18, 16).build());
        } else if (isScanner()) {
            int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
            // Inside guiscanner.png bottom dark bar
            addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.scanner_save"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ScannerBlockEntity1201.ACTION_SCANNER_SAVE, 0))
                    .dimensions(x + 72, y + 66, 38, 14).build());
            addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.scanner_delete"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ScannerBlockEntity1201.ACTION_SCANNER_DELETE, 0))
                    .dimensions(x + 112, y + 66, 36, 14).build());
        }
    }

    @Override protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
        if (isScanner()) {
            OriginalGui1201.drawMachine(context, SCANNER_TEX, x, y, backgroundWidth, backgroundHeight);
            double progressRatio = (double) Math.max(0, handler.progress()) / (double) Math.max(1, handler.duration());
            if (progressRatio > 0.0) {
                com.ic2port.fabric.v121.util.Draw121.tex(context, SCANNER_TEX, x + 36, y + 20, 0, 190.0f, 16.0f, 54, 41, 256, 256);
            }
            double energyRatio = handler.energy() > 0L
                    ? Math.max(0.0, (double) handler.energy() / (double) Math.max(1L, handler.energyCapacity()))
                    : 0.0;
            GuiWidgets1201.drawEnergyBolt(context, x + 8, y + 25, energyRatio);
            return;
        }
        if (isReplicator()) {
            OriginalGui1201.drawMachine(context, REPLICATOR_TEX, x, y, backgroundWidth, backgroundHeight);
            // Mask the 2px green baked indicator strip under the mode buttons
            context.fill(x + 71, y + 95, x + 127, y + 100, 0xFFC6C6C6);
            Identifier uuId = Identifier.of("ic2port", "uu_matter");
            Fluid uuFluid = Registries.FLUID.containsId(uuId) ? Registries.FLUID.get(uuId) : Fluids.WATER;
            double uuRatio = (double) Math.max(0, handler.matter()) / 16000.0;
            GuiWidgets1201.drawFluidTank(context, x + 28, y + 26, uuFluid, uuRatio);
            double energyRatio = handler.energy() > 0L
                    ? Math.max(0.0, (double) handler.energy() / (double) Math.max(1L, handler.energyCapacity()))
                    : 0.0;
            GuiWidgets1201.drawEnergyBolt(context, x + 131, y + 81, energyRatio);
            return;
        }
        Identifier texture = OriginalGui1201.machineTexture(title);
        if (texture == null) {
            OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
            OriginalGui1201.drawSlotFrames(context, x, y, handler);
        } else {
            OriginalGui1201.drawMachine(context, texture, x, y, backgroundWidth, backgroundHeight);
        }
        Identifier uuId = Identifier.of("ic2port", "uu_matter");
        Fluid uuFluid = Registries.FLUID.containsId(uuId) ? Registries.FLUID.get(uuId) : Fluids.WATER;
        GuiWidgets1201.drawFluidBar(context, x + 100, y + 26, 12, 47, uuFluid,
                (double) Math.max(0, handler.matter()) / 8000.0);
        double energyRatio = handler.energy() > 0L
                ? Math.max(0.0, (double) handler.energy() / (double) Math.max(1L, handler.energyCapacity()))
                : 0.0;
        GuiWidgets1201.drawEnergyBolt(context, x + 48, y + 39, energyRatio);
    }

    @Override protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        if (isReplicator()) {
            OriginalGui1201.drawCenteredTitle(context, textRenderer, title, backgroundWidth, 6, 0xFF404040);
            int pct = Math.min(100, handler.progress() * 100 / Math.max(1, handler.duration()));
            String[] modeKeys = {"screen.ic2port.rep_mode_stop", "screen.ic2port.rep_mode_single", "screen.ic2port.rep_mode_repeat"};
            String key = modeKeys[Math.max(0, Math.min(2, handler.extraMetric()))];
            String scanned = "";
            var patStack = handler.slots.get(0).getStack();
            if (!patStack.isEmpty() && com.ic2port.fabric.v121.util.ItemNbt1206.get(patStack) != null && com.ic2port.fabric.v121.util.ItemNbt1206.get(patStack).contains("scanned")) {
                scanned = com.ic2port.fabric.v121.util.Nbt121.getString(com.ic2port.fabric.v121.util.ItemNbt1206.get(patStack), "scanned");
            } else if (handler.selectedItemRawId() > 0) {
                var rawItem = Registries.ITEM.get(handler.selectedItemRawId());
                if (rawItem != Items.AIR) scanned = Registries.ITEM.getId(rawItem).toString();
            }
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.literal(pct + "% | ").append(Text.translatable(key)), 52, 40, 52, 0xFF55FF88);
            if (!scanned.isEmpty()) {
                Identifier sid = Identifier.tryParse(scanned);
                var sItem = sid == null ? Items.AIR : Registries.ITEM.get(sid);
                if (sItem != Items.AIR && com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.canReplicate(scanned)) {
                    int uuCost = com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.getReplicationCost(scanned);
                    OriginalGui1201.drawFittedTitle(context, textRenderer,
                            Text.translatable("screen.ic2port.mb_value", uuCost),
                            108, 40, 36, 0xFF55DDFF);
                }
            }
            context.drawText(textRenderer, playerInventoryTitle, 8, 90, 0xFF404040, false);
        } else if (isScanner()) {
            OriginalGui1201.drawCenteredTitle(context, textRenderer, title, backgroundWidth, 6, 0xFF404040);
            int pct = Math.min(100, handler.progress() * 100 / Math.max(1, handler.duration()));
            String stateKey = handler.extraMetric() > 0 ? "screen.ic2port.scanner_stored" : "screen.ic2port.scanner_ready";
            OriginalGui1201.drawFittedTitle(context, textRenderer, Text.translatable(stateKey), 104, 27, 62, 0xFF55FF88);
            OriginalGui1201.drawFittedTitle(context, textRenderer, Text.literal(pct + "%"), 104, 38, 62, 0xFF55FF88);
            if (handler.selectedItemRawId() > 0) {
                var rawItem = Registries.ITEM.get(handler.selectedItemRawId());
                if (rawItem != Items.AIR) {
                    String sid = Registries.ITEM.getId(rawItem).toString();
                    if (com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.canReplicate(sid)) {
                        int uuCost = com.ic2port.fabric.v121.recipe.ModernVanillaCompat121.getReplicationCost(sid);
                        OriginalGui1201.drawFittedTitle(context, textRenderer,
                                Text.translatable("screen.ic2port.mb_value", uuCost), 104, 50, 62, 0xFF55DDFF);
                    }
                }
            }
            OriginalGui1201.drawFittedTitle(context, textRenderer,
                    Text.translatable("tooltip.ic2port.progress", pct), 12, 69, 58, 0xFF55FF88);
        } else {
            OriginalGui1201.drawFittedTitle(context, textRenderer, title, 8, 6, 160, 0xFF404040);
            int pct = Math.min(100, handler.progress() * 100 / Math.max(1, handler.duration()));
            context.drawText(textRenderer, Text.literal(pct + "%"), 8, 19, 0xFF404040, false);
            OriginalGui1201.drawFittedTitle(context, textRenderer, Text.translatable("screen.ic2port.amp", handler.extraMetric()), 8, 29, 86, 0xFF404040);
            context.drawText(textRenderer, playerInventoryTitle, 8, 72, 0xFF404040, false);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int maxMb = isReplicator() ? 16000 : 8000;
        int boltX = isReplicator() ? x + 131 : (isScanner() ? x + 8 : x + 48);
        int boltY = isReplicator() ? y + 81 : (isScanner() ? y + 25 : y + 39);
        int barX = isReplicator() ? x + 28 : x + 100;
        int barY = isReplicator() ? y + 26 : y + 26;
        int barW = isReplicator() ? 20 : 12;
        int barH = isReplicator() ? 55 : 47;
        FabricLoader loader = FabricLoader.getInstance();
        boolean hasRecipeViewer = loader.isModLoaded("jei")
                || loader.isModLoaded("roughlyenoughitems");
        if (handler.getCursorStack().isEmpty()) {
            if (GuiWidgets1201.inRect(mouseX, mouseY, boltX, boltY, 16, 16)) {
                context.drawTooltip(textRenderer,
                        Text.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
            } else if (isScanner() && GuiWidgets1201.inRect(mouseX, mouseY, x + 50, y + 30, 26, 26)) {
                int pct = Math.min(100, handler.progress() * 100 / Math.max(1, handler.duration()));
                context.drawTooltip(textRenderer, Text.translatable("tooltip.ic2port.progress", pct), mouseX, mouseY);
            } else if (!isScanner() && !hasRecipeViewer && GuiWidgets1201.inRect(mouseX, mouseY, barX, barY, barW, barH)) {
                Identifier uuId = Identifier.of("ic2port", "uu_matter");
                Fluid uuFluid = Registries.FLUID.containsId(uuId) ? Registries.FLUID.get(uuId) : Fluids.WATER;
                context.drawTooltip(textRenderer,
                        GuiWidgets1201.fluidAmountTooltip(uuFluid, handler.matter(), maxMb), mouseX, mouseY);
            } else {
                drawMouseoverTooltip(context, mouseX, mouseY);
            }
        } else {
            drawMouseoverTooltip(context, mouseX, mouseY);
        }
    }
}
