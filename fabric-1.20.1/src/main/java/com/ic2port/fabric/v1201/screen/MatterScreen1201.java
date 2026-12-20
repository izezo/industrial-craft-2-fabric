package com.ic2port.fabric.v1201.screen;

import com.ic2port.fabric.v1201.machine.ReplicatorBlockEntity1201;
import com.ic2port.fabric.v1201.machine.ScannerBlockEntity1201;
import com.ic2port.fabric.v1201.network.Ic2ClientPackets1201;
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

/** Client GUI for Mass Fabricator, Scanner, and Replicator with UU-Matter sprite bar & tooltips. */
public final class MatterScreen1201 extends HandledScreen<MatterScreenHandler1201> {
    public MatterScreen1201(MatterScreenHandler1201 handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = 176;
        backgroundHeight = 166;
    }

    public boolean isReplicator() {
        return title.getContent() instanceof TranslatableTextContent tr
                && tr.getKey().endsWith(".replicator");
    }

    public boolean isScanner() {
        return title.getContent() instanceof TranslatableTextContent tr
                && tr.getKey().endsWith(".scanner");
    }

    @Override protected void init() {
        super.init();
        if (isReplicator()) {
            int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
            addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.stop"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_SET_MODE, ReplicatorBlockEntity1201.MODE_STOP))
                    .dimensions(x + 8, y + 44, 30, 12).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("1x"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_SET_MODE, ReplicatorBlockEntity1201.MODE_SINGLE))
                    .dimensions(x + 40, y + 44, 22, 12).build());
            addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.repeat"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_SET_MODE, ReplicatorBlockEntity1201.MODE_REPEAT))
                    .dimensions(x + 8, y + 56, 44, 12).build());
            addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.pattern_prev"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_PREV_PATTERN, 0))
                    .dimensions(x + 54, y + 56, 14, 12).build());
            addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.pattern_next"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ReplicatorBlockEntity1201.ACTION_NEXT_PATTERN, 0))
                    .dimensions(x + 70, y + 56, 14, 12).build());
        } else if (isScanner()) {
            int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
            addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.scanner_save"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ScannerBlockEntity1201.ACTION_SCANNER_SAVE, 0))
                    .dimensions(x + 8, y + 56, 36, 12).build());
            addDrawableChild(ButtonWidget.builder(Text.translatable("screen.ic2port.scanner_delete"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ORIGIN, ScannerBlockEntity1201.ACTION_SCANNER_DELETE, 0))
                    .dimensions(x + 46, y + 56, 36, 12).build());
        }
    }

    @Override protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
        Identifier texture = (isReplicator() || isScanner()) ? null : OriginalGui1201.machineTexture(title);
        if (texture == null) {
            OriginalGui1201.drawDefault(context, x, y, backgroundWidth, backgroundHeight);
            OriginalGui1201.drawSlotFrames(context, x, y, handler);
        } else {
            OriginalGui1201.drawMachine(context, texture, x, y, backgroundWidth, backgroundHeight);
        }

        if (!isScanner()) {
            int maxMb = isReplicator() ? 16000 : 8000;
            int barX = isReplicator() ? x + 98 : x + 99;
            int barY = isReplicator() ? y + 20 : y + 21;
            int barH = isReplicator() ? 50 : 47;
            Identifier uuId = new Identifier("ic2port", "uu_matter");
            Fluid uuFluid = Registries.FLUID.containsId(uuId) ? Registries.FLUID.get(uuId) : Fluids.WATER;
            GuiWidgets1201.drawFluidBar(context, barX, barY, 12, barH, uuFluid,
                    (double) Math.max(0, handler.matter()) / (double) maxMb);
        } else {
            double progressRatio = (double) Math.max(0, handler.progress()) / (double) Math.max(1, handler.duration());
            GuiWidgets1201.drawProgressArrow(context, x + 94, y + 40, progressRatio, "scanner");
        }
        int boltX = isReplicator() ? x + 70 : x + 48;
        int boltY = isReplicator() ? y + 18 : y + 39;
        double energyRatio = handler.energy() > 0L
                ? Math.max(0.0, (double) handler.energy() / (double) handler.energyCapacity())
                : 0.0;
        GuiWidgets1201.drawEnergyBolt(context, boltX, boltY, energyRatio);
    }

    @Override protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        OriginalGui1201.drawFittedTitle(context, textRenderer, title, 8, 6, 160, 0x404040);
        if (isReplicator()) {
            int pct = Math.min(100, handler.progress() * 100 / Math.max(1, handler.duration()));
            String progressTxt = handler.duration() > 0 ? pct + "%" : handler.progress() + " EU";
            context.drawText(textRenderer, Text.literal(progressTxt), 8, 20, 0x404040, false);
            String[] modeKeys = {"screen.ic2port.rep_mode_stop", "screen.ic2port.rep_mode_single", "screen.ic2port.rep_mode_repeat"};
            String key = modeKeys[Math.max(0, Math.min(2, handler.extraMetric()))];
            OriginalGui1201.drawFittedTitle(context, textRenderer, Text.translatable(key), 8, 32, 30, 0x6a22aa);
            var patStack = handler.slots.get(0).getStack();
            String scanned = "";
            if (!patStack.isEmpty() && patStack.getNbt() != null && patStack.getNbt().contains("scanned")) {
                scanned = patStack.getNbt().getString("scanned");
            } else if (handler.selectedItemRawId() > 0) {
                var rawItem = Registries.ITEM.get(handler.selectedItemRawId());
                if (rawItem != Items.AIR) {
                    scanned = Registries.ITEM.getId(rawItem).toString();
                }
            }
            if (!scanned.isEmpty()) {
                Identifier sid = Identifier.tryParse(scanned);
                var sItem = sid == null ? Items.AIR : Registries.ITEM.get(sid);
                if (sItem != Items.AIR && ReplicationRecipes.canReplicate(scanned)) {
                    int uuCost = ReplicationRecipes.getCost(scanned);
                    context.drawItem(new ItemStack(sItem), 44, 18);
                    OriginalGui1201.drawFittedTitle(context, textRenderer,
                            Text.translatable("screen.ic2port.mb_value", uuCost),
                            39, 35, 30, 0x206080);
                }
            }
        } else if (isScanner()) {
            int pct = Math.min(100, handler.progress() * 100 / Math.max(1, handler.duration()));
            context.drawText(textRenderer, Text.literal(pct + "%"), 8, 20, 0x404040, false);
            String stateKey = handler.extraMetric() > 0 ? "screen.ic2port.scanner_stored" : "screen.ic2port.scanner_ready";
            OriginalGui1201.drawFittedTitle(context, textRenderer, Text.translatable(stateKey), 8, 32, 54, 0x404040);
            if (handler.selectedItemRawId() > 0) {
                var rawItem = Registries.ITEM.get(handler.selectedItemRawId());
                if (rawItem != Items.AIR) {
                    String sid = Registries.ITEM.getId(rawItem).toString();
                    if (ReplicationRecipes.canReplicate(sid)) {
                        int uuCost = ReplicationRecipes.getCost(sid);
                        OriginalGui1201.drawFittedTitle(context, textRenderer,
                                Text.translatable("screen.ic2port.mb_value", uuCost), 8, 44, 54, 0x206080);
                    }
                }
            }
        } else {
            int pct = Math.min(100, handler.progress() * 100 / Math.max(1, handler.duration()));
            context.drawText(textRenderer, Text.literal(pct + "%"), 8, 20, 0x404040, false);
            OriginalGui1201.drawFittedTitle(context, textRenderer, Text.translatable("screen.ic2port.amp", handler.extraMetric()), 8, 42, 38, 0x404040);
        }
        context.drawText(textRenderer, playerInventoryTitle, 8, 72, 0x404040, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context);
        super.render(context, mouseX, mouseY, delta);
        int maxMb = isReplicator() ? 16000 : 8000;
        int boltX = isReplicator() ? x + 70 : x + 48;
        int boltY = isReplicator() ? y + 18 : y + 39;
        int barX = isReplicator() ? x + 98 : x + 99;
        int barY = isReplicator() ? y + 20 : y + 21;
        int barH = isReplicator() ? 50 : 47;
        FabricLoader loader = FabricLoader.getInstance();
        boolean hasRecipeViewer = loader.isModLoaded("jei")
                || loader.isModLoaded("roughlyenoughitems") || loader.isModLoaded("emi");
        if (GuiWidgets1201.inRect(mouseX, mouseY, boltX, boltY, 16, 16)) {
            context.drawTooltip(textRenderer,
                    Text.translatable("tooltip.ic2port.energy", handler.energy(), handler.energyCapacity()), mouseX, mouseY);
        } else if (isScanner() && GuiWidgets1201.inRect(mouseX, mouseY, x + 94, y + 40, 22, 16)) {
            int pct = Math.min(100, handler.progress() * 100 / Math.max(1, handler.duration()));
            context.drawTooltip(textRenderer, Text.translatable("tooltip.ic2port.progress", pct), mouseX, mouseY);
        } else if (!isScanner() && !hasRecipeViewer && GuiWidgets1201.inRect(mouseX, mouseY, barX, barY, 12, barH)) {
            Identifier uuId = new Identifier("ic2port", "uu_matter");
            Fluid uuFluid = Registries.FLUID.containsId(uuId) ? Registries.FLUID.get(uuId) : Fluids.WATER;
            context.drawTooltip(textRenderer,
                    GuiWidgets1201.fluidAmountTooltip(uuFluid, handler.matter(), maxMb), mouseX, mouseY);
        } else {
            drawMouseoverTooltip(context, mouseX, mouseY);
        }
    }
}
