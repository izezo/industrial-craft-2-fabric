package com.ic2port.fabric.v26.screen;

import com.ic2port.fabric.v26.machine.ReplicatorBlockEntity1201;
import com.ic2port.fabric.v26.machine.ScannerBlockEntity1201;
import com.ic2port.fabric.v26.network.Ic2ClientPackets1201;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import com.ic2port.core.recipe.ReplicationRecipes;

/** Client GUI for Mass Fabricator (guimatter.png), Scanner (guiscanner.png), and Replicator (guireplicator.png). */
public final class MatterScreen1201 extends AbstractContainerScreen<MatterScreenHandler1201> {
    private static final Identifier SCANNER_TEX = OriginalGui1201.texture("guiscanner.png");
    private static final Identifier REPLICATOR_TEX = OriginalGui1201.texture("guireplicator.png");

    public MatterScreen1201(MatterScreenHandler1201 handler, Inventory inventory, Component title) {
        super(handler, inventory, title, 176,
                (handler.machineKind() == 2
                        || (title.getContents() instanceof TranslatableContents tr && tr.getKey().endsWith(".replicator")))
                        ? 184 : 166);
    }

    public boolean isReplicator() {
        return menu.machineKind() == 2
                || (title.getContents() instanceof TranslatableContents tr && tr.getKey().endsWith(".replicator"));
    }

    public boolean isScanner() {
        return menu.machineKind() == 1
                || (title.getContents() instanceof TranslatableContents tr && tr.getKey().endsWith(".scanner"));
    }

    @Override protected void init() {
        super.init();
        if (isReplicator()) {
            int x = (width - imageWidth) / 2, y = (height - imageHeight) / 2;
            // Note: button dimensions are 18x16 at y+81 so active borders stay inside y+81..y+97
            addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.pattern_prev"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, ReplicatorBlockEntity1201.ACTION_PREV_PATTERN, 0))
                    .bounds(x + 73, y + 17, 14, 16).build());
            addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.pattern_next"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, ReplicatorBlockEntity1201.ACTION_NEXT_PATTERN, 0))
                    .bounds(x + 111, y + 17, 14, 16).build());
            addRenderableWidget(Button.builder(Component.literal("X"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, ReplicatorBlockEntity1201.ACTION_SET_MODE, ReplicatorBlockEntity1201.MODE_STOP))
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("screen.ic2port.stop")))
                    .bounds(x + 72, y + 81, 18, 16).build());
            addRenderableWidget(Button.builder(Component.literal("1x"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, ReplicatorBlockEntity1201.ACTION_SET_MODE, ReplicatorBlockEntity1201.MODE_SINGLE))
                    .bounds(x + 90, y + 81, 18, 16).build());
            addRenderableWidget(Button.builder(Component.literal("\u21BB"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, ReplicatorBlockEntity1201.ACTION_SET_MODE, ReplicatorBlockEntity1201.MODE_REPEAT))
                    .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("screen.ic2port.repeat")))
                    .bounds(x + 108, y + 81, 18, 16).build());
        } else if (isScanner()) {
            int x = (width - imageWidth) / 2, y = (height - imageHeight) / 2;
            // Inside guiscanner.png bottom dark bar
            addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.scanner_save"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, ScannerBlockEntity1201.ACTION_SCANNER_SAVE, 0))
                    .bounds(x + 72, y + 66, 38, 14).build());
            addRenderableWidget(Button.builder(Component.translatable("screen.ic2port.scanner_delete"), btn ->
                    Ic2ClientPackets1201.sendMachineAction(BlockPos.ZERO, ScannerBlockEntity1201.ACTION_SCANNER_DELETE, 0))
                    .bounds(x + 112, y + 66, 36, 14).build());
        }
    }

    //? if <26.4 {
    @Override public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) { extractBackgroundImpl(context, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractBackground(GuiGraphicsExtractor context) { extractBackgroundImpl(context, context.mouseX(), context.mouseY(), context.partialTicks()); }*///? }
    private void extractBackgroundImpl(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        //? if <26.4 {
        super.extractBackground(context, mouseX, mouseY, delta);
        //? } else {
        /*super.extractBackground(context);*///? }
        int x = (width - imageWidth) / 2, y = (height - imageHeight) / 2;
        if (isScanner()) {
            OriginalGui1201.drawMachine(context, SCANNER_TEX, x, y, imageWidth, imageHeight);
            double progressRatio = (double) Math.max(0, menu.progress()) / (double) Math.max(1, menu.duration());
            if (progressRatio > 0.0) {
                com.ic2port.fabric.v26.util.Draw121.tex(context, SCANNER_TEX, x + 36, y + 20, 0, 190.0f, 16.0f, 54, 41, 256, 256);
            }
            double energyRatio = menu.energy() > 0L
                    ? Math.max(0.0, (double) menu.energy() / (double) Math.max(1L, menu.energyCapacity()))
                    : 0.0;
            GuiWidgets1201.drawEnergyBolt(context, x + 8, y + 25, energyRatio);
            return;
        }
        if (isReplicator()) {
            OriginalGui1201.drawMachine(context, REPLICATOR_TEX, x, y, imageWidth, imageHeight);
            // Mask the 2px green baked indicator strip under the mode buttons
            context.fill(x + 71, y + 95, x + 127, y + 100, 0xFFC6C6C6);
            Identifier uuId = Identifier.fromNamespaceAndPath("ic2port", "uu_matter");
            Fluid uuFluid = BuiltInRegistries.FLUID.containsKey(uuId) ? BuiltInRegistries.FLUID.getValue(uuId) : Fluids.WATER;
            double uuRatio = (double) Math.max(0, menu.matter()) / 16000.0;
            GuiWidgets1201.drawFluidTank(context, x + 28, y + 26, uuFluid, uuRatio);
            double energyRatio = menu.energy() > 0L
                    ? Math.max(0.0, (double) menu.energy() / (double) Math.max(1L, menu.energyCapacity()))
                    : 0.0;
            GuiWidgets1201.drawEnergyBolt(context, x + 131, y + 81, energyRatio);
            return;
        }
        Identifier texture = OriginalGui1201.machineTexture(title);
        if (texture == null) {
            OriginalGui1201.drawDefault(context, x, y, imageWidth, imageHeight);
            OriginalGui1201.drawSlotFrames(context, x, y, menu);
        } else {
            OriginalGui1201.drawMachine(context, texture, x, y, imageWidth, imageHeight);
        }
        Identifier uuId = Identifier.fromNamespaceAndPath("ic2port", "uu_matter");
        Fluid uuFluid = BuiltInRegistries.FLUID.containsKey(uuId) ? BuiltInRegistries.FLUID.getValue(uuId) : Fluids.WATER;
        GuiWidgets1201.drawFluidBar(context, x + 100, y + 26, 12, 47, uuFluid,
                (double) Math.max(0, menu.matter()) / 8000.0);
        double energyRatio = menu.energy() > 0L
                ? Math.max(0.0, (double) menu.energy() / (double) Math.max(1L, menu.energyCapacity()))
                : 0.0;
        GuiWidgets1201.drawEnergyBolt(context, x + 48, y + 39, energyRatio);
    }

    //? if <26.4 {
    @Override protected void extractLabels(GuiGraphicsExtractor context, int mouseX, int mouseY) { extractLabelsImpl(context, mouseX, mouseY); }
    //? } else {
    /*@Override protected void extractLabels(GuiGraphicsExtractor context) { extractLabelsImpl(context, context.mouseX(), context.mouseY()); }*///? }
    private void extractLabelsImpl(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        if (isReplicator()) {
            OriginalGui1201.drawCenteredTitle(context, font, title, imageWidth, 6, 0xFF404040);
            int pct = Math.min(100, menu.progress() * 100 / Math.max(1, menu.duration()));
            String[] modeKeys = {"screen.ic2port.rep_mode_stop", "screen.ic2port.rep_mode_single", "screen.ic2port.rep_mode_repeat"};
            String key = modeKeys[Math.max(0, Math.min(2, menu.extraMetric()))];
            String scanned = "";
            var patStack = menu.slots.get(0).getItem();
            if (!patStack.isEmpty() && com.ic2port.fabric.v26.util.ItemNbt1206.get(patStack) != null && com.ic2port.fabric.v26.util.ItemNbt1206.get(patStack).contains("scanned")) {
                scanned = com.ic2port.fabric.v26.util.Nbt121.getString(com.ic2port.fabric.v26.util.ItemNbt1206.get(patStack), "scanned");
            } else if (menu.selectedItemRawId() > 0) {
                var rawItem = BuiltInRegistries.ITEM.byId(menu.selectedItemRawId());
                if (rawItem != Items.AIR) scanned = BuiltInRegistries.ITEM.getKey(rawItem).toString();
            }
            OriginalGui1201.drawFittedTitle(context, font,
                    Component.literal(pct + "% | ").append(Component.translatable(key)), 52, 40, 52, 0xFF55FF88);
            if (!scanned.isEmpty()) {
                Identifier sid = Identifier.tryParse(scanned);
                var sItem = sid == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(sid);
                if (sItem != Items.AIR && com.ic2port.fabric.v26.recipe.ModernVanillaCompat26.canReplicate(scanned)) {
                    int uuCost = com.ic2port.fabric.v26.recipe.ModernVanillaCompat26.getReplicationCost(scanned);
                    OriginalGui1201.drawFittedTitle(context, font,
                            Component.translatable("screen.ic2port.mb_value", uuCost),
                            108, 40, 36, 0xFF55DDFF);
                }
            }
            context.text(font, playerInventoryTitle, 8, 90, 0xFF404040, false);
        } else if (isScanner()) {
            OriginalGui1201.drawCenteredTitle(context, font, title, imageWidth, 6, 0xFF404040);
            int pct = Math.min(100, menu.progress() * 100 / Math.max(1, menu.duration()));
            String stateKey = menu.extraMetric() > 0 ? "screen.ic2port.scanner_stored" : "screen.ic2port.scanner_ready";
            OriginalGui1201.drawFittedTitle(context, font, Component.translatable(stateKey), 104, 27, 62, 0xFF55FF88);
            OriginalGui1201.drawFittedTitle(context, font, Component.literal(pct + "%"), 104, 38, 62, 0xFF55FF88);
            if (menu.selectedItemRawId() > 0) {
                var rawItem = BuiltInRegistries.ITEM.byId(menu.selectedItemRawId());
                if (rawItem != Items.AIR) {
                    String sid = BuiltInRegistries.ITEM.getKey(rawItem).toString();
                    if (com.ic2port.fabric.v26.recipe.ModernVanillaCompat26.canReplicate(sid)) {
                        int uuCost = com.ic2port.fabric.v26.recipe.ModernVanillaCompat26.getReplicationCost(sid);
                        OriginalGui1201.drawFittedTitle(context, font,
                                Component.translatable("screen.ic2port.mb_value", uuCost), 104, 50, 62, 0xFF55DDFF);
                    }
                }
            }
            OriginalGui1201.drawFittedTitle(context, font,
                    Component.translatable("tooltip.ic2port.progress", pct), 12, 69, 58, 0xFF55FF88);
        } else {
            OriginalGui1201.drawFittedTitle(context, font, title, 8, 6, 160, 0xFF404040);
            int pct = Math.min(100, menu.progress() * 100 / Math.max(1, menu.duration()));
            context.text(font, Component.literal(pct + "%"), 8, 19, 0xFF404040, false);
            OriginalGui1201.drawFittedTitle(context, font, Component.translatable("screen.ic2port.amp", menu.extraMetric()), 8, 29, 86, 0xFF404040);
            context.text(font, playerInventoryTitle, 8, 72, 0xFF404040, false);
        }
    }

    //? if <26.4 {
    @Override public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) { extractRenderStateImpl(context, mouseX, mouseY, delta); }
    //? } else {
    /*@Override public void extractRenderState(GuiGraphicsExtractor context) { extractRenderStateImpl(context, context.mouseX(), context.mouseY(), context.partialTicks()); }*///? }
    private void extractRenderStateImpl(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        //? if <26.4 {
        super.extractRenderState(context, mouseX, mouseY, delta);
        //? } else {
        /*super.extractRenderState(context);*///? }
        int maxMb = isReplicator() ? 16000 : 8000;
        int boltX = isReplicator() ? leftPos + 131 : (isScanner() ? leftPos + 8 : leftPos + 48);
        int boltY = isReplicator() ? topPos + 81 : (isScanner() ? topPos + 25 : topPos + 39);
        int barX = isReplicator() ? leftPos + 28 : leftPos + 100;
        int barY = isReplicator() ? topPos + 26 : topPos + 26;
        int barW = isReplicator() ? 20 : 12;
        int barH = isReplicator() ? 55 : 47;
        FabricLoader loader = FabricLoader.getInstance();
        boolean hasRecipeViewer = loader.isModLoaded("jei")
                || loader.isModLoaded("roughlyenoughitems");
        if (menu.getCarried().isEmpty()) {
            if (GuiWidgets1201.inRect(mouseX, mouseY, boltX, boltY, 16, 16)) {
                context.setTooltipForNextFrame(font,
                        Component.translatable("tooltip.ic2port.energy", menu.energy(), menu.energyCapacity()), mouseX, mouseY);
            } else if (isScanner() && GuiWidgets1201.inRect(mouseX, mouseY, leftPos + 50, topPos + 30, 26, 26)) {
                int pct = Math.min(100, menu.progress() * 100 / Math.max(1, menu.duration()));
                context.setTooltipForNextFrame(font, Component.translatable("tooltip.ic2port.progress", pct), mouseX, mouseY);
            } else if (!isScanner() && !hasRecipeViewer && GuiWidgets1201.inRect(mouseX, mouseY, barX, barY, barW, barH)) {
                Identifier uuId = Identifier.fromNamespaceAndPath("ic2port", "uu_matter");
                Fluid uuFluid = BuiltInRegistries.FLUID.containsKey(uuId) ? BuiltInRegistries.FLUID.getValue(uuId) : Fluids.WATER;
                context.setTooltipForNextFrame(font,
                        GuiWidgets1201.fluidAmountTooltip(uuFluid, menu.matter(), maxMb), mouseX, mouseY);
            } else {
                //? if <26.4 {
                extractTooltip(context, mouseX, mouseY);
                //? }
            }
        } else {
            //? if <26.4 {
            extractTooltip(context, mouseX, mouseY);
            //? }
        }
    }
}
